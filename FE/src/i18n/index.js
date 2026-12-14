import { ref } from 'vue';
import vi from './locales/vi';
import en from './locales/en';

export const LOCALE_STORAGE_KEY = 'aerostride_locale';
export const DEFAULT_LOCALE = 'vi';
export const SUPPORTED_LOCALES = ['vi', 'en'];

const MESSAGES = { vi, en };

const detectInitialLocale = () => {
    try {
        const stored = typeof localStorage !== 'undefined' ? localStorage.getItem(LOCALE_STORAGE_KEY) : null;
        if (stored && SUPPORTED_LOCALES.includes(stored)) {
            return stored;
        }
    } catch {
        // Ignore storage errors in restricted browser contexts
    }
    return DEFAULT_LOCALE;
};

const currentLocale = ref(detectInitialLocale());

const resolveNestedKey = (dictionary, key) => {
    if (!dictionary || !key) return undefined;
    return key.split('.').reduce((acc, segment) => (acc && acc[segment] !== undefined ? acc[segment] : undefined), dictionary);
};

const interpolate = (template, params) => {
    if (!params || typeof template !== 'string') return template;
    return template.replace(/\{(\w+)\}/g, (match, token) => (params[token] !== undefined ? String(params[token]) : match));
};

export const getLocale = () => currentLocale.value;

export const setLocale = (nextLocale) => {
    const normalized = SUPPORTED_LOCALES.includes(nextLocale) ? nextLocale : DEFAULT_LOCALE;
    currentLocale.value = normalized;
    try {
        if (typeof localStorage !== 'undefined') {
            localStorage.setItem(LOCALE_STORAGE_KEY, normalized);
        }
        if (typeof document !== 'undefined' && document.documentElement) {
            document.documentElement.lang = normalized;
        }
    } catch {
        // Ignore DOM/storage errors in headless/SSR environments
    }
    return normalized;
};

export const t = (key, params = null, fallback = '') => {
    const activeDict = MESSAGES[currentLocale.value] || MESSAGES[DEFAULT_LOCALE];
    const template = resolveNestedKey(activeDict, key) ?? resolveNestedKey(MESSAGES[DEFAULT_LOCALE], key);
    if (typeof template === 'string') {
        return interpolate(template, params);
    }
    return fallback || key;
};

export const hasTranslationKey = (key) => {
    const activeDict = MESSAGES[currentLocale.value] || MESSAGES[DEFAULT_LOCALE];
    return typeof resolveNestedKey(activeDict, key) === 'string' || typeof resolveNestedKey(MESSAGES[DEFAULT_LOCALE], key) === 'string';
};

export const useI18n = () => ({
    locale: currentLocale,
    t,
    setLocale,
    getLocale,
    supportedLocales: SUPPORTED_LOCALES
});

export const i18nPlugin = {
    install(app) {
        app.config.globalProperties.$t = t;
        app.config.globalProperties.$locale = currentLocale;
        app.config.globalProperties.$setLocale = setLocale;
        setLocale(currentLocale.value);
    }
};

export default i18nPlugin;
