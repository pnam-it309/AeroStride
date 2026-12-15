import { describe, it, expect, vi, beforeEach } from 'vitest';
import { mount, flushPromises } from '@vue/test-utils';
import { createPinia, setActivePinia } from 'pinia';
import vuetify from '@/plugins/vuetify';
import i18n from '@/i18n';
import ChatManagement from '@/views/chat/ChatManagement.vue';
import { API_CHAT } from '@/constants/apiPaths';

const apiMocks = vi.hoisted(() => ({
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    delete: vi.fn()
}));

const toastMocks = vi.hoisted(() => ({
    success: vi.fn(),
    error: vi.fn(),
    warning: vi.fn(),
    info: vi.fn()
}));

vi.mock('@/services/apiService', () => ({
    default: apiMocks
}));

vi.mock('@/services/chatSocket', () => ({
    chatSocket: {
        connect: vi.fn(),
        disconnect: vi.fn(),
        subscribe: vi.fn(),
        send: vi.fn()
    }
}));

vi.mock('@/stores/notificationStore', () => ({
    useNotificationStore: () => ({
        unreadChatConvIds: [],
        syncUnreadConversations: vi.fn(),
        markChatRead: vi.fn(),
        markChatUnread: vi.fn(),
        incrementUnreadChat: vi.fn(),
        setUnreadChats: vi.fn()
    })
}));

vi.mock('@/stores/authStore', () => ({
    useAuthStore: () => ({
        user: { username: 'admin', hoTen: 'Quản trị viên', role: 'ADMIN' },
        isAdmin: true
    })
}));

vi.mock('@/stores/toastStore', () => ({
    useToastStore: () => toastMocks
}));

vi.mock('@/composables/useConfirmDialog', () => ({
    useConfirmDialog: () => ({
        confirmDialog: { show: false, title: '', message: '', color: 'primary', loading: false },
        openConfirm: vi.fn(),
        handleConfirm: vi.fn()
    })
}));

vi.mock('@/composables/useRefreshHandler', () => ({
    useRefreshHandler: () => ({
        isRefreshing: false,
        executeRefresh: (fn) => fn()
    })
}));

vi.mock('@/services/core/dichVuFile', () => ({
    dichVuFile: {
        upload: vi.fn()
    }
}));

vi.mock('@/components/common', () => ({
    AdminConfirm: { template: '<div />' },
    AdminBreadcrumbs: { template: '<div />' }
}));

describe('ChatManagement real customer insights (no mock/localStorage data)', () => {
    beforeEach(() => {
        vi.clearAllMocks();
        setActivePinia(createPinia());
        global.ResizeObserver = class {
            observe() {}
            unobserve() {}
            disconnect() {}
        };
        Element.prototype.scrollIntoView = vi.fn();
    });

    it('loads real customer insights & orders from BE and persists notes via API without mock data or localStorage', async () => {
        const localGetSpy = vi.spyOn(Storage.prototype, 'getItem');
        const localSetSpy = vi.spyOn(Storage.prototype, 'setItem');

        const realConversation = {
            id: 'conv-real-1',
            customerId: 'kh-real-1',
            name: 'Trần Thị Real',
            email: 'real.customer@aerostride.me',
            phone: '0912345678',
            type: 'CUSTOMER',
            status: 'ACTIVE',
            accepted: true,
            unread: 0,
            lastMsg: 'Xin chào shop',
            ngayTao: 1759309200000
        };

        const realInsights = {
            linkedCustomer: true,
            customerId: 'kh-real-1',
            email: 'real.customer@aerostride.me',
            phone: '0912345678',
            address: '21A Lê Đức Thọ, Nam Từ Liêm, Hà Nội',
            joinedAt: 1759309200000,
            note: 'Khách quen chạy marathon',
            noteUpdatedAt: 1765780000000,
            noteUpdatedBy: 'admin',
            purchaseOverview: {
                totalOrders: 3,
                totalSpend: 5200000,
                lastOrderCode: 'HD20260099',
                lastOrderTime: 1765700000000
            },
            recentOrder: {
                id: 'ord-real-99',
                code: 'HD20260099',
                status: 'HOAN_THANH',
                total: 2450000,
                time: 1765700000000
            }
        };

        apiMocks.get.mockImplementation((url) => {
            if (url === API_CHAT.CONVERSATIONS || (String(url).includes('/chat/conversations') && !String(url).includes('messages') && !String(url).includes('customer-insights'))) {
                return Promise.resolve({ data: { data: [realConversation] } });
            }
            if (url === API_CHAT.CUSTOMER_INSIGHTS('conv-real-1')) {
                return Promise.resolve({ data: { data: realInsights } });
            }
            if (url === API_CHAT.MESSAGES('conv-real-1')) {
                return Promise.resolve({ data: { data: [] } });
            }
            return Promise.resolve({ data: { data: [] } });
        });

        apiMocks.put.mockResolvedValue({
            data: {
                data: {
                    note: 'Cập nhật ghi chú mới',
                    noteUpdatedAt: 1765785000000,
                    noteUpdatedBy: 'admin'
                }
            }
        });

        const wrapper = mount(ChatManagement, {
            global: {
                plugins: [createPinia(), i18n, vuetify],
                stubs: {
                    RouterLink: true
                }
            }
        });
        await flushPromises();

        const convItem = wrapper.find('.conv-item');
        expect(convItem.exists()).toBe(true);
        await convItem.trigger('click');
        await flushPromises();

        expect(apiMocks.get).toHaveBeenCalledWith(API_CHAT.CUSTOMER_INSIGHTS('conv-real-1'));

        const infoToggle = wrapper.find('button[title="Thông tin chi tiết"]');
        expect(infoToggle.exists()).toBe(true);
        await infoToggle.trigger('click');
        await flushPromises();

        const rendered = wrapper.text();
        expect(rendered).toContain('real.customer@aerostride.me');
        expect(rendered).toContain('0912345678');
        expect(rendered).toContain('21A Lê Đức Thọ, Nam Từ Liêm, Hà Nội');
        expect(rendered).toContain('HD20260099');
        expect(rendered).toContain('Khách quen chạy marathon');

        expect(rendered).not.toContain('Bùi Thị Yến');
        expect(rendered).not.toContain('#SHO');

        for (const call of localGetSpy.mock.calls) {
            expect(call[0]).not.toBe('chat_customer_notes');
        }
        for (const call of localSetSpy.mock.calls) {
            expect(call[0]).not.toBe('chat_customer_notes');
        }

        const editNoteBtn = wrapper.findAll('.detail-panel button').find((b) => b.text().includes('Chỉnh sửa'));
        expect(editNoteBtn).toBeTruthy();
        await editNoteBtn.trigger('click');
        await flushPromises();

        const noteTextarea = wrapper.find('.detail-panel textarea');
        expect(noteTextarea.exists()).toBe(true);
        await noteTextarea.setValue('Cập nhật ghi chú mới');

        const saveNoteBtn = wrapper.findAll('.detail-panel button').find((b) => b.text().includes('Lưu'));
        expect(saveNoteBtn).toBeTruthy();
        await saveNoteBtn.trigger('click');
        await flushPromises();

        expect(apiMocks.put).toHaveBeenCalledWith(API_CHAT.CUSTOMER_NOTE('conv-real-1'), {
            note: 'Cập nhật ghi chú mới'
        });
        expect(wrapper.text()).toContain('Cập nhật ghi chú mới');

        localGetSpy.mockRestore();
        localSetSpy.mockRestore();
    });

    it('does not fabricate customer contact info or orders when linkedCustomer is false', async () => {
        const guestConversation = {
            id: 'conv-guest-1',
            customerId: null,
            name: 'Khách vãng lai #123',
            type: 'CUSTOMER',
            status: 'ACTIVE',
            accepted: true,
            unread: 0,
            lastMsg: 'Tư vấn size giày'
        };

        apiMocks.get.mockImplementation((url) => {
            if (url === API_CHAT.CONVERSATIONS || (String(url).includes('/chat/conversations') && !String(url).includes('messages') && !String(url).includes('customer-insights'))) {
                return Promise.resolve({ data: { data: [guestConversation] } });
            }
            if (url === API_CHAT.CUSTOMER_INSIGHTS('conv-guest-1')) {
                return Promise.resolve({ data: { data: { linkedCustomer: false } } });
            }
            if (url === API_CHAT.MESSAGES('conv-guest-1')) {
                return Promise.resolve({ data: { data: [] } });
            }
            return Promise.resolve({ data: { data: [] } });
        });

        const wrapper = mount(ChatManagement, {
            global: {
                plugins: [createPinia(), i18n, vuetify],
                stubs: {
                    RouterLink: true
                }
            }
        });
        await flushPromises();

        await wrapper.find('.conv-item').trigger('click');
        await flushPromises();
        await wrapper.find('button[title="Thông tin chi tiết"]').trigger('click');
        await flushPromises();

        const rendered = wrapper.text();
        expect(rendered).toContain('Chưa có');
        expect(rendered).not.toContain('Bùi Thị Yến');
        expect(rendered).not.toContain('#SHO');
        expect(rendered).not.toContain('@gmail.com');
    });
});
