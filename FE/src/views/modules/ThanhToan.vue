<script setup>
import { ref, onMounted } from 'vue';
import { dichVuThanhToan } from '@/services/sales/dichVuThanhToan';
import { formatCurrency, formatDate } from '@/utils/formatters';
import { useToastStore } from '@/stores/toastStore';
import { useI18n } from '@/i18n';
import TableEmptyState from '@/components/common/TableEmptyState.vue';

const toastStore = useToastStore();
const { t } = useI18n();

const loading = ref(false);
const transactions = ref([]);
const paymentMethods = ref([]);
const selectedTab = ref('transactions');
const searchQuery = ref('');
const detailDialog = ref(false);
const selectedTransaction = ref(null);
const statistics = ref({
    totalRevenue: 0,
    todayRevenue: 0,
    successfulPayments: 0,
    failedPayments: 0,
    refundAmount: 0
});

const pagination = ref({
    page: 1,
    itemsPerPage: 10,
    total: 0
});

const loadTransactions = async () => {
    loading.value = true;
    try {
        const params = {
            page: Math.max(pagination.value.page - 1, 0),
            size: pagination.value.itemsPerPage,
            search: searchQuery.value.trim() || undefined
        };
        const response = await dichVuThanhToan.layGiaoDichThanhToan(params);
        const items = Array.isArray(response) ? response : response?.content || [];
        transactions.value = items;
        pagination.value.total = typeof response?.totalElements === 'number' ? response.totalElements : items.length;
    } catch (error) {
        console.error('Error loading transactions:', error);
        toastStore.showToast(t('payment.loadError'), 'error');
    } finally {
        loading.value = false;
    }
};

const loadPaymentMethods = async () => {
    loading.value = true;
    try {
        paymentMethods.value = await dichVuThanhToan.layPhuongThucThanhToan();
    } catch (error) {
        console.error('Error loading payment methods:', error);
        toastStore.showToast(t('payment.methodsError'), 'error');
    } finally {
        loading.value = false;
    }
};

const loadStatistics = async () => {
    try {
        statistics.value = await dichVuThanhToan.layThongKeThanhToan();
    } catch (error) {
        console.error('Error loading statistics:', error);
        toastStore.showToast(t('payment.statsError'), 'error');
    }
};

const openDetail = (transaction) => {
    selectedTransaction.value = transaction;
    detailDialog.value = true;
};

const getStatusColor = (status) => {
    switch (status) {
        case 'success':
            return 'success';
        case 'failed':
            return 'error';
        case 'pending':
            return 'warning';
        case 'refunded':
            return 'info';
        default:
            return 'grey';
    }
};

const getStatusText = (status) => {
    switch (status) {
        case 'success':
            return t('payment.statusMap.success');
        case 'failed':
            return t('payment.statusMap.failed');
        case 'pending':
            return t('payment.statusMap.pending');
        case 'refunded':
            return t('payment.statusMap.refunded');
        default:
            return t('payment.statusMap.unknown');
    }
};

const handleSearch = () => {
    pagination.value.page = 1;
    if (selectedTab.value === 'transactions') {
        void loadTransactions();
    }
};

onMounted(() => {
    void loadTransactions();
    void loadStatistics();
});
</script>

<template>
    <div class="pa-6 font-body">
        <!-- Header -->
        <div class="header-section mb-8">
            <div>
                <h1 class="text-h4 font-weight-bold text-dark mb-1">{{ t('payment.title') }}</h1>
                <p class="text-subtitle-1 text-slate-500">{{ t('payment.subtitle') }}</p>
            </div>
        </div>
        <!-- Statistics Cards -->
        <v-row class="mb-4">
            <v-col cols="12" sm="6" md="3">
                <v-card class="premium-card pa-6 h-100">
                    <div class="d-flex align-center justify-space-between mb-2">
                        <div class="icon-blob bg-primary-light">
                            <v-icon color="primary">mdi-currency-usd</v-icon>
                        </div>
                    </div>
                    <div>
                        <p class="text-caption text-slate-500 text-uppercase mb-1">{{ t('payment.totalRevenue') }}</p>
                        <p class="text-h5 font-weight-bold text-dark">{{ formatCurrency(statistics.totalRevenue) }}</p>
                    </div>
                </v-card>
            </v-col>
            <v-col cols="12" sm="6" md="3">
                <v-card class="premium-card pa-6 h-100">
                    <div class="d-flex align-center justify-space-between mb-2">
                        <div class="icon-blob bg-success-light">
                            <v-icon color="success">mdi-trending-up</v-icon>
                        </div>
                    </div>
                    <div>
                        <p class="text-caption text-slate-500 text-uppercase mb-1">{{ t('payment.todayRevenue') }}</p>
                        <p class="text-h5 font-weight-bold text-dark">{{ formatCurrency(statistics.todayRevenue) }}</p>
                    </div>
                </v-card>
            </v-col>
            <v-col cols="12" sm="6" md="3">
                <v-card class="premium-card pa-6 h-100">
                    <div class="d-flex align-center justify-space-between mb-2">
                        <div class="icon-blob bg-info-light">
                            <v-icon color="info">mdi-check-circle</v-icon>
                        </div>
                    </div>
                    <div>
                        <p class="text-caption text-slate-500 text-uppercase mb-1">{{ t('payment.successfulPayments') }}</p>
                        <p class="text-h5 font-weight-bold text-dark">{{ statistics.successfulPayments }} {{ t('payment.txSuffix') }}</p>
                    </div>
                </v-card>
            </v-col>
            <v-col cols="12" sm="6" md="3">
                <v-card class="premium-card pa-6 h-100">
                    <div class="d-flex align-center justify-space-between mb-2">
                        <div class="icon-blob bg-warning-light">
                            <v-icon color="warning">mdi-cash-refund</v-icon>
                        </div>
                    </div>
                    <div>
                        <p class="text-caption text-slate-500 text-uppercase mb-1">{{ t('payment.refundAmount') }}</p>
                        <p class="text-h5 font-weight-bold text-dark">{{ formatCurrency(statistics.refundAmount) }}</p>
                    </div>
                </v-card>
            </v-col>
        </v-row>

        <!-- Content Tabs -->
        <v-card class="premium-card mt-6">
            <v-tabs
                v-model="selectedTab"
                class="equal-tabs bg-slate-50"
                color="primary"
                @update:model-value="selectedTab === 'methods' ? loadPaymentMethods() : loadTransactions()"
            >
                <v-tab value="transactions">{{ t('payment.transactionsTab') }}</v-tab>
                <v-tab value="methods">{{ t('payment.methodsTab') }}</v-tab>
            </v-tabs>

            <v-divider></v-divider>

            <!-- Search & Filters -->
            <div v-if="selectedTab === 'transactions'" class="pa-6 pb-0">
                <div class="filter-field-label">{{ t('payment.searchLabel') }}</div>
                <v-text-field
                    v-model="searchQuery"
                    :placeholder="t('payment.searchPlaceholder')"
                    prepend-inner-icon="mdi-magnify"
                    variant="outlined"
                    density="compact"
                    hide-details
                    class="bg-white"
                    @keyup.enter="handleSearch"
                ></v-text-field>
            </div>

            <!-- Transactions Table -->
            <v-card-text v-if="selectedTab === 'transactions'" class="pa-0">
                <div class="admin-table-container border-0 rounded-0 mt-4 overflow-hidden">
                    <table class="native-admin-table">
                        <thead>
                            <tr>
                                <th class="header-cell">{{ t('payment.code') }}</th>
                                <th class="header-cell">{{ t('payment.customer') }}</th>
                                <th class="header-cell text-right">{{ t('payment.amount') }}</th>
                                <th class="header-cell">{{ t('payment.method') }}</th>
                                <th class="header-cell">{{ t('payment.status') }}</th>
                                <th class="header-cell">{{ t('payment.createdAt') }}</th>
                                <th class="header-cell text-right">{{ t('payment.actions') }}</th>
                            </tr>
                        </thead>
                        <tbody>
                            <tr v-if="loading">
                                <td colspan="7" class="text-center py-12">
                                    <v-progress-circular indeterminate color="primary"></v-progress-circular>
                                </td>
                            </tr>
                            <TableEmptyState
                                v-else-if="transactions.length === 0"
                                :colspan="7"
                                :text="t('payment.empty')"
                                icon="mdi-receipt-outline"
                            />
                            <tr v-for="transaction in transactions" :key="transaction.id" class="data-row">
                                <td class="data-cell">
                                    <span class="mono-font">{{ transaction.transactionCode }}</span>
                                </td>
                                <td class="data-cell">{{ transaction.customerName }}</td>
                                <td class="data-cell text-right text-primary">{{ formatCurrency(transaction.amount) }}</td>
                                <td class="data-cell">{{ transaction.paymentMethod }}</td>
                                <td class="data-cell">
                                    <v-chip
                                        :color="getStatusColor(transaction.status)"
                                        variant="tonal"
                                        size="small"
                                        class="status-chip px-3"
                                    >
                                        {{ getStatusText(transaction.status) }}
                                    </v-chip>
                                </td>
                                <td class="data-cell text-slate-500">{{ formatDate(transaction.createdAt) }}</td>
                                <td class="data-cell text-right">
                                    <div class="action-controls justify-end">
                                        <v-btn icon class="action-icon-btn" color="info" @click="openDetail(transaction)">
                                            <v-icon size="20">mdi-eye</v-icon>
                                        </v-btn>
                                    </div>
                                </td>
                            </tr>
                        </tbody>
                    </table>
                </div>

                <!-- Pagination -->
                <div class="pa-6 pt-0 d-flex justify-end">
                    <v-pagination
                        v-if="pagination.total > pagination.itemsPerPage"
                        v-model="pagination.page"
                        :length="Math.ceil(pagination.total / pagination.itemsPerPage)"
                        @update:model-value="loadTransactions"
                        density="compact"
                        active-color="primary"
                    ></v-pagination>
                </div>
            </v-card-text>

            <!-- Payment Methods -->
            <v-card-text v-if="selectedTab === 'methods'" class="pa-6">
                <v-row>
                    <v-col v-for="method in paymentMethods" :key="method.id" cols="12" sm="6" md="4">
                        <v-card class="pa-5 border rounded-xl bg-slate-50 hover-addr-card h-100">
                            <div class="d-flex align-center justify-space-between mb-4">
                                <div class="icon-blob" :class="method.status === 'active' ? 'bg-primary-light' : 'bg-slate-200'">
                                    <v-icon :color="method.status === 'active' ? 'primary' : 'slate-500'">{{ method.icon }}</v-icon>
                                </div>
                                <v-chip :color="method.status === 'active' ? 'success' : 'error'" variant="tonal" size="x-small">
                                    {{ method.status === 'active' ? t('payment.active') : t('payment.inactive') }}
                                </v-chip>
                            </div>
                            <h3 class="text-h6 font-weight-bold text-dark mb-1">{{ method.name }}</h3>
                            <p class="text-body-2 text-slate-500 leading-relaxed">{{ method.description }}</p>
                        </v-card>
                    </v-col>
                </v-row>
            </v-card-text>
        </v-card>

        <!-- Transaction Detail Dialog -->
        <v-dialog v-model="detailDialog" max-width="520">
            <v-card v-if="selectedTransaction" class="rounded-xl pa-2">
                <v-card-title class="d-flex justify-space-between align-center pa-6">
                    <span class="font-weight-bold text-dark">{{ t('payment.detailTitle') }}</span>
                    <v-btn icon="mdi-close" variant="text" @click="detailDialog = false"></v-btn>
                </v-card-title>
                <v-card-text class="px-6 pb-4">
                    <div class="d-flex flex-column ga-3">
                        <div class="d-flex justify-space-between">
                            <span class="text-slate-500">{{ t('payment.code') }}</span>
                            <span class="font-weight-bold mono-font">{{ selectedTransaction.transactionCode }}</span>
                        </div>
                        <div v-if="selectedTransaction.orderCode" class="d-flex justify-space-between">
                            <span class="text-slate-500">{{ t('payment.orderCode') }}</span>
                            <span class="font-weight-bold mono-font">{{ selectedTransaction.orderCode }}</span>
                        </div>
                        <div v-if="selectedTransaction.externalCode" class="d-flex justify-space-between">
                            <span class="text-slate-500">{{ t('payment.externalCode') }}</span>
                            <span class="font-weight-bold mono-font">{{ selectedTransaction.externalCode }}</span>
                        </div>
                        <div class="d-flex justify-space-between">
                            <span class="text-slate-500">{{ t('payment.customer') }}</span>
                            <span class="font-weight-medium">{{ selectedTransaction.customerName }}</span>
                        </div>
                        <div class="d-flex justify-space-between">
                            <span class="text-slate-500">{{ t('payment.amount') }}</span>
                            <span class="font-weight-bold text-primary">{{ formatCurrency(selectedTransaction.amount) }}</span>
                        </div>
                        <div class="d-flex justify-space-between">
                            <span class="text-slate-500">{{ t('payment.method') }}</span>
                            <span>{{ selectedTransaction.paymentMethod }}</span>
                        </div>
                        <div v-if="selectedTransaction.transactionType" class="d-flex justify-space-between">
                            <span class="text-slate-500">{{ t('payment.transactionType') }}</span>
                            <span>{{ selectedTransaction.transactionType }}</span>
                        </div>
                        <div class="d-flex justify-space-between align-center">
                            <span class="text-slate-500">{{ t('payment.status') }}</span>
                            <v-chip :color="getStatusColor(selectedTransaction.status)" variant="tonal" size="small">
                                {{ getStatusText(selectedTransaction.status) }}
                            </v-chip>
                        </div>
                        <div class="d-flex justify-space-between">
                            <span class="text-slate-500">{{ t('payment.createdAt') }}</span>
                            <span>{{ formatDate(selectedTransaction.createdAt) }}</span>
                        </div>
                        <div v-if="selectedTransaction.note" class="pt-2 border-t">
                            <div class="text-caption text-slate-500 mb-1">{{ t('payment.note') }}</div>
                            <div class="text-body-2">{{ selectedTransaction.note }}</div>
                        </div>
                    </div>
                </v-card-text>
                <v-card-actions class="px-6 pb-5">
                    <v-spacer></v-spacer>
                    <v-btn color="primary" variant="flat" class="rounded-lg px-6" @click="detailDialog = false">
                        {{ t('payment.close') }}
                    </v-btn>
                </v-card-actions>
            </v-card>
        </v-dialog>
    </div>
</template>

<style scoped>
.bg-info-light {
    background: #e0f2fe;
}

.bg-warning-light {
    background: #fff7ed;
}

.bg-primary-light {
    background: #eff6ff;
}

.bg-success-light {
    background: #ecfdf5;
}
</style>
