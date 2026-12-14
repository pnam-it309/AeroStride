<script setup>
import { ref, computed, onMounted } from 'vue';
import api from '@/services/apiService';
import { useToastStore } from '@/stores/toastStore';
import { AdminFilter, AdminTable, AdminPagination } from '@/components/common';

const toastStore = useToastStore();
const activeTab = ref('news');
const loading = ref(false);
const isRefreshing = ref(false);
const searchKeyword = ref('');
const statusFilter = ref('');
const page = ref(1);
const pageSize = ref(10);

const newsList = ref([]);
const bannerList = ref([]);

const newsDialog = ref(false);
const editingNewsId = ref(null);
const newsSaving = ref(false);
const newsForm = ref({
    tieuDe: '',
    danhMuc: 'Giới giày',
    tacGia: 'AeroStride Editorial',
    hinhAnh: '',
    tomTat: '',
    noiDung: '',
    hienThi: true
});

const bannerDialog = ref(false);
const editingBannerId = ref(null);
const bannerSaving = ref(false);
const bannerForm = ref({
    tieuDe: '',
    moTaNgan: '',
    nhanTag: 'BST MỚI',
    hinhAnh: '',
    duongDanDich: '/shoes',
    thuTu: 1,
    hienThi: true
});

const categoryOptions = ['Giới giày', 'Sự kiện', 'Khuyến mãi', 'Bảo quản'];

const newsHeaders = [
    { text: 'STT', width: '60px', align: 'center' },
    { text: 'Tiêu đề bài viết', width: '340px', align: 'start' },
    { text: 'Danh mục', width: '130px', align: 'center' },
    { text: 'Tác giả / Ngày', width: '170px', align: 'start' },
    { text: 'Hiển thị', width: '130px', align: 'center' },
    { text: 'Thao tác', width: '110px', align: 'center' }
];

const bannerHeaders = [
    { text: 'STT', width: '60px', align: 'center' },
    { text: 'Thứ tự', width: '90px', align: 'center' },
    { text: 'Tiêu đề & Nhãn', width: '320px', align: 'start' },
    { text: 'Link đích', width: '180px', align: 'start' },
    { text: 'Trạng thái', width: '120px', align: 'center' },
    { text: 'Thao tác', width: '110px', align: 'center' }
];

const currentHeaders = computed(() => (activeTab.value === 'news' ? newsHeaders : bannerHeaders));

const filteredItems = computed(() => {
    const kw = searchKeyword.value.trim().toLowerCase();
    const list = activeTab.value === 'news' ? newsList.value : bannerList.value;
    return list.filter((item) => {
        if (statusFilter.value === 'visible' && !item.hienThi) return false;
        if (statusFilter.value === 'hidden' && item.hienThi) return false;
        if (!kw) return true;
        return [item.tieuDe, item.tomTat, item.danhMuc, item.tacGia, item.nhanTag, item.moTaNgan, item.duongDanDich]
            .filter(Boolean)
            .some((v) => String(v).toLowerCase().includes(kw));
    });
});

const totalPages = computed(() => Math.max(1, Math.ceil(filteredItems.value.length / pageSize.value)));
const paginatedItems = computed(() => {
    const start = (page.value - 1) * pageSize.value;
    return filteredItems.value.slice(start, start + pageSize.value);
});

const fetchCmsData = async () => {
    loading.value = true;
    try {
        const [newsRes, bannerRes] = await Promise.all([api.get('/admin/cms/news'), api.get('/admin/cms/banners')]);
        newsList.value = newsRes.data?.data || [];
        bannerList.value = bannerRes.data?.data || [];
    } catch {
        toastStore.error('Không thể tải dữ liệu CMS.');
    } finally {
        loading.value = false;
    }
};

const handleRefresh = async () => {
    isRefreshing.value = true;
    searchKeyword.value = '';
    statusFilter.value = '';
    page.value = 1;
    await fetchCmsData();
    isRefreshing.value = false;
};

const openCreateNews = () => {
    editingNewsId.value = null;
    newsForm.value = {
        tieuDe: '',
        danhMuc: 'Giới giày',
        tacGia: 'AeroStride Editorial',
        hinhAnh: '',
        tomTat: '',
        noiDung: '',
        hienThi: true
    };
    newsDialog.value = true;
};

const openEditNews = (item) => {
    editingNewsId.value = item.id;
    newsForm.value = {
        tieuDe: item.tieuDe || '',
        danhMuc: item.danhMuc || 'Giới giày',
        tacGia: item.tacGia || '',
        hinhAnh: item.hinhAnh || '',
        tomTat: item.tomTat || '',
        noiDung: item.noiDung || '',
        hienThi: item.hienThi !== false
    };
    newsDialog.value = true;
};

const saveNews = async () => {
    if (!newsForm.value.tieuDe.trim()) {
        toastStore.warning('Vui lòng nhập tiêu đề bài viết.');
        return;
    }
    newsSaving.value = true;
    try {
        if (editingNewsId.value) {
            await api.put(`/admin/cms/news/${editingNewsId.value}`, newsForm.value);
            toastStore.success('Đã cập nhật bài viết.');
        } else {
            await api.post('/admin/cms/news', newsForm.value);
            toastStore.success('Đã đăng bài viết mới.');
        }
        newsDialog.value = false;
        await fetchCmsData();
    } catch (err) {
        toastStore.error(err?.response?.data?.message || 'Lưu bài viết thất bại.');
    } finally {
        newsSaving.value = false;
    }
};

const deleteNews = async (item) => {
    try {
        await api.delete(`/admin/cms/news/${item.id}`);
        toastStore.success('Đã xóa bài viết.');
        await fetchCmsData();
    } catch {
        toastStore.error('Không thể xóa bài viết.');
    }
};

const openCreateBanner = () => {
    editingBannerId.value = null;
    bannerForm.value = {
        tieuDe: '',
        moTaNgan: '',
        nhanTag: 'ƯU ĐÃI MỚI',
        hinhAnh: '',
        duongDanDich: '/shoes',
        thuTu: bannerList.value.length + 1,
        hienThi: true
    };
    bannerDialog.value = true;
};

const openEditBanner = (b) => {
    editingBannerId.value = b.id;
    bannerForm.value = {
        tieuDe: b.tieuDe || '',
        moTaNgan: b.moTaNgan || '',
        nhanTag: b.nhanTag || '',
        hinhAnh: b.hinhAnh || '',
        duongDanDich: b.duongDanDich || '/shoes',
        thuTu: b.thuTu ?? 1,
        hienThi: b.hienThi !== false
    };
    bannerDialog.value = true;
};

const saveBanner = async () => {
    if (!bannerForm.value.tieuDe.trim()) {
        toastStore.warning('Vui lòng nhập tiêu đề banner.');
        return;
    }
    bannerSaving.value = true;
    try {
        if (editingBannerId.value) {
            await api.put(`/admin/cms/banners/${editingBannerId.value}`, bannerForm.value);
            toastStore.success('Đã cập nhật banner.');
        } else {
            await api.post('/admin/cms/banners', bannerForm.value);
            toastStore.success('Đã thêm banner trang chủ.');
        }
        bannerDialog.value = false;
        await fetchCmsData();
    } catch (err) {
        toastStore.error(err?.response?.data?.message || 'Lưu banner thất bại.');
    } finally {
        bannerSaving.value = false;
    }
};

const deleteBanner = async (b) => {
    try {
        await api.delete(`/admin/cms/banners/${b.id}`);
        toastStore.success('Đã xóa banner.');
        await fetchCmsData();
    } catch {
        toastStore.error('Không thể xóa banner.');
    }
};

onMounted(() => {
    void fetchCmsData();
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
                        placeholder="Tiêu đề, danh mục, tác giả, nhãn..."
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
                    <div class="filter-field-label">Loại nội dung</div>
                    <v-select
                        v-model="activeTab"
                        :items="[
                            { value: 'news', title: `Bài viết Tin tức (${newsList.length})` },
                            { value: 'banners', title: `Banner Trang chủ (${bannerList.length})` }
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
                <v-col cols="12" sm="3" md="3" class="filter-cell">
                    <div class="filter-field-label">Trạng thái</div>
                    <v-select
                        v-model="statusFilter"
                        :items="[
                            { value: '', title: 'Tất cả' },
                            { value: 'visible', title: 'Đang hiển thị' },
                            { value: 'hidden', title: 'Đã ẩn' }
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
            </AdminFilter>
        </div>

        <AdminTable
            :title="activeTab === 'news' ? 'Danh sách bài viết Tin tức' : 'Danh sách Banner Trang chủ'"
            :add-button-text="activeTab === 'news' ? 'Đăng bài viết' : 'Thêm banner'"
            :headers="currentHeaders"
            :items="paginatedItems"
            :total-count="filteredItems.length"
            :loading="loading"
            :empty-text="activeTab === 'news' ? 'Chưa có bài viết nào.' : 'Chưa có banner CMS nào.'"
            @add="activeTab === 'news' ? openCreateNews() : openCreateBanner()"
        >
            <template #row="{ item, index }">
                <tr v-if="activeTab === 'news'" class="data-row">
                    <td class="data-cell text-center">{{ (page - 1) * pageSize + index + 1 }}</td>
                    <td class="data-cell text-left">
                        <div class="font-weight-medium text-slate-800 text-truncate" :title="item.tieuDe">{{ item.tieuDe }}</div>
                        <div class="text-caption text-slate-500 text-truncate" :title="item.tomTat">{{ item.tomTat }}</div>
                    </td>
                    <td class="data-cell text-center">
                        <span class="status-chip status-chip-draft">{{ item.danhMuc }}</span>
                    </td>
                    <td class="data-cell text-left text-caption">
                        <div class="text-slate-800">{{ item.tacGia }}</div>
                        <div class="text-slate-500">{{ item.ngayDang }}</div>
                    </td>
                    <td class="data-cell text-center">
                        <span class="status-chip" :class="item.hienThi ? 'status-chip-active' : 'status-chip-inactive'">
                            {{ item.hienThi ? 'Đang hiển thị' : 'Đã ẩn' }}
                        </span>
                    </td>
                    <td class="data-cell action-cell">
                        <div class="action-controls">
                            <v-btn icon="mdi-pencil-outline" class="action-icon-btn" title="Sửa" @click="openEditNews(item)" />
                            <v-btn icon="mdi-delete-outline" class="action-icon-btn" title="Xóa" @click="deleteNews(item)" />
                        </div>
                    </td>
                </tr>
                <tr v-else class="data-row">
                    <td class="data-cell text-center">{{ (page - 1) * pageSize + index + 1 }}</td>
                    <td class="data-cell text-center font-weight-semibold">#{{ item.thuTu }}</td>
                    <td class="data-cell text-left">
                        <div class="font-weight-medium text-slate-800 text-truncate">{{ item.tieuDe }}</div>
                        <div class="text-caption text-slate-500 text-truncate">{{ item.nhanTag }} — {{ item.moTaNgan }}</div>
                    </td>
                    <td class="data-cell text-left text-caption text-primary text-truncate">{{ item.duongDanDich }}</td>
                    <td class="data-cell text-center">
                        <span class="status-chip" :class="item.hienThi ? 'status-chip-active' : 'status-chip-inactive'">
                            {{ item.hienThi ? 'Hiển thị' : 'Ẩn' }}
                        </span>
                    </td>
                    <td class="data-cell action-cell">
                        <div class="action-controls">
                            <v-btn icon="mdi-pencil-outline" class="action-icon-btn" title="Sửa" @click="openEditBanner(item)" />
                            <v-btn icon="mdi-delete-outline" class="action-icon-btn" title="Xóa" @click="deleteBanner(item)" />
                        </div>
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

        <!-- Dialog News -->
        <v-dialog v-model="newsDialog" max-width="640">
            <v-card class="pa-6">
                <h3 class="text-h6 font-weight-bold mb-4">{{ editingNewsId ? 'Chỉnh sửa bài viết' : 'Đăng bài viết mới' }}</h3>
                <v-row dense>
                    <v-col cols="12">
                        <v-text-field v-model="newsForm.tieuDe" label="Tiêu đề *" variant="outlined" />
                    </v-col>
                    <v-col cols="12" sm="6">
                        <v-select v-model="newsForm.danhMuc" :items="categoryOptions" label="Danh mục" variant="outlined" />
                    </v-col>
                    <v-col cols="12" sm="6">
                        <v-text-field v-model="newsForm.tacGia" label="Tác giả" variant="outlined" />
                    </v-col>
                    <v-col cols="12">
                        <v-text-field v-model="newsForm.hinhAnh" label="URL ảnh đại diện" variant="outlined" />
                    </v-col>
                    <v-col cols="12">
                        <v-textarea v-model="newsForm.tomTat" label="Tóm tắt ngắn" variant="outlined" rows="2" />
                    </v-col>
                    <v-col cols="12">
                        <v-textarea v-model="newsForm.noiDung" label="Nội dung bài viết (hỗ trợ HTML)" variant="outlined" rows="5" />
                    </v-col>
                    <v-col cols="12">
                        <v-switch v-model="newsForm.hienThi" label="Hiển thị công khai trên trang Tin tức" color="success" hide-details />
                    </v-col>
                </v-row>
                <div class="d-flex justify-end ga-2 mt-4">
                    <v-btn class="admin-btn-secondary text-none" @click="newsDialog = false">Hủy</v-btn>
                    <v-btn class="add-btn-primary text-none" :loading="newsSaving" @click="saveNews">Lưu bài viết</v-btn>
                </div>
            </v-card>
        </v-dialog>

        <!-- Dialog Banner -->
        <v-dialog v-model="bannerDialog" max-width="580">
            <v-card class="pa-6">
                <h3 class="text-h6 font-weight-bold mb-4">{{ editingBannerId ? 'Chỉnh sửa Banner' : 'Thêm Banner Trang chủ' }}</h3>
                <v-row dense>
                    <v-col cols="12">
                        <v-text-field v-model="bannerForm.tieuDe" label="Tiêu đề Banner *" variant="outlined" />
                    </v-col>
                    <v-col cols="12" sm="6">
                        <v-text-field v-model="bannerForm.nhanTag" label="Nhãn / Tag (VD: BST MỚI)" variant="outlined" />
                    </v-col>
                    <v-col cols="12" sm="6">
                        <v-text-field v-model.number="bannerForm.thuTu" type="number" label="Thứ tự hiển thị" variant="outlined" />
                    </v-col>
                    <v-col cols="12">
                        <v-text-field v-model="bannerForm.moTaNgan" label="Mô tả ngắn" variant="outlined" />
                    </v-col>
                    <v-col cols="12">
                        <v-text-field v-model="bannerForm.hinhAnh" label="URL hình ảnh Banner" variant="outlined" />
                    </v-col>
                    <v-col cols="12">
                        <v-text-field
                            v-model="bannerForm.duongDanDich"
                            label="Đường dẫn khi bấm (VD: /shoes, /vouchers)"
                            variant="outlined"
                        />
                    </v-col>
                    <v-col cols="12">
                        <v-switch v-model="bannerForm.hienThi" label="Hiển thị trên Trang chủ" color="success" hide-details />
                    </v-col>
                </v-row>
                <div class="d-flex justify-end ga-2 mt-4">
                    <v-btn class="admin-btn-secondary text-none" @click="bannerDialog = false">Hủy</v-btn>
                    <v-btn class="add-btn-primary text-none" :loading="bannerSaving" @click="saveBanner">Lưu Banner</v-btn>
                </div>
            </v-card>
        </v-dialog>
    </v-container>
</template>
