<script setup>
import { ref, computed, onMounted } from 'vue';
import api from '@/services/apiService';
import { useToastStore } from '@/stores/toastStore';
import { AdminFilter, AdminTable, AdminPagination } from '@/components/common';

const toastStore = useToastStore();
const loading = ref(false);
const isRefreshing = ref(false);
const items = ref([]);
const searchKeyword = ref('');
const statusFilter = ref('');
const page = ref(1);
const pageSize = ref(10);

const actionDialog = ref(false);
const actionMode = ref('approve');
const selectedReq = ref(null);
const adminNote = ref('');
const processing = ref(false);

const statusOptions = [
    { value: '', title: 'Tất cả trạng thái' },
    { value: 'CHO_DUYET', title: 'Chờ duyệt' },
    { value: 'DA_DUYET', title: 'Đã duyệt' },
    { value: 'TU_CHOI', title: 'Từ chối' }
];

const tableHeaders = [
    { text: 'STT', width: '60px', align: 'center' },
    { text: 'Đơn hàng', width: '130px', align: 'start' },
    { text: 'Khách hàng', width: '170px', align: 'start' },
    { text: 'Sản phẩm & Loại', width: '240px', align: 'start' },
    { text: 'Lý do', width: '220px', align: 'start' },
    { text: 'Ngày gửi', width: '140px', align: 'center' },
    { text: 'Trạng thái', width: '125px', align: 'center' },
    { text: 'Thao tác', width: '140px', align: 'center' }
];

const statusLabel = (s) => statusOptions.find((x) => x.value === s)?.title || s;
const statusChipClass = (s) => (s === 'DA_DUYET' ? 'status-chip-active' : s === 'TU_CHOI' ? 'status-chip-inactive' : 'status-chip-pending');
const formatDate = (ms) => (ms ? new Date(ms).toLocaleString('vi-VN') : '—');

const filteredItems = computed(() => {
    const kw = searchKeyword.value.trim().toLowerCase();
    return items.value.filter((item) => {
        if (!kw) return true;
        return (
            String(item.maHoaDon || '')
                .toLowerCase()
                .includes(kw) ||
            String(item.tenKhachHang || '')
                .toLowerCase()
                .includes(kw) ||
            String(item.sdtKhachHang || '')
                .toLowerCase()
                .includes(kw) ||
            String(item.tenSanPham || '')
                .toLowerCase()
                .includes(kw) ||
            String(item.lyDo || '')
                .toLowerCase()
                .includes(kw)
        );
    });
});

const totalPages = computed(() => Math.max(1, Math.ceil(filteredItems.value.length / pageSize.value)));
const paginatedItems = computed(() => {
    const start = (page.value - 1) * pageSize.value;
    return filteredItems.value.slice(start, start + pageSize.value);
});

const fetchRequests = async () => {
    loading.value = true;
    try {
        const params = statusFilter.value ? { trangThai: statusFilter.value } : {};
        const res = await api.get('/admin/doi-tra', { params });
        items.value = res.data?.data || [];
        page.value = 1;
    } catch {
        toastStore.error('Không thể tải danh sách yêu cầu đổi/trả.');
    } finally {
        loading.value = false;
    }
};

const handleRefresh = async () => {
    isRefreshing.value = true;
    searchKeyword.value = '';
    statusFilter.value = '';
    page.value = 1;
    await fetchRequests();
    isRefreshing.value = false;
};

const openAction = (req, mode) => {
    selectedReq.value = req;
    actionMode.value = mode;
    adminNote.value = '';
    actionDialog.value = true;
};

const confirmAction = async () => {
    if (!selectedReq.value) return;
    processing.value = true;
    try {
        await api.patch(`/admin/doi-tra/${selectedReq.value.id}/${actionMode.value}`, {
            ghiChuAdmin: adminNote.value
        });
        toastStore.success(
            actionMode.value === 'approve' ? 'Đã duyệt yêu cầu và tự động cộng lại tồn kho!' : 'Đã từ chối yêu cầu đổi/trả.'
        );
        actionDialog.value = false;
        await fetchRequests();
    } catch (err) {
        toastStore.error(err?.response?.data?.message || 'Thao tác thất bại.');
    } finally {
        processing.value = false;
    }
};

onMounted(() => {
    void fetchRequests();
});
</script>

<template>
    <v-container fluid class="admin-module-page font-body">
        <div class="filter-shell">
            <AdminFilter title="Bộ lọc" :loading="loading" :is-refreshing="isRefreshing" @refresh="handleRefresh">
                <v-col cols="12" sm="6" md="5" class="filter-cell">
                    <div class="filter-field-label">Tìm kiếm</div>
                    <v-text-field
                        v-model="searchKeyword"
                        placeholder="Mã đơn, khách hàng, SĐT, sản phẩm..."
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
                    <div class="filter-field-label">Trạng thái</div>
                    <v-select
                        v-model="statusFilter"
                        :items="statusOptions"
                        item-title="title"
                        item-value="value"
                        variant="outlined"
                        bg-color="white"
                        density="compact"
                        hide-details
                        @update:model-value="fetchRequests"
                    />
                </v-col>
            </AdminFilter>
        </div>

        <AdminTable
            title="Danh sách yêu cầu Đổi size & Trả hàng"
            :show-add-button="false"
            :headers="tableHeaders"
            :items="paginatedItems"
            :total-count="filteredItems.length"
            :loading="loading"
            empty-text="Chưa có yêu cầu đổi/trả nào."
        >
            <template #row="{ item, index }">
                <tr class="data-row">
                    <td class="data-cell text-center">{{ (page - 1) * pageSize + index + 1 }}</td>
                    <td class="data-cell text-left font-weight-semibold text-primary">{{ item.maHoaDon }}</td>
                    <td class="data-cell text-left">
                        <div class="font-weight-medium text-slate-800">{{ item.tenKhachHang || '—' }}</div>
                        <div class="text-caption text-slate-500">{{ item.sdtKhachHang || '—' }}</div>
                    </td>
                    <td class="data-cell text-left">
                        <div class="font-weight-medium text-slate-800">{{ item.tenSanPham }}</div>
                        <div class="text-caption text-slate-500">
                            {{ item.loaiYeuCau === 'DOI_SIZE' ? 'Đổi size' : 'Trả hàng' }} · SL: {{ item.soLuong }}
                            <span v-if="item.sizeMongMuon">
                                · Size: <strong>{{ item.sizeMongMuon }}</strong></span
                            >
                        </div>
                    </td>
                    <td class="data-cell text-left">
                        <div class="text-truncate" :title="item.lyDo">{{ item.lyDo }}</div>
                        <div v-if="item.ghiChuAdmin" class="text-caption text-slate-500 text-truncate" :title="item.ghiChuAdmin">
                            Admin: {{ item.ghiChuAdmin }}
                        </div>
                    </td>
                    <td class="data-cell text-center text-caption">{{ formatDate(item.ngayTao) }}</td>
                    <td class="data-cell text-center">
                        <span class="status-chip" :class="statusChipClass(item.trangThaiXuLy)">
                            {{ statusLabel(item.trangThaiXuLy) }}
                        </span>
                    </td>
                    <td class="data-cell action-cell">
                        <div v-if="item.trangThaiXuLy === 'CHO_DUYET'" class="action-controls">
                            <v-btn icon="mdi-check" class="action-icon-btn" title="Duyệt & hoàn kho" @click="openAction(item, 'approve')" />
                            <v-btn icon="mdi-close" class="action-icon-btn" title="Từ chối" @click="openAction(item, 'reject')" />
                        </div>
                        <span v-else class="text-caption text-slate-500">{{ item.nguoiDuyet || 'Đã xử lý' }}</span>
                    </td>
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

        <v-dialog v-model="actionDialog" max-width="480">
            <v-card class="pa-6">
                <h3 class="text-h6 font-weight-bold mb-2">
                    {{ actionMode === 'approve' ? 'Xác nhận duyệt yêu cầu & cộng tồn kho' : 'Từ chối yêu cầu đổi/trả' }}
                </h3>
                <p class="text-body-2 text-medium-emphasis mb-4">
                    Đơn hàng: <strong>{{ selectedReq?.maHoaDon }}</strong> — {{ selectedReq?.tenSanPham }}
                </p>
                <v-textarea v-model="adminNote" label="Ghi chú phản hồi cho khách / nội bộ" variant="outlined" rows="3" />
                <div class="d-flex justify-end ga-2 mt-4">
                    <v-btn class="admin-btn-secondary text-none" @click="actionDialog = false">Hủy</v-btn>
                    <v-btn
                        :color="actionMode === 'approve' ? 'success' : 'error'"
                        variant="flat"
                        class="text-none"
                        :loading="processing"
                        @click="confirmAction"
                    >
                        {{ actionMode === 'approve' ? 'Xác nhận duyệt' : 'Xác nhận từ chối' }}
                    </v-btn>
                </div>
            </v-card>
        </v-dialog>
    </v-container>
</template>
