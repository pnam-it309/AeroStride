<script setup>
import { ref, shallowRef } from 'vue';
import { useUIStore } from '@/stores/ui';
import { storeToRefs } from 'pinia';

// Menu & Header Components
import sidebarItems from './vertical-sidebar/sidebarItem';
import NavGroup from './vertical-sidebar/NavGroup/index.vue';
import NavItem from './vertical-sidebar/NavItem/index.vue';
import NavCollapse from './vertical-sidebar/NavCollapse/index.vue';
import Logo from './logo/Logo.vue';
import NotificationDD from './vertical-header/NotificationDD.vue';
import ProfileDD from './vertical-header/ProfileDD.vue';
import GiaoCaModal from '@/components/common/GiaoCaModal.vue';
import { dichVuGiaoCa } from '@/services/admin/dichVuGiaoCa';
import { Menu2Icon, MessagesIcon } from 'vue-tabler-icons';
import { useNotificationStore } from '@/stores/notificationStore';
import { computed, onMounted, onUnmounted, watch, nextTick } from 'vue';
import { useRouter } from 'vue-router';
import { dichVuXacThuc } from '@/services/auth/dichVuXacThuc';
import { isRoleAdmin, isRoleStaff, isRoleCustomer } from '@/constants/appConstants';
import { PATH } from '@/router/routePaths';
import { useI18n } from '@/i18n';

const { locale, t, setLocale } = useI18n();

const router = useRouter();
const uiStore = useUIStore();
const notificationStore = useNotificationStore();
const { sidebarCollapsed, breadcrumbs } = storeToRefs(uiStore);
const { unreadChatCount } = storeToRefs(notificationStore);
const { toggleSidebar } = uiStore;

// Quick Command Palette (Ctrl + K)
const showCommandPalette = ref(false);
const commandQuery = ref('');
const commandActiveIndex = ref(0);
const commandInputRef = ref(null);

const normalizeSearch = (str) =>
    String(str || '')
        .normalize('NFD')
        .replace(/[\u0300-\u036f]/g, '')
        .replace(/đ/g, 'd')
        .replace(/Đ/g, 'D')
        .toLowerCase()
        .trim();

const flatQuickRoutes = computed(() => {
    const result = [];
    for (const item of sidebarMenu.value) {
        if (item.children && item.children.length > 0) {
            for (const child of item.children) {
                if (child.to) {
                    result.push({
                        title: child.title,
                        group: item.title,
                        to: child.to,
                        icon: child.icon
                    });
                }
            }
        } else if (item.to) {
            result.push({
                title: item.title,
                group: t('header.quickNavigation'),
                to: item.to,
                icon: item.icon
            });
        }
    }
    return result;
});

const filteredQuickRoutes = computed(() => {
    const q = normalizeSearch(commandQuery.value);
    if (!q) return flatQuickRoutes.value;
    return flatQuickRoutes.value.filter(
        (r) => normalizeSearch(r.title).includes(q) || normalizeSearch(r.group).includes(q) || normalizeSearch(r.to).includes(q)
    );
});

watch(commandQuery, () => {
    commandActiveIndex.value = 0;
});

const openCommandPalette = async () => {
    commandQuery.value = '';
    commandActiveIndex.value = 0;
    showCommandPalette.value = true;
    await nextTick();
    commandInputRef.value?.focus?.();
};

const selectQuickRoute = (item) => {
    if (!item?.to) return;
    showCommandPalette.value = false;
    void router.push(item.to);
};

const handleCommandKeydown = (e) => {
    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        if (showCommandPalette.value) {
            showCommandPalette.value = false;
        } else {
            void openCommandPalette();
        }
        return;
    }
    if (!showCommandPalette.value) return;
    const list = filteredQuickRoutes.value;
    if (!list.length) return;
    if (e.key === 'ArrowDown') {
        e.preventDefault();
        commandActiveIndex.value = (commandActiveIndex.value + 1) % list.length;
    } else if (e.key === 'ArrowUp') {
        e.preventDefault();
        commandActiveIndex.value = (commandActiveIndex.value - 1 + list.length) % list.length;
    } else if (e.key === 'Enter') {
        e.preventDefault();
        selectQuickRoute(list[commandActiveIndex.value]);
    }
};

// Giao Ca
const showGiaoCaModal = ref(false);
const giaoCaMode = ref('open');
const currentShift = ref(null);

const handleGiaoCaClick = async () => {
    try {
        const res = await dichVuGiaoCa.getCaHienTai();
        const data = res?.data || res;
        if (data && data.id) {
            currentShift.value = data;
            giaoCaMode.value = 'close';
        } else {
            currentShift.value = null;
            giaoCaMode.value = 'open';
        }
    } catch (e) {
        currentShift.value = null;
        giaoCaMode.value = 'open';
    } finally {
        showGiaoCaModal.value = true;
    }
};

const checkRoleMatch = (itemRoles, userRole) => {
    if (!itemRoles || itemRoles.length === 0) return true;
    if (!userRole) return false;
    return itemRoles.some((r) => {
        if (r === userRole) return true;
        if (isRoleAdmin(r) && isRoleAdmin(userRole)) return true;
        if (isRoleStaff(r) && isRoleStaff(userRole)) return true;
        if (isRoleCustomer(r) && isRoleCustomer(userRole)) return true;
        return false;
    });
};

const sidebarMenu = computed(() => {
    const userRole = dichVuXacThuc.layUserHienTai()?.role;

    return sidebarItems
        .filter((item) => checkRoleMatch(item.roles, userRole))
        .map((item) => {
            const resolvedTitle = item.titleKey ? t(item.titleKey) : item.title;
            let filteredItem = { ...item, title: resolvedTitle };

            if (filteredItem.children) {
                filteredItem.children = filteredItem.children
                    .filter((child) => checkRoleMatch(child.roles, userRole))
                    .map((child) => ({ ...child, title: child.titleKey ? t(child.titleKey) : child.title }));
            }

            if (filteredItem.titleKey === 'sidebar.chat' && unreadChatCount.value > 0) {
                return {
                    ...filteredItem,
                    chip: unreadChatCount.value.toString(),
                    chipColor: 'error',
                    chipVariant: 'flat'
                };
            }
            return filteredItem;
        });
});

onMounted(() => {
    notificationStore.init();
    window.addEventListener('keydown', handleCommandKeydown);
});

onUnmounted(() => {
    window.removeEventListener('keydown', handleCommandKeydown);
});
</script>

<template>
    <!-- BIẾN SIDEBAR THÀNH CHẾ ĐỘ RAIL (MINI) KHI TẮT -->
    <v-navigation-drawer
        left
        :rail="sidebarCollapsed"
        permanent
        app
        class="leftSidebar bg-containerBg"
        elevation="0"
        :width="300"
        rail-width="68"
        style="
            overflow: hidden !important;
            margin: 0;
            height: 100vh !important;
            border-radius: 0 !important;
            border-right: 1px solid rgba(0, 0, 0, 0.08) !important;
        "
    >
        <div class="sidebar-logo-wrap d-flex justify-center border-b" v-if="!sidebarCollapsed">
            <Logo />
        </div>
        <div class="sidebar-logo-wrap d-flex justify-center border-b" v-else style="min-height: 64px; padding: 16px 0">
            <img src="@/assets/images/logos/logo.jpg" alt="logo" style="width: 44px; height: 44px; object-fit: contain" />
        </div>

        <perfect-scrollbar class="scrollnavbar bg-containerBg" :style="{ height: 'calc(100vh - 136px)' }">
            <v-list class="py-4 px-2 bg-containerBg">
                <template v-for="(item, i) in sidebarMenu" :key="item.title || i">
                    <NavGroup :item="item" v-if="item.header && !sidebarCollapsed" :key="item.title" />
                    <NavCollapse :item="item" v-else-if="item.children" :key="item.title || i" :hide-title="sidebarCollapsed" />
                    <NavItem :item="item" v-else :key="item.title || i" class="leftPadding" :hide-title="sidebarCollapsed" />
                </template>
            </v-list>
        </perfect-scrollbar>
    </v-navigation-drawer>

    <!-- HEADER: TỰ ĐỘNG CĂN THEO SIDEBAR VÀ NỘI DUNG -->
    <v-app-bar
        flat
        color="white"
        height="64"
        app
        class="px-sm-4 px-3"
        style="box-shadow: none !important; border-bottom: 1px solid rgba(0, 0, 0, 0.08) !important; background: white !important"
    >
        <div class="maxWidth mx-auto w-100 d-flex align-center px-1 py-0" style="height: 56px">
            <div class="d-flex align-center justify-space-between w-100">
                <div class="d-flex align-center">
                    <v-btn class="mr-3 header-toggle-btn" @click="toggleSidebar" icon variant="text" color="slate-600">
                        <Menu2Icon size="22" stroke-width="2" />
                    </v-btn>

                    <v-breadcrumbs v-if="breadcrumbs.length" :items="breadcrumbs" class="pa-0 breadcrumbs-header">
                        <template v-slot:divider>
                            <v-icon size="small" color="grey-lighten-1">mdi-chevron-right</v-icon>
                        </template>
                    </v-breadcrumbs>
                </div>
                <div class="d-flex align-center ga-1">
                    <!-- Global Quick Command Palette Trigger (Ctrl+K) -->
                    <v-btn
                        variant="outlined"
                        size="small"
                        class="quick-search-trigger d-none d-md-inline-flex text-none mr-2"
                        color="slate-500"
                        @click="openCommandPalette"
                    >
                        <v-icon size="16" class="mr-2">mdi-magnify</v-icon>
                        <span class="text-caption font-weight-medium mr-4">{{ t('header.quickSearch') }}</span>
                        <kbd class="kbd-hint">Ctrl K</kbd>
                    </v-btn>

                    <!-- Language Switcher (Pure VI / Pure EN) -->
                    <v-menu location="bottom end">
                        <template v-slot:activator="{ props }">
                            <v-btn
                                variant="outlined"
                                size="small"
                                v-bind="props"
                                class="lang-switch-btn text-none mr-1"
                                color="slate-600"
                                :aria-label="t('language.label')"
                            >
                                <v-icon size="16" class="mr-1">mdi-translate</v-icon>
                                <span class="text-caption font-weight-bold">{{
                                    locale === 'en' ? t('language.shortEn') : t('language.shortVi')
                                }}</span>
                            </v-btn>
                        </template>
                        <v-list density="compact" rounded="lg" class="border py-1" min-width="150">
                            <v-list-item :active="locale === 'vi'" color="primary" @click="setLocale('vi')">
                                <v-list-item-title class="text-body-2 font-weight-medium">{{ t('language.vi') }}</v-list-item-title>
                            </v-list-item>
                            <v-list-item :active="locale === 'en'" color="primary" @click="setLocale('en')">
                                <v-list-item-title class="text-body-2 font-weight-medium">{{ t('language.en') }}</v-list-item-title>
                            </v-list-item>
                        </v-list>
                    </v-menu>

                    <!-- Quick Storefront Preview -->
                    <v-btn icon variant="text" class="custom-hover-primary text-muted" href="/" target="_blank" rel="noopener noreferrer">
                        <v-icon size="20">mdi-storefront-outline</v-icon>
                        <v-tooltip activator="parent" location="bottom">{{ t('header.viewStorefront') }}</v-tooltip>
                    </v-btn>

                    <!-- Quick Shift Handover -->
                    <v-btn icon variant="text" class="custom-hover-primary text-muted" @click="handleGiaoCaClick">
                        <v-icon size="20">mdi-clock-check-outline</v-icon>
                        <v-tooltip activator="parent" location="bottom">{{ t('header.shiftHandover') }}</v-tooltip>
                    </v-btn>

                    <!-- Unread Chat Messages -->
                    <v-btn icon variant="text" class="custom-hover-primary text-muted" :to="PATH.QUAN_LY_CHAT">
                        <v-badge :content="unreadChatCount" :model-value="unreadChatCount > 0" color="error" offset-x="-5" offset-y="-3">
                            <MessagesIcon stroke-width="1.8" size="21" />
                        </v-badge>
                        <v-tooltip activator="parent" location="bottom">{{ t('header.messages') }}</v-tooltip>
                    </v-btn>

                    <!-- Notifications Dropdown -->
                    <NotificationDD />

                    <ProfileDD />
                </div>
            </div>
        </div>
    </v-app-bar>

    <!-- Command Palette Dialog (Ctrl+K) -->
    <v-dialog v-model="showCommandPalette" max-width="540" content-class="command-palette-dialog">
        <v-card class="rounded-xl overflow-hidden elevation-12">
            <div class="pa-3 border-b d-flex align-center">
                <v-icon color="primary" class="mr-2 ml-1">mdi-magnify</v-icon>
                <label for="admin-command-palette-input" class="d-none">{{ t('header.quickSearch') }}</label>
                <input
                    id="admin-command-palette-input"
                    ref="commandInputRef"
                    v-model="commandQuery"
                    type="text"
                    class="command-search-input flex-grow-1"
                    :placeholder="t('header.quickSearchPlaceholder')"
                />
                <kbd class="kbd-hint ml-2">ESC</kbd>
            </div>
            <v-list density="comfortable" class="py-2" style="max-height: 360px; overflow-y: auto">
                <template v-if="filteredQuickRoutes.length > 0">
                    <v-list-item
                        v-for="(item, idx) in filteredQuickRoutes"
                        :key="item.to"
                        :active="idx === commandActiveIndex"
                        color="primary"
                        class="mx-2 rounded-lg"
                        @click="selectQuickRoute(item)"
                        @mouseenter="commandActiveIndex = idx"
                    >
                        <template #prepend>
                            <component :is="item.icon" size="18" class="mr-3 text-medium-emphasis" />
                        </template>
                        <v-list-item-title class="text-body-2 font-weight-bold">{{ item.title }}</v-list-item-title>
                        <v-list-item-subtitle class="text-caption">{{ item.group }}</v-list-item-subtitle>
                        <template #append>
                            <v-icon size="16" color="grey">mdi-keyboard-return</v-icon>
                        </template>
                    </v-list-item>
                </template>
                <div v-else class="pa-8 text-center text-medium-emphasis text-body-2">
                    {{ t('header.quickSearchEmpty') }}
                </div>
            </v-list>
        </v-card>
    </v-dialog>

    <GiaoCaModal v-model="showGiaoCaModal" :mode="giaoCaMode" :current-shift="currentShift" />
</template>

<style scoped>
/* TRIỆT TIÊU THANH CUỘN THỨ 2 CỦA VUETIFY */
:deep(.v-navigation-drawer__content) {
    overflow: hidden !important;
}

:deep(.v-navigation-drawer) {
    overflow: hidden !important;
}

.header-toggle-btn {
    transition:
        transform 0.25s cubic-bezier(0.4, 0, 0.2, 1),
        color 0.25s cubic-bezier(0.4, 0, 0.2, 1) !important;
}

.header-toggle-btn:hover {
    color: #475569 !important;
    background: transparent !important;
}

.header-toggle-btn :deep(.v-btn__overlay),
.header-toggle-btn :deep(.v-btn__underlay),
.header-toggle-btn :deep(.v-ripple__container) {
    display: none !important;
}

.header-toggle-btn:focus,
.header-toggle-btn:active,
.header-toggle-btn:focus-visible {
    background: transparent !important;
    background-color: transparent !important;
    box-shadow: none !important;
    outline: none !important;
}

.sidebar-logo-wrap {
    padding: 12px 8px;
    min-height: 128px;
    align-items: center;
}

/* HIỆU ỨNG DI CHUỘT VÀ ĐÓNG MỞ CAO CẤP */
:deep(.v-list-item) {
    transition:
        background-color 0.3s cubic-bezier(0.4, 0, 0.2, 1),
        transform 0.3s cubic-bezier(0.4, 0, 0.2, 1),
        color 0.3s cubic-bezier(0.4, 0, 0.2, 1) !important;
    position: relative;
    overflow: hidden;
    margin-bottom: 4px !important;
}

/* Hiệu ứng hover cho menu item */
:deep(.v-list-item:hover) {
    background: rgba(var(--v-theme-primary), 0.08) !important;
}

/* Thêm vạch accent bên trái khi hover */
:deep(.v-list-item::before) {
    content: '';
    position: absolute;
    left: 0;
    top: 50%;
    transform: translateY(-50%);
    width: 0;
    height: 60%;
    background: rgb(var(--v-theme-primary));
    border-top-right-radius: 4px;
    border-bottom-right-radius: 4px;
    transition: width 0.3s ease;
}

:deep(.v-list-item:hover::before) {
    width: 4px;
}

/* Icon rotation khi mở/đóng sub-menu */
:deep(.v-list-group--active > .v-list-item .v-list-item__append i) {
    transform: rotate(180deg);
}

/* Hiệu ứng mượt cho sub-menu (Accordion) */
:deep(.v-list-group__items) {
    transition:
        height 0.4s cubic-bezier(0.4, 0, 0.2, 1),
        opacity 0.4s cubic-bezier(0.4, 0, 0.2, 1) !important;
    overflow: hidden;
    background: transparent;
    border-radius: 12px;
    margin: 4px 8px !important;
}

/* Active state highlight: Light blue background with black text/icon */
:deep(.v-list-item--active) {
    background: rgba(var(--v-theme-primary), 0.1) !important;
    color: rgb(var(--v-theme-primary)) !important;
    box-shadow: none !important;
}

:deep(.icon-box) {
    color: #475569 !important; /* Default slate icon */
}

:deep(.v-list-item--active .icon-box) {
    color: #000000 !important; /* Black icon on active */
}

:deep(.v-list-item--active .v-list-item-title) {
    color: #000000 !important; /* Black text on active */
    font-weight: 700 !important;
}

/* Animation cho text menu khi rail đổi trạng thái */
:deep(.v-list-item-title) {
    transition: opacity 0.3s ease;
}
/* Breadcrumbs in Header */
:deep(.breadcrumbs-header) {
    font-size: 14px;
    font-weight: 700;
}

:deep(.breadcrumbs-header .v-breadcrumbs-item) {
    padding: 0;
    color: #475569 !important; /* Slate 600 */
    opacity: 1 !important;
}

:deep(.breadcrumbs-header .v-breadcrumbs-item--disabled) {
    opacity: 1 !important;
    color: #0f172a !important; /* Slate 900 for current page */
}

:deep(.breadcrumbs-header .v-breadcrumbs-divider) {
    padding: 0 4px;
    color: #94a3b8;
}

.quick-search-trigger {
    border-color: #e2e8f0 !important;
    background: #f8fafc !important;
    color: #475569 !important;
    border-radius: 10px !important;
    height: 36px !important;
    padding: 0 10px !important;
}

.quick-search-trigger:hover {
    border-color: #cbd5e1 !important;
    background: #f1f5f9 !important;
}

.kbd-hint {
    font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
    font-size: 11px;
    font-weight: 700;
    padding: 2px 6px;
    border-radius: 6px;
    background: #ffffff;
    border: 1px solid #cbd5e1;
    color: #64748b;
}

.command-search-input {
    border: none;
    outline: none;
    font-size: 14px;
    color: #0f172a;
    background: transparent;
    padding: 6px 4px;
}
</style>
