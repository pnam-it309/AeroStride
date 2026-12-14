import { defineStore } from 'pinia';

function getCartStorageKey() {
    try {
        const userStr = sessionStorage.getItem('user');
        if (userStr) {
            const user = JSON.parse(userStr);
            if (user?.username) {
                return `aerostride_cart_${user.username}`;
            }
        }
    } catch (e) {}
    return 'aerostride_cart_guest';
}

const CART_VERSION = 2; // Tăng version khi thay đổi cấu trúc cart
const CART_VERSION_KEY = 'aerostride_cart_version';

/**
 * Kiểm tra và migrate cart data nếu version cũ hơn.
 * Version 1: chỉ lưu {idChiTietSanPham, soLuong}
 * Version 2: lưu đầy đủ metadata {tenSanPham, hinhAnh, tenMauSac, ...}
 */
function loadCartFromStorage() {
    const key = getCartStorageKey();
    const savedVersion = Number.parseInt(localStorage.getItem(CART_VERSION_KEY) || '1', 10);
    if (savedVersion < CART_VERSION) {
        // Clear stale cart data khi đổi cấu trúc
        localStorage.removeItem(key);
        localStorage.setItem(CART_VERSION_KEY, String(CART_VERSION));
        return [];
    }
    return JSON.parse(localStorage.getItem(key)) || [];
}

export const useCartStore = defineStore('cart', {
    state: () => ({
        items: loadCartFromStorage(),
        serverTotal: 0,
        isDrawerOpen: false,
        isSyncing: false
    }),

    getters: {
        cartCount: (state) => state.items.reduce((sum, item) => sum + item.soLuong, 0),
        // Ưu tiên tổng tiền từ server (đã tính giảm giá); nếu chưa có thì tính tạm từ metadata cục bộ
        cartTotal: (state) => {
            if (state.serverTotal > 0) return state.serverTotal;
            return state.items.reduce((sum, item) => {
                const price = item.giaBan || 0;
                return sum + price * item.soLuong;
            }, 0);
        },
        cartItems: (state) => state.items,
        isEmpty: (state) => state.items.length === 0
    },

    actions: {
        /**
         * Lưu toàn bộ thông tin item vào localStorage (bao gồm metadata hiển thị)
         * để drawer có thể hiển thị ngay khi tải lại trang, trước khi sync hoàn tất.
         */
        _persist() {
            const key = getCartStorageKey();
            localStorage.setItem(
                key,
                JSON.stringify(
                    this.items.map((i) => ({
                        idChiTietSanPham: i.idChiTietSanPham,
                        soLuong: i.soLuong,
                        // Lưu metadata để hiển thị ngay khi reload (trước khi sync hoàn tất)
                        tenSanPham: i.tenSanPham || null,
                        hinhAnh: i.hinhAnh || null,
                        tenMauSac: i.tenMauSac || null,
                        tenKichThuoc: i.tenKichThuoc || null,
                        giaBan: i.giaBan || null,
                        giaGoc: i.giaGoc || null,
                        phanTramGiam: i.phanTramGiam || null,
                        tenDotGiamGia: i.tenDotGiamGia || null,
                        soLuongTonKho: i.soLuongTonKho || null
                    }))
                )
            );
        },

        async syncWithBackend() {
            if (this.items.length === 0) {
                this.serverTotal = 0;
                return { success: true };
            }
            this.isSyncing = true;
            try {
                const { dichVuCart } = await import('@/services/public/dichVuCart');
                const result = await dichVuCart.syncCart(this.items);
                if (result) {
                    this.items = result.items;
                    this.serverTotal = result.tongTien;
                    // Sau khi sync, lưu lại localStorage với đầy đủ metadata từ server
                    this._persist();

                    const failedItems = result.items.filter((i) => !i.isAvailable);
                    if (failedItems.length > 0) {
                        return { success: false, message: failedItems[0].message };
                    }
                }
            } catch (e) {
                console.error('Cart sync failed', e);
            } finally {
                this.isSyncing = false;
            }
            return { success: true };
        },

        /**
         * Thêm sản phẩm vào giỏ hàng.
         * @param {Object} product - Thông tin sản phẩm, bao gồm idChiTietSanPham, soLuong,
         *   và metadata hiển thị tùy chọn: tenSanPham, hinhAnh, tenMauSac, tenKichThuoc, giaBan
         */
        async addToCart(product) {
            const existing = this.items.find((i) => i.idChiTietSanPham === product.idChiTietSanPham);
            const currentQty = existing ? existing.soLuong : 0;
            const addingQty = product.soLuong || 1;
            const stock = product.soLuongTonKho;

            // Kiểm tra nếu số lượng thêm vào cộng với số lượng đã có trong giỏ vượt quá tồn kho
            if (stock !== undefined && stock !== null && stock >= 0) {
                if (stock === 0) {
                    return {
                        success: false,
                        message: 'Sản phẩm đã hết hàng trong kho.'
                    };
                }
                if (currentQty >= stock) {
                    return {
                        success: false,
                        message: `Bạn đã thêm toàn bộ ${stock} sản phẩm có sẵn vào giỏ hàng. Không thể thêm tiếp.`
                    };
                }
                if (currentQty + addingQty > stock) {
                    const remaining = stock - currentQty;
                    return {
                        success: false,
                        message: `Kho chỉ còn ${stock} sản phẩm. Bạn đã có ${currentQty} trong giỏ, chỉ có thể thêm tối đa ${remaining} sản phẩm nữa.`
                    };
                }
            }

            if (existing) {
                existing.soLuong += addingQty;
                // Cập nhật metadata nếu được cung cấp
                if (product.tenSanPham) existing.tenSanPham = product.tenSanPham;
                if (product.hinhAnh) existing.hinhAnh = product.hinhAnh;
                if (product.tenMauSac) existing.tenMauSac = product.tenMauSac;
                if (product.tenKichThuoc) existing.tenKichThuoc = product.tenKichThuoc;
                if (product.giaBan) existing.giaBan = product.giaBan;
                if (product.giaGoc) existing.giaGoc = product.giaGoc;
                if (product.phanTramGiam) existing.phanTramGiam = product.phanTramGiam;
                if (product.tenDotGiamGia) existing.tenDotGiamGia = product.tenDotGiamGia;
                if (product.soLuongTonKho !== undefined) existing.soLuongTonKho = product.soLuongTonKho;
            } else {
                this.items.push({
                    idChiTietSanPham: product.idChiTietSanPham,
                    soLuong: addingQty,
                    // Lưu metadata tạm thời để hiển thị ngay trong drawer
                    tenSanPham: product.tenSanPham || null,
                    hinhAnh: product.hinhAnh || null,
                    tenMauSac: product.tenMauSac || null,
                    tenKichThuoc: product.tenKichThuoc || null,
                    giaBan: product.giaBan || null,
                    giaGoc: product.giaGoc || null,
                    phanTramGiam: product.phanTramGiam || null,
                    tenDotGiamGia: product.tenDotGiamGia || null,
                    soLuongTonKho: product.soLuongTonKho || null
                });
            }
            this._persist();
            const syncResult = await this.syncWithBackend();
            if (!syncResult.success) {
                // Nếu backend từ chối (hết hàng...), rollback
                if (existing) {
                    existing.soLuong -= addingQty;
                } else {
                    this.items = this.items.filter((i) => i.idChiTietSanPham !== product.idChiTietSanPham);
                }
                this._persist();
                await this.syncWithBackend();
                return syncResult;
            }
            return { success: true, message: 'Đã thêm vào giỏ hàng' };
        },

        async removeFromCart(idChiTietSanPham) {
            this.items = this.items.filter((i) => i.idChiTietSanPham !== idChiTietSanPham);
            this._persist();
            await this.syncWithBackend();
        },

        async updateQuantity(idChiTietSanPham, soLuong) {
            if (soLuong <= 0) {
                return this.removeFromCart(idChiTietSanPham);
            }
            const item = this.items.find((i) => i.idChiTietSanPham === idChiTietSanPham);
            if (item) {
                const oldQty = item.soLuong;
                item.soLuong = soLuong;
                this._persist();

                const syncResult = await this.syncWithBackend();
                if (!syncResult.success) {
                    item.soLuong = oldQty;
                    this._persist();
                    await this.syncWithBackend();
                    return syncResult;
                }
            }
            return { success: true };
        },

        clearCart() {
            this.items = [];
            this.serverTotal = 0;
            this._persist();
        },

        async reloadCart() {
            this.items = loadCartFromStorage();
            this.serverTotal = 0;
            await this.syncWithBackend();
        },

        openDrawer() {
            this.isDrawerOpen = true;
            void this.syncWithBackend();
        },

        closeDrawer() {
            this.isDrawerOpen = false;
        },

        toggleDrawer() {
            this.isDrawerOpen = !this.isDrawerOpen;
            if (this.isDrawerOpen) {
                void this.syncWithBackend();
            }
        }
    }
});

// Auto-sync cart in realtime when any product variant stock or price is updated
if (typeof window !== 'undefined') {
    window.addEventListener('product-stock-update', (event) => {
        try {
            const store = useCartStore();
            if (store && store.items && store.items.length > 0) {
                const detail = event?.detail;
                if (detail && detail.id) {
                    const affectedItem = store.items.find((i) => String(i.idChiTietSanPham) === String(detail.id));
                    if (affectedItem) {
                        const newStock = Number(detail.soLuongTon) || 0;
                        if (newStock === 0) {
                            void import('@/services/notificationService').then(({ useNotifications }) => {
                                const { addNotification } = useNotifications();
                                addNotification({
                                    title: 'Sản phẩm hết hàng',
                                    subtitle: `Sản phẩm "${affectedItem.tenSanPham || 'trong giỏ hàng'}" vừa hết hàng trong kho.`,
                                    color: 'warning'
                                });
                            });
                        } else if (newStock < affectedItem.soLuong) {
                            void import('@/services/notificationService').then(({ useNotifications }) => {
                                const { addNotification } = useNotifications();
                                addNotification({
                                    title: 'Cập nhật số lượng',
                                    subtitle: `Sản phẩm "${affectedItem.tenSanPham || 'trong giỏ'}" chỉ còn ${newStock} trong kho. Giỏ hàng đã được đồng bộ.`,
                                    color: 'info'
                                });
                            });
                        }
                    }
                }
                void store.syncWithBackend();
            }
        } catch (e) {
            // Ignore error if Pinia not yet ready
        }
    });

    // Ensure websocket connection is active for receiving stock/variant updates
    setTimeout(() => {
        void import('@/services/auth/websocketService').then(({ default: webSocketService }) => {
            if (webSocketService && !webSocketService.connected && !webSocketService.connecting) {
                webSocketService.connect((message) => {
                    if (
                        message &&
                        (message.type === 'PRODUCT_STOCK_UPDATE' ||
                            (message.id && message.soLuongTon !== undefined && message.maChiTietSanPham))
                    ) {
                        try {
                            const store = useCartStore();
                            if (store && store.items && store.items.length > 0) {
                                void store.syncWithBackend();
                            }
                        } catch (e) {}
                    }
                });
            }
        });
    }, 1000);
}
