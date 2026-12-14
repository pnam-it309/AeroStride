<script setup>
import { ref, computed, onMounted } from 'vue';
import MainHeader from '@/components/shared/MainHeader.vue';
import MainFooter from '@/components/shared/MainFooter.vue';
import CustomerChat from '@/components/shared/CustomerChat.vue';
import StorePageHeader from '@/components/shared/StorePageHeader.vue';
import LogoClient from '@/layouts/full/logo/LogoClient.vue';
import { useSeoMeta } from '@/composables/useSeoMeta';

const { setSeoMeta } = useSeoMeta();
const searchQuery = ref('');
const selectedCategoryKey = ref('');

const normalizeText = (str) =>
    String(str || '')
        .toLowerCase()
        .normalize('NFD')
        .replace(/[\u0300-\u036f]/g, '')
        .replace(/đ/g, 'd')
        .trim();

const categories = [
    { key: 'shipping', icon: 'mdi-truck-delivery-outline', title: 'Vận chuyển & Giao nhận' },
    { key: 'return', icon: 'mdi-sync', title: 'Đổi trả 30 ngày' },
    { key: 'privacy', icon: 'mdi-shield-lock-outline', title: 'Chính sách bảo mật' },
    { key: 'terms', icon: 'mdi-file-document-check-outline', title: 'Điều khoản dịch vụ' }
];

const faqs = [
    {
        key: 'return',
        title: 'Chính sách Đổi trả & Hoàn tiền (30 Ngày)',
        items: [
            {
                q: 'Chính sách đổi trả của AeroStride như thế nào?',
                a: 'AeroStride hỗ trợ đổi size, đổi mẫu hoặc hoàn tiền miễn phí trong vòng 30 ngày kể từ ngày nhận hàng với điều kiện sản phẩm còn nguyên tem mác, chưa qua sử dụng ngoài trời và có hộp đi kèm.'
            },
            {
                q: 'Quy trình đổi trả hàng diễn ra như thế nào?',
                a: 'Quý khách vui lòng liên hệ hotline 0986 525 959 hoặc chat trực tiếp qua khung Zalo / Live Chat trên website. Shipper sẽ đến tận nơi nhận lại hàng và giao đôi mới cho quý khách.'
            },
            {
                q: 'Bao lâu thì tôi nhận được tiền hoàn?',
                a: 'Sau khi cửa hàng nhận lại sản phẩm và kiểm tra hợp lệ, khoản tiền sẽ được hoàn về tài khoản ngân hàng hoặc ví điện tử của quý khách trong vòng 24 - 48 giờ làm việc.'
            }
        ]
    },
    {
        key: 'privacy',
        title: 'Chính sách Bảo mật Thông tin',
        items: [
            {
                q: 'Thông tin cá nhân của tôi được bảo mật như thế nào?',
                a: 'AeroStride cam kết bảo mật tuyệt đối 100% dữ liệu cá nhân, số điện thoại, địa chỉ nhận hàng và lịch sử giao dịch của khách hàng theo tiêu chuẩn an toàn thông tin quốc tế. Chúng tôi không bao giờ chia sẻ thông tin cho bên thứ ba.'
            },
            {
                q: 'Bảo mật thanh toán trực tuyến qua VNPay ra sao?',
                a: 'Mọi giao dịch thanh toán online được mã hóa chuẩn SSL 256-bit qua cổng thanh toán VNPay được Ngân hàng Nhà nước cấp phép, đảm bảo an toàn tuyệt đối cho tài khoản của quý khách.'
            }
        ]
    },
    {
        key: 'terms',
        title: 'Điều khoản Dịch vụ & Cam kết',
        items: [
            {
                q: 'Cam kết hàng chính hãng tại AeroStride',
                a: '100% sản phẩm giày thể thao tại AeroStride (Nike, Adidas, Puma, Mizuno, Asics...) đều được nhập khẩu chính ngạch với đầy đủ hóa đơn, tem chống hàng giả và bảo hành chính hãng trọn đời đối với keo dán và đế giày.'
            },
            {
                q: 'Quyền lợi khi mua sắm tại AeroStride',
                a: 'Quý khách được đồng kiểm hàng trước khi thanh toán (mở hộp xem giày, thử size), tích điểm thành viên nhận voucher giảm giá và được hỗ trợ đổi trả linh hoạt 30 ngày.'
            }
        ]
    },
    {
        key: 'shipping',
        title: 'Vận chuyển & Giao nhận Toàn Quốc',
        items: [
            {
                q: 'Thời gian giao hàng là bao lâu?',
                a: 'Đối với khu vực nội thành Hà Nội và TP.HCM, thời gian giao hàng hỏa tốc trong 2H hoặc 24H. Đối với các tỉnh thành khác trên toàn quốc từ 2 - 3 ngày làm việc.'
            },
            {
                q: 'Phí vận chuyển được tính như thế nào?',
                a: 'AeroStride miễn phí vận chuyển toàn quốc cho mọi đơn hàng có giá trị từ 500.000 VNĐ. Với đơn hàng dưới mức này, phí vận chuyển đồng giá ưu đãi là 30.000 VNĐ.'
            }
        ]
    }
];

const toggleCategory = (key) => {
    selectedCategoryKey.value = selectedCategoryKey.value === key ? '' : key;
};

const filteredFaqs = computed(() => {
    const kw = normalizeText(searchQuery.value);
    return faqs
        .filter((section) => !selectedCategoryKey.value || section.key === selectedCategoryKey.value)
        .map((section) => {
            if (!kw) return section;
            const titleMatch = normalizeText(section.title).includes(kw);
            const matchedItems = section.items.filter((item) => normalizeText(item.q).includes(kw) || normalizeText(item.a).includes(kw));
            if (titleMatch && matchedItems.length === 0) return section;
            return { ...section, items: matchedItems };
        })
        .filter((section) => section.items.length > 0);
});

const resetHelpFilters = () => {
    searchQuery.value = '';
    selectedCategoryKey.value = '';
};

onMounted(() => {
    window.scrollTo(0, 0);
    setSeoMeta({
        title: 'Trợ Giúp & FAQ | AeroStride',
        description: 'Trung tâm trợ giúp AeroStride. Tìm câu trả lời cho mọi thắc mắc về vận chuyển, thanh toán, đổi trả và bảo hành.'
    });
});
</script>

<template>
    <div class="app-container sw-page bg-white min-vh-100">
        <MainHeader />

        <main class="main-content">
            <!-- Unified Store Page Header -->
            <StorePageHeader
                kicker="01 // TRUNG TÂM HỖ TRỢ"
                title="Trung tâm trợ giúp"
                subtitle="Giải đáp nhanh chóng các thắc mắc về vận chuyển, đổi trả 30 ngày và bảo mật tài khoản."
                :breadcrumbs="[{ label: 'Trung tâm hỗ trợ' }]"
            >
                <template #right>
                    <div style="min-width: 280px; width: 340px; max-width: 100%">
                        <v-text-field
                            v-model="searchQuery"
                            placeholder="Tìm câu hỏi (đổi trả, giao hàng...)"
                            variant="outlined"
                            rounded="0"
                            density="compact"
                            prepend-inner-icon="mdi-magnify"
                            hide-details
                            class="search-input"
                            bg-color="white"
                            color="#4a7c59"
                            maxlength="100"
                        ></v-text-field>
                    </div>
                </template>
            </StorePageHeader>

            <v-container class="py-12" style="max-width: 1120px">
                <!-- Categories Grid -->
                <v-row class="mb-12" justify="center">
                    <v-col v-for="(cat, i) in categories" :key="i" cols="6" sm="3">
                        <v-card
                            class="text-center pa-6 hover-card cursor-pointer h-100 d-flex flex-column align-center justify-center"
                            elevation="0"
                            :style="
                                selectedCategoryKey === cat.key
                                    ? 'border: 2px solid var(--sw-accent); border-radius: 2px; background: var(--sw-accent-soft)'
                                    : 'border: 1px solid var(--sw-border); border-radius: 2px; background: var(--sw-surface)'
                            "
                            @click="toggleCategory(cat.key)"
                        >
                            <v-icon size="42" color="#4a7c59" class="mb-3">{{ cat.icon }}</v-icon>
                            <h3 class="text-subtitle-1 font-weight-bold" style="color: var(--sw-title)">{{ cat.title }}</h3>
                        </v-card>
                    </v-col>
                </v-row>

                <!-- FAQ Section -->
                <div class="max-w-800 mx-auto">
                    <div class="d-flex align-center justify-space-between flex-wrap ga-3 mb-8">
                        <h2 class="text-h4 font-weight-bold mb-0" style="color: var(--sw-title)">Câu hỏi thường gặp</h2>
                        <v-btn
                            v-if="searchQuery || selectedCategoryKey"
                            variant="outlined"
                            color="#4a7c59"
                            size="small"
                            rounded="0"
                            class="text-none font-weight-bold"
                            @click="resetHelpFilters"
                        >
                            Hiển thị tất cả
                        </v-btn>
                    </div>

                    <div
                        v-if="filteredFaqs.length === 0"
                        class="text-center pa-10 bg-white mb-10"
                        style="border: 1px solid var(--sw-border); border-radius: 2px"
                    >
                        <v-icon size="48" color="#757069" class="mb-3">mdi-help-circle-outline</v-icon>
                        <p class="text-subtitle-1 font-weight-bold mb-2" style="color: var(--sw-title)">Không tìm thấy câu hỏi phù hợp</p>
                        <p class="text-body-2 mb-4" style="color: var(--sw-muted)">Thử từ khóa khác hoặc xem toàn bộ câu hỏi thường gặp.</p>
                        <v-btn
                            color="#4a7c59"
                            variant="flat"
                            rounded="0"
                            class="text-none font-weight-bold text-white"
                            @click="resetHelpFilters"
                        >
                            Đặt lại bộ lọc
                        </v-btn>
                    </div>

                    <div v-for="(section, idx) in filteredFaqs" :key="idx" class="mb-10">
                        <h3 class="text-h6 font-weight-bold mb-4" style="color: var(--sw-accent)">{{ section.title }}</h3>
                        <v-expansion-panels
                            variant="accordion"
                            class="overflow-hidden"
                            style="border: 1px solid var(--sw-border); border-radius: 2px"
                        >
                            <v-expansion-panel v-for="(item, itemIdx) in section.items" :key="itemIdx" elevation="0" class="border-b">
                                <v-expansion-panel-title class="font-weight-bold text-body-1 py-4" style="color: var(--sw-title)">
                                    {{ item.q }}
                                </v-expansion-panel-title>
                                <v-expansion-panel-text
                                    class="text-body-1 pt-4 pb-4 leading-relaxed"
                                    style="background: var(--sw-surface); color: var(--sw-ink-2)"
                                >
                                    {{ item.a }}
                                </v-expansion-panel-text>
                            </v-expansion-panel>
                        </v-expansion-panels>
                    </div>

                    <!-- Contact Banner -->
                    <v-card
                        class="pa-8 text-center mt-12"
                        elevation="0"
                        style="
                            background: var(--sw-surface);
                            border: 1px solid var(--sw-border);
                            border-top: 3px solid var(--sw-accent);
                            border-radius: 2px;
                        "
                    >
                        <v-icon size="48" color="#4a7c59" class="mb-4">mdi-headset</v-icon>
                        <h3 class="text-h5 font-weight-bold mb-2" style="color: var(--sw-title)">Vẫn cần hỗ trợ?</h3>
                        <p class="text-body-1 mb-6" style="color: var(--sw-ink-2)">
                            Đội ngũ chăm sóc khách hàng của chúng tôi luôn sẵn sàng 24/7
                        </p>
                        <v-btn
                            color="#4a7c59"
                            variant="flat"
                            size="large"
                            rounded="0"
                            class="font-weight-bold text-none text-white px-8"
                            to="/lien-he"
                        >
                            Liên hệ ngay
                        </v-btn>
                    </v-card>
                </div>
            </v-container>
        </main>

        <MainFooter />

        <CustomerChat />
    </div>
</template>

<style scoped>
.main-content {
    padding-top: var(--sw-header-offset, 108px);
}

@media (max-width: 959px) {
    .main-content {
        padding-top: var(--sw-header-offset-mobile, 92px);
    }
}

.search-input {
    max-width: 600px;
}

.hover-card {
    transition:
        transform 0.2s ease,
        border-color 0.2s ease;
}
.hover-card:hover {
    transform: translateY(-4px);
    border-color: var(--sw-accent) !important;
}

.max-w-800 {
    max-width: 800px;
}

.leading-relaxed {
    line-height: 1.7;
}
</style>
