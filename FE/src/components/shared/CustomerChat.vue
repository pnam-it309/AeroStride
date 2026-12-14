<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick, watch } from 'vue';
import { chatSocket } from '@/services/chatSocket';
import apiService from '@/services/apiService';
import { API_CHAT } from '@/constants/apiPaths';
import { CHAT_SENDER_TYPE } from '@/constants/appConstants';
import { useAuthStore } from '@/stores/authStore';
import { validateChatMessage } from '@/utils/chatModeration';
import { renderSafeMarkdown } from '@/utils/htmlSanitizer';
import ProductShowcaseCard from './ProductShowcaseCard.vue';
import { useRouter } from 'vue-router';
import { dichVuFile } from '@/services/core/dichVuFile';
import { useToastStore } from '@/stores/toastStore';

const authStore = useAuthStore();
const router = useRouter();
const toastStore = useToastStore();
const isOpen = ref(false);
const message = ref('');
const chatHistory = ref([{ id: 1, sender: 'bot', text: 'Xin chào! AeroStride có thể giúp gì cho bạn?', time: '10:00' }]);
const chatBody = ref(null);
const isTyping = ref(false);
const isSending = ref(false);
const lastSendTime = ref(0);
const COOLDOWN_MS = 3000;
const typingTimeout = ref(null);
const customerUnreadCount = ref(0);

// Inactivity timeout 2 phút (120s) cho khách chưa đăng nhập
const GUEST_TIMEOUT_SECONDS = 120;
let guestInactivityTimer = null;

// Kiểm duyệt ngôn từ & Khóa tạm thời nếu vi phạm
const violationCount = ref(0);
const isChatLocked = ref(false);
const lockCountdown = ref(0);
let lockTimer = null;

const startLockCooldown = () => {
    isChatLocked.value = true;
    lockCountdown.value = 30;
    if (lockTimer) clearInterval(lockTimer);
    lockTimer = setInterval(() => {
        if (lockCountdown.value > 1) {
            lockCountdown.value--;
        } else {
            clearInterval(lockTimer);
            lockTimer = null;
            isChatLocked.value = false;
            violationCount.value = 0;
        }
    }, 1000);
};

const clearGuestTimer = () => {
    if (guestInactivityTimer) {
        clearTimeout(guestInactivityTimer);
        guestInactivityTimer = null;
    }
};

const resetGuestInactivityTimer = () => {
    if (authStore.isLoggedIn) {
        clearGuestTimer();
        return;
    }

    clearGuestTimer();
    guestInactivityTimer = setTimeout(() => {
        handleGuestSessionExpired();
    }, GUEST_TIMEOUT_SECONDS * 1000);
};

const getSecureRandomSuffix = (len = 9) => {
    if (typeof window !== 'undefined' && window.crypto) {
        if (typeof window.crypto.randomUUID === 'function') {
            return window.crypto.randomUUID().replace(/-/g, '').slice(0, len);
        }
        const bytes = new Uint8Array(len);
        window.crypto.getRandomValues(bytes);
        return Array.from(bytes, (b) => (b % 36).toString(36)).join('');
    }
    return Date.now().toString(36).slice(-len);
};

const handleGuestSessionExpired = () => {
    clearGuestTimer();
    if (!authStore.isLoggedIn) {
        // Tự động đóng chat khi quá 2 phút không nhắn
        isOpen.value = false;

        // Reset session guest và dữ liệu lịch sử tạm thời
        localStorage.removeItem('chat_session_id');
        localStorage.removeItem('chat_last_activity');
        const newGuestId = `guest_${getSecureRandomSuffix(9)}`;
        localStorage.setItem('chat_session_id', newGuestId);
        sessionId.value = newGuestId;

        chatHistory.value = [
            {
                id: 'session-timeout',
                sender: 'bot',
                text: 'Phiên trò chuyện đã tự động kết thúc do không có hoạt động trong 2 phút.\n\nXin chào! Bạn có thể tiếp tục trò chuyện hoặc **Đăng nhập** để lưu trữ lịch sử tin nhắn lâu dài nhé!',
                time: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
            }
        ];
    }
};

// Hỗ trợ câu hỏi gợi ý và gặp nhân viên
const showSuggestions = ref(false);
const DEFAULT_SUGGESTIONS = [
    'Làm thế nào để đặt hàng?',
    'Phí vận chuyển là bao nhiêu?',
    'Kiểm tra trạng thái đơn hàng',
    'Có voucher giảm giá không?',
    'Sản phẩm có bảo hành không?',
    'Hướng dẫn thanh toán online',
    'Liên hệ nhân viên hỗ trợ'
];
const welcomeSuggestions = ref([...DEFAULT_SUGGESTIONS]);
const suggestions = ref([...DEFAULT_SUGGESTIONS]);

const fetchWelcomeSuggestions = async () => {
    try {
        const response = await apiService.get(`${API_CHAT.CUSTOMER_BASE}/welcome-suggestions?sessionId=${sessionId.value}`);
        if (response.data?.success && response.data.data && response.data.data.length) {
            welcomeSuggestions.value = response.data.data;
            updateActiveSuggestions();
        }
    } catch (error) {
        console.error('Lỗi khi tải gợi ý chào mừng từ AI:', error);
    }
};

const sendSuggestion = (text) => {
    message.value = text;
    sendMessage();
    showSuggestions.value = false;
};

// Cập nhật câu hỏi gợi ý dựa trên tin nhắn mới nhất
const updateActiveSuggestions = () => {
    for (let i = chatHistory.value.length - 1; i >= 0; i--) {
        const msg = chatHistory.value[i];
        if (msg.sender !== 'user' && msg.suggestions && msg.suggestions.length) {
            suggestions.value = [...msg.suggestions];
            return;
        }
    }
    suggestions.value = [...welcomeSuggestions.value];
};

// Cấu hình marked để an toàn hơn
marked.setOptions({
    breaks: true,
    gfm: true
});

// Logic xác định sessionId
const getSessionId = () => {
    let username = authStore.user?.username;
    if (!username) {
        try {
            const stored = JSON.parse(sessionStorage.getItem('user'));
            if (stored?.username) username = stored.username;
        } catch (e) {}
    }

    if (authStore.isLoggedIn && username) {
        return `user_${username}`;
    }

    const now = Date.now();
    const lastActivity = localStorage.getItem('chat_last_activity');
    const savedSessionId = localStorage.getItem('chat_session_id');

    if (lastActivity && now - Number.parseInt(lastActivity, 10) > 30 * 60 * 1000) {
        localStorage.removeItem('chat_session_id');
        const newId = `guest_${getSecureRandomSuffix(9)}`;
        localStorage.setItem('chat_session_id', newId);
        localStorage.setItem('chat_last_activity', now.toString());
        return newId;
    }

    if (savedSessionId && savedSessionId.startsWith('guest_')) {
        localStorage.setItem('chat_last_activity', now.toString());
        return savedSessionId;
    }

    const newId = `guest_${getSecureRandomSuffix(9)}`;
    localStorage.setItem('chat_session_id', newId);
    localStorage.setItem('chat_last_activity', now.toString());
    return newId;
};

const sessionId = ref(getSessionId());

const updateActivity = () => {
    if (!authStore.isLoggedIn) {
        localStorage.setItem('chat_last_activity', Date.now().toString());
        resetGuestInactivityTimer();
    }
};

watch(
    () => [authStore.isLoggedIn, authStore.user?.username],
    () => {
        clearGuestTimer();
        chatHistory.value = [];
        sessionId.value = getSessionId();
        void fetchHistory();
        void fetchWelcomeSuggestions();
        if (!authStore.isLoggedIn && isOpen.value) {
            resetGuestInactivityTimer();
        }
    }
);

watch(isOpen, (newVal) => {
    if (newVal) {
        customerUnreadCount.value = 0;
        updateActivity();
        resetGuestInactivityTimer();
        void scrollToBottom();
    } else {
        clearGuestTimer();
    }
});

// --- Drag & Drop FAB Button Logic ---
const BUTTON_SIZE = 58;
const MARGIN = 15;
const pos = ref({ x: 0, y: 0 });
const isDragging = ref(false);
const isInitialized = ref(false);
let isPointerDown = false;
let startX = 0;
let startY = 0;
let initialPosX = 0;
let initialPosY = 0;
let hasDragged = false;

const initPosition = () => {
    const saved = localStorage.getItem('customer_chat_btn_position');
    const winW = typeof window !== 'undefined' ? window.innerWidth : 1200;
    const winH = typeof window !== 'undefined' ? window.innerHeight : 800;

    if (saved) {
        try {
            const parsed = JSON.parse(saved);
            if (typeof parsed.x === 'number' && typeof parsed.y === 'number') {
                const clampedX = Math.max(MARGIN, Math.min(winW - BUTTON_SIZE - MARGIN, parsed.x));
                const clampedY = Math.max(MARGIN, Math.min(winH - BUTTON_SIZE - MARGIN, parsed.y));
                pos.value = { x: clampedX, y: clampedY };
                isInitialized.value = true;
                return;
            }
        } catch (e) {
            console.warn('Failed to parse saved chat button position', e);
        }
    }

    // Default: bottom-right
    pos.value = {
        x: Math.max(MARGIN, winW - BUTTON_SIZE - 30),
        y: Math.max(MARGIN, winH - BUTTON_SIZE - 30)
    };
    isInitialized.value = true;
};

const handleWindowResize = () => {
    const winW = window.innerWidth;
    const winH = window.innerHeight;
    pos.value = {
        x: Math.max(MARGIN, Math.min(winW - BUTTON_SIZE - MARGIN, pos.value.x)),
        y: Math.max(MARGIN, Math.min(winH - BUTTON_SIZE - MARGIN, pos.value.y))
    };
};

const onPointerDown = (e) => {
    if (e.button && e.button !== 0) return;
    isPointerDown = true;
    hasDragged = false;
    startX = e.clientX;
    startY = e.clientY;
    initialPosX = pos.value.x;
    initialPosY = pos.value.y;

    window.addEventListener('pointermove', onPointerMove, { passive: false });
    window.addEventListener('pointerup', onPointerUp);
    window.addEventListener('pointercancel', onPointerUp);
};

const onPointerMove = (e) => {
    if (!isPointerDown) return;
    const dx = e.clientX - startX;
    const dy = e.clientY - startY;

    if (!hasDragged && Math.hypot(dx, dy) > 5) {
        hasDragged = true;
        isDragging.value = true;
    }

    if (hasDragged) {
        if (e.cancelable) e.preventDefault();
        const winW = window.innerWidth;
        const winH = window.innerHeight;
        const newX = Math.max(MARGIN, Math.min(winW - BUTTON_SIZE - MARGIN, initialPosX + dx));
        const newY = Math.max(MARGIN, Math.min(winH - BUTTON_SIZE - MARGIN, initialPosY + dy));
        pos.value = { x: newX, y: newY };
    }
};

const onPointerUp = () => {
    if (!isPointerDown) return;
    isPointerDown = false;

    window.removeEventListener('pointermove', onPointerMove);
    window.removeEventListener('pointerup', onPointerUp);
    window.removeEventListener('pointercancel', onPointerUp);

    if (hasDragged) {
        localStorage.setItem('customer_chat_btn_position', JSON.stringify(pos.value));
        setTimeout(() => {
            isDragging.value = false;
            hasDragged = false;
        }, 80);
    } else {
        isDragging.value = false;
    }
};

const handleFabClick = (e) => {
    if (hasDragged || isDragging.value) {
        e.preventDefault();
        e.stopPropagation();
        return;
    }
    isOpen.value = true;
};

const chatWindowStyle = computed(() => {
    if (typeof window === 'undefined') return {};
    const winW = window.innerWidth;
    const winH = window.innerHeight;
    const isMobile = winW <= 480;

    if (isMobile) {
        return {
            position: 'fixed',
            left: '10px',
            right: '10px',
            bottom: '10px',
            top: 'auto',
            width: `${winW - 20}px`,
            height: `${Math.min(580, winH - 20)}px`,
            maxHeight: `${winH - 20}px`,
            zIndex: 5000
        };
    }

    const winWidth = Math.min(380, winW - 30);
    const winHeight = Math.min(600, winH - 60);

    let left = pos.value.x;
    let top = pos.value.y - winHeight - 15;

    if (pos.value.x > winW / 2) {
        left = pos.value.x + BUTTON_SIZE - winWidth;
    }

    if (top < 15) {
        top = pos.value.y + BUTTON_SIZE + 15;
    }

    left = Math.max(15, Math.min(winW - winWidth - 15, left));
    top = Math.max(15, Math.min(winH - winHeight - 15, top));

    return {
        position: 'fixed',
        left: `${left}px`,
        top: `${top}px`,
        width: `${winWidth}px`,
        height: `${winHeight}px`,
        bottom: 'auto',
        right: 'auto',
        zIndex: 5000
    };
});

const handleSocketReconnected = () => {
    void fetchHistory();
    void fetchWelcomeSuggestions();
};

const handleVisibilityChange = () => {
    if (document.visibilityState === 'visible' && isOpen.value) {
        void fetchHistory();
    }
};

onUnmounted(() => {
    clearGuestTimer();
    if (lockTimer) clearInterval(lockTimer);
    window.removeEventListener('resize', handleWindowResize);
    window.removeEventListener('pointermove', onPointerMove);
    window.removeEventListener('pointerup', onPointerUp);
    window.removeEventListener('pointercancel', onPointerUp);
    window.removeEventListener('chat-socket-reconnected', handleSocketReconnected);
    document.removeEventListener('visibilitychange', handleVisibilityChange);
});

const scrollToBottom = async () => {
    await nextTick();
    if (chatBody.value) {
        chatBody.value.scrollTo({
            top: chatBody.value.scrollHeight,
            behavior: 'smooth'
        });
    }
};

const imageFile = ref(null);

const imagePreview = ref(null);
const fileInput = ref(null);

const triggerImageUpload = () => {
    if (fileInput.value) {
        fileInput.value.click();
    }
};

const handleImageUpload = async (event) => {
    const file = event.target.files?.[0];
    if (file) {
        if (!file.type.startsWith('image/')) {
            toastStore.warning('Vui lòng chọn file hình ảnh.');
            return;
        }
        try {
            // Tự động nén ảnh tối ưu (<100KB) để upload nhanh và AI đọc mượt mà
            const compressed = await dichVuFile.nenAnh(file, 1024, 1024, 0.8);
            imageFile.value = compressed;
            const reader = new FileReader();
            reader.onload = (e) => {
                imagePreview.value = e.target.result;
            };
            reader.readAsDataURL(compressed);
        } catch (e) {
            imageFile.value = file;
            const reader = new FileReader();
            reader.onload = (e) => {
                imagePreview.value = e.target.result;
            };
            reader.readAsDataURL(file);
        }
    }
};

const clearImage = () => {
    imageFile.value = null;
    imagePreview.value = null;
    if (fileInput.value) {
        fileInput.value.value = '';
    }
};

// Theo dõi tần suất gửi để chỉ chặn khi spam dồn dập
const recentSendTimestamps = ref([]);
const recentSentTexts = ref([]);

const sendMessage = () => {
    if (isChatLocked.value) return;

    const userMsg = (message.value || '').trim();
    const currentImagePreview = imagePreview.value;

    if (!userMsg && !currentImagePreview) return;

    const now = Date.now();

    // Kiểm tra Rate Limit: Gửi quá 4 tin nhắn trong vòng 2 giây
    recentSendTimestamps.value = recentSendTimestamps.value.filter((t) => now - t < 2000);
    recentSendTimestamps.value.push(now);

    if (recentSendTimestamps.value.length > 4) {
        chatHistory.value.push({
            id: Date.now(),
            sender: 'system',
            isWarning: true,
            text: '⚠️ **Nhắc nhở:** Bạn đang gửi tin nhắn quá nhanh. Vui lòng chờ một chút để trợ lý AI kịp phản hồi nhé!'
        });
        void scrollToBottom();
        return;
    }

    // Kiểm tra Spam trùng lặp nội dung y hệt liên tục 4 lần
    if (userMsg) {
        recentSentTexts.value.push(userMsg);
        if (recentSentTexts.value.length > 4) {
            recentSentTexts.value.shift();
        }
        if (recentSentTexts.value.length === 4 && recentSentTexts.value.every((t) => t === userMsg)) {
            chatHistory.value.push({
                id: Date.now(),
                sender: 'system',
                isWarning: true,
                text: '⚠️ **Nhắc nhở:** Bạn vừa gửi nội dung này nhiều lần liên tiếp. Trợ lý AI đang xử lý yêu cầu của bạn, vui lòng đợi trong giây lát nhé!'
            });
            void scrollToBottom();
            return;
        }
    }

    lastSendTime.value = now;

    // 1. KIỂM DUYỆT NỘI DUNG TIN NHẮN (Nếu có nhập text)
    if (userMsg) {
        const modResult = validateChatMessage(userMsg);
        if (!modResult.isValid) {
            violationCount.value++;
            message.value = '';

            // Thêm tin nhắn cảnh báo hệ thống vào khung chat
            chatHistory.value.push({
                id: Date.now(),
                sender: 'system',
                isWarning: true,
                text: `⚠️ **Cảnh báo:** ${modResult.reason}`
            });
            void scrollToBottom();

            // Nếu vi phạm liên tục 3 lần: Tạm khóa gửi 30 giây
            if (violationCount.value >= 3) {
                startLockCooldown();
                chatHistory.value.push({
                    id: Date.now() + 1,
                    sender: 'system',
                    isWarning: true,
                    text: '⛔ Bạn đã gửi nội dung vi phạm tiêu chuẩn cộng đồng quá 3 lần. Khung chat tạm khóa gửi tin nhắn trong 30 giây.'
                });
                void scrollToBottom();
            }
            return;
        }
    }

    // Tin nhắn hợp lệ: Reset violation count
    if (violationCount.value > 0) {
        violationCount.value = 0;
    }

    let finalUserMsg = userMsg;
    const lowerMsg = userMsg.toLowerCase();

    // Kiểm tra nếu tin nhắn là yêu cầu kết nối nhân viên
    const isHandoff =
        lowerMsg.includes('nhân viên') ||
        lowerMsg.includes('nhan vien') ||
        lowerMsg.includes('người thật') ||
        lowerMsg.includes('nguoi that') ||
        lowerMsg.includes('admin') ||
        lowerMsg.includes('gặp hỗ trợ') ||
        lowerMsg.includes('gap ho tro') ||
        lowerMsg.includes('gọi hỗ trợ') ||
        lowerMsg.includes('goi ho tro') ||
        lowerMsg.includes('liên hệ hỗ trợ') ||
        lowerMsg.includes('lien he ho tro') ||
        lowerMsg.includes('kết nối hỗ trợ') ||
        lowerMsg.includes('ket noi ho tro') ||
        lowerMsg.includes('nói chuyện với hỗ trợ') ||
        lowerMsg.includes('noi chuyen voi ho tro');

    if (isHandoff) {
        finalUserMsg = 'Tôi muốn nói chuyện với nhân viên hỗ trợ.';
    }

    // Clear input ngay lập tức để người dùng có thể gõ tiếp tin nhắn khác
    message.value = '';
    clearImage();

    // Tạm thời hiển thị tin nhắn user để UI phản hồi tức thì
    const tempId = 'temp_' + now + '_' + getSecureRandomSuffix(5);
    chatHistory.value.push({
        id: tempId,
        sender: 'user',
        text: finalUserMsg,
        image: currentImagePreview,
        time: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
    });

    isTyping.value = true;

    // Tự động tắt typing indicator sau 30s nếu không có phản hồi
    if (typingTimeout.value) clearTimeout(typingTimeout.value);
    typingTimeout.value = setTimeout(() => {
        if (isTyping.value) {
            isTyping.value = false;
        }
    }, 30000);

    void scrollToBottom();
    updateActivity();
    resetGuestInactivityTimer();

    // Chuẩn bị ảnh base64 gửi lên backend
    let base64Image = null;
    if (currentImagePreview) {
        base64Image = currentImagePreview.includes(',') ? currentImagePreview.split(',')[1] : currentImagePreview;
    }

    apiService
        .post(API_CHAT.CUSTOMER_SEND, {
            sessionId: sessionId.value,
            sender: CHAT_SENDER_TYPE.CUSTOMER,
            text: finalUserMsg,
            image: base64Image,
            imageBase64: base64Image
        })
        .catch((err) => {
            console.error('Lỗi gửi tin nhắn:', err);
            isTyping.value = false;
            if (typingTimeout.value) clearTimeout(typingTimeout.value);
        });
};

const parseProductJson = (text) => {
    if (!text) return null;
    const match = text.match(/\[\[PRODUCT_JSON:([\s\S]*?)\]\]/);
    if (!match) return null;
    let jsonStr = match[1].trim();

    // Tự động sửa lỗi (Self-healing): Nếu chuỗi bắt đầu bằng '[' nhưng kết thúc bằng '}' (thiếu ngoặc đóng mảng do lỗi Regex cũ)
    if (jsonStr.startsWith('[') && !jsonStr.endsWith(']')) {
        jsonStr += ']';
    }

    // Xử lý loại bỏ ngoặc đóng thừa (nếu có 3 ngoặc ở cuối từ phiên bản cũ)
    if (jsonStr.endsWith(']')) {
        const openCount = (jsonStr.match(/\[/g) || []).length;
        const closeCount = (jsonStr.match(/\]/g) || []).length;
        if (closeCount > openCount) {
            jsonStr = jsonStr.substring(0, jsonStr.length - (closeCount - openCount));
        }
    }

    try {
        return JSON.parse(jsonStr);
    } catch (e) {
        console.warn('Không thể parse JSON sản phẩm (chuỗi gốc bị lỗi hoặc định dạng cũ):', jsonStr, e);
        return []; // Trả về mảng rỗng để bảo vệ giao diện
    }
};

const parseSuggestionsJson = (text) => {
    if (!text) return null;
    const match = text.match(/\[\[SUGGESTIONS:([\s\S]*?)\]\]/);
    if (!match) return null;
    let jsonStr = match[1].trim();

    // Self-healing: marker kết thúc bằng ]]] nên regex non-greedy cắt mất dấu ] đóng mảng.
    // Bù lại dấu ] để JSON.parse không lỗi (giống parseProductJson).
    if (jsonStr.startsWith('[') && !jsonStr.endsWith(']')) {
        jsonStr += ']';
    }

    try {
        return JSON.parse(jsonStr);
    } catch (e) {
        console.warn('Không thể parse gợi ý từ AI:', jsonStr, e);
        return null;
    }
};

const fetchHistory = async () => {
    try {
        const response = await apiService.get(`${API_CHAT.CUSTOMER_BASE}/history?sessionId=${sessionId.value}`);
        if (response.data?.success) {
            const history = response.data.data.map((msg) => {
                const parsed = {
                    ...msg,
                    sender: msg.sender === 'customer' ? 'user' : msg.sender
                };

                // Thử parse data nếu có JSON sản phẩm
                if (msg.text && msg.text.includes('[[PRODUCT_JSON:')) {
                    const products = parseProductJson(msg.text);
                    if (products) {
                        parsed.products = products;
                    }
                    parsed.text = msg.text.replace(/\[\[PRODUCT_JSON:[\s\S]*?\]\]\]?/, '').trim();
                }

                // Thử parse gợi ý từ AI — luôn xóa marker khỏi text hiển thị (kể cả khi parse lỗi)
                if (msg.text && msg.text.includes('[[SUGGESTIONS:')) {
                    const suggs = parseSuggestionsJson(msg.text);
                    if (suggs) {
                        parsed.suggestions = suggs;
                    }
                    const currentText = parsed.text || msg.text;
                    parsed.text = currentText.replace(/\[\[SUGGESTIONS:[\s\S]*?\]\]\]?/, '').trim();
                }
                return parsed;
            });

            if (history.length === 0) {
                chatHistory.value = [{ id: 'welcome', sender: 'bot', text: 'Xin chào! AeroStride có thể giúp gì cho bạn?', time: '10:00' }];
            } else {
                chatHistory.value = history;
            }
            updateActiveSuggestions();
            void scrollToBottom();
        }
    } catch (error) {
        console.error('Lỗi khi tải lịch sử chat:', error);
    }
};

onMounted(() => {
    initPosition();
    window.addEventListener('resize', handleWindowResize);
    window.addEventListener('chat-socket-reconnected', handleSocketReconnected);
    document.addEventListener('visibilitychange', handleVisibilityChange);
    void fetchHistory();
    void fetchWelcomeSuggestions();

    chatSocket.connect(() => {
        chatSocket.subscribe('/topic/messages', (msg) => {
            const data = typeof msg === 'string' ? JSON.parse(msg) : msg;
            const targetSession = data.sessionId || data.maPhien;
            if (data.secondStaffId || !targetSession || targetSession !== sessionId.value) return;

            const text = data.text || data.noiDung || '';
            const image = data.imageUrl || data.image || data.hinhAnh || null;
            const rawSender = data.sender || data.nguoiGui || 'bot';
            const isFromCustomer = rawSender === CHAT_SENDER_TYPE.CUSTOMER || rawSender === 'customer' || rawSender === 'CUSTOMER';
            const sender = isFromCustomer ? 'user' : rawSender;

            // Dừng typing indicator khi nhận được tin nhắn từ bot hoặc staff
            if (sender !== 'user') {
                isTyping.value = false;
                if (typingTimeout.value) {
                    clearTimeout(typingTimeout.value);
                    typingTimeout.value = null;
                }
                if (!isOpen.value) {
                    customerUnreadCount.value++;
                }
            }

            const parsed = {
                ...data,
                id: data.id || 'msg_' + Date.now(),
                sender,
                text,
                image,
                time: data.thoiGian || new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
            };

            // 1. Nếu là tin nhắn từ user: Khớp chính xác tin nhắn tạm thời theo nội dung/tempId để thay thế
            if (sender === 'user') {
                const tempIndex = chatHistory.value.findIndex(
                    (m) =>
                        m.sender === 'user' &&
                        typeof m.id === 'string' &&
                        m.id.startsWith('temp_') &&
                        ((data.clientTempId && m.id === data.clientTempId) || m.text === text || (m.image && m.image === image))
                );
                if (tempIndex !== -1) {
                    chatHistory.value[tempIndex] = {
                        ...chatHistory.value[tempIndex],
                        id: parsed.id,
                        image: parsed.image || chatHistory.value[tempIndex].image,
                        time: parsed.time
                    };
                    return;
                }
            }

            // 2. Chống lặp tin nhắn dựa trên ID đã có trong danh sách
            if (parsed.id && chatHistory.value.some((m) => m.id === parsed.id)) {
                return;
            }

            // 3. Parse JSON sản phẩm cho tin nhắn mới
            if (text && text.includes('[[PRODUCT_JSON:')) {
                const products = parseProductJson(text);
                if (products) {
                    parsed.products = products;
                }
                parsed.text = text.replace(/\[\[PRODUCT_JSON:[\s\S]*?\]\]\]?/, '').trim();
            }

            // 4. Parse gợi ý từ AI cho tin nhắn mới — luôn xóa marker khỏi text hiển thị
            if (text && text.includes('[[SUGGESTIONS:')) {
                const suggs = parseSuggestionsJson(text);
                if (suggs) {
                    parsed.suggestions = suggs;
                }
                const currentText = parsed.text || text;
                parsed.text = currentText.replace(/\[\[SUGGESTIONS:[\s\S]*?\]\]\]?/, '').trim();
            }

            // 5. Hiển thị form đánh giá nếu cuộc trò chuyện bị đóng
            if (data.sender === 'system' && text && text.includes('Cuộc trò chuyện đã được đóng')) {
                showRatingForm.value = true;
                ratingConversationId.value = data.idCuocHoiThoai;
            }

            chatHistory.value.push(parsed);
            updateActiveSuggestions();
            void scrollToBottom();
        });
    });
});

const goToDetail = (id) => {
    isOpen.value = false;
    router.push(`/product/${id}`);
};

// --- Rating Logic ---
const showRatingForm = ref(false);
const ratingConversationId = ref(null);
const ratingScore = ref(5);
const ratingComment = ref('');
const isSubmittingRating = ref(false);

const submitRating = async () => {
    if (!ratingConversationId.value) return;

    isSubmittingRating.value = true;
    try {
        await apiService.post(`${API_CHAT.CUSTOMER_BASE}/rating`, {
            conversationId: ratingConversationId.value,
            rating: ratingScore.value,
            feedback: ratingComment.value
        });
        showRatingForm.value = false;
        chatHistory.value.push({
            id: Date.now(),
            sender: 'system',
            text: 'Cảm ơn bạn đã đánh giá cuộc trò chuyện này!'
        });
        void scrollToBottom();
    } catch (error) {
        console.error('Lỗi khi gửi đánh giá:', error);
    } finally {
        isSubmittingRating.value = false;
    }
};

const skipRating = () => {
    showRatingForm.value = false;
};

/** Mở ảnh trong tab mới khi click */
const resolveChatImageUrl = (url) => {
    if (!url) return '';
    return dichVuFile.layUrlFile(url);
};

const openChatImage = (url) => {
    const fullUrl = resolveChatImageUrl(url);
    if (fullUrl) window.open(fullUrl, '_blank');
};
</script>

<template>
    <div class="customer-chat-container">
        <!-- Rating Modal -->
        <v-dialog v-model="showRatingForm" max-width="400" persistent>
            <v-card class="rating-card">
                <v-card-title class="text-center pb-0 mt-3">Đánh giá hỗ trợ</v-card-title>
                <v-card-text class="text-center pt-2">
                    <p class="text-body-2 text-grey-darken-1 mb-4">Bạn cảm thấy cuộc trò chuyện vừa rồi như thế nào?</p>
                    <v-rating v-model="ratingScore" color="amber" active-color="amber" hover size="x-large"></v-rating>

                    <v-textarea
                        v-model="ratingComment"
                        placeholder="Nhập góp ý của bạn (không bắt buộc)..."
                        variant="outlined"
                        auto-grow
                        rows="2"
                        class="mt-4"
                        density="compact"
                    ></v-textarea>
                </v-card-text>
                <v-card-actions class="justify-center pb-4 px-4">
                    <v-btn variant="text" color="grey-darken-1" @click="skipRating">Bỏ qua</v-btn>
                    <v-btn color="black" variant="flat" :loading="isSubmittingRating" @click="submitRating" class="px-6"
                        >Gửi đánh giá</v-btn
                    >
                </v-card-actions>
            </v-card>
        </v-dialog>
        <!-- Floating Chat Icon (Draggable) -->
        <div
            v-if="!isOpen && isInitialized"
            class="chat-fab-container"
            :class="{ 'is-dragging': isDragging, 'tooltip-right': pos.x < 180 }"
            :style="{ left: `${pos.x}px`, top: `${pos.y}px`, bottom: 'auto', right: 'auto' }"
            @pointerdown="onPointerDown"
            @click="handleFabClick"
        >
            <v-badge
                v-if="customerUnreadCount > 0"
                :content="customerUnreadCount > 99 ? '99+' : customerUnreadCount"
                color="error"
                offset-x="4"
                offset-y="4"
            >
                <v-btn icon color="primary" size="large" elevation="8" class="chat-fab" aria-label="Mở trợ lý tư vấn AeroStride">
                    <v-icon size="26" color="white">mdi-message-text-outline</v-icon>
                </v-btn>
            </v-badge>
            <v-btn v-else icon color="primary" size="large" elevation="8" class="chat-fab" aria-label="Mở trợ lý tư vấn AeroStride">
                <v-icon size="26" color="white">mdi-message-text-outline</v-icon>
            </v-btn>
            <div class="chat-tooltip">Chat hỗ trợ trực tuyến!</div>
        </div>

        <!-- Chat Window -->
        <transition name="chat-slide">
            <div v-if="isOpen" class="chat-window elevation-8" :style="chatWindowStyle">
                <!-- Header -->
                <div class="chat-header">
                    <div class="header-content">
                        <v-avatar size="34" class="header-avatar elevation-1">
                            <img
                                src="@/assets/images/logos/logoclient.jpg"
                                alt="AeroStride"
                                style="width: 100%; height: 100%; object-fit: cover"
                            />
                        </v-avatar>
                        <div class="header-info">
                            <div class="store-name">Hỗ trợ AeroStride</div>
                            <div class="store-status">
                                <span class="status-dot"></span>
                                Trực tuyến
                            </div>
                        </div>
                    </div>
                    <v-btn
                        icon="mdi-minus"
                        variant="text"
                        size="small"
                        color="#3a3835"
                        aria-label="Thu gọn cửa sổ chat"
                        @click="isOpen = false"
                    ></v-btn>
                </div>

                <!-- Guest notice banner (2 min timeout) -->
                <div v-if="!authStore.isLoggedIn" class="guest-banner-notice">
                    <v-icon size="13" color="amber-darken-3" class="mr-1">mdi-clock-outline</v-icon>
                    <span>Khách: Tự đóng & reset sau 2p không gửi tin.</span>
                    <button class="guest-login-btn ml-1 font-weight-bold" @click="router.push('/user/login')">Đăng nhập</button>
                </div>

                <!-- Body -->
                <div ref="chatBody" class="chat-body">
                    <div class="welcome-banner">
                        <v-icon icon="mdi-robot-happy" color="grey-darken-1" size="large" class="mb-2"></v-icon>
                        <div class="text-caption text-grey-darken-1">Chào mừng bạn đến với AeroStride! AI sẽ hỗ trợ bạn ngay lập tức.</div>
                    </div>

                    <div
                        v-for="msg in chatHistory"
                        :key="msg.id"
                        class="message-group"
                        :class="{ 'is-user': msg.sender === 'user', 'is-system': msg.sender === 'system' }"
                    >
                        <!-- System Message -->
                        <template v-if="msg.sender === 'system'">
                            <div class="system-msg-wrap" :class="{ 'is-warning': msg.isWarning }">
                                <span class="system-msg" v-html="renderSafeMarkdown(msg.text)"></span>
                            </div>
                        </template>

                        <!-- Bot/Staff/User Message -->
                        <template v-else>
                            <v-avatar v-if="msg.sender !== 'user'" size="28" class="msg-avatar">
                                <v-icon v-if="msg.sender === 'bot'" icon="mdi-robot" size="small" color="#4a7c59"></v-icon>
                                <v-icon v-else icon="mdi-account-tie" size="small" color="#4a7c59"></v-icon>
                            </v-avatar>

                            <div class="msg-content-wrap">
                                <div v-if="msg.sender === 'staff' && msg.idNhanVien" class="staff-name-label">
                                    {{ msg.idNhanVien }}
                                </div>
                                <!-- Ảnh gửi trực tiếp (local base64 preview) hoặc từ history (imageUrl từ server) -->
                                <div v-if="msg.image || msg.imageUrl || msg.hinhAnh" class="message-image">
                                    <img
                                        :src="resolveChatImageUrl(msg.image || msg.imageUrl || msg.hinhAnh)"
                                        alt="Uploaded Image"
                                        style="max-width: 100%; border-radius: 8px; margin-bottom: 8px; cursor: pointer"
                                        @click="openChatImage(msg.image || msg.imageUrl || msg.hinhAnh)"
                                    />
                                </div>
                                <div v-if="msg.text" class="message-bubble" v-html="renderSafeMarkdown(msg.text)"></div>

                                <!-- Product Showcase in Chat -->
                                <div v-if="msg.products && msg.products.length" class="product-showcase-list mt-3">
                                    <ProductShowcaseCard
                                        v-for="(p, pIdx) in msg.products"
                                        :key="p.idSanPham || p.id || pIdx"
                                        :product="p"
                                        @view-detail="goToDetail"
                                    />
                                </div>

                                <!-- Inline Quick Suggestions -->
                                <div
                                    v-if="msg.sender !== 'user' && msg.suggestions && msg.suggestions.length"
                                    class="inline-suggestions-list mt-2"
                                >
                                    <button v-for="s in msg.suggestions" :key="s" class="inline-sugg-pill" @click="sendSuggestion(s)">
                                        <v-icon size="12" class="mr-1 text-primary">mdi-lightning-bolt</v-icon>
                                        {{ s }}
                                    </button>
                                </div>

                                <div class="message-time">{{ msg.time }}</div>
                            </div>
                        </template>
                    </div>

                    <!-- Typing Indicator -->
                    <div v-if="isTyping" class="message-group">
                        <v-avatar size="28" class="msg-avatar">
                            <v-icon icon="mdi-robot" size="small" color="black"></v-icon>
                        </v-avatar>
                        <div class="typing-indicator">
                            <span></span>
                            <span></span>
                            <span></span>
                        </div>
                    </div>
                </div>

                <!-- Footer -->
                <div class="chat-footer" style="position: relative">
                    <!-- Suggestions Panel -->
                    <transition name="chat-slide">
                        <div v-if="showSuggestions" class="suggestions-panel">
                            <!-- Handoff & Zalo quick buttons in horizontal grid -->
                            <div class="handoff-row">
                                <button class="handoff-btn" @click="sendSuggestion('Tôi muốn nói chuyện với nhân viên hỗ trợ.')">
                                    <v-icon icon="mdi-account-tie" size="small" class="mr-1.5"></v-icon>
                                    <span>Gặp nhân viên</span>
                                </button>
                                <a href="https://zalo.me/0987654321" target="_blank" class="handoff-btn zalo-btn text-decoration-none">
                                    <v-icon icon="mdi-message-processing" size="small" class="mr-1.5"></v-icon>
                                    <span>Chat Zalo CSKH</span>
                                </a>
                            </div>

                            <div class="suggestions-title">
                                <v-icon icon="mdi-lightbulb-on" color="amber-darken-2" size="small" class="mr-1"></v-icon>
                                Gợi ý câu hỏi nhanh:
                            </div>

                            <div class="suggestions-list">
                                <button v-for="s in suggestions" :key="s" class="suggestion-pill" @click="sendSuggestion(s)">
                                    <v-icon size="12" class="mr-1 text-primary">mdi-lightning-bolt</v-icon>
                                    {{ s }}
                                </button>
                                <button class="suggestion-pill collapse-pill" @click="showSuggestions = false">Thu gọn ↑</button>
                            </div>
                        </div>
                    </transition>

                    <!-- Lock Notice if Spamming -->
                    <div v-if="isChatLocked" class="locked-chat-notice">
                        <v-icon size="15" color="error" class="mr-1">mdi-lock-clock</v-icon>
                        Tạm khóa gửi tin do vi phạm ngôn từ. Thử lại sau {{ lockCountdown }}s
                    </div>

                    <div class="input-container-wrapper" :class="{ 'is-disabled': isChatLocked }">
                        <!-- Image Preview Area -->
                        <div v-if="imagePreview" class="image-preview-container">
                            <img :src="imagePreview" alt="Preview" class="image-preview" />
                            <v-btn icon="mdi-close" size="x-small" color="red" class="remove-image-btn" @click="clearImage"></v-btn>
                        </div>
                        <div class="input-container">
                            <!-- Yellow lightbulb icon toggle button -->
                            <v-btn
                                icon="mdi-lightbulb"
                                variant="text"
                                size="small"
                                :color="showSuggestions ? 'amber-darken-2' : 'grey-darken-1'"
                                class="mr-2"
                                :disabled="isChatLocked"
                                @click="showSuggestions = !showSuggestions"
                            ></v-btn>

                            <!-- Image Upload Button -->
                            <v-btn
                                icon="mdi-image-outline"
                                variant="text"
                                size="small"
                                color="grey-darken-1"
                                class="mr-2"
                                :disabled="isChatLocked"
                                @click="triggerImageUpload"
                            ></v-btn>
                            <input
                                type="file"
                                ref="fileInput"
                                accept="image/*"
                                aria-label="Tải ảnh đính kèm"
                                style="display: none"
                                @change="handleImageUpload"
                            />

                            <textarea
                                v-model="message"
                                aria-label="Nhập câu hỏi của bạn"
                                :placeholder="isChatLocked ? `Đang tạm khóa (${lockCountdown}s)...` : 'Nhập câu hỏi của bạn...'"
                                rows="1"
                                :disabled="isChatLocked"
                                @keydown.enter.prevent="sendMessage"
                                @input="updateActivity"
                            ></textarea>
                            <v-btn
                                icon="mdi-send"
                                variant="text"
                                aria-label="Gửi tin nhắn"
                                :disabled="(!message.trim() && !imagePreview) || isSending || isChatLocked"
                                :color="(message.trim() || imagePreview) && !isSending && !isChatLocked ? '#4a7c59' : 'grey-lighten-1'"
                                @click="sendMessage"
                            ></v-btn>
                        </div>
                    </div>
                    <div class="footer-credit">Powered by AeroStride AI</div>
                </div>
            </div>
        </transition>
    </div>
</template>

<style scoped lang="scss">
.customer-chat-container {
    --v-theme-primary: 74, 124, 89;
    --v-theme-on-primary: 255, 255, 255;
    font-family: 'Inter', sans-serif;
}

/* Floating FAB */
.chat-fab-container {
    position: fixed;
    z-index: 5000;
    cursor: grab;
    display: flex;
    flex-direction: column;
    align-items: flex-end;
    user-select: none;
    touch-action: none;

    &.is-dragging {
        cursor: grabbing !important;
        opacity: 0.95;
        transform: scale(1.06);
        transition: none !important;

        .chat-fab {
            box-shadow: 0 12px 24px rgba(74, 124, 89, 0.36) !important;
            transform: scale(1.05);
        }

        .chat-tooltip {
            display: none !important;
        }
    }

    &:not(.is-dragging):hover {
        .chat-fab {
            transform: scale(1.1);
        }
        .chat-tooltip {
            opacity: 1;
            transform: translateX(-10px);
        }
    }

    &.tooltip-right:not(.is-dragging):hover {
        .chat-tooltip {
            transform: translateX(10px);
        }
    }
}

.chat-fab {
    width: 56px !important;
    height: 56px !important;
    border-radius: 4px !important;
    background: #4a7c59 !important;
    box-shadow: 0 10px 24px rgba(74, 124, 89, 0.32) !important;
    transition: all 0.25s cubic-bezier(0.22, 1, 0.36, 1);
    user-select: none;
    pointer-events: none;
}

.chat-tooltip {
    position: absolute;
    right: 68px;
    top: 12px;
    background: #3a3835;
    color: #fff;
    padding: 6px 14px;
    border-radius: 2px;
    font-size: 0.8rem;
    font-weight: 600;
    white-space: nowrap;
    opacity: 0;
    transform: translateX(0);
    transition: all 0.25s ease;
    pointer-events: none;
    user-select: none;

    &::after {
        content: '';
        position: absolute;
        right: -5px;
        top: 50%;
        transform: translateY(-50%);
        border-top: 5px solid transparent;
        border-bottom: 5px solid transparent;
        border-left: 5px solid #3a3835;
    }
}

.tooltip-right .chat-tooltip {
    right: auto;
    left: 68px;

    &::after {
        right: auto;
        left: -5px;
        border-left: none;
        border-right: 5px solid #3a3835;
    }
}

/* Chat Window */
.chat-window {
    position: fixed;
    bottom: 100px;
    right: 30px;
    z-index: 5000;
    width: 380px;
    height: 600px;
    max-height: calc(100vh - 120px);
    background: #fff;
    border-radius: 4px;
    display: flex;
    flex-direction: column;
    overflow: hidden;
    box-shadow: 0 20px 44px rgba(58, 56, 53, 0.16);
    border: 1px solid #e6e1d8;
}

/* Header */
.chat-header {
    background: #f1ede5 !important;
    border-bottom: 2px solid #4a7c59;
    padding: 14px 18px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: #3a3835 !important;

    .header-content {
        display: flex;
        align-items: center;
    }

    .header-avatar {
        border: 2px solid #fff;
        background: #fff;
        margin-right: 12px;
    }

    .store-name {
        font-weight: 700;
        font-size: 0.95rem;
        letter-spacing: -0.01em;
    }

    .store-status {
        font-size: 0.75rem;
        display: flex;
        align-items: center;
        opacity: 0.8;

        .status-dot {
            width: 8px;
            height: 8px;
            background: #4caf50;
            border-radius: 50%;
            margin-right: 6px;
            box-shadow: 0 0 0 2px rgba(76, 175, 80, 0.2);
        }
    }
}

/* Body */
.chat-body {
    flex: 1;
    overflow-y: auto;
    background: #fdfdfd;
    padding: 20px;
    display: flex;
    flex-direction: column;

    &::-webkit-scrollbar {
        width: 6px;
    }
    &::-webkit-scrollbar-thumb {
        background: #eee;
        border-radius: 10px;
    }
}

.welcome-banner {
    text-align: center;
    padding: 20px 10px;
    margin-bottom: 20px;
    background: #f8f9fa;
    border-radius: 16px;
    border: 1px dashed #dee2e6;
}

.message-group {
    display: flex;
    margin-bottom: 16px;
    align-self: flex-start;
    max-width: 85%;

    .msg-avatar {
        margin-right: 8px;
        align-self: flex-end;
        background: #f0f0f0;
        border: 1px solid #eee;
    }

    &.is-user {
        align-self: flex-end;
        flex-direction: row-reverse;
        .msg-avatar {
            margin-right: 0;
            margin-left: 8px;
        }
        .message-bubble {
            background: #4a7c59 !important;
            color: #ffffff !important;
            border-radius: 4px 4px 0 4px;
            box-shadow: 0 2px 8px rgba(74, 124, 89, 0.2);
            border: none;
        }
        .message-time {
            text-align: right;
        }
    }
}

.message-bubble {
    padding: 12px 16px;
    background: #fff;
    border-radius: 18px 18px 18px 0;
    font-size: 0.92rem;
    line-height: 1.5;
    color: #2d3436;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
    border: 1px solid #f1f1f1;
    word-break: break-word;
    overflow-wrap: break-word;

    :deep(p) {
        margin-bottom: 8px;
        &:last-child {
            margin-bottom: 0;
        }
    }
    :deep(ul),
    :deep(ol) {
        padding-left: 20px;
        margin-bottom: 8px;
    }
    :deep(table) {
        width: 100%;
        border-collapse: collapse;
        margin: 8px 0;
        font-size: 0.8rem;
        display: block;
        overflow-x: auto;
        border-radius: 8px;
    }
    :deep(th),
    :deep(td) {
        border: 1px solid #e2e8f0;
        padding: 6px 10px;
        text-align: left;
        white-space: nowrap;
    }
    :deep(th) {
        background: #f1f5f9;
        font-weight: 600;
        color: #334155;
    }
}

.message-time {
    font-size: 0.65rem;
    color: #b2bec3;
    margin-top: 6px;
    font-weight: 500;
}

/* Product Showcase List: Carousel cuộn ngang siêu mượt */
.product-showcase-list {
    display: flex;
    flex-direction: row;
    gap: 12px;
    padding: 6px 2px 10px 2px;
    overflow-x: auto;
    scroll-snap-type: x mandatory;
    -webkit-overflow-scrolling: touch;
    width: 100%;
    max-width: 310px;

    &::-webkit-scrollbar {
        height: 4px;
    }
    &::-webkit-scrollbar-thumb {
        background: #cbd5e1;
        border-radius: 10px;
    }
    &::-webkit-scrollbar-track {
        background: transparent;
    }

    :deep(.product-showcase-card) {
        scroll-snap-align: start;
    }
}

/* Inline Quick Suggestions */
.inline-suggestions-list {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    margin-top: 8px;

    .inline-sugg-pill {
        background: #f8fafc;
        border: 1px solid #e2e8f0;
        color: #1e293b;
        font-size: 0.72rem;
        font-weight: 600;
        padding: 4px 10px;
        border-radius: 20px;
        cursor: pointer;
        display: inline-flex;
        align-items: center;
        transition: all 0.2s ease;
        text-align: left;
        line-height: 1.2;

        &:hover {
            background: #edf5f0;
            border-color: #c5dec9;
            color: #4a7c59;
            transform: translateY(-1px);
            box-shadow: none;
        }
    }
}

/* Guest notice banner */
.guest-banner-notice {
    background: #fefce8;
    border-bottom: 1px solid #fef08a;
    color: #854d0e;
    font-size: 0.72rem;
    padding: 5px 12px;
    display: flex;
    align-items: center;
    justify-content: center;
    line-height: 1.2;

    .guest-login-btn {
        background: none;
        border: none;
        color: #4a7c59;
        text-decoration: underline;
        cursor: pointer;
        font-size: 0.72rem;
        padding: 0;
        &:hover {
            color: #3b6648;
        }
    }
}

/* Locked Chat Notice */
.locked-chat-notice {
    background: #fee2e2;
    color: #991b1b;
    border: 1px solid #fca5a5;
    border-radius: 8px;
    padding: 6px 10px;
    font-size: 0.75rem;
    font-weight: 600;
    text-align: center;
    margin-bottom: 8px;
    display: flex;
    align-items: center;
    justify-content: center;
}

/* System Message */
.is-system {
    align-self: center;
    max-width: 95%;
    .system-msg-wrap {
        text-align: center;
        width: 100%;

        &.is-warning {
            .system-msg {
                background: #fff7ed !important;
                border: 1px solid #fdba74 !important;
                color: #c2410c !important;
                font-size: 0.8rem !important;
                font-weight: 500 !important;
                padding: 10px 14px !important;
                border-radius: 12px !important;
                box-shadow: 0 2px 8px rgba(249, 115, 22, 0.12);
                text-align: left;
                display: block;
                line-height: 1.45;

                :deep(p) {
                    margin-bottom: 0;
                }
            }
        }
    }
    .system-msg {
        background: #f1f2f6;
        color: #747d8c;
        font-size: 0.75rem;
        font-weight: 600;
        padding: 6px 16px;
        border-radius: 20px;
        display: inline-block;
    }
}

/* Footer */
.chat-footer {
    padding: 16px 20px;
    background: #fff;
    border-top: 1px solid #f1f1f1;

    .input-container-wrapper {
        background: #f8f9fa;
        border-radius: 16px;
        border: 1px solid #eee;
        transition: all 0.2s ease;
        padding: 5px;

        &:focus-within {
            border-color: #4a7c59;
            background: #fff;
            box-shadow: 0 0 0 2px rgba(74, 124, 89, 0.08);
        }
    }

    .image-preview-container {
        position: relative;
        padding: 8px;
        border-bottom: 1px solid #eee;
        margin-bottom: 4px;

        .image-preview {
            max-height: 100px;
            border-radius: 8px;
            display: block;
        }

        .remove-image-btn {
            position: absolute;
            top: 0;
            left: 0;
            background: rgba(255, 255, 255, 0.9);
            box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
        }
    }

    .input-container {
        display: flex;
        align-items: center;
        background: transparent;
        border-radius: 0;
        padding: 0 5px 0 10px;
        border: none;

        &:focus-within {
            border-color: transparent;
            background: transparent;
            box-shadow: none;
        }

        textarea {
            flex: 1;
            border: none;
            background: transparent;
            padding: 10px 0;
            font-size: 0.9rem;
            resize: none;
            outline: none;
            max-height: 100px;
            color: #2d3436;
            &::placeholder {
                color: #b2bec3;
            }
        }
    }

    .staff-name-label {
        font-size: 0.7rem;
        color: #747d8c;
        margin-bottom: 4px;
        margin-left: 8px;
        font-weight: 500;
    }

    .footer-credit {
        font-size: 0.65rem;
        text-align: center;
        color: #dfe6e9;
        margin-top: 10px;
        font-weight: 600;
        letter-spacing: 0.05em;
        text-transform: uppercase;
    }
}

/* Typing Indicator */
.typing-indicator {
    background: #f1f2f6;
    padding: 12px 16px;
    border-radius: 18px 18px 18px 0;
    display: flex;
    align-items: center;
    gap: 4px;
    span {
        width: 6px;
        height: 6px;
        background: #95a5a6;
        border-radius: 50%;
        animation: typing 1s infinite ease-in-out;
        &:nth-child(2) {
            animation-delay: 0.2s;
        }
        &:nth-child(3) {
            animation-delay: 0.4s;
        }
    }
}

@keyframes typing {
    0%,
    100% {
        transform: translateY(0);
        opacity: 0.4;
    }
    50% {
        transform: translateY(-4px);
        opacity: 1;
    }
}

/* Transitions */
.chat-slide-enter-active,
.chat-slide-leave-active {
    transition: all 0.5s cubic-bezier(0.16, 1, 0.3, 1);
}
.chat-slide-enter-from,
.chat-slide-leave-to {
    opacity: 0;
    transform: translateY(40px) scale(0.95);
    filter: blur(10px);
}

/* Suggestions Panel Styles */
.suggestions-panel {
    position: absolute;
    bottom: 84px;
    left: 16px;
    right: 16px;
    background: #ffffff;
    border-radius: 16px;
    box-shadow:
        0 -8px 24px rgba(0, 0, 0, 0.08),
        0 8px 24px rgba(0, 0, 0, 0.08);
    border: 1px solid rgba(0, 0, 0, 0.06);
    padding: 14px;
    z-index: 10;
}

.handoff-row {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 8px;
    margin-bottom: 12px;
}

.handoff-btn {
    width: 100%;
    background: #f1ede5;
    color: #3a3835;
    border: 1px solid #e6e1d8;
    padding: 8px 10px;
    border-radius: 2px;
    font-size: 0.8rem;
    font-weight: 700;
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    transition: all 0.2s ease;
    white-space: nowrap;

    &:hover {
        background: #4a7c59;
        color: #ffffff;
        border-color: #4a7c59;
        transform: translateY(-1px);
    }

    &:active {
        transform: translateY(0);
    }
}

.zalo-btn {
    background: #0068ff !important;
    color: #ffffff !important;
    border-color: #0068ff !important;
    &:hover {
        background: #0052cc !important;
        border-color: #0052cc !important;
        color: #ffffff !important;
    }
}

.suggestions-title {
    font-size: 0.8rem;
    color: #3a3835;
    font-weight: 700;
    margin-bottom: 8px;
    display: flex;
    align-items: center;
}

.suggestions-list {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    max-height: 180px;
    overflow-y: auto;
    padding-right: 2px;

    &::-webkit-scrollbar {
        width: 4px;
    }
    &::-webkit-scrollbar-thumb {
        background: #e2e8f0;
        border-radius: 4px;
    }
}

.suggestion-pill {
    background: #edf5f0;
    color: #4a7c59;
    border: 1px solid #c5dec9;
    padding: 6px 12px;
    border-radius: 2px;
    font-size: 0.78rem;
    font-weight: 600;
    cursor: pointer;
    display: inline-flex;
    align-items: center;
    transition: all 0.2s ease;
    text-align: left;
    line-height: 1.25;

    &:hover {
        background: #4a7c59;
        color: #ffffff;
        border-color: #4a7c59;
        transform: translateY(-1px);

        .text-primary {
            color: #ffffff !important;
        }
    }

    &.collapse-pill {
        border-style: dashed;
        background: transparent;
        color: #64748b;
        border-color: #cbd5e1;

        &:hover {
            background: #f1ede5;
            color: #3a3835;
            border-color: #94a3b8;
        }
    }
}
</style>
