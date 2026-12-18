import i18n, { getLocaleTag } from '../i18n';

export function formatEnumLabel(value) {
  if (!value) return '-';
  const raw = String(value).trim();
  const key = `enums.${raw}`;
  if (i18n.exists(key)) {
    return i18n.t(key);
  }
  return raw
    .toLowerCase()
    .split('_')
    .map((word) => word.charAt(0).toUpperCase() + word.slice(1))
    .join(' ');
}

export function formatNumber(value, options) {
  if (value === null || value === undefined || Number.isNaN(Number(value))) {
    return '0';
  }
  return new Intl.NumberFormat(getLocaleTag(), options).format(Number(value));
}

export function formatCurrency(amount) {
  const locale = getLocaleTag();
  if (amount === null || amount === undefined || Number.isNaN(Number(amount))) {
    return new Intl.NumberFormat(locale, {
      style: 'currency',
      currency: 'INR',
      maximumFractionDigits: 2,
    }).format(0);
  }
  return new Intl.NumberFormat(locale, {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 2,
  }).format(Number(amount));
}

export function formatDate(value) {
  if (!value) return '-';
  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime())) return String(value);
  return parsed.toLocaleDateString(getLocaleTag(), {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  });
}

export function formatDateTime(value) {
  if (!value) return '-';
  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime())) return String(value);
  return parsed.toLocaleString(getLocaleTag(), {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function isJwtExpired(token) {
  if (!token || typeof token !== 'string') return true;
  const parts = token.split('.');
  if (parts.length !== 3) return true;
  try {
    const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
    const payload = JSON.parse(atob(base64));
    if (!payload.exp) return false;
    return Date.now() >= payload.exp * 1000;
  } catch {
    return true;
  }
}

export function extractApiError(error, fallback) {
  const fallbackMsg = fallback || i18n.t('common.errors.generic');
  if (!error) return fallbackMsg;
  if (!error.response) {
    return i18n.t('common.errors.network');
  }
  const { status, data } = error.response;
  if (data?.errors && typeof data.errors === 'object') {
    const firstFieldError = Object.values(data.errors)[0];
    if (firstFieldError) return String(firstFieldError);
  }
  if (data?.message) return String(data.message);
  if (status === 401) return i18n.t('common.errors.unauthorized');
  if (status === 403) return i18n.t('common.errors.forbidden');
  if (status === 404) return i18n.t('common.errors.notFound');
  if (status === 503) return i18n.t('common.errors.serviceUnavailable');
  return fallbackMsg;
}

export function isServiceUnavailableError(error) {
  return error?.response?.status === 503;
}

const ALLOWED_PHOTO_TYPES = ['image/jpeg', 'image/jpg', 'image/png', 'image/webp'];
const ALLOWED_PHOTO_EXTENSIONS = ['.jpg', '.jpeg', '.png', '.webp'];
export const MAX_PROFILE_PHOTO_BYTES = 5 * 1024 * 1024;

export function validateProfilePhotoFile(file) {
  if (!file) return '';
  const name = String(file.name || '').toLowerCase();
  const hasValidExt = ALLOWED_PHOTO_EXTENSIONS.some((ext) => name.endsWith(ext));
  const mime = String(file.type || '').toLowerCase();
  const hasValidMime = !mime || ALLOWED_PHOTO_TYPES.includes(mime);

  if (!hasValidExt || !hasValidMime) {
    return i18n.t('profile.photo.errors.invalidType');
  }
  if (file.size === 0) {
    return i18n.t('profile.photo.errors.empty');
  }
  if (file.size > MAX_PROFILE_PHOTO_BYTES) {
    return i18n.t('profile.photo.errors.tooLarge');
  }
  return '';
}
