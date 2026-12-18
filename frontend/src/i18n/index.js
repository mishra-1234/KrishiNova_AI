import i18n from 'i18next';
import { initReactI18next } from 'react-i18next';
import en from './locales/en.json';
import or from './locales/or.json';
import hi from './locales/hi.json';

export const LANGUAGE_STORAGE_KEY = 'kn_language';

export const SUPPORTED_LANGUAGES = [
  { code: 'en', name: 'English', nativeLabel: 'English', locale: 'en-IN' },
  { code: 'or', name: 'Odia', nativeLabel: 'ଓଡ଼ିଆ', locale: 'or-IN' },
  { code: 'hi', name: 'Hindi', nativeLabel: 'हिन्दी', locale: 'hi-IN' },
];

const LOCALE_MAP = {
  en: 'en-IN',
  or: 'or-IN',
  hi: 'hi-IN',
};

function getInitialLanguage() {
  try {
    const saved = localStorage.getItem(LANGUAGE_STORAGE_KEY);
    if (saved && LOCALE_MAP[saved]) {
      return saved;
    }
  } catch {
    // Ignore storage access errors in restricted environments
  }
  return 'en';
}

export function getLocaleTag(langCode) {
  const code = (langCode || i18n.resolvedLanguage || i18n.language || 'en').split('-')[0];
  return LOCALE_MAP[code] || 'en-IN';
}

const initialLanguage = getInitialLanguage();

i18n.use(initReactI18next).init({
  resources: {
    en: { translation: en },
    or: { translation: or },
    hi: { translation: hi },
  },
  lng: initialLanguage,
  fallbackLng: 'en',
  interpolation: {
    escapeValue: false,
  },
});

if (typeof document !== 'undefined') {
  document.documentElement.lang = initialLanguage;
}

i18n.on('languageChanged', (lng) => {
  const normalized = LOCALE_MAP[lng] ? lng : 'en';
  try {
    localStorage.setItem(LANGUAGE_STORAGE_KEY, normalized);
  } catch {
    // Ignore storage access errors
  }
  if (typeof document !== 'undefined') {
    document.documentElement.lang = normalized;
    document.title = i18n.t('meta.title');
  }
});

export default i18n;
