<script setup>
import { ref, onMounted } from 'vue';
import api from '@/services/apiService';
import { useToastStore } from '@/stores/toastStore';
import { AdminBreadcrumbs } from '@/components/common';

const toastStore = useToastStore();
const activeTab = ref('low-stock');
const loading = ref(false);
const lowStockItems = ref([]);
const stockLogs = ref([]);
const threshold = ref(5);
const logTypeFilter = ref('');

const adjustDialog = ref(false);
const selectedVariant = ref(null);
const adjustDelta = ref(10);
const adjustNote = ref('Nhập thêm hàng vào kho');
const adjusting = ref(false);

const logTypes = [
    { value: '', label: 'Tất cả biến động' },
    { value: 'NHAP_KHO', label: 'Nhập kho' },
    { value: 'BAN_HANG', label: 'Bán hàng' },
    { value: 'HUY_DON', label: 'Hủy đơn' },
    { value: 'DOI_TRA', label: 'Đổi / Trả hàng' },
    { value: 'DIEU_CHINH', label: 'Điều chỉnh' }
];

const formatDate = (ms) => (ms ? new Date(ms).toLocaleString('vi-VN') : '—');

const fetchLowStock = async () => {
    loading.value = true;
    try {
        const res = await api.get('/admin/kho/low-stock', { params: { threshold: threshold.value } });
        lowStockItems.value = res.data?.data || [];
    } catch {
        toastStore.error('Không thể tải danh sách sắp hết hàng.');
    } finally {
        loading.value = false;
    }
};

const fetchLogs = async () => {
    loading.value = true;
    try {
        const params = logTypeFilter.value ? { loaiBienDong: logTypeFilter.value } : {};
        const res = await api.get('/admin/kho/logs', { params });
        stockLogs.value = res.data?.data || [];
    } catch {
        toastStore.error('Không thể tải lịch sử tồn kho.');
    } finally {
        loading.value = false;
    }
};

const openAdjustDialog = (item) => {
    selectedVariant.value = item;
    adjustDelta.value = 10;
    adjustNote.value = 'Nhập bổ sung tồn kho';
    adjustDialog.value = true;
};

const submitAdjust = async () => {
    if (!selectedVariant.value || !adjustDelta.value) return;
    adjusting.value = true;
    try {
        await api.post('/admin/kho/adjust', {
            idChiTietSanPham: selectedVariant.value.id,
            soLuongThayDoi: Number(adjustDelta.value),
            loaiBienDong: Number(adjustDelta.value) > 0 ? 'NHAP_KHO' : 'DIEU_CHINH',
            ghiChu: adjustNote.value
        });
        toastStore.success('Đã cập nhật tồn kho và ghi lịch sử thành công!');
        adjustDialog.value = false;
        await Promise.all([fetchLowStock(), fetchLogs()]);
    } catch (err) {
        toastStore.error(err?.response?.data?.message || 'Cập nhật tồn kho thất bại.');
    } finally {
        adjusting.value = false;
    }
};

onMounted(() => {
    void fetchLowStock();
    void fetchLogs();
});
</script>

<template>
    <div class="pa-2">
        <AdminBreadcrumbs
            title="Cảnh báo Tồn kho & Lịch sử Nhập/Xuất"
            :items="[{ title: 'Trang chủ', to: '/admin/thong-ke' }, { title: 'Quản lý kho', disabled: true }]"
        />

        <v-card class="rounded-xl elevation-2 pa-5 mt-4">
            <v-tabs v-model="activeTab" color="primary" class="mb-4">
                <v-tab value="low-stock" class="text-none font-weight-bold">
                    <v-icon start>mdi-alert-outline</v-icon>
                    Sắp hết hàng (≤ {{ threshold }} đôi)
                    <v-chip size="x-small" color="error" variant="flat" class="ml-2">{{ lowStockItems.length }}</v-chip>
                </v-tab>
                <v-tab value="logs" class="text-none font-weight-bold">
                    <v-icon start>mdi-history</v-icon>
                    Lịch sử nhập / xuất kho ({{ stockLogs.length }})
                </v-tab>
            </v-tabs>

            <v-progress-linear v-if="loading" indeterminate color="primary" class="mb-2" />

            <!-- Tab 1: Low stock -->
            <div v-if="activeTab === 'low-stock'">
                <v-table density="comfortable">
                    <thead>
                        <tr>
                            <th scope="col">Mã biến thể</th>
                            <th scope="col">Sản phẩm</th>
                            <th scope="col">Màu sắc / Size</th>
                            <th scope="col">Tồn kho hiện tại</th>
                            <th scope="col" class="text-right">Thao tác</th>
                        </tr>
                    </thead>
                    <tbody>
                        <tr v-if="!loading && lowStockItems.length === 0">
                            <td colspan="5" class="text-center py-8 text-medium-emphasis">
                                Tuyệt vời! Không có biến thể nào dưới ngưỡng {{ threshold }} đôi.
                            </td>
                        </tr>
                        <tr v-for="item in lowStockItems" :key="item.id">
                            <td class="font-weight-medium">{{ item.maChiTietSanPham || '—' }}</td>
                            <td class="font-weight-bold">{{ item.tenSanPham }}</td>
                            <td>{{ item.mauSac }} / {{ item.kichThuoc }}</td>
                            <td>
                                <v-chip :color="item.soLuong === 0 ? 'error' : 'warning'" size="small" variant="flat" class="font-weight-bold">
                                    {{ item.soLuong === 0 ? 'Hết hàng (0)' : `Còn ${item.soLuong} đôi` }}
                                </v-chip>
                            </td>
                            <td class="text-right">
                                <v-btn size="small" color="primary" variant="tonal" class="text-none" prepend-icon="mdi-plus" @click="openAdjustDialog(item)">
                                    Nhập thêm
                                </v-btn>
                            </td>
                        </tr>
                    </tbody>
                </v-table>
            </div>

            <!-- Tab 2: Inventory Logs -->
            <div v-else>
                <div class="d-flex flex-wrap ga-2 mb-4">
                    <v-chip
                        v-for="t in logTypes"
                        :key="t.value"
                        :color="logTypeFilter === t.value ? 'primary' : undefined"
                        :variant="logTypeFilter === t.value ? 'flat' : 'outlined'"
                        class="cursor-pointer font-weight-bold"
                        @click="
                            logTypeFilter = t.value;
                            fetchLogs();
                        "
                    >
                        {{ t.label }}
                    </v-chip>
                </div>

                <v-table density="comfortable">
                    <thead>
                        <tr>
                            <th scope="col">Thời gian</th>
                            <th scope="col">Sản phẩm / Biến thể</th>
                            <th scope="col">Loại biến động</th>
                            <th scope="col">Thay đổi</th>
                            <th scope="col">Tồn trước → sau</th>
                            <th scope="col">Ghi chú / Tham chiếu</th>
                            <th scope="col">Người thực hiện</th>
                        </tr>
                    </thead>
                    <tbody>
                        <tr v-if="!loading && stockLogs.length === 0">
                            <td colspan="7" class="text-center py-8 text-medium-emphasis">Chưa có lịch sử biến động tồn kho nào.</td>
                        </tr>
                        <tr v-for="log in stockLogs" :key="log.id">
                            <td class="text-caption">{{ formatDate(log.ngayTao) }}</td>
                            <td>
                                <div class="font-weight-bold text-body-2">{{ log.tenSanPham }}</div>
                                <div class="text-caption text-medium-emphasis">{{ log.mauSac }} / {{ log.kichThuoc }}</div>
                            </td>
                            <td>
                                <v-chip size="x-small" color="primary" variant="tonal" class="font-weight-bold">{{ log.loaiBienDong }}</v-chip>
                            </td>
                            <td :class="log.soLuongThayDoi > 0 ? 'text-success font-weight-bold' : 'text-error font-weight-bold'">
                                {{ log.soLuongThayDoi > 0 ? `+${log.soLuongThayDoi}` : log.soLuongThayDoi }}
                            </td>
                            <td class="text-body-2">{{ log.tonTruoc }} → <strong>{{ log.tonSau }}</strong></td>
                            <td class="text-caption">
                                <div>{{ log.ghiChu || '—' }}</div>
                                <div v-if="log.maThamChieu" class="text-medium-emphasis">Mã: {{ log.maThamChieu }}</div>
                            </td>
                            <td class="text-caption">{{ log.nguoiThucHien }}</td>
                        </tr>
                    </tbody>
                </v-table>
            </div>
        </v-card>

        <v-dialog v-model="adjustDialog" max-width="460">
            <v-card class="rounded-xl pa-6">
                <h3 class="text-h6 font-weight-bold mb-2">Nhập thêm / Điều chỉnh tồn kho</h3>
                <p class="text-body-2 text-medium-emphasis mb-4">
                    {{ selectedVariant?.tenSanPham }} ({{ selectedVariant?.mauSac }} / {{ selectedVariant?.kichThuoc }}) — Hiện có:
                    <strong>{{ selectedVariant?.soLuong }}</strong>
                </p>
                <v-text-field
                    v-model.number="adjustDelta"
                    type="number"
                    label="Số lượng thay đổi (+ nhập thêm, - xuất bớt)"
                    variant="outlined"
                    class="mb-3"
                />
                <v-text-field v-model="adjustNote" label="Ghi chú phiếu nhập / điều chỉnh" variant="outlined" />
                <div class="d-flex justify-end ga-2 mt-4">
                    <v-btn variant="text" class="text-none" @click="adjustDialog = false">Hủy</v-btn>
                    <v-btn color="primary" variant="flat" class="text-none" :loading="adjusting" @click="submitAdjust">Lưu tồn kho</v-btn>
                </div>
            </v-card>
        </v-dialog>
    </div>
</template>
