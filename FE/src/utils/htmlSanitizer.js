import { marked } from 'marked';

const ALLOWED_TAGS = new Set([
    'a',
    'b',
    'blockquote',
    'br',
    'code',
    'div',
    'em',
    'h1',
    'h2',
    'h3',
    'h4',
    'h5',
    'h6',
    'hr',
    'i',
    'img',
    'li',
    'ol',
    'p',
    'pre',
    'span',
    'strong',
    'table',
    'tbody',
    'td',
    'th',
    'thead',
    'tr',
    'u',
    'ul'
]);

const STRIP_CONTENT_TAGS = new Set(['script', 'style', 'iframe', 'object', 'embed', 'noscript', 'template', 'svg', 'math']);

const ALLOWED_ATTRS = new Set(['href', 'src', 'alt', 'title', 'target', 'rel', 'class']);

const URL_ATTRS = new Set(['href', 'src']);

const SAFE_URL_REGEX = /^(https?:\/\/|\/|#|mailto:|tel:)/i;

const isSafeUrl = (value) => {
    const normalized = String(value || '').replace(/[\u0000-\u0020\u007F]/g, '');
    return SAFE_URL_REGEX.test(normalized);
};

const sanitizeNode = (node) => {
    const children = Array.from(node.childNodes);
    for (const child of children) {
        if (child.nodeType === 8) {
            child.remove();
            continue;
        }
        if (child.nodeType !== 1) {
            continue;
        }
        const tag = child.tagName.toLowerCase();
        if (STRIP_CONTENT_TAGS.has(tag)) {
            child.remove();
            continue;
        }
        if (!ALLOWED_TAGS.has(tag)) {
            sanitizeNode(child);
            while (child.firstChild) {
                node.insertBefore(child.firstChild, child);
            }
            child.remove();
            continue;
        }

        for (const attr of Array.from(child.attributes)) {
            const name = attr.name.toLowerCase();
            if (name.startsWith('on') || !ALLOWED_ATTRS.has(name)) {
                child.removeAttribute(attr.name);
                continue;
            }
            if (URL_ATTRS.has(name) && !isSafeUrl(attr.value)) {
                child.removeAttribute(attr.name);
            }
        }

        if (tag === 'a' && child.getAttribute('target') === '_blank') {
            child.setAttribute('rel', 'noopener noreferrer');
        }

        sanitizeNode(child);
    }
};

/**
 * Sanitizes untrusted HTML before passing to v-html to prevent XSS.
 */
export const sanitizeHtml = (rawHtml) => {
    if (!rawHtml) return '';
    const input = String(rawHtml);

    if (typeof DOMParser !== 'undefined') {
        const doc = new DOMParser().parseFromString(input, 'text/html');
        sanitizeNode(doc.body);
        return doc.body.innerHTML;
    }

    // Fallback for non-DOM environments: escape all HTML characters.
    return input.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;').replace(/'/g, '&#39;');
};

/**
 * Renders Markdown to HTML and sanitizes output before v-html rendering.
 */
export const renderSafeMarkdown = (rawText) => {
    if (!rawText) return '';
    const rendered = marked.parse(String(rawText));
    return sanitizeHtml(rendered);
};
