<script setup>
import { ref, onMounted, computed } from 'vue';
import api from '@/services/apiService';
import { useToastStore } from '@/stores/toastStore';
import { AdminBreadcrumbs } from '@/components/common';

const toastStore = useToastStore();
const loading = ref(false);
const items = ref([]);
const statusFilter = ref('');
const searchKeyword = ref('');
const detailDialog = ref(false);
const activeItem = ref(null);
const editStatus = ref('MOI');
const editNote = ref('');
const saving = ref(false);

const statusOptions = [
    { value: '', label: 'Tất cả', color: 'default' },
    { value: 'MOI', label: 'Mới', color: 'error' },
    { value: 'DANG_XU_LY', label: 'Đang xử lý', color: 'warning' },
    { value: 'DA_PHAN_HOI', label: 'Đã phản hồi', color: 'success' }
];

const statusLabel = (s) => statusOptions.find((x) => x.value === s)?.label || s;
const statusColor = (s) => statusOptions.find((x) => x.value === s)?.color || 'default';

const formatDate = (ms) => {
    if (!ms) return '—';
    return new Date(ms).toLocaleString('vi-VN');
};

const fetchContacts = async () => {
    loading.value = true;
    try {
        const params = {};
        if (statusFilter.value) params.trangThai = statusFilter.value;
        if (searchKeyword.value.trim()) params.keyword = searchKeyword.value.trim();
        const res = await api.get('/admin/lien-he', { params });
        items.value = res.data?.data || [];
    } catch (err) {
        toastStore.error('Không thể tải danh sách liên hệ.');
    } finally {
        loading.value = false;
    }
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
    } catch (err) {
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

const newCount = computed(() => items.value.filter((i) => i.trangThaiXuLy === 'MOI').length);

onMounted(() => {
    void fetchContacts();
});
</script>

<template>
    <div class="pa-2">
        <AdminBreadcrumbs
            title="Hộp thư Liên hệ khách hàng"
            :items="[{ title: 'Trang chủ', to: '/admin/thong-ke' }, { title: 'Hộp thư liên hệ', disabled: true }]"
        />

        <v-card class="rounded-xl elevation-2 pa-5 mt-4">
            <div class="d-flex flex-wrap align-center justify-space-between ga-3 mb-4">
                <div class="d-flex flex-wrap ga-2">
                    <v-chip
                        v-for="opt in statusOptions"
                        :key="opt.value"
                        :color="statusFilter === opt.value ? 'primary' : undefined"
                        :variant="statusFilter === opt.value ? 'flat' : 'outlined'"
                        class="cursor-pointer font-weight-bold"
                        @click="
                            statusFilter = opt.value;
                            fetchContacts();
                        "
                    >
                        {{ opt.label }}
                        <span v-if="opt.value === 'MOI' && newCount > 0" class="ml-1">({{ newCount }})</span>
                    </v-chip>
                </div>

                <div class="d-flex align-center ga-2">
                    <v-text-field
                        v-model="searchKeyword"
                        density="compact"
                        variant="outlined"
                        hide-details
                        placeholder="Tìm tên, SĐT, email, chủ đề..."
                        prepend-inner-icon="mdi-magnify"
                        style="min-width: 260px"
                        @keyup.enter="fetchContacts"
                    />
                    <v-btn color="primary" variant="flat" class="text-none" @click="fetchContacts">Tìm</v-btn>
                </div>
            </div>

            <v-progress-linear v-if="loading" indeterminate color="primary" class="mb-2" />

            <v-table density="comfortable">
                <thead>
                    <tr>
                        <th scope="col">Khách hàng</th>
                        <th scope="col">Liên lạc</th>
                        <th scope="col">Chủ đề & Nội dung</th>
                        <th scope="col">Thời gian</th>
                        <th scope="col">Trạng thái</th>
                        <th scope="col" class="text-right">Thao tác</th>
                    </tr>
                </thead>
                <tbody>
                    <tr v-if="!loading && items.length === 0">
                        <td colspan="6" class="text-center py-8 text-medium-emphasis">Chưa có yêu cầu liên hệ nào.</td>
                    </tr>
                    <tr v-for="item in items" :key="item.id">
                        <td class="font-weight-bold">{{ item.ten }}</td>
                        <td>
                            <div class="text-body-2">{{ item.sdt || '—' }}</div>
                            <div class="text-caption text-medium-emphasis">{{ item.email || '—' }}</div>
                        </td>
                        <td style="max-width: 340px">
                            <div class="font-weight-medium text-body-2">{{ item.chuDe }}</div>
                            <div class="text-caption text-medium-emphasis text-truncate">{{ item.noiDung }}</div>
                        </td>
                        <td class="text-caption">{{ formatDate(item.ngayTao) }}</td>
                        <td>
                            <v-chip size="small" :color="statusColor(item.trangThaiXuLy)" variant="tonal" class="font-weight-bold">
                                {{ statusLabel(item.trangThaiXuLy) }}
                            </v-chip>
                        </td>
                        <td class="text-right">
                            <v-btn size="x-small" variant="text" color="primary" icon="mdi-eye-outline" @click="openDetail(item)" />
                            <v-btn
                                v-if="item.trangThaiXuLy !== 'DA_PHAN_HOI'"
                                size="x-small"
                                variant="text"
                                color="success"
                                icon="mdi-check-circle-outline"
                                @click="quickUpdateStatus(item, 'DA_PHAN_HOI')"
                            />
                            <v-btn size="x-small" variant="text" color="error" icon="mdi-delete-outline" @click="deleteContact(item)" />
                        </td>
                    </tr>
                </tbody>
            </v-table>
        </v-card>

        <v-dialog v-model="detailDialog" max-width="580">
            <v-card v-if="activeItem" class="rounded-xl pa-6">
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
                    item-title="label"
                    item-value="value"
                    variant="outlined"
                    density="comfortable"
                    class="mb-3"
                />
                <v-textarea v-model="editNote" label="Ghi chú nội bộ / Nội dung đã phản hồi" variant="outlined" rows="3" />
                <div class="d-flex justify-end ga-2 mt-4">
                    <v-btn variant="text" class="text-none" @click="detailDialog = false">Đóng</v-btn>
                    <v-btn color="primary" variant="flat" class="text-none" :loading="saving" @click="saveStatus">Lưu cập nhật</v-btn>
                </div>
            </v-card>
        </v-dialog>
    </div>
</template>
