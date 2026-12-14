<script setup>
import { ref, onMounted, computed, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { dichVuPhieuGiamGia } from '@/services/admin/dichVuPhieuGiamGia';
import { generateRandomCode } from '@/utils/codeGenerator';
import { formatCurrency, formatDate, formatNumberWithDots, parseNumberFromDots } from '@/utils/formatters';
import { PATH } from '@/router/routePaths';
import { dichVuKhachHang } from '@/services/admin/dichVuKhachHang';
import { useNotifications } from '@/services/notificationService';
import { AdminBreadcrumbs, AdminConfirm, AdminPagination, AdminFilter, TableEmptyState } from '@/components/common';
import { useUIStore } from '@/stores/ui';
import {
    ChevronLeftIcon,
    DeviceFloppyIcon,
    PrinterIcon,
    MailIcon,
    AlertCircleIcon,
    InfoCircleIcon,
    SettingsIcon,
    CalendarIcon,
    SearchIcon,
    FilterIcon,
    UsersIcon
} from 'vue-tabler-icons';
import { FormattedNumberField, FormattedPercentField } from '@/components/common';
import { getNameRules, lengthBetween3And255, noSpecialChar } from '@/utils/validators';

const route = useRoute();
const router = useRouter();
const { addNotification } = useNotifications();
const uiStore = useUIStore();

const toLocalDatetimeString = (timestamp) => {
    if (!timestamp) return '';
    const date = new Date(timestamp);
    const pad = (num) => String(num).padStart(2, '0');
    const year = date.getFullYear();
    const month = pad(date.getMonth() + 1);
    const day = pad(date.getDate());
    const hours = pad(date.getHours());
    const minutes = pad(date.getMinutes());
    return `${year}-${month}-${day}T${hours}:${minutes}`;
};

const saving = ref(false);
const errors = ref({});
const isDetailMode = computed(() => !!route.params.id && route.path.includes('/detail'));
const isEditMode = computed(() => !!route.params.id && !route.path.includes('/detail'));
const submitButtonText = computed(() => (isEditMode.value ? 'Cập nhật phiếu giảm giá' : 'Thêm phiếu giảm giá'));
const isViewOnly = computed(() => isDetailMode.value);
const breadcrumbTitle = computed(() => (isEditMode.value ? 'Cập nhật' : isDetailMode.value ? 'Chi tiết' : 'Thêm mới'));

const customers = ref([]);
const selectedCustomerIds = ref([]);
const searchGlobal = ref('');
const filterStartDate = ref(null);
const filterEndDate = ref(null);
const isInfinite = ref(false);
const pagination = ref({
    page: 1,
    size: 10
});

const totalPages = computed(() => Math.ceil(filteredCustomers.value.length / pagination.value.size));
const paginatedCustomers = computed(() => {
    const start = (pagination.value.page - 1) * pagination.value.size;
    const end = start + pagination.value.size;
    return filteredCustomers.value.slice(start, end);
});

watch(searchGlobal, () => {
    pagination.value.page = 1;
});

watch([filterStartDate, filterEndDate], () => {
    pagination.value.page = 1;
});

const tenPhieuGiamGiaRules = getNameRules('Tên giảm giá');

const form = ref({
    ma: '',
    ten: '',
    moTa: '',
    loaiPhieu: 'TIEN_MAT',
    loaiHienThi: 'CONG_KHAI',
    phanTramGiamGia: 0,
    soTienGiam: 0,
    soLuong: 0,
    giatriToiThieu: 0,
    giamToiDa: 0,
    ngayBatDau: toLocalDatetimeString(new Date()),
    ngayKetThuc: '',
    trangThai: 'DANG_HOAT_DONG',
    listIdKhachHang: []
});

watch(isInfinite, (val) => {
    form.value.soLuong = val ? -1 : 0;
});

watch(
    [() => form.value.loaiHienThi, selectedCustomerIds],
    ([loai, selecteds]) => {
        if (loai === 'CA_NHAN') {
            form.value.soLuong = selecteds.length;
            isInfinite.value = false;
        }
    },
    { deep: true }
);

const isSelectAll = computed({
    get: () => filteredCustomers.value.length > 0 && filteredCustomers.value.every((c) => selectedCustomerIds.value.includes(c.id)),
    set: (value) => {
        if (value) {
            const newIds = filteredCustomers.value.map((c) => c.id);
            selectedCustomerIds.value = [...new Set([...selectedCustomerIds.value, ...newIds])];
        } else {
            const filteredIds = new Set(filteredCustomers.value.map((c) => c.id));
            selectedCustomerIds.value = selectedCustomerIds.value.filter((id) => !filteredIds.has(id));
        }
    }
});

const filteredCustomers = computed(() => {
    return customers.value.filter((c) => {
        const search = searchGlobal.value.toLowerCase();
        const matchesSearch =
            !search ||
            c.ten?.toLowerCase().includes(search) ||
            c.sdt?.includes(search) ||
            c.maKh?.toLowerCase().includes(search) ||
            c.ma?.toLowerCase().includes(search);

        let matchesDateRange = true;
        if (filterStartDate.value || filterEndDate.value) {
            if (c.ngayDonHangGanNhat) {
                const orderTime = c.ngayDonHangGanNhat;
                if (filterStartDate.value) {
                    const start = new Date(filterStartDate.value).setHours(0, 0, 0, 0);
                    if (orderTime < start) matchesDateRange = false;
                }
                if (filterEndDate.value) {
                    const end = new Date(filterEndDate.value).setHours(23, 59, 59, 999);
                    if (orderTime > end) matchesDateRange = false;
                }
            } else {
                matchesDateRange = false;
            }
        }

        return matchesSearch && matchesDateRange;
    });
});

const formattedSoTienGiam = computed({
    get: () => formatNumberWithDots(form.value.soTienGiam),
    set: (value) => {
        form.value.soTienGiam = parseNumberFromDots(value);
    }
});

const formattedGiamToiDa = computed({
    get: () => formatNumberWithDots(form.value.giamToiDa),
    set: (value) => {
        form.value.giamToiDa = parseNumberFromDots(value);
    }
});

const formattedGiatriToiThieu = computed({
    get: () => formatNumberWithDots(form.value.giatriToiThieu),
    set: (value) => {
        form.value.giatriToiThieu = parseNumberFromDots(value);
    }
});

// Hàm đồng bộ mở trình chọn ngày khi bấm vào icon
const openDatePicker = (event) => {
    const container = event.target.closest('.v-input');
    // Tìm cả input date và datetime-local
    const input = container ? container.querySelector('input[type="date"], input[type="datetime-local"]') : null;
    if (input) {
        if (typeof input.showPicker === 'function') input.showPicker();
        else input.click();
    }
};

const loadingCustomers = ref(false);

const loadCustomersIfNeeded = async () => {
    if (customers.value.length > 0 || loadingCustomers.value) return;
    loadingCustomers.value = true;
    try {
        const data = await dichVuKhachHang.layTatCaKhachHang();
        customers.value = data?.content || data || [];
    } catch (e) {
        console.error('Lỗi tải danh sách khách hàng:', e);
    } finally {
        loadingCustomers.value = false;
    }
};

watch(
    () => form.value.loaiHienThi,
    (val) => {
        if (val === 'CA_NHAN') {
            void loadCustomersIfNeeded();
        }
    }
);

const init = async () => {
    if (isEditMode.value || isDetailMode.value) {
        uiStore.startProgress();
        try {
            const data = await dichVuPhieuGiamGia.layChiTietPhieuGiamGia(route.params.id);
            form.value = {
                ...data,
                moTa: data.ghiChu || '',
                loaiHienThi: data.hinhThuc || 'CONG_KHAI',
                giatriToiThieu: data.donHangToiThieu || 0,
                ngayBatDau: data.ngayBatDau ? toLocalDatetimeString(data.ngayBatDau) : '',
                ngayKetThuc: data.ngayKetThuc ? toLocalDatetimeString(data.ngayKetThuc) : ''
            };
            selectedCustomerIds.value = data.listIdKhachHang || [];
            if (data.soLuong === -1) isInfinite.value = true;
            if (form.value.loaiHienThi === 'CA_NHAN') {
                await loadCustomersIfNeeded();
            }
        } finally {
            uiStore.stopProgress();
        }
    } else {
        try {
            form.value.ma = await generateRandomCode('PhieuGiamGia');
        } catch (e) {
            console.error('Lỗi khi lấy mã', e);
        }
    }
};

const confirmDialog = ref({
    show: false,
    title: '',
    message: '',
    color: 'primary',
    action: null,
    loading: false
});

const handleSave = () => {
    const rawName = form.value.ten;
    if (!rawName || !String(rawName).trim()) {
        addNotification({ title: 'Lỗi', subtitle: 'Vui lòng nhập tên phiếu giảm giá', color: 'error' });
        return;
    }
    const lenCheck = lengthBetween3And255(rawName);
    if (lenCheck !== true) {
        addNotification({ title: 'Lỗi', subtitle: `Tên phiếu giảm giá: ${lenCheck}`, color: 'error' });
        return;
    }
    const specialCharCheck = noSpecialChar(rawName);
    if (specialCharCheck !== true) {
        addNotification({ title: 'Lỗi', subtitle: `Tên phiếu giảm giá: ${specialCharCheck}`, color: 'error' });
        return;
    }

    if (form.value.loaiPhieu === 'TIEN_MAT') {
        const val = Number(form.value.soTienGiam);
        if (!val || val <= 0) {
            addNotification({ title: 'Lỗi', subtitle: 'Số tiền giảm phải lớn hơn 0', color: 'error' });
            return;
        }
        if (!Number.isInteger(val)) {
            addNotification({ title: 'Lỗi', subtitle: 'Số tiền giảm phải là số nguyên', color: 'error' });
            return;
        }
    } else {
        const val = Number(form.value.phanTramGiamGia);
        if (!val || val <= 0 || val > 100) {
            addNotification({ title: 'Lỗi', subtitle: 'Phần trăm giảm giá phải từ 1 đến 100', color: 'error' });
            return;
        }
        if (!Number.isInteger(val)) {
            addNotification({ title: 'Lỗi', subtitle: 'Phần trăm giảm giá phải là số nguyên', color: 'error' });
            return;
        }

        const giamToiDa = Number(form.value.giamToiDa);
        if (giamToiDa < 0) {
            addNotification({ title: 'Lỗi', subtitle: 'Mức giảm tối đa không hợp lệ', color: 'error' });
            return;
        }
    }

    if (!isInfinite.value) {
        const sl = Number(form.value.soLuong);
        if (!sl || sl <= 0 || !Number.isInteger(sl)) {
            addNotification({ title: 'Lỗi', subtitle: 'Số lượng phiếu phải là số nguyên dương', color: 'error' });
            return;
        }
    }

    const minOrder = Number(form.value.giatriToiThieu);
    if (minOrder < 0 || !Number.isInteger(minOrder)) {
        addNotification({ title: 'Lỗi', subtitle: 'Hóa đơn tối thiểu không hợp lệ', color: 'error' });
        return;
    }
    if (form.value.loaiPhieu === 'TIEN_MAT' && minOrder <= Number(form.value.soTienGiam)) {
        addNotification({ title: 'Lỗi', subtitle: 'Hóa đơn tối thiểu phải lớn hơn giá trị giảm', color: 'error' });
        return;
    }

    if (!form.value.ngayBatDau) {
        addNotification({ title: 'Lỗi', subtitle: 'Vui lòng chọn ngày bắt đầu', color: 'error' });
        return;
    }

    if (!form.value.ngayKetThuc) {
        addNotification({ title: 'Lỗi', subtitle: 'Vui lòng chọn ngày kết thúc', color: 'error' });
        return;
    }

    const startDate = new Date(form.value.ngayBatDau).getTime();
    const endDate = new Date(form.value.ngayKetThuc).getTime();

    if (startDate >= endDate) {
        addNotification({ title: 'Lỗi', subtitle: 'Ngày kết thúc phải sau ngày bắt đầu', color: 'error' });
        return;
    }

    if (form.value.loaiHienThi === 'CA_NHAN' && selectedCustomerIds.value.length === 0) {
        addNotification({ title: 'Lỗi', subtitle: 'Vui lòng chọn ít nhất 1 khách hàng', color: 'error' });
        return;
    }

    confirmDialog.value = {
        show: true,
        title: isEditMode.value ? 'Cập nhật phiếu giảm giá' : 'Thiết lập phiếu giảm giá mới',
        message: `Xác nhận lưu thông tin phiếu giảm giá [${form.value.ten || 'Không tên'}]?`,
        color: 'primary',
        action: async () => {
            confirmDialog.value.loading = true;
            saving.value = true;
            try {
                if (!form.value.ma || !String(form.value.ma).trim()) {
                    try {
                        form.value.ma = await generateRandomCode('PhieuGiamGia');
                    } catch (codeErr) {
                        form.value.ma = 'PGG' + Date.now().toString().slice(-6);
                    }
                }

                const payload = {
                    ...form.value,
                    ma: form.value.ma ? String(form.value.ma).trim() : '',
                    ten: form.value.ten ? String(form.value.ten).trim().replace(/\s+/g, ' ') : '',
                    ghiChu: form.value.moTa ? String(form.value.moTa).trim() : '',
                    donHangToiThieu: form.value.giatriToiThieu,
                    hinhThuc: form.value.loaiHienThi,
                    ngayBatDau: new Date(form.value.ngayBatDau).getTime(),
                    ngayKetThuc: form.value.ngayKetThuc ? new Date(form.value.ngayKetThuc).getTime() : null,
                    listIdKhachHang: form.value.loaiHienThi === 'CA_NHAN' ? selectedCustomerIds.value : []
                };

                if (isEditMode.value) {
                    await dichVuPhieuGiamGia.capNhatPhieuGiamGia(route.params.id, payload);
                    addNotification({ title: 'Thành công', subtitle: 'Cấu hình phiếu giảm giá hoàn tất', color: 'success' });
                } else {
                    await dichVuPhieuGiamGia.taoPhieuGiamGia(payload);
                    addNotification({ title: 'Thành công', subtitle: 'Đã tạo phiếu giảm giá mới', color: 'success' });
                }
                confirmDialog.value.show = false;
                router.push(PATH.PHIEU_GIAM_GIA);
            } catch (e) {
                const errMsg = e?.response?.data?.message || e?.userMessage || 'Lỗi khi lưu dữ liệu';
                addNotification({ title: 'Lỗi', subtitle: errMsg, color: 'error' });
            } finally {
                saving.value = false;
                confirmDialog.value.loading = false;
            }
        }
    };
};

const goBack = () => {
    router.back();
};

const getTienMatClass = () => {
    return form.value.loaiPhieu === 'TIEN_MAT' ? 'bg-slate-50' : '';
};

onMounted(init);
</script>

<template>
    <v-container fluid class="pa-6 animate-fade-in overflow-y-auto" style="height: 100vh">
        <AdminBreadcrumbs
            :items="[
                { title: 'Quản lý phiếu giảm giá', disabled: false, href: '#' },
                { title: 'Phiếu giảm giá', disabled: false, to: PATH.PHIEU_GIAM_GIA },
                { title: breadcrumbTitle, disabled: true }
            ]"
        />

        <!-- Action Header -->
        <div class="d-flex align-center justify-space-between mb-8 mt-4">
            <div class="d-flex align-center ga-4">
                <v-btn
                    icon
                    variant="flat"
                    color="white"
                    class="mr-3 border elevation-1 rounded-lg"
                    size="36"
                    style="height: 36px !important; width: 36px !important; min-height: 36px !important"
                    @click="goBack"
                >
                    <v-icon size="18" color="slate-700">mdi-arrow-left</v-icon>
                </v-btn>
            </div>
            <div class="d-flex ga-3">
                <v-btn
                    v-if="!isViewOnly"
                    color="primary"
                    variant="flat"
                    class="text-none px-8 voucher-submit-btn elevation-4"
                    @click="handleSave"
                    :loading="saving"
                >
                    <v-icon size="18" class="mr-2">mdi-check-all</v-icon>
                    {{ submitButtonText }}
                </v-btn>
            </div>
        </div>

        <v-row class="pb-16 animate-fade-in">
            <!-- SINGLE CARD FORM (Image 2 style - Optimized layout) -->
            <v-col cols="12">
                <v-card class="filter-card elevation-0 border border-slate-200 mb-6">
                    <v-card-text class="pa-8">
                        <v-row>
                            <!-- 1. Mã phiếu giảm giá & Tên giảm giá -->
                            <v-col cols="12" md="4">
                                <div class="field-label">Mã phiếu giảm giá</div>
                                <v-text-field
                                    v-model="form.ma"
                                    readonly
                                    :placeholder="isEditMode || isDetailMode ? '' : 'Mã sẽ được hệ thống tự động tạo...'"
                                    variant="outlined"
                                    density="compact"
                                    class="custom-input mono-font"
                                    hide-details
                                >
                                </v-text-field>
                            </v-col>
                            <v-col cols="12" md="8">
                                <div class="field-label">Tên giảm giá <span class="text-error">*</span></div>
                                <v-text-field
                                    v-model="form.ten"
                                    :readonly="isViewOnly"
                                    :rules="tenPhieuGiamGiaRules"
                                    placeholder="Ví dụ: Phiếu giảm giá Mừng Sinh Nhật..."
                                    variant="outlined"
                                    density="compact"
                                    hide-details="auto"
                                ></v-text-field>
                            </v-col>

                            <!-- 2. Hình thức giảm, Giá trị giảm & Giảm tối đa -->
                            <v-col cols="12" md="4">
                                <div class="field-label">Hình thức giảm <span class="text-error">*</span></div>
                                <v-radio-group v-model="form.loaiPhieu" inline :readonly="isViewOnly" hide-details class="mt-0 pt-0">
                                    <v-radio label="VNĐ" value="TIEN_MAT" color="primary" class="mr-15"></v-radio>
                                    <v-radio label="Phần trăm (%)" value="PHAN_TRAM" color="primary"></v-radio>
                                </v-radio-group>
                            </v-col>
                            <v-col cols="12" md="4">
                                <div class="field-label">
                                    Giá trị giảm ({{ form.loaiPhieu === 'TIEN_MAT' ? 'VNĐ' : '%' }}) <span class="text-error">*</span>
                                </div>
                                <FormattedNumberField
                                    v-if="form.loaiPhieu === 'TIEN_MAT'"
                                    v-model="form.soTienGiam"
                                    :readonly="isViewOnly"
                                    placeholder="0"
                                    variant="outlined"
                                    density="compact"
                                    hide-details
                                ></FormattedNumberField>
                                <FormattedPercentField
                                    v-else
                                    v-model="form.phanTramGiamGia"
                                    :readonly="isViewOnly"
                                    placeholder="0"
                                    variant="outlined"
                                    density="compact"
                                    hide-details
                                />
                            </v-col>
                            <v-col cols="12" md="4" v-if="form.loaiPhieu === 'TIEN_MAT'"></v-col>
                            <v-col cols="12" md="4" v-if="form.loaiPhieu === 'PHAN_TRAM'">
                                <div class="field-label">Giảm tối đa</div>
                                <FormattedNumberField
                                    v-model="form.giamToiDa"
                                    :readonly="isViewOnly"
                                    placeholder="Không giới hạn"
                                    variant="outlined"
                                    density="compact"
                                    hide-details
                                ></FormattedNumberField>
                            </v-col>

                            <!-- 3. Số lượng sử dụng, Hóa đơn tối thiểu & Loại phiếu -->
                            <v-col cols="12" md="4">
                                <div class="d-flex align-center justify-space-between mb-2" style="height: 24px">
                                    <div class="field-label mb-0">Số lượng sử dụng <span class="text-error">*</span></div>
                                    <v-switch
                                        v-model="isInfinite"
                                        :readonly="isViewOnly || form.loaiHienThi === 'CA_NHAN'"
                                        label="Vô hạn"
                                        color="primary"
                                        density="compact"
                                        hide-details
                                        class="custom-mini-switch"
                                    ></v-switch>
                                </div>
                                <v-text-field
                                    :model-value="isInfinite ? 'Vô hạn' : form.soLuong"
                                    @update:model-value="(val) => !isInfinite && (form.soLuong = Number(val))"
                                    :type="isInfinite ? 'text' : 'number'"
                                    min="0"
                                    @keydown="(e) => ['e', 'E', '+', '-'].includes(e.key) && e.preventDefault()"
                                    :readonly="isInfinite || isViewOnly || form.loaiHienThi === 'CA_NHAN'"
                                    variant="outlined"
                                    density="compact"
                                    hide-details
                                ></v-text-field>
                            </v-col>
                            <v-col cols="12" md="4">
                                <div class="field-label" style="height: 24px; display: flex; align-items: center; margin-bottom: 8px">
                                    Hóa đơn tối thiểu (VNĐ) <span class="text-error">*</span>
                                </div>
                                <FormattedNumberField
                                    v-model="form.giatriToiThieu"
                                    :readonly="isViewOnly"
                                    placeholder="0"
                                    variant="outlined"
                                    density="compact"
                                    hide-details
                                >
                                </FormattedNumberField>
                            </v-col>
                            <v-col cols="12" md="4">
                                <div class="field-label" style="height: 24px; display: flex; align-items: center; margin-bottom: 8px">
                                    Loại phiếu
                                </div>
                                <v-radio-group
                                    v-model="form.loaiHienThi"
                                    inline
                                    :readonly="isViewOnly || isEditMode"
                                    hide-details
                                    class="mt-0 pt-0"
                                >
                                    <v-radio label="Công khai" value="CONG_KHAI" color="primary" class="mr-10"></v-radio>
                                    <v-radio label="Cá nhân" value="CA_NHAN" color="primary"></v-radio>
                                </v-radio-group>
                                <div
                                    v-if="isEditMode"
                                    class="text-caption text-medium-emphasis mt-2 d-flex align-center ga-1"
                                    style="font-size: 11px !important; line-height: 1.2"
                                >
                                    <v-icon size="14" color="info" class="mr-1">mdi-information</v-icon>
                                    Không thể đổi loại phiếu khi sửa
                                </div>
                            </v-col>

                            <!-- 4. Ngày bắt đầu & Ngày kết thúc -->
                            <v-col cols="12" md="6">
                                <div class="field-label">Ngày bắt đầu <span class="text-error">*</span></div>
                                <AppDatePicker
                                    v-model="form.ngayBatDau"
                                    :disabled="isViewOnly"
                                    disable-past
                                    enable-time-picker
                                    placeholder="Chọn ngày bắt đầu"
                                    :text-field-props="{ error: !!errors.ngayBatDau, 'error-messages': errors.ngayBatDau }"
                                />
                            </v-col>
                            <v-col cols="12" md="6">
                                <div class="field-label">Ngày kết thúc <span class="text-error">*</span></div>
                                <AppDatePicker
                                    v-model="form.ngayKetThuc"
                                    :disabled="isViewOnly"
                                    disable-past
                                    :min-date="form.ngayBatDau"
                                    enable-time-picker
                                    placeholder="Chọn ngày kết thúc"
                                    :text-field-props="{ error: !!errors.ngayKetThuc, 'error-messages': errors.ngayKetThuc }"
                                />
                            </v-col>

                            <!-- 5. Mô tả phiếu giảm giá -->
                            <v-col cols="12">
                                <div class="field-label">Mô tả phiếu giảm giá</div>
                                <v-textarea
                                    v-model="form.moTa"
                                    :readonly="isViewOnly"
                                    variant="outlined"
                                    rows="5"
                                    placeholder="Nhập ghi chú hoặc điều kiện áp dụng phiếu..."
                                    hide-details
                                    class="custom-textarea"
                                ></v-textarea>
                            </v-col>
                        </v-row>
                    </v-card-text>
                </v-card>
            </v-col>

            <!-- FULL WIDTH: Customer Table (Only for Private Mode) -->
            <v-col cols="12" v-if="form.loaiHienThi === 'CA_NHAN'">
                <!-- border-md, not border-2: Vuetify sizes borders by keyword
                     (thin/sm/md/lg/xl), so `border-2` matched no rule and this card
                     rendered with no border at all next to its bordered sibling. -->
                <v-card class="filter-card elevation-0 border-md border-primary-emphasis">
                    <v-card-text class="pa-8">
                        <div class="section-header d-flex align-center mb-6">
                            <div class="icon-blob bg-lightprimary mr-3">
                                <UsersIcon class="text-primary" size="20" />
                            </div>
                            <span class="text-subtitle-1 font-weight-bold text-slate-800">Danh sách khách hàng chọn lọc</span>
                            <v-spacer></v-spacer>
                            <span class="text-subtitle-2 font-weight-bold text-primary px-4">
                                Đã chọn {{ selectedCustomerIds.length }} khách hàng
                            </span>
                        </div>

                        <AdminFilter
                            title="Tìm kiếm khách hàng"
                            class="mx-n4 bg-transparent"
                            @refresh="
                                () => {
                                    searchGlobal = '';
                                    filterStartDate = null;
                                    filterEndDate = null;
                                }
                            "
                        >
                            <v-col cols="12" md="3">
                                <div
                                    class="filter-field-label"
                                    style="font-size: 12px; font-weight: 600; color: #64748b; margin-bottom: 4px"
                                >
                                    Tìm kiếm
                                </div>
                                <v-text-field
                                    v-model="searchGlobal"
                                    prepend-inner-icon="mdi-magnify"
                                    placeholder="Nhập tên, mã hoặc số điện thoại..."
                                    variant="outlined"
                                    density="compact"
                                    hide-details
                                    clearable
                                    rounded="xl"
                                    class="compact-input"
                                ></v-text-field>
                            </v-col>
                            <v-col cols="12" md="4">
                                <div
                                    class="filter-field-label"
                                    style="font-size: 12px; font-weight: 600; color: #64748b; margin-bottom: 4px"
                                >
                                    Đơn hàng từ ngày
                                </div>
                                <AppDatePicker
                                    v-model="filterStartDate"
                                    placeholder="Chọn ngày"
                                    :text-field-props="{ rounded: 'xl', class: 'compact-input date-field' }"
                                />
                            </v-col>
                            <v-col cols="12" md="4">
                                <div
                                    class="filter-field-label"
                                    style="font-size: 12px; font-weight: 600; color: #64748b; margin-bottom: 4px"
                                >
                                    Đến ngày
                                </div>
                                <AppDatePicker
                                    v-model="filterEndDate"
                                    placeholder="Chọn ngày"
                                    :text-field-props="{ rounded: 'xl', class: 'compact-input date-field' }"
                                />
                            </v-col>
                        </AdminFilter>

                        <div class="table-wrapper border rounded-xl overflow-hidden mt-6">
                            <table class="native-admin-table">
                                <thead>
                                    <tr>
                                        <th class="header-cell text-center text-no-wrap" style="width: 50px">
                                            <div class="d-flex justify-center align-center">
                                                <v-checkbox-btn
                                                    v-model="isSelectAll"
                                                    :readonly="isViewOnly"
                                                    color="primary"
                                                    density="compact"
                                                    hide-details
                                                    class="d-inline-flex"
                                                ></v-checkbox-btn>
                                            </div>
                                        </th>
                                        <th class="header-cell text-center text-no-wrap" style="width: 60px">STT</th>
                                        <th class="header-cell text-center text-no-wrap" style="width: 130px">Mã KH</th>
                                        <th class="header-cell text-center text-no-wrap">Tên khách hàng</th>
                                        <th class="header-cell text-center text-no-wrap">Số điện thoại</th>
                                        <th class="header-cell text-center text-no-wrap">Email</th>
                                        <th class="header-cell text-center text-no-wrap" style="width: 120px">Ngày sinh</th>
                                        <th class="header-cell text-center text-no-wrap" style="width: 150px">Tổng chi tiêu</th>
                                        <th class="header-cell text-center text-no-wrap" style="width: 130px">Tổng đơn hàng</th>
                                        <th class="header-cell text-center text-no-wrap" style="width: 160px">Đơn hàng gần nhất</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <tr v-for="(item, index) in paginatedCustomers" :key="item.id" class="data-row">
                                        <td class="data-cell text-center">
                                            <div class="d-flex justify-center align-center">
                                                <v-checkbox-btn
                                                    v-model="selectedCustomerIds"
                                                    :value="item.id"
                                                    :readonly="isViewOnly"
                                                    color="primary"
                                                    density="compact"
                                                    hide-details
                                                    class="d-inline-flex"
                                                ></v-checkbox-btn>
                                            </div>
                                        </td>
                                        <td class="data-cell text-center">
                                            {{ (pagination.page - 1) * pagination.size + index + 1 }}
                                        </td>
                                        <td class="data-cell text-center">
                                            {{ item.maKh || item.ma }}
                                        </td>
                                        <td class="data-cell text-center">
                                            {{ item.ten }}
                                        </td>
                                        <td class="data-cell text-center">
                                            {{ item.sdt }}
                                        </td>
                                        <td class="data-cell text-center">
                                            {{ item.email }}
                                        </td>
                                        <td class="data-cell text-center">
                                            {{ formatDate(item.ngaySinh) }}
                                        </td>
                                        <td class="data-cell text-center">
                                            {{ formatCurrency(item.tongChiTieu) }}
                                        </td>
                                        <td class="data-cell text-center">
                                            {{ item.tongDonHang || 0 }}
                                        </td>
                                        <td class="data-cell text-center">
                                            {{ formatDate(item.ngayDonHangGanNhat) }}
                                        </td>
                                    </tr>
                                </tbody>
                            </table>
                            <div
                                v-if="loadingCustomers"
                                class="py-12 w-100 d-flex flex-column align-center justify-center bg-white border-t"
                                style="min-height: 220px"
                            >
                                <v-progress-circular indeterminate color="primary" size="36" class="mb-3" />
                                <span class="text-slate-500 font-weight-medium" style="font-size: 13px"
                                    >Đang tải danh sách khách hàng...</span
                                >
                            </div>
                            <div
                                v-else-if="paginatedCustomers.length === 0"
                                class="empty-state-wrapper py-12 w-100 d-flex flex-column align-center justify-center bg-white border-t text-center"
                                style="min-height: 220px"
                            >
                                <div
                                    class="empty-state-icon-box d-flex align-center justify-center rounded-circle mb-3 mx-auto"
                                    style="width: 56px; height: 56px; background: rgba(241, 245, 249, 0.8); border: 1.5px dashed #cbd5e1"
                                >
                                    <v-icon icon="mdi-account-search-outline" size="28" style="color: #94a3b8 !important" />
                                </div>
                                <span
                                    class="text-slate-600 font-weight-medium text-center"
                                    style="font-size: 13px !important; line-height: 1.5"
                                >
                                    Không tìm thấy khách hàng nào phù hợp.
                                </span>
                            </div>
                        </div>

                        <div class="pagination-footer mt-6">
                            <AdminPagination
                                v-model="pagination.page"
                                :page-size="pagination.size"
                                @update:pageSize="pagination.size = $event"
                                :total-pages="totalPages"
                                :total-elements="filteredCustomers.length"
                                :current-size="paginatedCustomers.length"
                            />
                        </div>
                    </v-card-text>
                </v-card>
            </v-col>
        </v-row>

        <!-- CONFIRM DIALOG -->
        <AdminConfirm
            v-model:show="confirmDialog.show"
            :title="confirmDialog.title"
            :message="confirmDialog.message"
            :color="confirmDialog.color"
            :loading="confirmDialog.loading"
            @confirm="confirmDialog.action"
        />
    </v-container>
</template>

<style scoped>
/* All styles migrated to _admin-common.scss under .admin-module-page */

:deep(.v-field),
:deep(.v-field__outline) {
    border-radius: 12px !important;
}

:deep(.v-field__input),
:deep(input),
:deep(input::placeholder),
:deep(textarea),
:deep(.v-select__selection-text),
:deep(.v-label) {
    font-size: 13px !important;
}

:deep(.v-field__input::placeholder) {
    font-size: 13px !important;
}

:global(.voucher-select-menu .v-list-item-title),
:global(.voucher-select-menu .v-list-item) {
    font-size: 13px !important;
}

.voucher-submit-btn {
    border-radius: 16px !important;
    font-size: 13px !important;
    height: 44px !important;
}
</style>
