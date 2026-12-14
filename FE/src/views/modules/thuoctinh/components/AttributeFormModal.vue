<script setup>
import { computed } from 'vue';
import { DeviceFloppyIcon } from 'vue-tabler-icons';

const props = defineProps({
    show: Boolean,
    isEditMode: Boolean,
    title: String,
    selectedTab: String,
    form: Object,
    activator: Object
});

const emit = defineEmits(['update:show', 'update:form', 'save']);

import { getColorHexByName, getColorNameByHex } from '@/utils/colorDictionary';
import { getNameRules } from '@/utils/validators';

const nameRules = computed(() => {
    if (props.selectedTab === 'sizes') {
        return [
            (v) => !!v || 'Vui lòng nhập kích thước',
            (v) => /^[0-9]+$/.test(v) || 'Kích thước phải là số nguyên',
            (v) => (Number(v) > 0 && Number(v) < 100) || 'Kích thước phải từ 1 đến 99'
        ];
    }
    return getNameRules(props.title);
});

const closeModal = () => emit('update:show', false);
const handleSave = () => emit('save');
const updateFormField = (field, value) => {
    const updatedForm = { ...props.form, [field]: value };

    // Tự động đồng bộ tên màu và mã hex khi quản lý màu sắc.
    if (props.selectedTab === 'colors') {
        if (field === 'ten') {
            const hex = getColorHexByName(value);
            if (hex) {
                updatedForm.maMauHex = hex;
            }
        } else if (field === 'maMauHex') {
            const name = getColorNameByHex(value);
            if (name && (!props.form.ten || getColorHexByName(props.form.ten))) {
                updatedForm.ten = name;
            }
        }
    }

    // Kích thước có 2 trường tên và giá trị số; nhập ô nào cũng đồng bộ về cùng một số.
    if (props.selectedTab === 'sizes' && (field === 'ten' || field === 'giaTriKichThuoc')) {
        const numericSize = String(value || '')
            .replace(/[^0-9]/g, '')
            .slice(0, 3);
        updatedForm.ten = numericSize;
        updatedForm.giaTriKichThuoc = numericSize;
    }

    emit('update:form', updatedForm);
};

const submitButtonText = computed(() => (props.isEditMode ? 'Cập nhật' : 'Thêm'));
const headerTitle = computed(() => (props.isEditMode ? 'Cập nhật' : 'Thêm mới') + ' ' + props.title.toLowerCase());
</script>

<template>
    <v-dialog :model-value="show" @update:model-value="emit('update:show', $event)" max-width="500" persistent>
        <v-card class="attribute-popover-card rounded-xl border-0 elevation-12 overflow-hidden">
            <div class="px-6 py-4 border-b bg-slate-50-80 d-flex align-center justify-space-between">
                <h3 class="text-subtitle-1 font-weight-bold text-slate-900 mb-0">
                    {{ headerTitle }}
                </h3>
            </div>

            <v-card-text class="pa-6">
                <v-form v-if="form" @submit.prevent="handleSave">
                    <v-row dense>
                        <v-col cols="12">
                            <div class="form-group mb-4">
                                <label for="attr-form-code" class="popover-label"
                                    >Mã {{ title }} <span class="text-lowercase text-slate-400">(Tự động)</span></label
                                >
                                <v-text-field
                                    id="attr-form-code"
                                    :model-value="form.ma"
                                    readonly
                                    placeholder="Hệ thống tự tạo..."
                                    variant="outlined"
                                    density="compact"
                                    hide-details
                                    maxlength="50"
                                    class="modern-input bg-slate-50"
                                ></v-text-field>
                            </div>

                            <div class="form-group mb-4">
                                <label for="attr-form-name" class="popover-label">Tên {{ title }}</label>
                                <v-text-field
                                    id="attr-form-name"
                                    :model-value="form.ten"
                                    @update:model-value="
                                        updateFormField(
                                            'ten',
                                            selectedTab === 'sizes'
                                                ? String($event || '')
                                                      .replace(/[^0-9]/g, '')
                                                      .slice(0, 3)
                                                : $event
                                        )
                                    "
                                    placeholder="Nhập tên..."
                                    :rules="nameRules"
                                    variant="outlined"
                                    density="compact"
                                    hide-details="auto"
                                    autofocus
                                    maxlength="255"
                                    counter="255"
                                    class="modern-input"
                                    type="text"
                                ></v-text-field>
                            </div>

                            <!-- Color Specific -->
                            <div v-if="selectedTab === 'colors'" class="form-group mb-4">
                                <label for="attr-form-hex" class="popover-label">Mã màu (Hex)</label>
                                <div class="d-flex align-center ga-2">
                                    <v-text-field
                                        id="attr-form-hex"
                                        :model-value="form.maMauHex"
                                        @update:model-value="updateFormField('maMauHex', $event)"
                                        variant="outlined"
                                        density="compact"
                                        hide-details="auto"
                                        class="modern-input flex-grow-1"
                                        maxlength="7"
                                        counter="7"
                                        placeholder="#000000"
                                    ></v-text-field>
                                    <div class="color-preview-wrapper elevation-1">
                                        <input
                                            type="color"
                                            aria-label="Chọn mã màu"
                                            :value="form.maMauHex"
                                            @input="updateFormField('maMauHex', $event.target.value)"
                                            class="color-picker-input-hidden"
                                        />
                                        <div class="color-preview-circle" :style="{ backgroundColor: form.maMauHex }"></div>
                                    </div>
                                </div>
                            </div>

                            <!-- Size Specific -->
                            <div v-if="selectedTab === 'sizes'" class="form-group mb-4">
                                <label for="attr-form-size-val" class="popover-label">Giá trị (Số)</label>
                                <v-text-field
                                    id="attr-form-size-val"
                                    :model-value="form.giaTriKichThuoc"
                                    @update:model-value="
                                        updateFormField(
                                            'giaTriKichThuoc',
                                            String($event || '')
                                                .replace(/[^0-9]/g, '')
                                                .slice(0, 3)
                                        )
                                    "
                                    type="number"
                                    placeholder="Ví dụ: 42"
                                    variant="outlined"
                                    density="compact"
                                    hide-details="auto"
                                    min="1"
                                    max="99"
                                    maxlength="3"
                                    class="modern-input"
                                ></v-text-field>
                            </div>

                            <div class="form-group">
                                <label for="attr-form-desc" class="popover-label">Mô tả</label>
                                <v-textarea
                                    id="attr-form-desc"
                                    :model-value="form.moTa"
                                    @update:model-value="updateFormField('moTa', $event)"
                                    placeholder="Nhập mô tả thêm..."
                                    variant="outlined"
                                    rows="2"
                                    density="compact"
                                    class="modern-input"
                                    maxlength="255"
                                    counter="255"
                                    hide-details="auto"
                                ></v-textarea>
                            </div>
                        </v-col>
                    </v-row>
                </v-form>
            </v-card-text>

            <div class="px-6 py-4 bg-slate-50 border-t d-flex justify-end ga-2">
                <v-btn variant="text" color="slate-600" class="text-none px-4" @click="closeModal"> Hủy </v-btn>
                <v-btn color="primary" variant="flat" class="text-none px-6 elevation-1" @click="handleSave" :disabled="!form?.ten">
                    <template #prepend>
                        <DeviceFloppyIcon size="16" />
                    </template>
                    {{ submitButtonText }}
                </v-btn>
            </div>
        </v-card>
    </v-dialog>
</template>

<style scoped>
.attribute-popover-card {
    box-shadow:
        0 20px 25px -5px rgba(0, 0, 0, 0.1),
        0 10px 10px -5px rgba(0, 0, 0, 0.04) !important;
}

.popover-label {
    font-size: 12px;
    font-weight: 600;
    color: #64748b;
    margin-bottom: 6px;
    display: block;
    padding-left: 4px;
}

.gap-2 {
    gap: 8px;
}

:deep(.modern-input .v-field) {
    border-radius: 10px !important;
    background-color: #ffffff !important;
}

:deep(.modern-input .v-field__input),
:deep(.modern-input input),
:deep(.modern-input textarea),
:deep(.modern-input input::placeholder),
:deep(.modern-input textarea::placeholder),
:deep(.modern-input) {
    font-size: 13px !important;
}

:deep(.v-field__outline) {
    --v-field-border-opacity: 0.15 !important;
}

:deep(.v-field--focused .v-field__outline) {
    --v-field-border-opacity: 1 !important;
    --v-field-border-width: 1px !important;
}

.color-preview-wrapper {
    position: relative;
    width: 40px;
    height: 40px;
    border-radius: 10px;
    overflow: hidden;
    border: 1px solid #e2e8f0;
    cursor: pointer;
}

.color-picker-input-hidden {
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    opacity: 0;
    cursor: pointer;
    z-index: 2;
}

.color-preview-circle {
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    z-index: 1;
}

:deep(.v-btn) {
    border-radius: 8px !important;
    font-weight: 600;
}
</style>
