<script setup>
import { ref, onMounted } from 'vue';
import { dichVuFile } from '@/services/core/dichVuFile';
import { useToastStore } from '@/stores/toastStore';
import { useI18n } from '@/i18n';
import AdminBreadcrumbs from '@/components/common/AdminBreadcrumbs.vue';
import AdminConfirm from '@/components/common/AdminConfirm.vue';

const ALLOWED_IMAGE_TYPES = ['image/png', 'image/jpeg', 'image/webp', 'image/gif'];
const ALLOWED_IMAGE_EXTENSIONS = ['png', 'jpg', 'jpeg', 'webp', 'gif'];
const MAX_FILE_SIZE_BYTES = 10 * 1024 * 1024;

const toastStore = useToastStore();
const { t } = useI18n();

const loading = ref(false);
const deleting = ref(false);
const dragging = ref(false);
const files = ref([]);
const selectedFile = ref(null);
const uploadDialog = ref(false);
const previewDialog = ref(false);
const deleteDialog = ref(false);
const pendingDeleteFile = ref(null);

const pagination = ref({
    page: 1,
    itemsPerPage: 12,
    total: 0
});

const validateImageFile = (file) => {
    if (!file) return false;
    const ext = String(file.name || '').split('.').pop().toLowerCase();
    const validType = ALLOWED_IMAGE_TYPES.includes(file.type) || ALLOWED_IMAGE_EXTENSIONS.includes(ext);
    if (!validType) {
        toastStore.showToast(t('files.invalidType'), 'warning');
        return false;
    }
    if (file.size > MAX_FILE_SIZE_BYTES) {
        toastStore.showToast(t('files.tooLarge'), 'warning');
        return false;
    }
    return true;
};

const uploadFileList = async (fileList) => {
    const validFiles = Array.from(fileList || []).filter(validateImageFile);
    if (!validFiles.length) return false;

    loading.value = true;
    try {
        for (const file of validFiles) {
            await dichVuFile.taiLenFile(file);
        }
        await loadFiles();
        toastStore.showToast(t('files.uploadSuccess'), 'success');
        return true;
    } catch (error) {
        console.error('Error uploading files:', error);
        toastStore.showToast(t('files.uploadError'), 'error');
        return false;
    } finally {
        loading.value = false;
    }
};

const loadFiles = async () => {
    loading.value = true;
    try {
        const params = {
            page: pagination.value.page,
            size: pagination.value.itemsPerPage
        };
        const response = await dichVuFile.layDanhSachFile(params);
        files.value = response.content || response;
        pagination.value.total = response.totalElements || response.length;
    } catch (error) {
        console.error('Error loading files:', error);
        toastStore.showToast(t('files.loadError'), 'error');
    } finally {
        loading.value = false;
    }
};

const handleFileUpload = async (event) => {
    const uploadedFiles = event?.target?.files;
    if (!uploadedFiles?.length) return;
    const ok = await uploadFileList(uploadedFiles);
    if (ok) {
        uploadDialog.value = false;
    }
};

const requestDeleteFile = (file) => {
    pendingDeleteFile.value = file;
    deleteDialog.value = true;
};

const confirmDeleteFile = async () => {
    if (!pendingDeleteFile.value?.id) return;
    deleting.value = true;
    const targetId = pendingDeleteFile.value.id;
    try {
        await dichVuFile.xoaFile(targetId);
        files.value = files.value.filter((file) => file.id !== targetId);
        pagination.value.total = Math.max(0, pagination.value.total - 1);
        toastStore.showToast(t('files.deleteSuccess'), 'success');
    } catch (error) {
        console.error('Error deleting file:', error);
        toastStore.showToast(t('files.deleteError'), 'error');
    } finally {
        deleting.value = false;
        deleteDialog.value = false;
        pendingDeleteFile.value = null;
    }
};

const isImageFile = (file) => {
    if (!file) return false;
    if (file.contentType && file.contentType.startsWith('image/')) return true;
    const ext = String(file.fileName || '').split('.').pop().toLowerCase();
    return ALLOWED_IMAGE_EXTENSIONS.includes(ext);
};

const previewFile = (file) => {
    selectedFile.value = file;
    previewDialog.value = true;
};

const formatFileSize = (bytes) => {
    if (!bytes) return '0 Bytes';
    const k = 1024;
    const sizes = ['Bytes', 'KB', 'MB', 'GB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return Number.parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i];
};

const getFileIcon = (fileName) => {
    if (!fileName) return 'mdi-file';
    const extension = String(fileName).split('.').pop().toLowerCase();
    const iconMap = {
        pdf: 'mdi-file-pdf',
        doc: 'mdi-file-word',
        docx: 'mdi-file-word',
        xls: 'mdi-file-excel',
        xlsx: 'mdi-file-excel',
        ppt: 'mdi-file-powerpoint',
        pptx: 'mdi-file-powerpoint',
        jpg: 'mdi-file-image',
        jpeg: 'mdi-file-image',
        png: 'mdi-file-image',
        webp: 'mdi-file-image',
        gif: 'mdi-file-image'
    };
    return iconMap[extension] || 'mdi-file';
};

const handleDragOver = (event) => {
    event.preventDefault();
    dragging.value = true;
};

const handleDragLeave = (event) => {
    event.preventDefault();
    dragging.value = false;
};

const handleDrop = async (event) => {
    event.preventDefault();
    dragging.value = false;
    const droppedFiles = event.dataTransfer?.files;
    if (!droppedFiles?.length) return;
    await uploadFileList(droppedFiles);
};

onMounted(() => {
    void loadFiles();
});
</script>

<template>
    <div class="pa-6 font-body">
        <AdminBreadcrumbs
            :items="[
                { title: t('files.breadcrumbSystem'), disabled: false, href: '#' },
                { title: t('files.breadcrumbFiles'), disabled: true }
            ]"
        />

        <div class="mb-4"></div>

        <!-- Header -->
        <div class="header-section mb-6">
            <div>
                <h1 class="text-h4 font-black text-dark mb-1">{{ t('files.title') }}</h1>
                <p class="text-subtitle-1 text-slate-500 font-weight-bold">{{ t('files.subtitle') }}</p>
            </div>
            <v-btn color="primary" size="large" class="font-weight-bold rounded-lg px-6" @click="uploadDialog = true">
                <v-icon start size="20">mdi-upload</v-icon>
                {{ t('files.uploadBtn') }}
            </v-btn>
        </div>

        <!-- Upload Area -->
        <v-card
            class="premium-card mb-6 overflow-hidden"
            :class="{ 'border-md border-primary-emphasis': dragging }"
            @dragover="handleDragOver"
            @dragleave="handleDragLeave"
            @drop="handleDrop"
        >
            <v-card-text class="text-center pa-12 bg-slate-50">
                <div class="icon-blob bg-primary-light mx-auto mb-4" style="width: 80px; height: 80px">
                    <v-icon size="40" color="primary">mdi-cloud-upload</v-icon>
                </div>
                <h3 class="text-h5 font-black text-dark mb-2">{{ t('files.dropTitle') }}</h3>
                <p class="text-body-1 text-slate-500 font-weight-bold mb-6">{{ t('files.dropSubtitle') }}</p>
                <v-btn color="primary" variant="tonal" class="font-weight-bold px-8" height="44" @click="uploadDialog = true">
                    <v-icon start size="18">mdi-folder-open</v-icon>
                    {{ t('files.browseBtn') }}
                </v-btn>
            </v-card-text>
        </v-card>

        <!-- Files Grid -->
        <v-card class="premium-card">
            <div class="card-title-bar">
                <span class="font-weight-bold text-dark text-uppercase" style="font-size: 13px; letter-spacing: 0.05em">
                    {{ t('files.listTitle') }}
                </span>
                <v-icon color="slate-400">mdi-file-multiple</v-icon>
            </div>
            <v-card-text class="pa-6">
                <v-row v-if="loading">
                    <v-col cols="12" class="text-center py-12">
                        <v-progress-circular indeterminate color="primary" size="48"></v-progress-circular>
                    </v-col>
                </v-row>

                <v-row v-else-if="files.length === 0">
                    <v-col cols="12" class="text-center py-12">
                        <v-icon size="64" color="slate-200" class="mb-4">mdi-folder-open</v-icon>
                        <h3 class="text-h5 font-black text-slate-300">{{ t('files.emptyTitle') }}</h3>
                        <p class="text-body-2 text-slate-400 font-weight-bold">{{ t('files.emptySubtitle') }}</p>
                    </v-col>
                </v-row>

                <v-row v-else>
                    <v-col v-for="file in files" :key="file.id" cols="12" sm="6" md="4" lg="3">
                        <v-card class="pa-5 text-center border rounded-xl hover-addr-card h-100 bg-white">
                            <div class="icon-blob bg-slate-50 mx-auto mb-4 overflow-hidden" style="width: 64px; height: 64px">
                                <img
                                    v-if="isImageFile(file)"
                                    :src="dichVuFile.layUrlFile(file.filePath)"
                                    :alt="file.fileName"
                                    style="width: 100%; height: 100%; object-fit: cover"
                                />
                                <v-icon v-else :icon="getFileIcon(file.fileName)" size="32" color="primary"></v-icon>
                            </div>
                            <div class="text-subtitle-1 font-black text-dark text-truncate mb-1 px-2" :title="file.fileName">
                                {{ file.fileName }}
                            </div>
                            <div class="text-caption text-slate-400 font-weight-bold mb-4">
                                {{ formatFileSize(file.fileSize) }}
                            </div>
                            <div class="d-flex justify-center action-controls">
                                <v-btn icon class="action-icon-btn" color="info" @click="previewFile(file)">
                                    <v-icon size="18">mdi-eye</v-icon>
                                </v-btn>
                                <v-btn
                                    icon
                                    class="action-icon-btn"
                                    color="success"
                                    :href="dichVuFile.layUrlFile(file.filePath)"
                                    target="_blank"
                                >
                                    <v-icon size="18">mdi-download</v-icon>
                                </v-btn>
                                <v-btn icon class="action-icon-btn" color="error" @click="requestDeleteFile(file)">
                                    <v-icon size="18">mdi-delete</v-icon>
                                </v-btn>
                            </div>
                        </v-card>
                    </v-col>
                </v-row>

                <!-- Pagination -->
                <div class="mt-8 d-flex justify-center">
                    <v-pagination
                        v-if="pagination.total > pagination.itemsPerPage"
                        v-model="pagination.page"
                        :length="Math.ceil(pagination.total / pagination.itemsPerPage)"
                        @update:model-value="loadFiles"
                        density="compact"
                        active-color="primary"
                    ></v-pagination>
                </div>
            </v-card-text>
        </v-card>

        <!-- Upload Dialog -->
        <v-dialog v-model="uploadDialog" max-width="500" transition="dialog-bottom-transition">
            <v-card class="rounded-xl pa-2">
                <v-card-title class="font-black text-dark text-h5 pa-6">{{ t('files.uploadDialogTitle') }}</v-card-title>
                <v-card-text class="pa-6 pt-0">
                    <v-file-input
                        :label="t('files.uploadInputLabel')"
                        accept="image/png,image/jpeg,image/webp,image/gif"
                        multiple
                        show-size
                        variant="outlined"
                        density="comfortable"
                        prepend-icon=""
                        prepend-inner-icon="mdi-paperclip"
                        class="rounded-lg"
                        @change="handleFileUpload"
                    ></v-file-input>
                    <div class="bg-slate-50 pa-4 rounded-lg mt-4 border">
                        <p class="text-caption text-slate-500 font-weight-bold leading-relaxed">
                            <v-icon size="14" class="mr-1">mdi-information-outline</v-icon>
                            {{ t('files.uploadHint') }}
                        </p>
                    </div>
                </v-card-text>
                <v-card-actions class="pa-6">
                    <v-spacer></v-spacer>
                    <v-btn variant="text" class="font-weight-bold px-6" @click="uploadDialog = false">{{ t('files.cancel') }}</v-btn>
                </v-card-actions>
            </v-card>
        </v-dialog>

        <!-- Preview Dialog -->
        <v-dialog v-model="previewDialog" max-width="600" transition="dialog-bottom-transition">
            <v-card v-if="selectedFile" class="rounded-xl pa-2">
                <v-card-title class="d-flex justify-space-between align-center pa-6">
                    <span class="font-black text-dark">{{ selectedFile.fileName }}</span>
                    <v-btn icon="mdi-close" variant="text" @click="previewDialog = false"></v-btn>
                </v-card-title>
                <v-card-text class="pa-8 text-center pt-0">
                    <div
                        v-if="isImageFile(selectedFile)"
                        class="mx-auto mb-6 rounded-xl overflow-hidden border bg-slate-50"
                        style="max-height: 240px; width: fit-content"
                    >
                        <img
                            :src="dichVuFile.layUrlFile(selectedFile.filePath)"
                            :alt="selectedFile.fileName"
                            style="max-height: 240px; max-width: 100%; display: block; object-fit: contain"
                        />
                    </div>
                    <div v-else class="icon-blob bg-primary-light mx-auto mb-6" style="width: 120px; height: 120px">
                        <v-icon :icon="getFileIcon(selectedFile.fileName)" size="64" color="primary"></v-icon>
                    </div>
                    <p class="text-h6 font-black text-dark mb-1">{{ selectedFile.fileName }}</p>
                    <p class="text-body-1 text-slate-400 font-weight-bold mb-8">
                        {{ t('files.sizeLabel') }}: {{ formatFileSize(selectedFile.fileSize) }}
                    </p>
                    <v-btn
                        color="primary"
                        size="large"
                        block
                        class="font-weight-bold rounded-lg"
                        :href="dichVuFile.layUrlFile(selectedFile.filePath)"
                        target="_blank"
                    >
                        <v-icon start>mdi-download</v-icon>
                        {{ t('files.downloadNow') }}
                    </v-btn>
                </v-card-text>
            </v-card>
        </v-dialog>

        <AdminConfirm
            v-model:show="deleteDialog"
            :title="t('files.deleteConfirmTitle')"
            :message="t('files.deleteConfirmMessage', { name: pendingDeleteFile?.fileName || '' })"
            :confirm-text="t('files.deleteConfirmBtn')"
            :cancel-text="t('files.cancel')"
            color="error"
            :loading="deleting"
            @confirm="confirmDeleteFile"
        />
    </div>
</template>

<style scoped>
.bg-primary-light {
    background: #eff6ff;
}
</style>
