import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Eye, EyeOff, Home, Loader2, LogIn, Wheat } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import BrandLogo from '../../components/BrandLogo';
import LanguageSelector from '../../components/LanguageSelector';
import SafeAgriImage from '../../components/SafeAgriImage';
import StatusAlert from '../../components/StatusAlert';
import { WheatStalkIllustration } from '../../components/AgriDecorations';
import { useAuth } from '../../hooks/useAuth';
import { extractApiError } from '../../utils/formatters';
import farmerGrainsImg from '../../assets/photos/farmer-grains.jpg';

export default function LoginPage() {
  const { t } = useTranslation();
  const { login, sessionNotice, clearSessionNotice } = useAuth();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    clearSessionNotice();

    const trimmedEmail = email.trim();
    if (!trimmedEmail || !password) {
      setError(t('auth.login.errors.missingCredentials'));
      return;
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmedEmail)) {
      setError(t('auth.login.errors.invalidEmail'));
      return;
    }

    setSubmitting(true);
    try {
      const loggedInUser = await login({ email: trimmedEmail, password });
      const destination = loggedInUser?.role === 'ADMIN' ? '/admin/dashboard' : '/farmer/dashboard';
      navigate(destination, { replace: true });
    } catch (err) {
      setError(extractApiError(err, t('auth.login.errors.failed')));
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
        className="w-full max-w-5xl grid lg:grid-cols-12 rounded-3xl overflow-hidden border border-[#C5AE82] shadow-2xl bg-[#F2E9D6]"
      >
        {/* Left Agricultural Photography Panel */}
        <div className="hidden lg:flex lg:col-span-5 relative flex-col justify-between p-8 bg-[#164E4A] text-[#FAF4E8]">
          <SafeAgriImage
            src={farmerGrainsImg}
            alt={t('auth.login.imgAlt')}
            loading="eager"
            className="absolute inset-0 h-full w-full object-cover opacity-55"
          />
          <div className="absolute inset-0 bg-gradient-to-t from-[#113C39]/95 via-[#164E4A]/70 to-[#164E4A]/80" />
          <div className="pointer-events-none absolute -right-4 bottom-2 opacity-20">
            <WheatStalkIllustration className="h-36 w-36 text-[#C47752]" />
          </div>

          <div className="relative z-10">
            <BrandLogo light />
          </div>

          <div className="relative z-10 space-y-3">
            <span className="inline-flex items-center gap-1.5 rounded-full bg-[#C47752]/20 border border-[#C47752]/45 px-3 py-1 text-xs font-bold text-[#E8DCC4]">
              <Wheat className="h-3.5 w-3.5 text-[#C47752]" />
              {t('auth.login.badge')}
            </span>
            <h2 className="text-2xl font-extrabold text-[#FAF4E8] leading-snug">
              {t('auth.login.panelTitle')}
            </h2>
            <p className="text-sm text-[#E8DCC4]/90 leading-relaxed">
              {t('auth.login.panelDesc')}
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

          <h1 className="text-2xl font-extrabold text-[#164E4A]">{t('auth.login.title')}</h1>
          <p className="mt-1 text-sm text-[#657C52]">
            {t('auth.login.subtitle')}
          </p>

          <div className="mt-5 space-y-3">
            {sessionNotice && (
              <StatusAlert type="warning" message={sessionNotice} onClose={clearSessionNotice} />
            )}
            {error && (
              <StatusAlert type="error" message={error} onClose={() => setError('')} />
            )}
          </div>

          <form onSubmit={handleSubmit} className="mt-5 space-y-4" noValidate>
            <div>
              <label htmlFor="email" className="block text-sm font-semibold text-[#164E4A] mb-1.5">
                {t('auth.login.emailLabel')}
              </label>
              <input
                id="email"
                type="email"
                autoComplete="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder={t('auth.login.emailPlaceholder')}
                className="kn-input"
              />
            </div>

            <div>
              <div className="flex items-center justify-between mb-1.5">
                <label htmlFor="password" className="block text-sm font-semibold text-[#164E4A]">
                  {t('auth.login.passwordLabel')}
                </label>
                <Link
                  to="/forgot-password"
                  className="text-xs font-bold text-[#C47752] hover:text-[#164E4A] underline underline-offset-2"
                >
                  {t('auth.login.forgotPassword')}
                </Link>
              </div>
              <div className="relative">
                <input
                  id="password"
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="current-password"
                  required
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder={t('auth.login.passwordPlaceholder')}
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

            <button type="submit" disabled={submitting} className="kn-btn-primary w-full py-3">
              {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <LogIn className="h-4 w-4" />}
              {submitting ? t('auth.login.submitting') : t('auth.login.submit')}
            </button>
          </form>

          <p className="mt-6 text-center text-sm text-[#657C52]">
            {t('auth.login.noAccount')}{' '}
            <Link to="/register" className="font-bold text-[#C47752] hover:text-[#164E4A] underline underline-offset-2">
              {t('auth.login.createAccountLink')}
            </Link>
          </p>
        </div>
      </motion.div>
    </div>
  );
}
