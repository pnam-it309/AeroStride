export const DANH_GIA_STATUS = {
    ALL: 'ALL',
    PENDING: 'PENDING',
    APPROVED: 'APPROVED',
    REJECTED: 'REJECTED',
    SPAM: 'SPAM'
};

export const DANH_GIA_STATUS_LABELS = {
    [DANH_GIA_STATUS.ALL]: 'Tất cả',
    [DANH_GIA_STATUS.PENDING]: 'Chờ duyệt',
    [DANH_GIA_STATUS.APPROVED]: 'Đã duyệt',
    [DANH_GIA_STATUS.REJECTED]: 'Từ chối',
    [DANH_GIA_STATUS.SPAM]: 'Spam'
};

export const DANH_GIA_RATING_OPTIONS = [
    { title: 'Tất cả số sao', value: null },
    { title: '5 sao (Xuất sắc)', value: 5 },
    { title: '4 sao (Tốt)', value: 4 },
    { title: '3 sao (Bình thường)', value: 3 },
    { title: '2 sao (Kém)', value: 2 },
    { title: '1 sao (Rất tệ)', value: 1 }
];

export const getDanhGiaStatusChip = (status) => {
    switch (status) {
        case DANH_GIA_STATUS.APPROVED:
            return { text: DANH_GIA_STATUS_LABELS[DANH_GIA_STATUS.APPROVED], icon: 'mdi-check-circle', chipClass: 'status-chip-active' };
        case DANH_GIA_STATUS.REJECTED:
            return { text: DANH_GIA_STATUS_LABELS[DANH_GIA_STATUS.REJECTED], icon: 'mdi-close-circle', chipClass: 'status-chip-inactive' };
        case DANH_GIA_STATUS.SPAM:
            return { text: DANH_GIA_STATUS_LABELS[DANH_GIA_STATUS.SPAM], icon: 'mdi-alert-circle', chipClass: 'status-chip-draft' };
        case DANH_GIA_STATUS.PENDING:
        default:
            return { text: DANH_GIA_STATUS_LABELS[DANH_GIA_STATUS.PENDING], icon: 'mdi-clock-outline', chipClass: 'status-chip-pending' };
    }
};
