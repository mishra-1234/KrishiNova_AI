import { useEffect, useRef, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import { useTranslation } from 'react-i18next';
import {
  ArrowLeft,
  CheckCircle2,
  Clock,
  Eye,
  EyeOff,
  Home,
  KeyRound,
  Loader2,
  Mail,
  RefreshCw,
  ShieldCheck,
} from 'lucide-react';
import BrandLogo from '../../components/BrandLogo';
import LanguageSelector from '../../components/LanguageSelector';
import SafeAgriImage from '../../components/SafeAgriImage';
import StatusAlert from '../../components/StatusAlert';
import { WheatStalkIllustration } from '../../components/AgriDecorations';
import { authService } from '../../services/authService';
import { extractApiError } from '../../utils/formatters';
import farmerGrainsImg from '../../assets/photos/farmer-grains.jpg';

const STEPS = [
  { id: 1, labelKey: 'auth.forgot.step1' },
  { id: 2, labelKey: 'auth.forgot.step2' },
  { id: 3, labelKey: 'auth.forgot.step3' },
];

export default function ForgotPasswordPage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const redirectTimerRef = useRef(null);

  const [step, setStep] = useState(1);
  const [email, setEmail] = useState('');
  const [otp, setOtp] = useState('');
  const [resetToken, setResetToken] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showNewPassword, setShowNewPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const [cooldown, setCooldown] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [resending, setResending] = useState(false);
  const [resetCompleted, setResetCompleted] = useState(false);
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
    if (cooldown <= 0) return undefined;
    const timer = setInterval(() => {
      setCooldown((prev) => (prev <= 1 ? 0 : prev - 1));
    }, 1000);
    return () => clearInterval(timer);
  }, [cooldown]);

  const handleSendOtp = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');

    const trimmedEmail = email.trim();
    if (!trimmedEmail || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmedEmail)) {
      setError(t('auth.forgot.errors.invalidEmail'));
      return;
    }

    setSubmitting(true);
    try {
      const res = await authService.sendForgotPasswordOtp(trimmedEmail);
      const waitSec = res?.data?.resendCooldownSeconds ?? 60;
      setEmail(trimmedEmail);
      setOtp('');
      setResetToken('');
      setCooldown(waitSec);
      setStep(2);
      setSuccess(t('auth.forgot.messages.otpSent'));
    } catch (err) {
      setError(extractApiError(err, t('auth.forgot.errors.sendFailed')));
    } finally {
      setSubmitting(false);
    }
  };

  const handleResendOtp = async () => {
    if (cooldown > 0 || resending) return;
    setError('');
    setSuccess('');
    setResending(true);
    try {
      const res = await authService.sendForgotPasswordOtp(email.trim());
      const waitSec = res?.data?.resendCooldownSeconds ?? 60;
      setOtp('');
      setCooldown(waitSec);
      setSuccess(t('auth.forgot.messages.otpResent'));
    } catch (err) {
      setError(extractApiError(err, t('auth.forgot.errors.resendFailed')));
    } finally {
      setResending(false);
    }
  };

  const handleVerifyOtp = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');

    const cleanOtp = otp.trim();
    if (!/^\d{6}$/.test(cleanOtp)) {
      setError(t('auth.forgot.errors.invalidOtp'));
      return;
    }

    setSubmitting(true);
    try {
      const res = await authService.verifyForgotPasswordOtp({
        email: email.trim(),
        otp: cleanOtp,
      });
      const issuedToken = res?.data?.resetToken;
      if (!issuedToken) {
        throw new Error(t('auth.forgot.errors.missingResetToken'));
      }
      setResetToken(issuedToken);
      setStep(3);
      setSuccess(t('auth.forgot.messages.otpVerified'));
    } catch (err) {
      setError(extractApiError(err, t('auth.forgot.errors.verifyFailed')));
    } finally {
      setSubmitting(false);
    }
  };

  const handleResetPassword = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');

    if (newPassword.length < 6) {
      setError(t('auth.forgot.errors.shortPassword'));
      return;
    }
    if (newPassword !== confirmPassword) {
      setError(t('auth.forgot.errors.mismatchPassword'));
      return;
    }
    if (!resetToken) {
      setError(t('auth.forgot.errors.sessionExpired'));
      setStep(1);
      return;
    }

    setSubmitting(true);
    try {
      await authService.resetForgotPassword({
        email: email.trim(),
        resetToken,
        newPassword,
      });
      setResetToken('');
      setNewPassword('');
      setConfirmPassword('');
      setOtp('');
      setResetCompleted(true);
      setSuccess(t('auth.forgot.messages.resetSuccess'));
      redirectTimerRef.current = setTimeout(() => {
        navigate('/login', { replace: true });
      }, 1800);
    } catch (err) {
      setError(extractApiError(err, t('auth.forgot.errors.resetFailed')));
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
        {/* Left Agricultural Visual Panel */}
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
              <ShieldCheck className="h-3.5 w-3.5 text-[#C47752]" />
              {t('auth.forgot.badge')}
            </span>
            <h2 className="text-2xl font-extrabold text-[#FAF4E8] leading-snug">
              {t('auth.forgot.panelTitle')}
            </h2>
            <p className="text-sm text-[#E8DCC4]/90 leading-relaxed">
              {t('auth.forgot.panelDesc')}
            </p>
          </div>
        </div>

        {/* Right Recovery Flow Panel */}
        <div className="lg:col-span-7 p-6 sm:p-10">
          <div className="flex flex-wrap items-center justify-between gap-2 mb-6">
            <div className="lg:hidden">
              <BrandLogo />
            </div>
            <div className="ml-auto flex flex-wrap items-center gap-2">
              <LanguageSelector variant="surface" />
              <Link
                to="/login"
                className="inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-sm font-semibold text-[#657C52] hover:bg-[#D8C39A] hover:text-[#164E4A] transition-colors"
              >
                <ArrowLeft className="h-4 w-4" />
                {t('auth.forgot.backToLogin')}
              </Link>
              <Link
                to="/"
                className="inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-sm font-semibold text-[#657C52] hover:bg-[#D8C39A] hover:text-[#164E4A] transition-colors"
              >
                <Home className="h-4 w-4" />
                {t('nav.home')}
              </Link>
            </div>
          </div>

          <h1 className="text-2xl font-extrabold text-[#164E4A]">{t('auth.forgot.title')}</h1>
          <p className="mt-1 text-sm text-[#657C52]">
            {t('auth.forgot.subtitle')}
          </p>

          {/* 3-Step Indicator */}
          <div className="mt-5 grid grid-cols-3 gap-2">
            {STEPS.map((item) => {
              const completed = step > item.id || (item.id === 3 && resetCompleted);
              const active = step === item.id && !resetCompleted;
              return (
                <div
                  key={item.id}
                  className={`rounded-xl border px-3 py-2 text-center text-xs font-bold transition-colors ${
                    completed
                      ? 'border-[#164E4A] bg-[#164E4A] text-[#E8DCC4]'
                      : active
                        ? 'border-[#C47752] bg-[#C47752]/15 text-[#164E4A]'
                        : 'border-[#D8C39A] bg-[#E8DCC4]/55 text-[#657C52]'
                  }`}
                >
                  {t(item.labelKey)}
                </div>
              );
            })}
          </div>

          <div className="mt-5 space-y-3">
            {error && <StatusAlert type="error" message={error} onClose={() => setError('')} />}
            {success && <StatusAlert type="success" message={success} onClose={() => setSuccess('')} />}
          </div>

          {/* Screen 1: Email Entry */}
          {step === 1 && (
            <form onSubmit={handleSendOtp} className="mt-5 space-y-4" noValidate>
              <div>
                <label htmlFor="reset-email" className="block text-sm font-semibold text-[#164E4A] mb-1.5">
                  {t('auth.forgot.emailLabel')}
                </label>
                <input
                  id="reset-email"
                  type="email"
                  autoComplete="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder={t('auth.forgot.emailPlaceholder')}
                  className="kn-input"
                />
              </div>

              <button type="submit" disabled={submitting} className="kn-btn-primary w-full py-3">
                {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <Mail className="h-4 w-4" />}
                {submitting ? t('auth.forgot.sendingOtp') : t('auth.forgot.sendOtp')}
              </button>
            </form>
          )}

          {/* Screen 2: 6-Digit OTP Verification */}
          {step === 2 && (
            <form onSubmit={handleVerifyOtp} className="mt-5 space-y-4" noValidate>
              <div className="rounded-xl border border-[#D8C39A] bg-[#E8DCC4]/60 p-3.5 text-xs text-[#373B32] flex items-start gap-2.5">
                <Clock className="h-4 w-4 text-[#C47752] shrink-0 mt-0.5" />
                <div>
                  <p className="font-semibold text-[#164E4A]">
                    {t('auth.forgot.otpSentTitle', { email })}
                  </p>
                  <p className="mt-0.5 text-[#657C52]">
                    {t('auth.forgot.otpExpiryWarning')}
                  </p>
                </div>
              </div>

              <div>
                <label htmlFor="reset-otp" className="block text-sm font-semibold text-[#164E4A] mb-1.5">
                  {t('auth.forgot.otpLabel')}
                </label>
                <input
                  id="reset-otp"
                  type="text"
                  inputMode="numeric"
                  autoComplete="one-time-code"
                  maxLength={6}
                  required
                  value={otp}
                  onChange={(e) => setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))}
                  placeholder={t('auth.forgot.otpPlaceholder')}
                  className="kn-input text-center text-lg font-bold tracking-[0.45em]"
                />
              </div>

              <button type="submit" disabled={submitting} className="kn-btn-primary w-full py-3">
                {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <ShieldCheck className="h-4 w-4" />}
                {submitting ? t('auth.forgot.verifyingOtp') : t('auth.forgot.verifyOtp')}
              </button>

              <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
                <button
                  type="button"
                  disabled={cooldown > 0 || resending}
                  onClick={handleResendOtp}
                  className="kn-btn-secondary py-2 px-3.5 text-xs disabled:opacity-55"
                >
                  {resending ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <RefreshCw className="h-3.5 w-3.5" />}
                  {cooldown > 0
                    ? t('auth.forgot.resendCooldown', { seconds: cooldown })
                    : resending
                      ? t('auth.forgot.resending')
                      : t('auth.forgot.resendOtp')}
                </button>

                <button
                  type="button"
                  onClick={() => {
                    setStep(1);
                    setOtp('');
                    setError('');
                    setSuccess('');
                    setCooldown(0);
                  }}
                  className="text-xs font-bold text-[#657C52] hover:text-[#164E4A] hover:underline cursor-pointer"
                >
                  {t('auth.forgot.useAnotherEmail')}
                </button>
              </div>
            </form>
          )}

          {/* Screen 3: New Password */}
          {step === 3 && (
            <form onSubmit={handleResetPassword} className="mt-5 space-y-4" noValidate>
              <div>
                <label htmlFor="new-password" className="block text-sm font-semibold text-[#164E4A] mb-1.5">
                  {t('auth.forgot.newPasswordLabel')}
                </label>
                <div className="relative">
                  <input
                    id="new-password"
                    type={showNewPassword ? 'text' : 'password'}
                    autoComplete="new-password"
                    required
                    disabled={resetCompleted}
                    value={newPassword}
                    onChange={(e) => setNewPassword(e.target.value)}
                    placeholder={t('auth.forgot.newPasswordPlaceholder')}
                    className="kn-input pr-11"
                  />
                  <button
                    type="button"
                    onClick={() => setShowNewPassword((prev) => !prev)}
                    className="absolute right-3 top-1/2 -translate-y-1/2 text-[#657C52] hover:text-[#164E4A] cursor-pointer"
                    aria-label={showNewPassword ? t('auth.login.hidePassword') : t('auth.login.showPassword')}
                  >
                    {showNewPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                  </button>
                </div>
              </div>

              <div>
                <label htmlFor="confirm-password" className="block text-sm font-semibold text-[#164E4A] mb-1.5">
                  {t('auth.forgot.confirmPasswordLabel')}
                </label>
                <div className="relative">
                  <input
                    id="confirm-password"
                    type={showConfirmPassword ? 'text' : 'password'}
                    autoComplete="new-password"
                    required
                    disabled={resetCompleted}
                    value={confirmPassword}
                    onChange={(e) => setConfirmPassword(e.target.value)}
                    placeholder={t('auth.forgot.confirmPasswordPlaceholder')}
                    className="kn-input pr-11"
                  />
                  <button
                    type="button"
                    onClick={() => setShowConfirmPassword((prev) => !prev)}
                    className="absolute right-3 top-1/2 -translate-y-1/2 text-[#657C52] hover:text-[#164E4A] cursor-pointer"
                    aria-label={showConfirmPassword ? t('auth.forgot.hideConfirmPassword') : t('auth.forgot.showConfirmPassword')}
                  >
                    {showConfirmPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                  </button>
                </div>
              </div>

              {resetCompleted ? (
                <Link to="/login" className="kn-btn-primary w-full py-3">
                  <CheckCircle2 className="h-4 w-4" />
                  {t('auth.forgot.continueToLogin')}
                </Link>
              ) : (
                <button type="submit" disabled={submitting} className="kn-btn-primary w-full py-3">
                  {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <KeyRound className="h-4 w-4" />}
                  {submitting ? t('auth.forgot.resetting') : t('auth.forgot.resetPassword')}
                </button>
              )}
            </form>
          )}
        </div>
      </motion.div>
    </div>
  );
}
