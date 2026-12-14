<script setup>
import { ref, onMounted, computed, watch } from 'vue';
import { useRouter } from 'vue-router';
import MainHeader from '@/components/shared/MainHeader.vue';
import MainFooter from '@/components/shared/MainFooter.vue';
import CustomerChat from '@/components/shared/CustomerChat.vue';
import StorePageHeader from '@/components/shared/StorePageHeader.vue';
import { dichVuKhachHang } from '@/services/public/dichVuKhachHang';
import api from '@/services/apiService';
import { dichVuFile } from '@/services/core/dichVuFile';
import { useAuthStore } from '@/stores/authStore';
import { useUIStore } from '@/stores/ui';
import { PATH } from '@/router/routePaths';
import { useNotifications } from '@/services/notificationService';
import { useLocation } from '@/composables/useLocation';
import defaultAvatarUrl from '@/assets/images/profile/default-avatar.svg';

const router = useRouter();
const authStore = useAuthStore();
const uiStore = useUIStore();
const { addNotification } = useNotifications();

const loading = ref(true);
const isEditing = ref(false);
const passwordDialog = ref(false);
const passwordFormRef = ref(null);
const profileFormRef = ref(null);
const avatarFileInput = ref(null);
const avatarPreview = ref('');

// Location Composable for Province / District / Ward comboboxes
const { provinces, districts, wards, loadingLocations, fetchProvinces, fetchDistricts, fetchWards, cleanName } = useLocation({
    allowFallback: true
});

const profileInfo = ref({
    tenTaiKhoan: '',
    email: '',
    ten: '',
    sdt: '',
    ngaySinh: '',
    gioiTinh: true,
    hinhAnh: ''
});

const addressForm = ref({
    tinh: null,
    thanhPho: null,
    phuongXa: null,
    diaChiChiTiet: ''
});

const passwordData = ref({
    matKhauCu: '',
    matKhauMoi: '',
    xacNhanMatKhau: ''
});

const phoneRegex = /^0[35789][0-9]{8}$/;

const nameRules = [
    (v) => !isEditing.value || !!v?.trim() || 'Vui lòng nhập họ và tên',
    (v) => !isEditing.value || (v && v.trim().length >= 2 && v.trim().length <= 100) || 'Họ và tên từ 2 đến 100 ký tự'
];
const phoneRules = [
    (v) => !isEditing.value || !!v?.trim() || 'Vui lòng nhập số điện thoại',
    (v) => !isEditing.value || phoneRegex.test(v?.trim() || '') || 'Số điện thoại 10 số không hợp lệ (VD: 0912345678)'
];
const passwordRules = [
    (v) => !!v || 'Vui lòng nhập mật khẩu',
    (v) => (v && v.length >= 6) || 'Mật khẩu phải chứa ít nhất 6 ký tự',
    (v) => (v && v.length <= 50) || 'Mật khẩu tối đa 50 ký tự'
];

const currentAvatarUrl = computed(() => {
    if (avatarPreview.value) return avatarPreview.value;
    const v = profileInfo.value.hinhAnh;
    if (!v) return defaultAvatarUrl;
    if (/^(https?:)?\/\//i.test(v) || v.startsWith('data:') || v.startsWith('blob:')) return v;
    return dichVuFile.layUrlFile(v.replace(/^\/+/, ''));
});

// Watchers for address cascade
watch(
    () => addressForm.value.tinh,
    (newVal, oldVal) => {
        if (oldVal !== undefined && isEditing.value) {
            addressForm.value.thanhPho = null;
            addressForm.value.phuongXa = null;
        }
        if (newVal) fetchDistricts(newVal);
    }
);

watch(
    () => addressForm.value.thanhPho,
    (newVal, oldVal) => {
        if (oldVal !== undefined && isEditing.value) {
            addressForm.value.phuongXa = null;
        }
        if (newVal) fetchWards(newVal);
    }
);

const fetchProfile = async (forceRefresh = false) => {
    if (!authStore.isLoggedIn) {
        router.push(PATH.LOGIN);
        return;
    }

    try {
        await fetchProvinces();
        const res = await dichVuKhachHang.layThongTinCaNhan(forceRefresh);
        if (res.success && res.data) {
            const data = res.data;
            profileInfo.value = {
                tenTaiKhoan: data.tenTaiKhoan || '',
                email: data.email || '',
                ten: data.ten || '',
                sdt: data.sdt || '',
                ngaySinh: data.ngaySinh || '',
                gioiTinh: data.gioiTinh !== undefined && data.gioiTinh !== null ? data.gioiTinh : true,
                hinhAnh: data.hinhAnh || ''
            };

            // Map address codes / names
            let matchedProvinceCode = null;
            let matchedDistrictCode = null;
            let matchedWardCode = null;

            if (data.tinhThanh || data.tinh) {
                const provName = data.tinhThanh || data.tinh;
                const prov = provinces.value.find((p) => cleanName(p.name) === cleanName(provName) || String(p.code) === String(provName));
                if (prov) {
                    matchedProvinceCode = prov.code;
                    await fetchDistricts(prov.code);
                    const distName = data.quanHuyen || data.thanhPho;
                    if (distName) {
                        const dist = districts.value.find(
                            (d) => cleanName(d.name) === cleanName(distName) || String(d.code) === String(distName)
                        );
                        if (dist) {
                            matchedDistrictCode = dist.code;
                            await fetchWards(dist.code);
                            if (data.phuongXa) {
                                const w = wards.value.find(
                                    (x) => cleanName(x.name) === cleanName(data.phuongXa) || String(x.code) === String(data.phuongXa)
                                );
                                if (w) matchedWardCode = w.code;
                            }
                        }
                    }
                }
            }

            addressForm.value = {
                tinh: matchedProvinceCode,
                thanhPho: matchedDistrictCode,
                phuongXa: matchedWardCode,
                diaChiChiTiet: data.diaChiChiTiet || ''
            };
        }
    } catch (error) {
        console.error('Lỗi khi tải thông tin hồ sơ:', error);
    } finally {
        loading.value = false;
    }
};

const fullAddressDisplay = computed(() => {
    const provObj = provinces.value.find((p) => p.code === addressForm.value.tinh || String(p.code) === String(addressForm.value.tinh));
    const distObj = districts.value.find(
        (d) => d.code === addressForm.value.thanhPho || String(d.code) === String(addressForm.value.thanhPho)
    );
    const wardObj = wards.value.find((w) => w.code === addressForm.value.phuongXa || String(w.code) === String(addressForm.value.phuongXa));

    const parts = [
        addressForm.value.diaChiChiTiet,
        wardObj ? wardObj.name : '',
        distObj ? distObj.name : '',
        provObj ? provObj.name : ''
    ].filter((p) => p && p.trim() !== '');

    return parts.length > 0 ? parts.join(', ') : 'Chưa cập nhật địa chỉ';
});

const triggerAvatarPick = () => {
    if (avatarFileInput.value) {
        avatarFileInput.value.click();
    }
};

const handleAvatarChange = async (event) => {
    const file = event.target.files?.[0];
    if (!file) return;
    if (!file.type.startsWith('image/')) {
        addNotification({ title: 'Lỗi', subtitle: 'Vui lòng chọn file hình ảnh hợp lệ (PNG, JPG, JPEG).', color: 'error' });
        return;
    }

    try {
        const compressed = await dichVuFile.nenAnh(file, 800, 800, 0.85);
        const reader = new FileReader();
        reader.onload = (e) => {
            avatarPreview.value = e.target.result;
            profileInfo.value.hinhAnh = e.target.result;
        };
        reader.readAsDataURL(compressed);
        addNotification({ title: 'Thành công', subtitle: 'Đã chọn ảnh đại diện mới. Bấm "Lưu thay đổi" để cập nhật.', color: 'info' });
    } catch (e) {
        console.error('Lỗi nén ảnh avatar:', e);
    }
};

const startEditing = async () => {
    isEditing.value = true;
    if (provinces.value.length === 0) {
        await fetchProvinces();
    }
};

const cancelEditing = async () => {
    isEditing.value = false;
    avatarPreview.value = '';
    await fetchProfile(true);
};

const submitUpdateProfile = async () => {
    if (profileFormRef.value) {
        const { valid } = await profileFormRef.value.validate();
        if (!valid) return;
    }

    try {
        uiStore.showLoading('Đang cập nhật hồ sơ...');

        const provObj = provinces.value.find((p) => p.code === addressForm.value.tinh || String(p.code) === String(addressForm.value.tinh));
        const distObj = districts.value.find(
            (d) => d.code === addressForm.value.thanhPho || String(d.code) === String(addressForm.value.thanhPho)
        );
        const wardObj = wards.value.find(
            (w) => w.code === addressForm.value.phuongXa || String(w.code) === String(addressForm.value.phuongXa)
        );

        let formattedDob = profileInfo.value.ngaySinh;
        if (formattedDob instanceof Date) {
            const y = formattedDob.getFullYear();
            const m = String(formattedDob.getMonth() + 1).padStart(2, '0');
            const d = String(formattedDob.getDate()).padStart(2, '0');
            formattedDob = `${y}-${m}-${d}`;
        } else if (typeof formattedDob === 'string' && formattedDob.includes('/')) {
            const parts = formattedDob.split('/');
            if (parts.length === 3) {
                formattedDob = `${parts[2]}-${parts[1].padStart(2, '0')}-${parts[0].padStart(2, '0')}`;
            }
        }

        const res = await dichVuKhachHang.capNhatHoSo({
            ten: profileInfo.value.ten?.trim(),
            sdt: profileInfo.value.sdt?.trim(),
            ngaySinh: formattedDob || null,
            gioiTinh: profileInfo.value.gioiTinh,
            hinhAnh: profileInfo.value.hinhAnh,
            tinh: provObj ? provObj.name : null,
            thanhPho: distObj ? distObj.name : null,
            phuongXa: wardObj ? wardObj.name : null,
            diaChiChiTiet: addressForm.value.diaChiChiTiet?.trim() || null
        });

        if (res?.data) {
            authStore.userProfile = res.data;
            sessionStorage.setItem('userProfile', JSON.stringify(res.data));
            window.dispatchEvent(new CustomEvent('profile-updated', { detail: res.data }));
        }

        addNotification({ title: 'Thành công', subtitle: 'Cập nhật hồ sơ thành công', color: 'success' });
        isEditing.value = false;
        avatarPreview.value = '';
        await fetchProfile(true);
    } catch (error) {
        addNotification({ title: 'Lỗi', subtitle: error.response?.data?.message || 'Lỗi cập nhật hồ sơ', color: 'error' });
    } finally {
        uiStore.hideLoading();
    }
};

const handleLogout = async () => {
    await authStore.logout();
    addNotification({
        title: 'Đăng xuất',
        subtitle: 'Bạn đã đăng xuất tài khoản thành công.',
        color: 'info'
    });
    router.push(PATH.LANDING);
};

const submitChangePassword = async () => {
    const { valid } = await passwordFormRef.value.validate();
    if (!valid) return;

    try {
        uiStore.showLoading('Đang đổi mật khẩu...');
        await dichVuKhachHang.doiMatKhau(passwordData.value);
        addNotification({ title: 'Thành công', subtitle: 'Đổi mật khẩu thành công', color: 'success' });
        passwordDialog.value = false;
        passwordData.value = { matKhauCu: '', matKhauMoi: '', xacNhanMatKhau: '' };
    } catch (error) {
        addNotification({ title: 'Lỗi', subtitle: error.response?.data?.message || 'Lỗi đổi mật khẩu', color: 'error' });
    } finally {
        uiStore.hideLoading();
    }
};

// ─── Sổ địa chỉ giao hàng (CRUD + Mặc định) ───────────────────────
const addresses = ref([]);
const loadingAddresses = ref(false);
const addressBookDialog = ref(false);
const editingAddressId = ref(null);
const savingAddress = ref(false);
const addressBookForm = ref({
    tenNguoiNhan: '',
    sdtNguoiNhan: '',
    tinh: '',
    thanhPho: '',
    phuongXa: '',
    diaChiChiTiet: '',
    laMacDinh: false
});

const fetchAddresses = async () => {
    loadingAddresses.value = true;
    try {
        const res = await dichVuKhachHang.layDanhSachDiaChi();
        const list = res?.data || res;
        addresses.value = Array.isArray(list) ? list : [];
    } catch (e) {
        console.error('Lỗi tải sổ địa chỉ:', e);
    } finally {
        loadingAddresses.value = false;
    }
};

const openCreateAddressDialog = () => {
    editingAddressId.value = null;
    addressBookForm.value = {
        tenNguoiNhan: profileInfo.value.ten || '',
        sdtNguoiNhan: profileInfo.value.sdt || '',
        tinh: '',
        thanhPho: '',
        phuongXa: '',
        diaChiChiTiet: '',
        laMacDinh: addresses.value.length === 0
    };
    addressBookDialog.value = true;
};

const openEditAddressDialog = (addr) => {
    editingAddressId.value = addr.id;
    addressBookForm.value = {
        tenNguoiNhan: addr.tenNguoiNhan || '',
        sdtNguoiNhan: addr.sdtNguoiNhan || '',
        tinh: addr.tinh || '',
        thanhPho: addr.thanhPho || '',
        phuongXa: addr.phuongXa || '',
        diaChiChiTiet: addr.diaChiChiTiet || '',
        laMacDinh: Boolean(addr.laMacDinh)
    };
    addressBookDialog.value = true;
};

const saveAddressBookItem = async () => {
    const f = addressBookForm.value;
    if (!f.tenNguoiNhan?.trim() || !f.sdtNguoiNhan?.trim() || !f.diaChiChiTiet?.trim()) {
        addNotification({
            title: 'Thiếu thông tin',
            subtitle: 'Vui lòng nhập tên người nhận, số điện thoại và địa chỉ chi tiết.',
            color: 'warning'
        });
        return;
    }
    savingAddress.value = true;
    try {
        if (editingAddressId.value) {
            await dichVuKhachHang.capNhatDiaChi(editingAddressId.value, f);
            addNotification({ title: 'Thành công', subtitle: 'Cập nhật địa chỉ giao hàng thành công.', color: 'success' });
        } else {
            await dichVuKhachHang.themDiaChiMoi(f);
            addNotification({ title: 'Thành công', subtitle: 'Đã thêm địa chỉ giao hàng mới.', color: 'success' });
        }
        addressBookDialog.value = false;
        await fetchAddresses();
        await fetchProfile(true);
    } catch (error) {
        addNotification({ title: 'Lỗi', subtitle: error?.response?.data?.message || 'Không thể lưu địa chỉ.', color: 'error' });
    } finally {
        savingAddress.value = false;
    }
};

const handleSetDefaultAddress = async (addr) => {
    try {
        await dichVuKhachHang.datDiaChiMacDinh(addr.id);
        addNotification({ title: 'Thành công', subtitle: 'Đã đặt làm địa chỉ mặc định.', color: 'success' });
        await fetchAddresses();
        await fetchProfile(true);
    } catch (error) {
        addNotification({ title: 'Lỗi', subtitle: error?.response?.data?.message || 'Không thể đặt địa chỉ mặc định.', color: 'error' });
    }
};

const handleDeleteAddress = async (addr) => {
    try {
        await dichVuKhachHang.xoaDiaChi(addr.id);
        addNotification({ title: 'Thành công', subtitle: 'Đã xóa địa chỉ khỏi sổ địa chỉ.', color: 'success' });
        await fetchAddresses();
        await fetchProfile(true);
    } catch (error) {
        addNotification({ title: 'Lỗi', subtitle: error?.response?.data?.message || 'Không thể xóa địa chỉ.', color: 'error' });
    }
};

// ─── Tích điểm & Hạng thành viên (Loyalty) ────────────────────────
const loyaltyInfo = ref(null);
const redeemingCode = ref('');

const fetchLoyalty = async () => {
    try {
        const res = await api.get('/customer/loyalty/me');
        loyaltyInfo.value = res.data?.data || null;
    } catch {
        loyaltyInfo.value = null;
    }
};

const handleRedeemVoucher = async (pkg) => {
    redeemingCode.value = pkg.code;
    try {
        const res = await api.post('/customer/loyalty/redeem', { packageCode: pkg.code });
        addNotification({
            title: 'Đổi voucher thành công',
            subtitle: res.data?.message || 'Voucher đã được thêm vào kho voucher cá nhân của bạn!',
            color: 'success'
        });
        await fetchLoyalty();
    } catch (error) {
        addNotification({
            title: 'Chưa đủ điểm',
            subtitle: error?.response?.data?.message || 'Không thể đổi điểm lúc này.',
            color: 'warning'
        });
    } finally {
        redeemingCode.value = '';
    }
};

onMounted(() => {
    void fetchProfile();
    void fetchAddresses();
    void fetchLoyalty();
});
</script>

<template>
    <div class="customer-profile-page sw-page bg-white min-h-screen">
        <MainHeader />
        <div class="sw-header-spacer"></div>

        <StorePageHeader
            kicker="01 // TÀI KHOẢN CÁ NHÂN"
            title="Hồ sơ cá nhân"
            subtitle="Quản lý thông tin tài khoản, bảo mật và địa chỉ giao nhận mặc định."
            :breadcrumbs="[{ label: 'Tài khoản của tôi' }]"
        />

        <v-container class="py-8" style="max-width: 1200px">
            <v-row>
                <!-- Sidebar Menu -->
                <v-col cols="12" md="3">
                    <v-card class="profile-card text-center pa-6" elevation="0">
                        <div class="d-flex flex-column align-center justify-center mb-4 position-relative">
                            <div class="avatar-container position-relative">
                                <v-avatar
                                    size="110"
                                    color="#f1ede5"
                                    class="cursor-pointer"
                                    style="border: 1px solid var(--sw-border)"
                                    @click="triggerAvatarPick"
                                >
                                    <v-img :src="currentAvatarUrl" cover></v-img>
                                </v-avatar>
                                <v-btn icon size="small" color="#4a7c59" class="avatar-camera-btn elevation-2" @click="triggerAvatarPick">
                                    <v-icon size="16" color="white">mdi-camera</v-icon>
                                    <v-tooltip activator="parent" location="top">Đổi ảnh đại diện</v-tooltip>
                                </v-btn>
                            </div>
                            <input
                                ref="avatarFileInput"
                                type="file"
                                aria-label="Chọn ảnh đại diện"
                                accept="image/*"
                                class="d-none"
                                @change="handleAvatarChange"
                            />
                        </div>

                        <div class="mb-6 border-bottom pb-4">
                            <h3 class="text-h6 font-weight-bold mb-1" style="color: var(--sw-title)">
                                {{ profileInfo.ten || profileInfo.tenTaiKhoan || 'Khách hàng' }}
                            </h3>
                            <p class="text-body-2 mb-0" style="color: var(--sw-muted)">{{ profileInfo.email || 'Chưa cập nhật Email' }}</p>
                        </div>

                        <v-list class="bg-transparent" density="compact" nav>
                            <v-list-item
                                color="#4a7c59"
                                :active="true"
                                prepend-icon="mdi-account-outline"
                                title="Hồ sơ cá nhân"
                                class="mb-1 font-weight-bold sw-nav-item"
                            ></v-list-item>
                            <v-list-item
                                prepend-icon="mdi-package-variant-closed"
                                title="Đơn mua của tôi"
                                class="mb-1 text-grey-darken-2 sw-nav-item"
                                @click="router.push(PATH.ORDERS)"
                            ></v-list-item>
                            <v-list-item
                                prepend-icon="mdi-lock-outline"
                                title="Đổi mật khẩu"
                                class="mb-1 text-grey-darken-2 sw-nav-item"
                                @click="passwordDialog = true"
                            ></v-list-item>
                            <v-list-item
                                prepend-icon="mdi-logout"
                                title="Đăng xuất"
                                class="mt-4 text-red-darken-2 font-weight-bold sw-nav-item"
                                @click="handleLogout"
                            ></v-list-item>
                        </v-list>
                    </v-card>
                </v-col>

                <!-- Profile Content -->
                <v-col cols="12" md="9">
                    <v-card class="profile-card pa-8 pa-md-10" elevation="0">
                        <div class="d-flex align-center justify-space-between mb-6 pb-6 border-bottom flex-wrap ga-3">
                            <div>
                                <h2 class="text-h5 font-weight-bold mb-1" style="color: var(--sw-title)">Thông tin chi tiết</h2>
                                <p class="text-body-2 mb-0" style="color: var(--sw-muted)">Cập nhật thông tin hồ sơ và địa chỉ giao nhận</p>
                            </div>
                            <div class="d-flex align-center ga-3">
                                <v-btn
                                    v-if="!isEditing"
                                    color="#4a7c59"
                                    variant="flat"
                                    size="large"
                                    rounded="0"
                                    class="text-none font-weight-bold px-6 text-white"
                                    @click="startEditing"
                                >
                                    <v-icon start size="18">mdi-account-edit-outline</v-icon>
                                    Cập nhật hồ sơ
                                </v-btn>
                                <template v-else>
                                    <v-btn
                                        variant="outlined"
                                        color="#3a3835"
                                        size="large"
                                        rounded="0"
                                        class="text-none font-weight-bold px-5"
                                        @click="cancelEditing"
                                    >
                                        Hủy
                                    </v-btn>
                                    <v-btn
                                        color="#4a7c59"
                                        variant="flat"
                                        size="large"
                                        rounded="0"
                                        class="text-none font-weight-bold px-6 text-white"
                                        @click="submitUpdateProfile"
                                    >
                                        <v-icon start size="18">mdi-check</v-icon>
                                        Lưu thay đổi
                                    </v-btn>
                                </template>
                            </div>
                        </div>

                        <div v-if="loading" class="text-center py-12">
                            <v-progress-circular indeterminate color="#4a7c59" size="48"></v-progress-circular>
                        </div>

                        <v-form ref="profileFormRef" v-else class="mt-4" :readonly="!isEditing">
                            <v-row>
                                <!-- Tên tài khoản -->
                                <v-col cols="12" sm="6" class="py-2">
                                    <label for="profile-username" class="sw-field-label mb-2 d-block">Tên đăng nhập</label>
                                    <v-text-field
                                        id="profile-username"
                                        v-model="profileInfo.tenTaiKhoan"
                                        variant="outlined"
                                        density="comfortable"
                                        prepend-inner-icon="mdi-account-circle-outline"
                                        hide-details="auto"
                                        class="profile-input"
                                        readonly
                                    ></v-text-field>
                                </v-col>

                                <!-- Họ và Tên -->
                                <v-col cols="12" sm="6" class="py-2">
                                    <label for="profile-fullname" class="sw-field-label mb-2 d-block">Họ và Tên *</label>
                                    <v-text-field
                                        id="profile-fullname"
                                        v-model="profileInfo.ten"
                                        variant="outlined"
                                        density="comfortable"
                                        prepend-inner-icon="mdi-card-account-details-outline"
                                        color="#4a7c59"
                                        hide-details="auto"
                                        class="profile-input"
                                        maxlength="100"
                                        :readonly="!isEditing"
                                        :rules="nameRules"
                                    ></v-text-field>
                                </v-col>

                                <!-- Email -->
                                <v-col cols="12" sm="6" class="py-2">
                                    <label for="profile-email" class="sw-field-label mb-2 d-block">Email</label>
                                    <v-text-field
                                        id="profile-email"
                                        v-model="profileInfo.email"
                                        variant="outlined"
                                        density="comfortable"
                                        prepend-inner-icon="mdi-email-outline"
                                        hide-details="auto"
                                        class="profile-input"
                                        readonly
                                    ></v-text-field>
                                </v-col>

                                <!-- Số điện thoại -->
                                <v-col cols="12" sm="6" class="py-2">
                                    <label for="profile-phone" class="sw-field-label mb-2 d-block">Số điện thoại *</label>
                                    <v-text-field
                                        id="profile-phone"
                                        v-model="profileInfo.sdt"
                                        variant="outlined"
                                        density="comfortable"
                                        prepend-inner-icon="mdi-phone-outline"
                                        color="#4a7c59"
                                        hide-details="auto"
                                        class="profile-input"
                                        maxlength="10"
                                        :readonly="!isEditing"
                                        :rules="phoneRules"
                                        @input="
                                            (e) => {
                                                profileInfo.sdt = String(e.target.value || '')
                                                    .replace(/\D/g, '')
                                                    .slice(0, 10);
                                            }
                                        "
                                    ></v-text-field>
                                </v-col>

                                <!-- Ngày sinh -->
                                <v-col cols="12" sm="6" class="py-2">
                                    <label for="profile-dob" class="sw-field-label mb-2 d-block">Ngày sinh</label>
                                    <AppDatePicker
                                        id="profile-dob"
                                        v-model="profileInfo.ngaySinh"
                                        :disabled="!isEditing"
                                        placeholder="Chọn ngày sinh"
                                        input-class="profile-input"
                                        :text-field-props="{
                                            variant: 'outlined',
                                            density: 'comfortable',
                                            color: '#4a7c59',
                                            'hide-details': 'auto'
                                        }"
                                    />
                                </v-col>

                                <!-- Giới tính -->
                                <v-col cols="12" sm="6" class="py-2">
                                    <label for="profile-gender" class="sw-field-label mb-2 d-block">Giới tính</label>
                                    <v-select
                                        id="profile-gender"
                                        v-model="profileInfo.gioiTinh"
                                        :items="[
                                            { title: 'Nam', value: true },
                                            { title: 'Nữ', value: false }
                                        ]"
                                        item-title="title"
                                        item-value="value"
                                        variant="outlined"
                                        density="comfortable"
                                        prepend-inner-icon="mdi-gender-male-female"
                                        color="#4a7c59"
                                        hide-details="auto"
                                        class="profile-input"
                                        :readonly="!isEditing"
                                    ></v-select>
                                </v-col>

                                <!-- ĐỊA CHỈ PHẦN -->
                                <v-col cols="12" class="pt-4 pb-1">
                                    <div class="text-subtitle-1 font-weight-bold border-b pb-2" style="color: var(--sw-title)">
                                        <v-icon size="20" color="#4a7c59" class="mr-1">mdi-map-marker-outline</v-icon>
                                        Địa chỉ mặc định
                                    </div>
                                </v-col>

                                <!-- Khi đang ở chế độ xem: hiển thị text đầy đủ -->
                                <template v-if="!isEditing">
                                    <v-col cols="12" class="py-2">
                                        <v-textarea
                                            :model-value="fullAddressDisplay"
                                            variant="outlined"
                                            density="comfortable"
                                            prepend-inner-icon="mdi-home-outline"
                                            rows="2"
                                            hide-details="auto"
                                            auto-grow
                                            class="profile-input"
                                            readonly
                                        ></v-textarea>
                                    </v-col>
                                </template>

                                <!-- Khi ở chế độ chỉnh sửa: hiển thị các combobox Tỉnh, Huyện, Xã, Chi tiết -->
                                <template v-else>
                                    <!-- Tỉnh / Thành phố -->
                                    <v-col cols="12" sm="4" class="py-2">
                                        <label for="profile-province" class="sw-field-label-sm mb-1 d-block">Tỉnh / Thành phố</label>
                                        <v-autocomplete
                                            id="profile-province"
                                            v-model="addressForm.tinh"
                                            :items="provinces"
                                            item-title="name"
                                            item-value="code"
                                            placeholder="Chọn Tỉnh/Thành phố"
                                            variant="outlined"
                                            density="comfortable"
                                            color="#4a7c59"
                                            hide-details
                                            :loading="loadingLocations.provinces"
                                            class="profile-input"
                                        ></v-autocomplete>
                                    </v-col>

                                    <!-- Quận / Huyện -->
                                    <v-col cols="12" sm="4" class="py-2">
                                        <label for="profile-district" class="sw-field-label-sm mb-1 d-block">Quận / Huyện</label>
                                        <v-autocomplete
                                            id="profile-district"
                                            v-model="addressForm.thanhPho"
                                            :items="districts"
                                            item-title="name"
                                            item-value="code"
                                            placeholder="Chọn Quận/Huyện"
                                            variant="outlined"
                                            density="comfortable"
                                            color="#4a7c59"
                                            hide-details
                                            :disabled="!addressForm.tinh"
                                            :loading="loadingLocations.districts"
                                            class="profile-input"
                                        ></v-autocomplete>
                                    </v-col>

                                    <!-- Phường / Xã -->
                                    <v-col cols="12" sm="4" class="py-2">
                                        <label for="profile-ward" class="sw-field-label-sm mb-1 d-block">Phường / Xã</label>
                                        <v-autocomplete
                                            id="profile-ward"
                                            v-model="addressForm.phuongXa"
                                            :items="wards"
                                            item-title="name"
                                            item-value="code"
                                            placeholder="Chọn Phường/Xã"
                                            variant="outlined"
                                            density="comfortable"
                                            color="#4a7c59"
                                            hide-details
                                            :disabled="!addressForm.thanhPho"
                                            :loading="loadingLocations.wards"
                                            class="profile-input"
                                        ></v-autocomplete>
                                    </v-col>

                                    <!-- Địa chỉ chi tiết (Số nhà, tên đường...) -->
                                    <v-col cols="12" class="py-2">
                                        <label for="profile-address-detail" class="sw-field-label-sm mb-1 d-block"
                                            >Địa chỉ chi tiết (Số nhà, tên đường, ngõ xóm...)</label
                                        >
                                        <v-text-field
                                            id="profile-address-detail"
                                            v-model="addressForm.diaChiChiTiet"
                                            placeholder="VD: Số 123 Đường Nguyễn Trãi..."
                                            variant="outlined"
                                            density="comfortable"
                                            color="#4a7c59"
                                            prepend-inner-icon="mdi-home-outline"
                                            hide-details
                                            maxlength="255"
                                            class="profile-input"
                                        ></v-text-field>
                                    </v-col>
                                </template>
                            </v-row>
                        </v-form>
                    </v-card>

                    <!-- Tích điểm & Hạng thành viên (Loyalty) -->
                    <v-card v-if="loyaltyInfo" class="profile-card pa-6 pa-md-8 mt-6" elevation="0">
                        <div
                            class="d-flex flex-wrap align-center justify-space-between ga-3 mb-4 pb-3"
                            style="border-bottom: 1px solid var(--sw-border)"
                        >
                            <div>
                                <div class="text-overline font-weight-bold" style="color: #4a7c59; line-height: 1.2">
                                    AEROSTRIDE REWARDS
                                </div>
                                <h3 class="text-h6 font-weight-bold mb-0" style="color: var(--sw-title)">
                                    Hạng thành viên & Đổi điểm thưởng
                                </h3>
                            </div>
                            <v-chip
                                :color="
                                    loyaltyInfo.hangThanhVien === 'VANG'
                                        ? 'amber-darken-2'
                                        : loyaltyInfo.hangThanhVien === 'BAC'
                                          ? 'blue-grey'
                                          : 'brown'
                                "
                                variant="flat"
                                class="text-white font-weight-bold"
                            >
                                <v-icon start size="16">mdi-crown-outline</v-icon>
                                {{ loyaltyInfo.tenHang }} • {{ loyaltyInfo.diemTichLuy }} điểm
                            </v-chip>
                        </div>

                        <div class="mb-5">
                            <div class="d-flex justify-space-between text-caption mb-1" style="color: #6b6760">
                                <span
                                    >Điểm hiện tại: <strong>{{ loyaltyInfo.diemTichLuy }}</strong></span
                                >
                                <span v-if="loyaltyInfo.pointsToNextTier > 0">
                                    Còn <strong>{{ loyaltyInfo.pointsToNextTier }}</strong> điểm để lên {{ loyaltyInfo.nextTier }}
                                </span>
                                <span v-else>Bạn đang ở hạng cao nhất!</span>
                            </div>
                            <v-progress-linear
                                :model-value="Math.min(100, (loyaltyInfo.diemTichLuy / loyaltyInfo.nextTargetPoints) * 100)"
                                color="#4a7c59"
                                height="8"
                                rounded
                            />
                        </div>

                        <v-row dense>
                            <v-col v-for="pkg in loyaltyInfo.packages" :key="pkg.code" cols="12" sm="4">
                                <div
                                    class="pa-4 h-100 d-flex flex-column justify-space-between"
                                    style="border: 1px solid var(--sw-border); background: #faf8f4; border-radius: 2px"
                                >
                                    <div>
                                        <div class="font-weight-bold text-body-2 mb-1" style="color: #3a3835">{{ pkg.name }}</div>
                                        <div class="text-caption text-medium-emphasis mb-3">
                                            Cần <strong>{{ pkg.pointsCost }} điểm</strong>
                                        </div>
                                    </div>
                                    <v-btn
                                        size="small"
                                        color="#4a7c59"
                                        variant="flat"
                                        rounded="0"
                                        block
                                        class="text-none font-weight-bold text-white"
                                        :disabled="loyaltyInfo.diemTichLuy < pkg.pointsCost"
                                        :loading="redeemingCode === pkg.code"
                                        @click="handleRedeemVoucher(pkg)"
                                    >
                                        Đổi ngay
                                    </v-btn>
                                </div>
                            </v-col>
                        </v-row>
                    </v-card>

                    <!-- Sổ địa chỉ giao hàng -->
                    <v-card class="profile-card pa-6 pa-md-8 mt-6" elevation="0">
                        <div
                            class="d-flex flex-wrap align-center justify-space-between ga-3 mb-5 pb-3"
                            style="border-bottom: 1px solid var(--sw-border)"
                        >
                            <div>
                                <div class="text-overline font-weight-bold" style="color: #4a7c59; line-height: 1.2">ADDRESS BOOK</div>
                                <h3 class="text-h6 font-weight-bold mb-0" style="color: var(--sw-title)">Sổ địa chỉ giao hàng</h3>
                            </div>
                            <v-btn
                                color="#4a7c59"
                                variant="flat"
                                rounded="0"
                                size="small"
                                class="text-none font-weight-bold text-white px-4"
                                prepend-icon="mdi-plus"
                                @click="openCreateAddressDialog"
                            >
                                Thêm địa chỉ mới
                            </v-btn>
                        </div>

                        <div v-if="loadingAddresses" class="text-center py-6">
                            <v-progress-circular indeterminate color="#4a7c59" size="28" />
                        </div>
                        <div v-else-if="addresses.length === 0" class="text-center py-6 text-medium-emphasis text-body-2">
                            Bạn chưa lưu địa chỉ giao hàng nào. Bấm "Thêm địa chỉ mới" để đặt hàng nhanh hơn.
                        </div>
                        <div v-else class="d-flex flex-column ga-3">
                            <div
                                v-for="addr in addresses"
                                :key="addr.id"
                                class="pa-4 d-flex flex-wrap align-start justify-space-between ga-3"
                                :style="{
                                    border: addr.laMacDinh ? '1px solid #4a7c59' : '1px solid var(--sw-border)',
                                    background: addr.laMacDinh ? '#f3f7f4' : '#ffffff',
                                    borderRadius: '2px'
                                }"
                            >
                                <div>
                                    <div class="d-flex align-center flex-wrap ga-2 mb-1">
                                        <span class="font-weight-bold text-body-2" style="color: #3a3835">{{
                                            addr.tenNguoiNhan || profileInfo.ten
                                        }}</span>
                                        <span class="text-caption text-medium-emphasis">| {{ addr.sdtNguoiNhan || profileInfo.sdt }}</span>
                                        <v-chip
                                            v-if="addr.laMacDinh"
                                            size="x-small"
                                            color="#4a7c59"
                                            variant="flat"
                                            class="text-white font-weight-bold"
                                        >
                                            Mặc định
                                        </v-chip>
                                    </div>
                                    <div class="text-body-2 text-medium-emphasis">
                                        {{ [addr.diaChiChiTiet, addr.phuongXa, addr.thanhPho, addr.tinh].filter(Boolean).join(', ') }}
                                    </div>
                                </div>
                                <div class="d-flex align-center ga-1">
                                    <v-btn
                                        v-if="!addr.laMacDinh"
                                        size="x-small"
                                        variant="outlined"
                                        color="#4a7c59"
                                        rounded="0"
                                        class="text-none"
                                        @click="handleSetDefaultAddress(addr)"
                                    >
                                        Đặt mặc định
                                    </v-btn>
                                    <v-btn
                                        icon="mdi-pencil-outline"
                                        size="x-small"
                                        variant="text"
                                        color="#3a3835"
                                        @click="openEditAddressDialog(addr)"
                                    />
                                    <v-btn
                                        icon="mdi-delete-outline"
                                        size="x-small"
                                        variant="text"
                                        color="error"
                                        @click="handleDeleteAddress(addr)"
                                    />
                                </div>
                            </div>
                        </div>
                    </v-card>
                </v-col>
            </v-row>
        </v-container>

        <!-- Dialog Thêm / Sửa địa chỉ -->
        <v-dialog v-model="addressBookDialog" max-width="560">
            <v-card class="pa-0 overflow-hidden" style="border-radius: 2px; border: 1px solid var(--sw-border)">
                <div
                    class="pa-5 d-flex align-center justify-space-between"
                    style="background: var(--sw-surface); border-bottom: 2px solid var(--sw-accent)"
                >
                    <h3 class="text-h6 font-weight-bold mb-0" style="color: var(--sw-title)">
                        {{ editingAddressId ? 'Chỉnh sửa địa chỉ' : 'Thêm địa chỉ mới' }}
                    </h3>
                    <v-btn icon="mdi-close" variant="text" size="small" color="#3a3835" @click="addressBookDialog = false"></v-btn>
                </div>
                <v-card-text class="pa-6">
                    <v-row dense>
                        <v-col cols="12" sm="6">
                            <v-text-field
                                v-model="addressBookForm.tenNguoiNhan"
                                label="Tên người nhận *"
                                variant="outlined"
                                density="comfortable"
                                color="#4a7c59"
                            />
                        </v-col>
                        <v-col cols="12" sm="6">
                            <v-text-field
                                v-model="addressBookForm.sdtNguoiNhan"
                                label="Số điện thoại *"
                                variant="outlined"
                                density="comfortable"
                                color="#4a7c59"
                            />
                        </v-col>
                        <v-col cols="12" sm="4">
                            <v-text-field
                                v-model="addressBookForm.tinh"
                                label="Tỉnh / Thành phố"
                                variant="outlined"
                                density="comfortable"
                                color="#4a7c59"
                            />
                        </v-col>
                        <v-col cols="12" sm="4">
                            <v-text-field
                                v-model="addressBookForm.thanhPho"
                                label="Quận / Huyện"
                                variant="outlined"
                                density="comfortable"
                                color="#4a7c59"
                            />
                        </v-col>
                        <v-col cols="12" sm="4">
                            <v-text-field
                                v-model="addressBookForm.phuongXa"
                                label="Phường / Xã"
                                variant="outlined"
                                density="comfortable"
                                color="#4a7c59"
                            />
                        </v-col>
                        <v-col cols="12">
                            <v-text-field
                                v-model="addressBookForm.diaChiChiTiet"
                                label="Địa chỉ chi tiết (số nhà, tên đường) *"
                                variant="outlined"
                                density="comfortable"
                                color="#4a7c59"
                            />
                        </v-col>
                        <v-col cols="12">
                            <v-checkbox v-model="addressBookForm.laMacDinh" label="Đặt làm địa chỉ mặc định" color="#4a7c59" hide-details />
                        </v-col>
                    </v-row>
                </v-card-text>
                <v-card-actions class="px-6 pb-5 pt-0 justify-end ga-2">
                    <v-btn variant="text" class="text-none" @click="addressBookDialog = false">Hủy</v-btn>
                    <v-btn
                        color="#4a7c59"
                        variant="flat"
                        rounded="0"
                        class="text-none font-weight-bold text-white px-6"
                        :loading="savingAddress"
                        @click="saveAddressBookItem"
                    >
                        Lưu địa chỉ
                    </v-btn>
                </v-card-actions>
            </v-card>
        </v-dialog>

        <!-- Đổi mật khẩu dialog -->
        <v-dialog v-model="passwordDialog" max-width="500">
            <v-card class="pa-0 overflow-hidden" style="border-radius: 2px; border: 1px solid var(--sw-border)">
                <div
                    class="pa-5 d-flex align-center justify-space-between"
                    style="background: var(--sw-surface); border-bottom: 2px solid var(--sw-accent)"
                >
                    <h3 class="text-h6 font-weight-bold mb-0" style="color: var(--sw-title)">Đổi mật khẩu</h3>
                    <v-btn icon="mdi-close" variant="text" size="small" color="#3a3835" @click="passwordDialog = false"></v-btn>
                </div>
                <v-card-text class="pa-6">
                    <v-form ref="passwordFormRef">
                        <label for="profile-pw-old" class="sw-field-label mb-1 d-block">Mật khẩu hiện tại</label>
                        <v-text-field
                            id="profile-pw-old"
                            v-model="passwordData.matKhauCu"
                            type="password"
                            variant="outlined"
                            density="comfortable"
                            prepend-inner-icon="mdi-lock-outline"
                            color="#4a7c59"
                            class="mb-3"
                            :rules="passwordRules"
                        ></v-text-field>

                        <label for="profile-pw-new" class="sw-field-label mb-1 d-block">Mật khẩu mới</label>
                        <v-text-field
                            id="profile-pw-new"
                            v-model="passwordData.matKhauMoi"
                            type="password"
                            variant="outlined"
                            density="comfortable"
                            prepend-inner-icon="mdi-lock-reset"
                            color="#4a7c59"
                            class="mb-3"
                            :rules="passwordRules"
                        ></v-text-field>

                        <label for="profile-pw-confirm" class="sw-field-label mb-1 d-block">Xác nhận mật khẩu mới</label>
                        <v-text-field
                            id="profile-pw-confirm"
                            v-model="passwordData.xacNhanMatKhau"
                            type="password"
                            variant="outlined"
                            density="comfortable"
                            prepend-inner-icon="mdi-lock-check-outline"
                            color="#4a7c59"
                            :rules="[...passwordRules, (v) => v === passwordData.matKhauMoi || 'Mật khẩu xác nhận không khớp']"
                        ></v-text-field>
                    </v-form>
                </v-card-text>
                <v-card-actions class="pa-4 justify-end" style="background: var(--sw-surface); border-top: 1px solid var(--sw-border)">
                    <v-btn variant="outlined" color="#3a3835" rounded="0" class="text-none font-weight-bold" @click="passwordDialog = false"
                        >Hủy</v-btn
                    >
                    <v-btn
                        color="#4a7c59"
                        variant="flat"
                        rounded="0"
                        class="text-none font-weight-bold px-5 text-white"
                        @click="submitChangePassword"
                        >Xác nhận đổi</v-btn
                    >
                </v-card-actions>
            </v-card>
        </v-dialog>

        <!-- Main Footer -->
        <MainFooter class="mt-12" />

        <CustomerChat />
    </div>
</template>

<style scoped>
.customer-profile-page {
    font-family: inherit;
}

.profile-card {
    background: #ffffff !important;
    border: 1px solid var(--sw-border);
    border-radius: 2px !important;
}

.sw-nav-item {
    border-radius: 2px !important;
}

.sw-field-label {
    font-size: 0.875rem;
    font-weight: 700;
    color: var(--sw-title);
}

.sw-field-label-sm {
    font-size: 0.78rem;
    font-weight: 700;
    color: var(--sw-title);
}

.avatar-container {
    display: inline-block;
}

.avatar-camera-btn {
    position: absolute;
    bottom: 0;
    right: 0;
    border-radius: 2px !important;
    width: 32px !important;
    height: 32px !important;
    min-width: 32px !important;
}

.profile-input :deep(.v-field) {
    border-radius: 2px !important;
    background-color: var(--sw-surface) !important;
}

.profile-input :deep(.v-field--focused) {
    background-color: #ffffff !important;
}
</style>
