import { en } from './en';
import { vi } from './vi';

export type Locale = 'vi' | 'en';

export const DEFAULT_LOCALE: Locale = 'vi';

const dictionaries = { vi, en } as const;

let activeLocale: Locale = DEFAULT_LOCALE;

export function getActiveLocale(): Locale {
  return activeLocale;
}

export function setActiveLocale(next: Locale): void {
  activeLocale = isSupportedLocale(next) ? next : DEFAULT_LOCALE;
}

type NestedKeyOf<T> = {
  [K in keyof T & string]: T[K] extends Record<string, string>
    ? `${K}.${keyof T[K] & string}`
    : K;
}[keyof T & string];

export type TranslationKey = NestedKeyOf<typeof vi>;

export function isSupportedLocale(value: string | null | undefined): value is Locale {
  return value === 'vi' || value === 'en';
}

export function translate(
  locale: Locale,
  key: TranslationKey,
  params?: Record<string, string | number>,
): string {
  const [section, item] = key.split('.') as [keyof typeof vi, string];
  const activeDict = dictionaries[locale] as Record<string, Record<string, string>>;
  const fallbackDict = dictionaries[DEFAULT_LOCALE] as Record<string, Record<string, string>>;

  const template = activeDict?.[section]?.[item] ?? fallbackDict?.[section]?.[item] ?? key;

  if (!params) {
    return template;
  }

  return Object.entries(params).reduce<string>(
    (acc, [paramKey, paramValue]) => acc.replaceAll(`{{${paramKey}}}`, String(paramValue)),
    template,
  );
}

export { vi, en };
