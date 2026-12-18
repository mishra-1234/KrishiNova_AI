import { useCallback, useEffect, useRef, useState } from 'react';
import { Camera, Loader2, RefreshCw, Save, ShieldCheck, Trash2 } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import ConfirmDialog from '../../components/ConfirmDialog';
import FarmerAvatar from '../../components/FarmerAvatar';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusAlert from '../../components/StatusAlert';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { useAuth } from '../../hooks/useAuth';
import { farmerService } from '../../services/farmerService';
import {
  extractApiError,
  formatDateTime,
  formatEnumLabel,
  validateProfilePhotoFile,
} from '../../utils/formatters';

export default function FarmerProfilePage() {
  const { t } = useTranslation();
  const { profilePhotoSrc, updateStoredUser } = useAuth();
  const fileInputRef = useRef(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [photoBusy, setPhotoBusy] = useState(false);
  const [confirmRemoveOpen, setConfirmRemoveOpen] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [profile, setProfile] = useState(null);
  const [form, setForm] = useState({
    fullName: '',
    phone: '',
    state: '',
    district: '',
    village: '',
  });

  const loadProfile = useCallback(async () => {
    try {
      const res = await farmerService.getProfile();
      const farmer = res?.farmer;
      setProfile(farmer);
      setError('');
      if (farmer) {
        setForm({
          fullName: farmer.fullName || '',
          phone: farmer.phone || '',
          state: farmer.state || '',
          district: farmer.district || '',
          village: farmer.village || '',
        });
      }
    } catch (err) {
      setError(extractApiError(err, t('profile.errors.load')));
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) loadProfile();
    });
    return () => {
      active = false;
    };
  }, [loadProfile]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    if (!/^[6-9]\d{9}$/.test(form.phone.trim())) {
      setError(t('profile.errors.invalidPhone'));
      return;
    }
    setSaving(true);
    try {
      const res = await farmerService.updateProfile({
        fullName: form.fullName.trim(),
        phone: form.phone.trim(),
        state: form.state.trim(),
        district: form.district.trim(),
        village: form.village.trim(),
      });
      const updated = res?.farmer;
      if (updated) {
        setProfile(updated);
        updateStoredUser(updated);
      }
      setSuccess(t('profile.messages.updated'));
    } catch (err) {
      setError(extractApiError(err, t('profile.errors.update')));
    } finally {
      setSaving(false);
    }
  };

  const handlePhotoSelected = async (e) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;

    setError('');
    setSuccess('');
    const validationErr = validateProfilePhotoFile(file);
    if (validationErr) {
      setError(validationErr);
      return;
    }

    setPhotoBusy(true);
    try {
      const res = await farmerService.uploadProfilePhoto(file);
      const updated = res?.farmer;
      if (updated) {
        setProfile(updated);
        updateStoredUser(updated);
      }
      setSuccess(t('profile.messages.photoUpdated'));
    } catch (err) {
      setError(extractApiError(err, t('profile.errors.photoUpload')));
    } finally {
      setPhotoBusy(false);
    }
  };

  const handleRemovePhotoConfirm = async () => {
    setPhotoBusy(true);
    setError('');
    setSuccess('');
    try {
      const res = await farmerService.removeProfilePhoto();
      const updated = res?.farmer;
      if (updated) {
        setProfile(updated);
        updateStoredUser(updated);
      }
      setConfirmRemoveOpen(false);
      setSuccess(t('profile.messages.photoRemoved'));
    } catch (err) {
      setError(extractApiError(err, t('profile.errors.photoRemove')));
    } finally {
      setPhotoBusy(false);
    }
  };

  if (loading) return <LoadingSpinner label={t('profile.loading')} />;

  return (
    <div className="space-y-6 max-w-3xl">
      <AgriModuleBanner
        image={AGRI_MEDIA.farmerGrains}
        badge={t('profile.bannerBadge')}
        title={t('profile.title')}
        subtitle={t('profile.subtitle')}
      />

      {error && (
        <div className="space-y-2">
          <StatusAlert type="error" message={error} onClose={() => setError('')} />
          <button
            type="button"
            onClick={() => {
              setLoading(true);
              loadProfile();
            }}
            className="kn-btn-secondary text-xs py-1.5"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            {t('common.retry')}
          </button>
        </div>
      )}
      {success && <StatusAlert type="success" message={success} onClose={() => setSuccess('')} />}

      <div className="kn-card p-6">
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-[#D8C39A] pb-5 mb-6">
          <div className="flex flex-wrap items-center gap-4">
            <FarmerAvatar
              src={profilePhotoSrc}
              name={profile?.fullName || t('enums.FARMER')}
              size="xl"
            />
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <p className="text-base font-bold text-[#164E4A]">{profile?.fullName}</p>
                <span className="inline-flex items-center gap-1 rounded-full bg-[#164E4A] px-2.5 py-0.5 text-[11px] font-bold text-[#E8DCC4]">
                  <ShieldCheck className="h-3 w-3 text-[#C47752]" />
                  {profile?.active ? t('profile.activeAccount') : t('profile.inactiveAccount')}
                </span>
              </div>
              <p className="text-xs text-[#657C52]">
                {profile?.email} · {t('profile.rolePrefix', { role: formatEnumLabel(profile?.role || 'FARMER') })}
              </p>

              <div className="mt-2.5 flex flex-wrap items-center gap-2">
                <input
                  ref={fileInputRef}
                  type="file"
                  accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp"
                  onChange={handlePhotoSelected}
                  className="hidden"
                  aria-label={t('profile.addPhoto')}
                />
                <button
                  type="button"
                  disabled={photoBusy}
                  onClick={() => fileInputRef.current?.click()}
                  className="kn-btn-secondary py-1.5 px-3 text-xs"
                >
                  {photoBusy ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <Camera className="h-3.5 w-3.5" />}
                  {profile?.profilePhotoUrl ? t('profile.editPhoto') : t('profile.addPhoto')}
                </button>
                {profile?.profilePhotoUrl && (
                  <button
                    type="button"
                    disabled={photoBusy}
                    onClick={() => setConfirmRemoveOpen(true)}
                    className="inline-flex items-center gap-1 rounded-xl border border-[#C47752]/50 px-3 py-1.5 text-xs font-semibold text-[#C47752] hover:bg-[#C47752]/10 transition-colors cursor-pointer"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                    {t('profile.removePhoto')}
                  </button>
                )}
              </div>
              <p className="mt-1 text-[11px] text-[#657C52]">
                {t('profile.photoHint')}
              </p>
            </div>
          </div>
          <span className="text-xs font-medium text-[#C47752]">
            {t('profile.memberSince', { date: formatDateTime(profile?.createdAt) })}
          </span>
        </div>

        <form onSubmit={handleSubmit} className="grid gap-4 sm:grid-cols-2">
          <div>
            <label className="block text-sm font-semibold text-[#164E4A] mb-1.5">{t('profile.emailLocked')}</label>
            <input type="email" value={profile?.email || ''} disabled className="kn-input bg-[#D8C39A]/70 text-[#657C52]" />
          </div>
          <div>
            <label className="block text-sm font-semibold text-[#164E4A] mb-1.5">{t('profile.roleLocked')}</label>
            <input type="text" value={formatEnumLabel(profile?.role || 'FARMER')} disabled className="kn-input bg-[#D8C39A]/70 text-[#657C52]" />
          </div>

          <div>
            <label className="block text-sm font-medium text-[#164E4A] mb-1.5">{t('profile.fullName')}</label>
            <input
              type="text"
              required
              value={form.fullName}
              onChange={(e) => setForm((p) => ({ ...p, fullName: e.target.value }))}
              className="kn-input"
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-[#164E4A] mb-1.5">{t('profile.phone')}</label>
            <input
              type="tel"
              maxLength={10}
              required
              value={form.phone}
              onChange={(e) => setForm((p) => ({ ...p, phone: e.target.value }))}
              className="kn-input"
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-[#164E4A] mb-1.5">{t('profile.state')}</label>
            <input
              type="text"
              required
              value={form.state}
              onChange={(e) => setForm((p) => ({ ...p, state: e.target.value }))}
              className="kn-input"
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-[#164E4A] mb-1.5">{t('profile.district')}</label>
            <input
              type="text"
              required
              value={form.district}
              onChange={(e) => setForm((p) => ({ ...p, district: e.target.value }))}
              className="kn-input"
            />
          </div>

          <div className="sm:col-span-2">
            <label className="block text-sm font-medium text-[#164E4A] mb-1.5">{t('profile.village')}</label>
            <input
              type="text"
              required
              value={form.village}
              onChange={(e) => setForm((p) => ({ ...p, village: e.target.value }))}
              className="kn-input"
            />
          </div>

          <div className="sm:col-span-2 pt-2">
            <button type="submit" disabled={saving} className="kn-btn-primary">
              {saving ? <Loader2 className="h-4 w-4 animate-spin" /> : <Save className="h-4 w-4" />}
              {saving ? t('profile.savingChanges') : t('profile.saveProfile')}
            </button>
          </div>
        </form>
      </div>

      <ConfirmDialog
        open={confirmRemoveOpen}
        title={t('profile.removeDialogTitle')}
        message={t('profile.removeDialogMessage')}
        confirmLabel={t('profile.removePhoto')}
        loading={photoBusy}
        onConfirm={handleRemovePhotoConfirm}
        onCancel={() => setConfirmRemoveOpen(false)}
      />
    </div>
  );
}
