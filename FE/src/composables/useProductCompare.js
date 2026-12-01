import { ref } from 'vue';

const STORAGE_KEY = 'aerostride_compare_shoes';
const MAX_COMPARE = 3;

const readIds = () => {
    try {
        const raw = localStorage.getItem(STORAGE_KEY);
        const parsed = raw ? JSON.parse(raw) : [];
        return Array.isArray(parsed) ? parsed : [];
    } catch {
        return [];
    }
};

const compareIds = ref(readIds());

const persist = () => {
    try {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(compareIds.value));
    } catch {
        // Ignore storage errors
    }
};

export function useProductCompare() {
    const addCompare = (id) => {
        if (!id) return { added: false, reason: 'invalid' };
        const strId = String(id);
        if (compareIds.value.includes(strId)) return { added: false, reason: 'exists' };
        if (compareIds.value.length >= MAX_COMPARE) return { added: false, reason: 'full' };
        compareIds.value = [...compareIds.value, strId];
        persist();
        return { added: true };
    };

    const removeCompare = (id) => {
        compareIds.value = compareIds.value.filter((x) => x !== String(id));
        persist();
    };

    const clearCompare = () => {
        compareIds.value = [];
        persist();
    };

    return {
        compareIds,
        addCompare,
        removeCompare,
        clearCompare,
        MAX_COMPARE
    };
}
