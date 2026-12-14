import { useHead, useSeoMeta as useUnheadSeoMeta } from '@unhead/vue';
import { ref, computed } from 'vue';

const DEFAULTS = {
    siteName: 'AeroStride',
    titleSuffix: ' | AeroStride',
    description: 'AeroStride - Cửa hàng giày thể thao chính hãng. Mua sắm giày Nike, Adidas, Puma với giá tốt nhất, giao hàng toàn quốc.',
    image: '/favicon.png',
    type: 'website',
    locale: 'vi_VN',
    twitterCard: 'summary_large_image'
};

export function useSeoMeta() {
    const title = ref(DEFAULTS.siteName);
    const description = ref(DEFAULTS.description);
    const image = ref(DEFAULTS.image);
    const url = ref(typeof window !== 'undefined' ? window.location.href : '');
    const type = ref(DEFAULTS.type);
    const jsonLd = ref(null);

    const fullTitle = computed(() => {
        const raw = (title.value || '').trim();
        if (!raw || raw === DEFAULTS.siteName) return DEFAULTS.siteName;
        if (raw.endsWith(DEFAULTS.titleSuffix) || raw.includes(`| ${DEFAULTS.siteName}`)) {
            return raw;
        }
        return `${raw}${DEFAULTS.titleSuffix}`;
    });

    // Call useUnheadSeoMeta and useHead synchronously during setup!
    useUnheadSeoMeta({
        title: fullTitle,
        description: description,
        ogTitle: fullTitle,
        ogDescription: description,
        ogImage: image,
        ogUrl: url,
        ogType: type,
        ogSiteName: DEFAULTS.siteName,
        ogLocale: DEFAULTS.locale,
        twitterCard: DEFAULTS.twitterCard,
        twitterTitle: fullTitle,
        twitterDescription: description,
        twitterImage: image
    });

    useHead({
        link: computed(() => [
            {
                rel: 'canonical',
                href: url.value
            }
        ]),
        script: computed(() =>
            jsonLd.value
                ? [
                      {
                          type: 'application/ld+json',
                          innerHTML: JSON.stringify(jsonLd.value)
                              .replace(/</g, '\\u003c')
                              .replace(/>/g, '\\u003e')
                              .replace(/&/g, '\\u0026')
                      }
                  ]
                : []
        )
    });

    function setSeoMeta(config = {}) {
        if (config.title) title.value = config.title;
        if (config.description) description.value = config.description;
        if (config.image) image.value = config.image;
        if (config.url) url.value = config.url;
        if (config.type) type.value = config.type;
        if (config.jsonLd) jsonLd.value = config.jsonLd;
    }

    function setProductSeo(product) {
        if (!product) return;

        const pTitle = product.tenSanPham || DEFAULTS.siteName;
        const desc = product.moTaChiTiet || product.moTa || product.moTaNgan;
        const pDescription = desc
            ? desc.substring(0, 160)
            : `Mua ${product.tenSanPham} chính hãng tại AeroStride. ${product.tenThuongHieu || ''}. Giao hàng nhanh, đổi trả miễn phí.`;

        const firstImage =
            product.hinhAnh ||
            product.variants?.[0]?.hinhAnh ||
            product.variants?.[0]?.images?.[0]?.duongDanAnh ||
            'https://aerostride.me/favicon.png';
        const resolvedImage =
            firstImage.startsWith('http://') || firstImage.startsWith('https://')
                ? firstImage
                : `https://aerostride.me${firstImage.startsWith('/') ? '' : '/'}${firstImage}`;
        const canonicalUrl = typeof window !== 'undefined' ? window.location.href : 'https://aerostride.me/';
        const minPrice = product.giaBanThapNhat ?? product.minPrice ?? product.variants?.[0]?.giaBan ?? 0;
        const totalStock = Array.isArray(product.variants) ? product.variants.reduce((sum, v) => sum + (v.soLuong || 0), 0) : 1;

        const pJsonLd = {
            '@context': 'https://schema.org',
            '@type': 'Product',
            name: product.tenSanPham,
            description: pDescription,
            image: resolvedImage,
            brand: {
                '@type': 'Brand',
                name: product.tenThuongHieu || 'AeroStride'
            },
            sku: product.maSanPham || '',
            offers: {
                '@type': 'Offer',
                url: canonicalUrl,
                priceCurrency: 'VND',
                price: minPrice,
                availability: totalStock > 0 ? 'https://schema.org/InStock' : 'https://schema.org/OutOfStock',
                seller: {
                    '@type': 'Organization',
                    name: 'AeroStride'
                }
            }
        };

        setSeoMeta({
            title: pTitle,
            description: pDescription,
            image: resolvedImage,
            type: 'product',
            jsonLd: pJsonLd,
            url: canonicalUrl
        });
    }

    function resetSeo() {
        title.value = DEFAULTS.siteName;
        description.value = DEFAULTS.description;
        image.value = DEFAULTS.image;
        url.value = typeof window !== 'undefined' ? window.location.href : '';
        type.value = DEFAULTS.type;
        jsonLd.value = null;
    }

    return {
        setSeoMeta,
        setProductSeo,
        resetSeo
    };
}
