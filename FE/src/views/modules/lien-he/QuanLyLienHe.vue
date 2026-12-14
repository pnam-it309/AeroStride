<script setup>
import { ref, onMounted, computed } from 'vue';
import api from '@/services/apiService';
import { useToastStore } from '@/stores/toastStore';
import { AdminFilter, AdminTable, AdminPagination } from '@/components/common';

const toastStore = useToastStore();
const loading = ref(false);
const isRefreshing = ref(false);
const items = ref([]);
const statusFilter = ref('');
const searchKeyword = ref('');
const page = ref(1);
const pageSize = ref(10);

const detailDialog = ref(false);
const activeItem = ref(null);
const editStatus = ref('MOI');
const editNote = ref('');
const saving = ref(false);

const statusOptions = [
    { value: '', title: 'Tất cả trạng thái' },
    { value: 'MOI', title: 'Mới' },
    { value: 'DANG_XU_LY', title: 'Đang xử lý' },
    { value: 'DA_PHAN_HOI', title: 'Đã phản hồi' }
];

const tableHeaders = [
    { text: 'STT', width: '60px', align: 'center' },
    { text: 'Khách hàng', width: '160px', align: 'start' },
    { text: 'Liên lạc', width: '200px', align: 'start' },
    { text: 'Chủ đề & Nội dung', width: '280px', align: 'start' },
    { text: 'Thời gian', width: '145px', align: 'center' },
    { text: 'Trạng thái', width: '130px', align: 'center' },
    { text: 'Thao tác', width: '125px', align: 'center' }
];

const statusLabel = (s) => statusOptions.find((x) => x.value === s)?.title || s;
const statusChipClass = (s) => (s === 'DA_PHAN_HOI' ? 'status-chip-active' : s === 'MOI' ? 'status-chip-inactive' : 'status-chip-pending');
const formatDate = (ms) => (ms ? new Date(ms).toLocaleString('vi-VN') : '—');

const totalPages = computed(() => Math.max(1, Math.ceil(items.value.length / pageSize.value)));
const paginatedItems = computed(() => {
    const start = (page.value - 1) * pageSize.value;
    return items.value.slice(start, start + pageSize.value);
});

const fetchContacts = async () => {
    loading.value = true;
    try {
        const params = {};
        if (statusFilter.value) params.trangThai = statusFilter.value;
        if (searchKeyword.value.trim()) params.keyword = searchKeyword.value.trim();
        const res = await api.get('/admin/lien-he', { params });
        items.value = res.data?.data || [];
        page.value = 1;
    } catch {
        toastStore.error('Không thể tải danh sách liên hệ.');
    } finally {
        loading.value = false;
    }
};

const handleRefresh = async () => {
    isRefreshing.value = true;
    searchKeyword.value = '';
    statusFilter.value = '';
    page.value = 1;
    await fetchContacts();
    isRefreshing.value = false;
};

const openDetail = (item) => {
    activeItem.value = item;
    editStatus.value = item.trangThaiXuLy || 'MOI';
    editNote.value = item.ghiChuAdmin || '';
    detailDialog.value = true;
};

const saveStatus = async () => {
    if (!activeItem.value) return;
    saving.value = true;
    try {
        await api.patch(`/admin/lien-he/${activeItem.value.id}/status`, {
            trangThai: editStatus.value,
            ghiChuAdmin: editNote.value
        });
        toastStore.success('Đã cập nhật trạng thái liên hệ.');
        detailDialog.value = false;
        await fetchContacts();
    } catch {
        toastStore.error('Cập nhật thất bại.');
    } finally {
        saving.value = false;
    }
};

const quickUpdateStatus = async (item, newStatus) => {
    try {
        await api.patch(`/admin/lien-he/${item.id}/status`, { trangThai: newStatus });
        toastStore.success(`Đã chuyển sang "${statusLabel(newStatus)}"`);
        await fetchContacts();
    } catch {
        toastStore.error('Không thể cập nhật trạng thái.');
    }
};

const deleteContact = async (item) => {
    try {
        await api.delete(`/admin/lien-he/${item.id}`);
        toastStore.success('Đã xóa liên hệ.');
        await fetchContacts();
    } catch {
        toastStore.error('Xóa liên hệ thất bại.');
    }
};

onMounted(() => {
    void fetchContacts();
});
</script>

<template>
    <v-container fluid class="admin-module-page font-body">
        <div class="filter-shell">
            <AdminFilter title="Bộ lọc" :loading="loading" :is-refreshing="isRefreshing" @refresh="handleRefresh">
                <v-col cols="12" sm="6" md="4" class="filter-cell">
                    <div class="filter-field-label">Tìm kiếm</div>
                    <v-text-field
                        v-model="searchKeyword"
                        placeholder="Tên, SĐT, email, chủ đề..."
                        variant="outlined"
                        bg-color="white"
                        density="compact"
                        hide-details
                        clearable
                        prepend-inner-icon="mdi-magnify"
                        @keyup.enter="fetchContacts"
                        @click:clear="fetchContacts"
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
                        @update:model-value="fetchContacts"
                    />
                </v-col>
            </AdminFilter>
        </div>

        <AdminTable
            title="Hộp thư liên hệ khách hàng"
            :show-add-button="false"
            :headers="tableHeaders"
            :items="paginatedItems"
            :total-count="items.length"
            :loading="loading"
            empty-text="Chưa có yêu cầu liên hệ nào."
        >
            <template #row="{ item, index }">
                <tr class="data-row">
                    <td class="data-cell text-center">{{ (page - 1) * pageSize + index + 1 }}</td>
                    <td class="data-cell text-left font-weight-medium text-slate-800">{{ item.ten }}</td>
                    <td class="data-cell text-left">
                        <div>{{ item.sdt || '—' }}</div>
                        <div class="text-caption text-slate-500 text-truncate">{{ item.email || '—' }}</div>
                    </td>
                    <td class="data-cell text-left">
                        <div class="font-weight-medium text-slate-800 text-truncate" :title="item.chuDe">{{ item.chuDe }}</div>
                        <div class="text-caption text-slate-500 text-truncate" :title="item.noiDung">{{ item.noiDung }}</div>
                    </td>
                    <td class="data-cell text-center text-caption">{{ formatDate(item.ngayTao) }}</td>
                    <td class="data-cell text-center">
                        <span class="status-chip" :class="statusChipClass(item.trangThaiXuLy)">
                            {{ statusLabel(item.trangThaiXuLy) }}
                        </span>
                    </td>
                    <td class="data-cell action-cell">
                        <div class="action-controls">
                            <v-btn icon="mdi-eye-outline" class="action-icon-btn" title="Xem chi tiết" @click="openDetail(item)" />
                            <v-btn
                                v-if="item.trangThaiXuLy !== 'DA_PHAN_HOI'"
                                icon="mdi-check-circle-outline"
                                class="action-icon-btn"
                                title="Đánh dấu đã phản hồi"
                                @click="quickUpdateStatus(item, 'DA_PHAN_HOI')"
                            />
                            <v-btn icon="mdi-delete-outline" class="action-icon-btn" title="Xóa" @click="deleteContact(item)" />
                        </div>
                    </td>
                </tr>
            </template>

            <template #footer>
                <AdminPagination
                    v-model="page"
                    :page-size="pageSize"
                    :total-pages="totalPages"
                    :total-elements="items.length"
                    :current-size="paginatedItems.length"
                    @update:page-size="
                        pageSize = $event;
                        page = 1;
                    "
                />
            </template>
        </AdminTable>

        <v-dialog v-model="detailDialog" max-width="580">
            <v-card v-if="activeItem" class="pa-6">
                <div class="d-flex justify-space-between align-center mb-4">
                    <h3 class="text-h6 font-weight-bold">Chi tiết yêu cầu liên hệ</h3>
                    <v-btn icon="mdi-close" variant="text" size="small" @click="detailDialog = false" />
                </div>
                <div class="mb-3"><strong>Khách hàng:</strong> {{ activeItem.ten }} ({{ activeItem.sdt }} — {{ activeItem.email }})</div>
                <div class="mb-3"><strong>Chủ đề:</strong> {{ activeItem.chuDe }}</div>
                <div class="pa-3 rounded-lg bg-grey-lighten-4 mb-4 text-body-2">{{ activeItem.noiDung }}</div>

                <v-select
                    v-model="editStatus"
                    label="Trạng thái xử lý"
                    :items="statusOptions.filter((o) => o.value)"
                    item-title="title"
                    item-value="value"
                    variant="outlined"
                    density="comfortable"
                    class="mb-3"
                />
                <v-textarea v-model="editNote" label="Ghi chú nội bộ / Nội dung đã phản hồi" variant="outlined" rows="3" />
                <div class="d-flex justify-end ga-2 mt-4">
                    <v-btn class="admin-btn-secondary text-none" @click="detailDialog = false">Đóng</v-btn>
                    <v-btn class="add-btn-primary text-none" :loading="saving" @click="saveStatus">Lưu cập nhật</v-btn>
                </div>
            </v-card>
        </v-dialog>
    </v-container>
</template>
