import { useEffect, useRef, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Camera, Eye, EyeOff, Home, Loader2, Sprout, Trash2, UserPlus } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import BrandLogo from '../../components/BrandLogo';
import FarmerAvatar from '../../components/FarmerAvatar';
import LanguageSelector from '../../components/LanguageSelector';
import SafeAgriImage from '../../components/SafeAgriImage';
import StatusAlert from '../../components/StatusAlert';
import { BotanicalLeafSilhouette } from '../../components/AgriDecorations';
import { useAuth } from '../../hooks/useAuth';
import { extractApiError, validateProfilePhotoFile } from '../../utils/formatters';
import ricePaddyImg from '../../assets/photos/rice-paddy.jpg';

const INITIAL_FORM = {
  fullName: '',
  email: '',
  phone: '',
  password: '',
  state: '',
  district: '',
  village: '',
};

export default function RegisterPage() {
  const { t } = useTranslation();
  const { register } = useAuth();
  const navigate = useNavigate();
  const redirectTimerRef = useRef(null);
  const photoInputRef = useRef(null);

  const [form, setForm] = useState(INITIAL_FORM);
  const [photoFile, setPhotoFile] = useState(null);
  const [photoPreview, setPhotoPreview] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  useEffect(() => {
    return () => {
      if (redirectTimerRef.current) {
        clearTimeout(redirectTimerRef.current);
      }
    };
  }, []);

  useEffect(() => {
    return () => {
      if (photoPreview) {
        URL.revokeObjectURL(photoPreview);
      }
    };
  }, [photoPreview]);

  const handlePhotoChange = (e) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;

    const photoError = validateProfilePhotoFile(file);
    if (photoError) {
      setError(photoError);
      return;
    }

    setError('');
    setPhotoFile(file);
    setPhotoPreview(URL.createObjectURL(file));
  };

  const handleRemovePhoto = () => {
    setPhotoFile(null);
    setPhotoPreview('');
  };

  const handleChange = (field) => (e) => {
    setForm((prev) => ({ ...prev, [field]: e.target.value }));
  };

  const validate = () => {
    if (!form.fullName.trim() || !form.email.trim() || !form.phone.trim() || !form.password ||
        !form.state.trim() || !form.district.trim() || !form.village.trim()) {
      return t('auth.register.errors.required');
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) {
      return t('auth.register.errors.invalidEmail');
    }
    if (!/^[6-9]\d{9}$/.test(form.phone.trim())) {
      return t('auth.register.errors.invalidPhone');
    }
    if (form.password.length < 6) {
      return t('auth.register.errors.shortPassword');
    }
    return '';
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');

    const validationError = validate();
    if (validationError) {
      setError(validationError);
      return;
    }

    setSubmitting(true);
    try {
      await register(
        {
          fullName: form.fullName.trim(),
          email: form.email.trim(),
          phone: form.phone.trim(),
          password: form.password,
          state: form.state.trim(),
          district: form.district.trim(),
          village: form.village.trim(),
        },
        photoFile,
      );
      setSuccess(t('auth.register.successMessage'));
      setForm(INITIAL_FORM);
      setPhotoFile(null);
      setPhotoPreview('');
      redirectTimerRef.current = setTimeout(() => navigate('/login'), 1300);
    } catch (err) {
      setError(extractApiError(err, t('auth.register.errors.failed')));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#E8DCC4] kn-grain-pattern flex items-center justify-center p-4 sm:p-6 lg:p-10">
      <motion.div
        initial={{ opacity: 0, y: 18 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.45 }}
        className="w-full max-w-6xl grid lg:grid-cols-12 rounded-3xl overflow-hidden border border-[#C5AE82] shadow-2xl bg-[#F2E9D6]"
      >
        {/* Left Paddy Terrace Visual Panel */}
        <div className="hidden lg:flex lg:col-span-5 relative flex-col justify-between p-8 bg-[#164E4A] text-[#FAF4E8]">
          <SafeAgriImage
            src={ricePaddyImg}
            alt={t('auth.register.imgAlt')}
            loading="eager"
            className="absolute inset-0 h-full w-full object-cover opacity-55"
          />
          <div className="absolute inset-0 bg-gradient-to-t from-[#113C39]/95 via-[#164E4A]/70 to-[#164E4A]/80" />
          <div className="pointer-events-none absolute -right-4 bottom-2 opacity-20">
            <BotanicalLeafSilhouette className="h-32 w-32 text-[#657C52]" />
          </div>

          <div className="relative z-10">
            <BrandLogo light />
          </div>

          <div className="relative z-10 space-y-3">
            <span className="inline-flex items-center gap-1.5 rounded-full bg-[#C47752]/20 border border-[#C47752]/45 px-3 py-1 text-xs font-bold text-[#E8DCC4]">
              <Sprout className="h-3.5 w-3.5 text-[#C47752]" />
              {t('auth.register.badge')}
            </span>
            <h2 className="text-2xl font-extrabold text-[#FAF4E8] leading-snug">
              {t('auth.register.panelTitle')}
            </h2>
            <p className="text-sm text-[#E8DCC4]/90 leading-relaxed">
              {t('auth.register.panelDesc')}
            </p>
          </div>
        </div>

        {/* Right Form Panel */}
        <div className="lg:col-span-7 p-6 sm:p-10">
          <div className="flex items-center justify-between gap-2 mb-6">
            <div className="lg:hidden">
              <BrandLogo />
            </div>
            <div className="ml-auto flex items-center gap-2">
              <LanguageSelector variant="surface" />
              <Link
                to="/"
                className="inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-sm font-semibold text-[#657C52] hover:bg-[#D8C39A] hover:text-[#164E4A] transition-colors"
              >
                <Home className="h-4 w-4" />
                {t('nav.home')}
              </Link>
            </div>
          </div>

          <h1 className="text-2xl font-extrabold text-[#164E4A]">{t('auth.register.title')}</h1>
          <p className="mt-1 text-sm text-[#657C52]">
            {t('auth.register.subtitle')}
          </p>

          <div className="mt-5 space-y-3">
            {error && <StatusAlert type="error" message={error} onClose={() => setError('')} />}
            {success && <StatusAlert type="success" message={success} />}
          </div>

          <form onSubmit={handleSubmit} className="mt-5 grid gap-4 sm:grid-cols-2" noValidate>
            <div className="sm:col-span-2 flex flex-wrap items-center gap-4 rounded-2xl border border-[#D8C39A] bg-[#E8DCC4]/55 p-4">
              <FarmerAvatar src={photoPreview} name={form.fullName || t('enums.FARMER')} size="lg" />
              <div className="flex-1 min-w-[200px]">
                <p className="text-sm font-semibold text-[#164E4A]">{t('auth.register.photoTitle')}</p>
                <p className="text-xs text-[#657C52] mt-0.5">
                  {t('auth.register.photoHint')}
                </p>
                <div className="mt-2.5 flex flex-wrap items-center gap-2">
                  <input
                    ref={photoInputRef}
                    type="file"
                    accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp"
                    onChange={handlePhotoChange}
                    className="hidden"
                    aria-label={t('auth.register.uploadPhoto')}
                  />
                  <button
                    type="button"
                    onClick={() => photoInputRef.current?.click()}
                    className="kn-btn-secondary py-1.5 px-3 text-xs"
                  >
                    <Camera className="h-3.5 w-3.5" />
                    {photoFile ? t('auth.register.changePhoto') : t('auth.register.uploadPhoto')}
                  </button>
                  {photoFile && (
                    <button
                      type="button"
                      onClick={handleRemovePhoto}
                      className="inline-flex items-center gap-1 rounded-xl border border-[#C47752]/50 px-3 py-1.5 text-xs font-semibold text-[#C47752] hover:bg-[#C47752]/10 transition-colors cursor-pointer"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                      {t('auth.register.removePhoto')}
                    </button>
                  )}
                </div>
              </div>
            </div>

            <div className="sm:col-span-2">
              <label htmlFor="fullName" className="block text-sm font-semibold text-[#164E4A] mb-1.5">
                {t('auth.register.fullNameLabel')}
              </label>
              <input
                id="fullName"
                type="text"
                required
                value={form.fullName}
                onChange={handleChange('fullName')}
                placeholder={t('auth.register.fullNamePlaceholder')}
                className="kn-input"
              />
            </div>

            <div>
              <label htmlFor="email" className="block text-sm font-semibold text-[#164E4A] mb-1.5">
                {t('auth.register.emailLabel')}
              </label>
              <input
                id="email"
                type="email"
                required
                value={form.email}
                onChange={handleChange('email')}
                placeholder={t('auth.register.emailPlaceholder')}
                className="kn-input"
              />
            </div>

            <div>
              <label htmlFor="phone" className="block text-sm font-semibold text-[#164E4A] mb-1.5">
                {t('auth.register.phoneLabel')}
              </label>
              <input
                id="phone"
                type="tel"
                maxLength={10}
                required
                value={form.phone}
                onChange={handleChange('phone')}
                placeholder={t('auth.register.phonePlaceholder')}
                className="kn-input"
              />
            </div>

            <div className="sm:col-span-2">
              <label htmlFor="password" className="block text-sm font-semibold text-[#164E4A] mb-1.5">
                {t('auth.register.passwordLabel')}
              </label>
              <div className="relative">
                <input
                  id="password"
                  type={showPassword ? 'text' : 'password'}
                  required
                  value={form.password}
                  onChange={handleChange('password')}
                  placeholder={t('auth.register.passwordPlaceholder')}
                  className="kn-input pr-11"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword((prev) => !prev)}
                  className="absolute right-3 top-1/2 -translate-y-1/2 text-[#657C52] hover:text-[#164E4A] cursor-pointer"
                  aria-label={showPassword ? t('auth.login.hidePassword') : t('auth.login.showPassword')}
                >
                  {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                </button>
              </div>
            </div>

            <div>
              <label htmlFor="state" className="block text-sm font-semibold text-[#164E4A] mb-1.5">
                {t('auth.register.stateLabel')}
              </label>
              <input
                id="state"
                type="text"
                required
                value={form.state}
                onChange={handleChange('state')}
                placeholder={t('auth.register.statePlaceholder')}
                className="kn-input"
              />
            </div>

            <div>
              <label htmlFor="district" className="block text-sm font-semibold text-[#164E4A] mb-1.5">
                {t('auth.register.districtLabel')}
              </label>
              <input
                id="district"
                type="text"
                required
                value={form.district}
                onChange={handleChange('district')}
                placeholder={t('auth.register.districtPlaceholder')}
                className="kn-input"
              />
            </div>

            <div className="sm:col-span-2">
              <label htmlFor="village" className="block text-sm font-semibold text-[#164E4A] mb-1.5">
                {t('auth.register.villageLabel')}
              </label>
              <input
                id="village"
                type="text"
                required
                value={form.village}
                onChange={handleChange('village')}
                placeholder={t('auth.register.villagePlaceholder')}
                className="kn-input"
              />
            </div>

            <div className="sm:col-span-2 pt-2">
              <button type="submit" disabled={submitting} className="kn-btn-primary w-full py-3">
                {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <UserPlus className="h-4 w-4" />}
                {submitting ? t('auth.register.submitting') : t('auth.register.submit')}
              </button>
            </div>
          </form>

          <p className="mt-6 text-center text-sm text-[#657C52]">
            {t('auth.register.haveAccount')}{' '}
            <Link to="/login" className="font-bold text-[#C47752] hover:text-[#164E4A] underline underline-offset-2">
              {t('auth.register.signInHere')}
            </Link>
          </p>
        </div>
      </motion.div>
    </div>
  );
}
