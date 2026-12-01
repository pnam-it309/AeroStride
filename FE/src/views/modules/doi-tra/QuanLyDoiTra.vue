<script setup>
import { ref, onMounted } from 'vue';
import api from '@/services/apiService';
import { useToastStore } from '@/stores/toastStore';
import { AdminBreadcrumbs } from '@/components/common';

const toastStore = useToastStore();
const loading = ref(false);
const items = ref([]);
const statusFilter = ref('');
const actionDialog = ref(false);
const actionMode = ref('approve');
const selectedReq = ref(null);
const adminNote = ref('');
const processing = ref(false);

const statusOptions = [
    { value: '', label: 'Tất cả' },
    { value: 'CHO_DUYET', label: 'Chờ duyệt' },
    { value: 'DA_DUYET', label: 'Đã duyệt' },
    { value: 'TU_CHOI', label: 'Từ chối' }
];

const statusLabel = (s) => statusOptions.find((x) => x.value === s)?.label || s;
const statusColor = (s) => (s === 'DA_DUYET' ? 'success' : s === 'TU_CHOI' ? 'error' : 'warning');
const formatDate = (ms) => (ms ? new Date(ms).toLocaleString('vi-VN') : '—');

const fetchRequests = async () => {
    loading.value = true;
    try {
        const params = statusFilter.value ? { trangThai: statusFilter.value } : {};
        const res = await api.get('/admin/doi-tra', { params });
        items.value = res.data?.data || [];
    } catch {
        toastStore.error('Không thể tải danh sách yêu cầu đổi/trả.');
    } finally {
        loading.value = false;
    }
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
            actionMode.value === 'approve'
                ? 'Đã duyệt yêu cầu và tự động cộng lại tồn kho!'
                : 'Đã từ chối yêu cầu đổi/trả.'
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
    <div class="pa-2">
        <AdminBreadcrumbs
            title="Quản lý Đổi size & Trả hàng (RMA)"
            :items="[{ title: 'Trang chủ', to: '/admin/thong-ke' }, { title: 'Đổi size / Trả hàng', disabled: true }]"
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
                            fetchRequests();
                        "
                    >
                        {{ opt.label }}
                    </v-chip>
                </div>
                <v-btn variant="outlined" color="primary" size="small" class="text-none" prepend-icon="mdi-refresh" @click="fetchRequests">
                    Làm mới
                </v-btn>
            </div>

            <v-progress-linear v-if="loading" indeterminate color="primary" class="mb-2" />

            <v-table density="comfortable">
                <thead>
                    <tr>
                        <th scope="col">Đơn hàng</th>
                        <th scope="col">Khách hàng</th>
                        <th scope="col">Sản phẩm & Loại yêu cầu</th>
                        <th scope="col">Lý do</th>
                        <th scope="col">Ngày gửi</th>
                        <th scope="col">Trạng thái</th>
                        <th scope="col" class="text-right">Thao tác</th>
                    </tr>
                </thead>
                <tbody>
                    <tr v-if="!loading && items.length === 0">
                        <td colspan="7" class="text-center py-8 text-medium-emphasis">Chưa có yêu cầu đổi/trả nào.</td>
                    </tr>
                    <tr v-for="item in items" :key="item.id">
                        <td class="font-weight-bold text-primary">{{ item.maHoaDon }}</td>
                        <td>
                            <div class="font-weight-medium">{{ item.tenKhachHang }}</div>
                            <div class="text-caption text-medium-emphasis">{{ item.sdtKhachHang }}</div>
                        </td>
                        <td>
                            <div class="font-weight-bold text-body-2">{{ item.tenSanPham }}</div>
                            <div class="text-caption">
                                <v-chip size="x-small" color="indigo" variant="tonal" class="mr-1">
                                    {{ item.loaiYeuCau === 'DOI_SIZE' ? 'Đổi size' : 'Trả hàng' }}
                                </v-chip>
                                SL: {{ item.soLuong }}
                                <span v-if="item.sizeMongMuon"> • Size muốn đổi: <strong>{{ item.sizeMongMuon }}</strong></span>
                            </div>
                        </td>
                        <td style="max-width: 260px">
                            <div class="text-body-2">{{ item.lyDo }}</div>
                            <div v-if="item.ghiChuAdmin" class="text-caption text-medium-emphasis mt-1">
                                Ghi chú Admin: {{ item.ghiChuAdmin }}
                            </div>
                        </td>
                        <td class="text-caption">{{ formatDate(item.ngayTao) }}</td>
                        <td>
                            <v-chip size="small" :color="statusColor(item.trangThaiXuLy)" variant="tonal" class="font-weight-bold">
                                {{ statusLabel(item.trangThaiXuLy) }}
                            </v-chip>
                        </td>
                        <td class="text-right">
                            <template v-if="item.trangThaiXuLy === 'CHO_DUYET'">
                                <v-btn size="x-small" color="success" variant="flat" class="text-none mr-1" @click="openAction(item, 'approve')">
                                    Duyệt & hoàn kho
                                </v-btn>
                                <v-btn size="x-small" color="error" variant="outlined" class="text-none" @click="openAction(item, 'reject')">
                                    Từ chối
                                </v-btn>
                            </template>
                            <span v-else class="text-caption text-medium-emphasis">{{ item.nguoiDuyet || 'Đã xử lý' }}</span>
                        </td>
                    </tr>
                </tbody>
            </v-table>
        </v-card>

        <v-dialog v-model="actionDialog" max-width="480">
            <v-card class="rounded-xl pa-6">
                <h3 class="text-h6 font-weight-bold mb-2">
                    {{ actionMode === 'approve' ? 'Xác nhận duyệt yêu cầu & cộng tồn kho' : 'Từ chối yêu cầu đổi/trả' }}
                </h3>
                <p class="text-body-2 text-medium-emphasis mb-4">
                    Đơn hàng: <strong>{{ selectedReq?.maHoaDon }}</strong> — {{ selectedReq?.tenSanPham }}
                </p>
                <v-textarea v-model="adminNote" label="Ghi chú phản hồi cho khách / nội bộ" variant="outlined" rows="3" />
                <div class="d-flex justify-end ga-2 mt-4">
                    <v-btn variant="text" class="text-none" @click="actionDialog = false">Hủy</v-btn>
                    <v-btn
                        :color="actionMode === 'approve' ? 'success' : 'error'"
                        variant="flat"
                        class="text-none"
                        :loading="processing"
                        @click="confirmAction"
                    >
                        Xác nhận
                    </v-btn>
                </div>
            </v-card>
        </v-dialog>
    </div>
</template>
