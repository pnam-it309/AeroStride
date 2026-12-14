<script setup>
import { ref, computed, onMounted } from 'vue';
import api from '@/services/apiService';
import { useToastStore } from '@/stores/toastStore';
import { AdminFilter, AdminTable, AdminPagination } from '@/components/common';

const toastStore = useToastStore();
const activeTab = ref('low-stock');
const loading = ref(false);
const isRefreshing = ref(false);
const lowStockItems = ref([]);
const stockLogs = ref([]);
const threshold = ref(5);
const searchKeyword = ref('');
const logTypeFilter = ref('');
const page = ref(1);
const pageSize = ref(10);

const adjustDialog = ref(false);
const selectedVariant = ref(null);
const adjustDelta = ref(10);
const adjustNote = ref('Nhập thêm hàng vào kho');
const adjusting = ref(false);

const logTypes = [
    { value: '', title: 'Tất cả biến động' },
    { value: 'NHAP_KHO', title: 'Nhập kho' },
    { value: 'BAN_HANG', title: 'Bán hàng' },
    { value: 'HUY_DON', title: 'Hủy đơn' },
    { value: 'DOI_TRA', title: 'Đổi / Trả hàng' },
    { value: 'DIEU_CHINH', title: 'Điều chỉnh' }
];

const lowStockHeaders = [
    { text: 'STT', width: '60px', align: 'center' },
    { text: 'Mã biến thể', width: '150px', align: 'start' },
    { text: 'Sản phẩm', width: '280px', align: 'start' },
    { text: 'Màu sắc / Size', width: '160px', align: 'center' },
    { text: 'Tồn kho hiện tại', width: '150px', align: 'center' },
    { text: 'Thao tác', width: '130px', align: 'center' }
];

const logHeaders = [
    { text: 'STT', width: '60px', align: 'center' },
    { text: 'Thời gian', width: '150px', align: 'center' },
    { text: 'Sản phẩm / Biến thể', width: '240px', align: 'start' },
    { text: 'Loại biến động', width: '130px', align: 'center' },
    { text: 'Thay đổi', width: '95px', align: 'center' },
    { text: 'Tồn trước → sau', width: '130px', align: 'center' },
    { text: 'Ghi chú / Tham chiếu', width: '200px', align: 'start' },
    { text: 'Người thực hiện', width: '130px', align: 'center' }
];

const formatDate = (ms) => (ms ? new Date(ms).toLocaleString('vi-VN') : '—');

const currentHeaders = computed(() => (activeTab.value === 'low-stock' ? lowStockHeaders : logHeaders));

const filteredItems = computed(() => {
    const kw = searchKeyword.value.trim().toLowerCase();
    const list = activeTab.value === 'low-stock' ? lowStockItems.value : stockLogs.value;
    if (!kw) return list;
    return list.filter((item) =>
        [item.maChiTietSanPham, item.tenSanPham, item.mauSac, item.kichThuoc, item.ghiChu, item.maThamChieu, item.nguoiThucHien]
            .filter(Boolean)
            .some((v) => String(v).toLowerCase().includes(kw))
    );
});

const totalPages = computed(() => Math.max(1, Math.ceil(filteredItems.value.length / pageSize.value)));
const paginatedItems = computed(() => {
    const start = (page.value - 1) * pageSize.value;
    return filteredItems.value.slice(start, start + pageSize.value);
});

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

const handleRefresh = async () => {
    isRefreshing.value = true;
    searchKeyword.value = '';
    logTypeFilter.value = '';
    page.value = 1;
    await Promise.all([fetchLowStock(), fetchLogs()]);
    isRefreshing.value = false;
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
    <v-container fluid class="admin-module-page font-body">
        <div class="filter-shell">
            <AdminFilter title="Bộ lọc" :loading="loading" :is-refreshing="isRefreshing" @refresh="handleRefresh">
                <v-col cols="12" sm="5" md="4" class="filter-cell">
                    <div class="filter-field-label">Tìm kiếm</div>
                    <v-text-field
                        v-model="searchKeyword"
                        placeholder="Tên sản phẩm, mã biến thể, ghi chú..."
                        variant="outlined"
                        bg-color="white"
                        density="compact"
                        hide-details
                        clearable
                        prepend-inner-icon="mdi-magnify"
                        @update:model-value="page = 1"
                    />
                </v-col>
                <v-col cols="12" sm="4" md="3" class="filter-cell">
                    <div class="filter-field-label">Chế độ xem</div>
                    <v-select
                        v-model="activeTab"
                        :items="[
                            { value: 'low-stock', title: `Sắp hết hàng (${lowStockItems.length})` },
                            { value: 'logs', title: `Lịch sử nhập/xuất (${stockLogs.length})` }
                        ]"
                        item-title="title"
                        item-value="value"
                        variant="outlined"
                        bg-color="white"
                        density="compact"
                        hide-details
                        @update:model-value="page = 1"
                    />
                </v-col>
                <v-col v-if="activeTab === 'logs'" cols="12" sm="3" md="3" class="filter-cell">
                    <div class="filter-field-label">Loại biến động</div>
                    <v-select
                        v-model="logTypeFilter"
                        :items="logTypes"
                        item-title="title"
                        item-value="value"
                        variant="outlined"
                        bg-color="white"
                        density="compact"
                        hide-details
                        @update:model-value="
                            page = 1;
                            fetchLogs();
                        "
                    />
                </v-col>
            </AdminFilter>
        </div>

        <AdminTable
            :title="activeTab === 'low-stock' ? `Biến thể sắp hết hàng (≤ ${threshold} đôi)` : 'Lịch sử biến động tồn kho'"
            :show-add-button="false"
            :headers="currentHeaders"
            :items="paginatedItems"
            :total-count="filteredItems.length"
            :loading="loading"
            :empty-text="
                activeTab === 'low-stock' ? `Không có biến thể nào dưới ngưỡng ${threshold} đôi.` : 'Chưa có lịch sử biến động tồn kho nào.'
            "
        >
            <template #row="{ item, index }">
                <tr v-if="activeTab === 'low-stock'" class="data-row">
                    <td class="data-cell text-center">{{ (page - 1) * pageSize + index + 1 }}</td>
                    <td class="data-cell text-left font-weight-medium">{{ item.maChiTietSanPham || '—' }}</td>
                    <td class="data-cell text-left font-weight-medium text-slate-800">{{ item.tenSanPham }}</td>
                    <td class="data-cell text-center">{{ item.mauSac }} / {{ item.kichThuoc }}</td>
                    <td class="data-cell text-center">
                        <span class="status-chip" :class="item.soLuong === 0 ? 'status-chip-inactive' : 'status-chip-pending'">
                            {{ item.soLuong === 0 ? 'Hết hàng (0)' : `Còn ${item.soLuong} đôi` }}
                        </span>
                    </td>
                    <td class="data-cell action-cell">
                        <v-btn size="small" class="admin-btn-secondary text-none" prepend-icon="mdi-plus" @click="openAdjustDialog(item)">
                            Nhập thêm
                        </v-btn>
                    </td>
                </tr>
                <tr v-else class="data-row">
                    <td class="data-cell text-center">{{ (page - 1) * pageSize + index + 1 }}</td>
                    <td class="data-cell text-center text-caption">{{ formatDate(item.ngayTao) }}</td>
                    <td class="data-cell text-left">
                        <div class="font-weight-medium text-slate-800">{{ item.tenSanPham }}</div>
                        <div class="text-caption text-slate-500">{{ item.mauSac }} / {{ item.kichThuoc }}</div>
                    </td>
                    <td class="data-cell text-center">
                        <span class="status-chip status-chip-draft">{{ item.loaiBienDong }}</span>
                    </td>
                    <td class="data-cell text-center font-weight-bold" :class="item.soLuongThayDoi > 0 ? 'text-success' : 'text-error'">
                        {{ item.soLuongThayDoi > 0 ? `+${item.soLuongThayDoi}` : item.soLuongThayDoi }}
                    </td>
                    <td class="data-cell text-center">
                        {{ item.tonTruoc }} → <strong>{{ item.tonSau }}</strong>
                    </td>
                    <td class="data-cell text-left">
                        <div class="text-truncate" :title="item.ghiChu">{{ item.ghiChu || '—' }}</div>
                        <div v-if="item.maThamChieu" class="text-caption text-slate-500">Mã: {{ item.maThamChieu }}</div>
                    </td>
                    <td class="data-cell text-center text-caption">{{ item.nguoiThucHien || '—' }}</td>
                </tr>
            </template>

            <template #footer>
                <AdminPagination
                    v-model="page"
                    :page-size="pageSize"
                    :total-pages="totalPages"
                    :total-elements="filteredItems.length"
                    :current-size="paginatedItems.length"
                    @update:page-size="
                        pageSize = $event;
                        page = 1;
                    "
                />
            </template>
        </AdminTable>

        <v-dialog v-model="adjustDialog" max-width="460">
            <v-card class="pa-6">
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
                    <v-btn class="admin-btn-secondary text-none" @click="adjustDialog = false">Hủy</v-btn>
                    <v-btn class="add-btn-primary text-none" :loading="adjusting" @click="submitAdjust">Lưu tồn kho</v-btn>
                </div>
            </v-card>
        </v-dialog>
    </v-container>
</template>
