<script setup>
import { ref, onMounted } from 'vue';
import api from '@/services/apiService';
import { useToastStore } from '@/stores/toastStore';
import { AdminBreadcrumbs } from '@/components/common';

const toastStore = useToastStore();
const activeTab = ref('news');
const loading = ref(false);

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
    <div class="pa-2">
        <AdminBreadcrumbs
            title="Quản lý Nội dung CMS (Tin tức & Banner)"
            :items="[{ title: 'Trang chủ', to: '/admin/thong-ke' }, { title: 'CMS Tin tức & Banner', disabled: true }]"
        />

        <v-card class="rounded-xl elevation-2 pa-5 mt-4">
            <div class="d-flex flex-wrap align-center justify-space-between ga-3 mb-4">
                <v-tabs v-model="activeTab" color="primary">
                    <v-tab value="news" class="text-none font-weight-bold">
                        <v-icon start>mdi-newspaper-variant-outline</v-icon>
                        Bài viết Tin tức ({{ newsList.length }})
                    </v-tab>
                    <v-tab value="banners" class="text-none font-weight-bold">
                        <v-icon start>mdi-image-multiple-outline</v-icon>
                        Banner Trang chủ ({{ bannerList.length }})
                    </v-tab>
                </v-tabs>

                <v-btn
                    color="primary"
                    variant="flat"
                    class="text-none font-weight-bold"
                    prepend-icon="mdi-plus"
                    @click="activeTab === 'news' ? openCreateNews() : openCreateBanner()"
                >
                    {{ activeTab === 'news' ? 'Đăng bài viết mới' : 'Thêm banner mới' }}
                </v-btn>
            </div>

            <v-progress-linear v-if="loading" indeterminate color="primary" class="mb-2" />

            <!-- Tab 1: Tin tức -->
            <v-table v-if="activeTab === 'news'" density="comfortable">
                <thead>
                    <tr>
                        <th scope="col">Tiêu đề bài viết</th>
                        <th scope="col">Danh mục</th>
                        <th scope="col">Tác giả / Ngày</th>
                        <th scope="col">Hiển thị</th>
                        <th scope="col" class="text-right">Thao tác</th>
                    </tr>
                </thead>
                <tbody>
                    <tr v-if="!loading && newsList.length === 0">
                        <td colspan="5" class="text-center py-8 text-medium-emphasis">Chưa có bài viết nào.</td>
                    </tr>
                    <tr v-for="item in newsList" :key="item.id">
                        <td style="max-width: 380px">
                            <div class="font-weight-bold text-body-2">{{ item.tieuDe }}</div>
                            <div class="text-caption text-medium-emphasis text-truncate">{{ item.tomTat }}</div>
                        </td>
                        <td>
                            <v-chip size="x-small" color="primary" variant="tonal" class="font-weight-bold">{{ item.danhMuc }}</v-chip>
                        </td>
                        <td class="text-caption">
                            <div>{{ item.tacGia }}</div>
                            <div class="text-medium-emphasis">{{ item.ngayDang }}</div>
                        </td>
                        <td>
                            <v-chip size="x-small" :color="item.hienThi ? 'success' : 'default'" variant="flat">
                                {{ item.hienThi ? 'Đang hiển thị' : 'Đã ẩn' }}
                            </v-chip>
                        </td>
                        <td class="text-right">
                            <v-btn icon="mdi-pencil-outline" size="x-small" variant="text" color="primary" @click="openEditNews(item)" />
                            <v-btn icon="mdi-delete-outline" size="x-small" variant="text" color="error" @click="deleteNews(item)" />
                        </td>
                    </tr>
                </tbody>
            </v-table>

            <!-- Tab 2: Banner -->
            <v-table v-else density="comfortable">
                <thead>
                    <tr>
                        <th scope="col">Thứ tự</th>
                        <th scope="col">Tiêu đề & Nhãn</th>
                        <th scope="col">Link đích</th>
                        <th scope="col">Trạng thái</th>
                        <th scope="col" class="text-right">Thao tác</th>
                    </tr>
                </thead>
                <tbody>
                    <tr v-if="!loading && bannerList.length === 0">
                        <td colspan="5" class="text-center py-8 text-medium-emphasis">
                            Chưa có banner CMS nào. Hãy bấm "Thêm banner mới" để hiển thị ngay trên trang chủ.
                        </td>
                    </tr>
                    <tr v-for="b in bannerList" :key="b.id">
                        <td class="font-weight-bold">#{{ b.thuTu }}</td>
                        <td>
                            <div class="font-weight-bold text-body-2">{{ b.tieuDe }}</div>
                            <div class="text-caption text-medium-emphasis">{{ b.nhanTag }} — {{ b.moTaNgan }}</div>
                        </td>
                        <td class="text-caption text-primary">{{ b.duongDanDich }}</td>
                        <td>
                            <v-chip size="x-small" :color="b.hienThi ? 'success' : 'default'" variant="flat">
                                {{ b.hienThi ? 'Hiển thị' : 'Ẩn' }}
                            </v-chip>
                        </td>
                        <td class="text-right">
                            <v-btn icon="mdi-pencil-outline" size="x-small" variant="text" color="primary" @click="openEditBanner(b)" />
                            <v-btn icon="mdi-delete-outline" size="x-small" variant="text" color="error" @click="deleteBanner(b)" />
                        </td>
                    </tr>
                </tbody>
            </v-table>
        </v-card>

        <!-- Dialog News -->
        <v-dialog v-model="newsDialog" max-width="640">
            <v-card class="rounded-xl pa-6">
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
                    <v-btn variant="text" class="text-none" @click="newsDialog = false">Hủy</v-btn>
                    <v-btn color="primary" variant="flat" class="text-none" :loading="newsSaving" @click="saveNews">Lưu bài viết</v-btn>
                </div>
            </v-card>
        </v-dialog>

        <!-- Dialog Banner -->
        <v-dialog v-model="bannerDialog" max-width="580">
            <v-card class="rounded-xl pa-6">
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
                        <v-text-field v-model="bannerForm.duongDanDich" label="Đường dẫn khi bấm (VD: /shoes, /vouchers)" variant="outlined" />
                    </v-col>
                    <v-col cols="12">
                        <v-switch v-model="bannerForm.hienThi" label="Hiển thị trên Trang chủ" color="success" hide-details />
                    </v-col>
                </v-row>
                <div class="d-flex justify-end ga-2 mt-4">
                    <v-btn variant="text" class="text-none" @click="bannerDialog = false">Hủy</v-btn>
                    <v-btn color="primary" variant="flat" class="text-none" :loading="bannerSaving" @click="saveBanner">Lưu Banner</v-btn>
                </div>
            </v-card>
        </v-dialog>
    </div>
</template>
