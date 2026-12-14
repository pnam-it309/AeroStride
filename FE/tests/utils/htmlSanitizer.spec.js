import { describe, it, expect } from 'vitest';
import { sanitizeHtml, renderSafeMarkdown } from '@/utils/htmlSanitizer';

describe('htmlSanitizer', () => {
    it('strips script tags, event handlers, iframes, and javascript URLs', () => {
        const dirty =
            '<p>Hello</p><script>alert(1)</script><img src="x" onerror="alert(2)"><a href="javascript:alert(3)">click</a><iframe src="https://evil.com"></iframe>';
        const clean = sanitizeHtml(dirty);

        expect(clean).toContain('<p>Hello</p>');
        expect(clean).not.toContain('<script');
        expect(clean).not.toContain('onerror');
        expect(clean).not.toContain('javascript:');
        expect(clean).not.toContain('<iframe');
    });

    it('preserves safe links and adds rel=noopener noreferrer for target=_blank', () => {
        const html = '<a href="https://aerostride.me/shoes" target="_blank">Shoes</a>';
        const clean = sanitizeHtml(html);

        expect(clean).toContain('href="https://aerostride.me/shoes"');
        expect(clean).toContain('rel="noopener noreferrer"');
    });

    it('renders safe markdown while blocking injected XSS payloads', () => {
        const md = '**AeroStride** <img src=x onerror=alert(1)> [Shop](https://aerostride.me)';
        const clean = renderSafeMarkdown(md);

        expect(clean).toContain('<strong>AeroStride</strong>');
        expect(clean).toContain('href="https://aerostride.me"');
        expect(clean).not.toContain('onerror');
    });
});
