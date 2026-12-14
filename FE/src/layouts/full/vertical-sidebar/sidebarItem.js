import {
    BasketIcon,
    PackageIcon,
    UsersIcon,
    ReceiptIcon,
    UserCheckIcon,
    ChartBarIcon,
    TagIcon,
    TicketIcon,
    ShapeIcon,
    FolderIcon,
    BoxIcon,
    MessagesIcon,
    CalendarIcon,
    ClockIcon,
    HistoryIcon,
    StarIcon
} from 'vue-tabler-icons';
import { PATH } from '@/router/routePaths';
import { APP_ROLES } from '@/constants/appConstants';

const sidebarItem = [
    {
        titleKey: 'sidebar.analytics',
        icon: ChartBarIcon,
        BgColor: 'error',
        to: PATH.THONG_KE,
        roles: [APP_ROLES.ADMIN]
    },
    {
        titleKey: 'sidebar.sales',
        icon: BasketIcon,
        BgColor: 'success',
        to: PATH.BAN_HANG,
        roles: [APP_ROLES.ADMIN, APP_ROLES.STAFF]
    },
    {
        titleKey: 'sidebar.orders',
        icon: ReceiptIcon,
        BgColor: 'warning',
        to: PATH.HOA_DON,
        roles: [APP_ROLES.ADMIN, APP_ROLES.STAFF]
    },
    {
        titleKey: 'sidebar.returns',
        icon: HistoryIcon,
        BgColor: 'error',
        to: PATH.DOI_TRA,
        roles: [APP_ROLES.ADMIN, APP_ROLES.STAFF]
    },
    {
        titleKey: 'sidebar.productsGroup',
        icon: PackageIcon,
        BgColor: 'info',
        roles: [APP_ROLES.ADMIN],
        children: [
            { titleKey: 'sidebar.products', icon: PackageIcon, to: PATH.SAN_PHAM, BgColor: 'info', roles: [APP_ROLES.ADMIN] },
            { titleKey: 'sidebar.variants', icon: BoxIcon, to: PATH.BIEN_THE_SAN_PHAM, BgColor: 'success', roles: [APP_ROLES.ADMIN] },
            { titleKey: 'sidebar.inventory', icon: HistoryIcon, to: PATH.LICH_SU_KHO, BgColor: 'warning', roles: [APP_ROLES.ADMIN] }
        ]
    },
    {
        titleKey: 'sidebar.attributesGroup',
        icon: ShapeIcon,
        BgColor: 'purple',
        roles: [APP_ROLES.ADMIN],
        children: [
            { titleKey: 'sidebar.brands', icon: TagIcon, to: `${PATH.THUOC_TINH}/thuong-hieu`, BgColor: 'purple', roles: [APP_ROLES.ADMIN] },
            { titleKey: 'sidebar.origins', icon: TagIcon, to: `${PATH.THUOC_TINH}/xuat-xu`, BgColor: 'purple', roles: [APP_ROLES.ADMIN] },
            { titleKey: 'sidebar.purposes', icon: TagIcon, to: `${PATH.THUOC_TINH}/muc-dich-chay`, BgColor: 'purple', roles: [APP_ROLES.ADMIN] },
            { titleKey: 'sidebar.materials', icon: TagIcon, to: `${PATH.THUOC_TINH}/chat-lieu`, BgColor: 'purple', roles: [APP_ROLES.ADMIN] },
            { titleKey: 'sidebar.soles', icon: TagIcon, to: `${PATH.THUOC_TINH}/de-giay`, BgColor: 'purple', roles: [APP_ROLES.ADMIN] },
            { titleKey: 'sidebar.collars', icon: TagIcon, to: `${PATH.THUOC_TINH}/co-giay`, BgColor: 'purple', roles: [APP_ROLES.ADMIN] },
            { titleKey: 'sidebar.colors', icon: TagIcon, to: `${PATH.THUOC_TINH}/mau-sac`, BgColor: 'purple', roles: [APP_ROLES.ADMIN] },
            { titleKey: 'sidebar.sizes', icon: TagIcon, to: `${PATH.THUOC_TINH}/kich-thuoc`, BgColor: 'purple', roles: [APP_ROLES.ADMIN] }
        ]
    },
    {
        titleKey: 'sidebar.vouchers',
        icon: TicketIcon,
        BgColor: 'pink',
        to: PATH.PHIEU_GIAM_GIA,
        roles: [APP_ROLES.ADMIN]
    },
    {
        titleKey: 'sidebar.promotions',
        icon: TagIcon,
        BgColor: 'orange',
        to: PATH.DOT_GIAM_GIA,
        roles: [APP_ROLES.ADMIN]
    },
    {
        titleKey: 'sidebar.customers',
        icon: UsersIcon,
        BgColor: 'primary',
        to: PATH.KHACH_HANG,
        roles: [APP_ROLES.ADMIN, APP_ROLES.STAFF]
    },
    {
        titleKey: 'sidebar.staff',
        icon: UserCheckIcon,
        BgColor: 'secondary',
        to: PATH.NHAN_VIEN,
        roles: [APP_ROLES.ADMIN]
    },
    {
        titleKey: 'sidebar.reviews',
        icon: StarIcon,
        BgColor: 'warning',
        to: PATH.DANH_GIA,
        roles: [APP_ROLES.ADMIN, APP_ROLES.STAFF]
    },
    {
        titleKey: 'sidebar.content',
        icon: FolderIcon,
        BgColor: 'teal',
        to: PATH.CMS_NOI_DUNG,
        roles: [APP_ROLES.ADMIN, APP_ROLES.STAFF]
    },
    {
        titleKey: 'sidebar.chat',
        icon: MessagesIcon,
        BgColor: 'indigo',
        to: PATH.QUAN_LY_CHAT,
        roles: [APP_ROLES.ADMIN, APP_ROLES.STAFF]
    },
    {
        titleKey: 'sidebar.contacts',
        icon: MessagesIcon,
        BgColor: 'info',
        to: PATH.LIEN_HE,
        roles: [APP_ROLES.ADMIN, APP_ROLES.STAFF]
    },
    {
        titleKey: 'sidebar.scheduleGroup',
        icon: CalendarIcon,
        BgColor: 'teal',
        roles: [APP_ROLES.ADMIN, APP_ROLES.STAFF],
        children: [
            {
                titleKey: 'sidebar.workSchedule',
                icon: CalendarIcon,
                to: PATH.LICH_LAM_VIEC,
                BgColor: 'teal',
                roles: [APP_ROLES.ADMIN, APP_ROLES.STAFF]
            },
            { titleKey: 'sidebar.shiftHandover', icon: ClockIcon, to: PATH.BAN_GIAO_CA, BgColor: 'teal', roles: [APP_ROLES.STAFF] },
            { titleKey: 'sidebar.shifts', icon: ClockIcon, to: PATH.LICH_CA_LAM, BgColor: 'teal', roles: [APP_ROLES.ADMIN] },
            { titleKey: 'sidebar.activityLog', icon: HistoryIcon, to: PATH.LICH_SU_HOAT_DONG, BgColor: 'teal', roles: [APP_ROLES.ADMIN] }
        ]
    }
];

export default sidebarItem;
