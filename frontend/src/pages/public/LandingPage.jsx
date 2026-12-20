import { useState } from 'react';
import { Link } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { useTranslation } from 'react-i18next';
import {
  ArrowRight,
  ArrowUpRight,
  BarChart3,
  Bug,
  CloudSun,
  FlaskConical,
  IndianRupee,
  Layers,
  LayoutDashboard,
  LogOut,
  Mail,
  Menu,
  ShieldCheck,
  Sparkles,
  Sprout,
  TrendingUp,
  Wheat,
  X,
} from 'lucide-react';
import BrandLogo from '../../components/BrandLogo';
import HeroImageSlider from '../../components/HeroImageSlider';
import LanguageSelector from '../../components/LanguageSelector';
import SafeAgriImage from '../../components/SafeAgriImage';
import {
  BotanicalLeafSilhouette,
  SoilContourDivider,
  WheatStalkIllustration,
} from '../../components/AgriDecorations';
import {
  AnimatedCounter,
  FloatingBotanical,
  RevealSection,
  SlowZoomImage,
  StaggerGrid,
  StaggerItem,
} from '../../components/MotionPrimitives';
import { useAuth } from '../../hooks/useAuth';
import { formatNumber } from '../../utils/formatters';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import indianFarmerHero from '../../assets/indian-farmer-hero.jpg';
import wheatHarvestImg from '../../assets/photos/wheat-harvest.jpg';
import ricePaddyImg from '../../assets/photos/rice-paddy.jpg';
import farmerGrainsImg from '../../assets/photos/farmer-grains.jpg';
import soilSeedlingsImg from '../../assets/photos/soil-seedlings.jpg';

const FEATURES = [
  { icon: Sparkles, titleKey: 'landing.features.recTitle', descKey: 'landing.features.recDesc' },
  { icon: TrendingUp, titleKey: 'landing.features.yieldTitle', descKey: 'landing.features.yieldDesc' },
  { icon: Bug, titleKey: 'landing.features.diseaseTitle', descKey: 'landing.features.diseaseDesc' },
  { icon: Layers, titleKey: 'landing.features.soilTitle', descKey: 'landing.features.soilDesc' },
  { icon: FlaskConical, titleKey: 'landing.features.fertTitle', descKey: 'landing.features.fertDesc' },
  { icon: CloudSun, titleKey: 'landing.features.weatherTitle', descKey: 'landing.features.weatherDesc' },
  { icon: BarChart3, titleKey: 'landing.features.mandiTitle', descKey: 'landing.features.mandiDesc' },
  { icon: IndianRupee, titleKey: 'landing.features.financeTitle', descKey: 'landing.features.financeDesc' },
];

const STEPS = [
  { num: 1, titleKey: 'landing.steps.step1Title', descKey: 'landing.steps.step1Desc' },
  { num: 2, titleKey: 'landing.steps.step2Title', descKey: 'landing.steps.step2Desc' },
  { num: 3, titleKey: 'landing.steps.step3Title', descKey: 'landing.steps.step3Desc' },
  { num: 4, titleKey: 'landing.steps.step4Title', descKey: 'landing.steps.step4Desc' },
];

const GALLERY_CROPS = [
  { image: wheatHarvestImg, labelKey: 'landing.gallery.wheatLabel', captionKey: 'landing.gallery.wheatCaption' },
  { image: ricePaddyImg, labelKey: 'landing.gallery.paddyLabel', captionKey: 'landing.gallery.paddyCaption' },
  { image: soilSeedlingsImg, labelKey: 'landing.gallery.soilLabel', captionKey: 'landing.gallery.soilCaption' },
  { image: farmerGrainsImg, labelKey: 'landing.gallery.handsLabel', captionKey: 'landing.gallery.handsCaption' },
];

export default function LandingPage() {
  const { t } = useTranslation();
  const [mobileOpen, setMobileOpen] = useState(false);
  const { isAuthenticated, user, logout } = useAuth();
  const isAdmin = isAuthenticated && user?.role === 'ADMIN';
  const dashboardPath = isAdmin ? '/admin/dashboard' : '/farmer/dashboard';

  const handleLogout = () => {
    setMobileOpen(false);
    logout();
  };

  return (
    <div id="home" className="min-h-screen bg-[#E8DCC4] text-[#373B32]">
      {/* Deep Teal Navigation */}
      <header className="sticky top-0 z-40 border-b border-[#657C52]/40 bg-[#164E4A]/95 backdrop-blur-md">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-4 py-3.5 sm:px-6 lg:px-8">
          <BrandLogo light />

          <nav className="hidden md:flex items-center gap-6 text-sm font-medium text-[#E8DCC4]/90">
            <a href="#home" className="hover:text-[#D8C39A] transition-colors">{t('nav.home')}</a>
            <a href="#features" className="hover:text-[#D8C39A] transition-colors">{t('nav.features')}</a>
            <a href="#crops-gallery" className="hover:text-[#D8C39A] transition-colors">{t('nav.cropsSoil')}</a>
            <a href="#how-it-works" className="hover:text-[#D8C39A] transition-colors">{t('nav.howItWorks')}</a>
            <a href="#about" className="hover:text-[#D8C39A] transition-colors">{t('nav.about')}</a>
          </nav>

          <div className="hidden md:flex items-center gap-3">
            <LanguageSelector variant="light" />
            {isAuthenticated ? (
              <>
                <Link to={dashboardPath} className="kn-btn-primary">
                  {isAdmin ? (
                    <ShieldCheck className="h-4 w-4 shrink-0" />
                  ) : (
                    <LayoutDashboard className="h-4 w-4 shrink-0" />
                  )}
                  {isAdmin ? t('nav.adminPanel') : t('nav.farmerDashboard')}
                </Link>
                <button
                  type="button"
                  onClick={handleLogout}
                  className="inline-flex items-center gap-1.5 rounded-xl px-4 py-2 text-sm font-semibold text-[#E8DCC4] border border-[#D8C39A]/40 hover:bg-[#C47752]/30 hover:border-[#C47752] hover:text-[#FAF4E8] transition-colors cursor-pointer"
                >
                  <LogOut className="h-4 w-4 shrink-0" />
                  <span>{t('nav.logout')}</span>
                </button>
              </>
            ) : (
              <>
                <Link
                  to="/login"
                  className="rounded-xl px-4 py-2 text-sm font-semibold text-[#E8DCC4] border border-[#D8C39A]/40 hover:bg-[#657C52]/35 transition-colors"
                >
                  {t('nav.login')}
                </Link>
                <Link to="/register" className="kn-btn-primary">
                  {t('nav.getStarted')}
                </Link>
              </>
            )}
          </div>

          <div className="md:hidden flex items-center gap-2">
            <LanguageSelector variant="light" />
            <button
              type="button"
              className="rounded-lg p-2 text-[#E8DCC4] hover:bg-[#657C52]/35 cursor-pointer"
              onClick={() => setMobileOpen((prev) => !prev)}
              aria-label={t('nav.toggleMenu')}
            >
              {mobileOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
            </button>
          </div>
        </div>

        <AnimatePresence>
          {mobileOpen && (
            <motion.div
              initial={{ opacity: 0, height: 0 }}
              animate={{ opacity: 1, height: 'auto' }}
              exit={{ opacity: 0, height: 0 }}
              transition={{ duration: 0.22 }}
              className="md:hidden overflow-hidden border-t border-[#657C52]/40 bg-[#12403D] px-4 py-4 space-y-3"
            >
              <a href="#home" onClick={() => setMobileOpen(false)} className="block text-sm font-medium text-[#FAF4E8]">{t('nav.home')}</a>
              <a href="#features" onClick={() => setMobileOpen(false)} className="block text-sm font-medium text-[#FAF4E8]">{t('nav.features')}</a>
              <a href="#crops-gallery" onClick={() => setMobileOpen(false)} className="block text-sm font-medium text-[#FAF4E8]">{t('nav.cropsSoil')}</a>
              <a href="#how-it-works" onClick={() => setMobileOpen(false)} className="block text-sm font-medium text-[#FAF4E8]">{t('nav.howItWorks')}</a>
              <a href="#about" onClick={() => setMobileOpen(false)} className="block text-sm font-medium text-[#FAF4E8]">{t('nav.about')}</a>
              <div className="pt-2 flex flex-col sm:flex-row gap-2">
                {isAuthenticated ? (
                  <>
                    <Link to={dashboardPath} onClick={() => setMobileOpen(false)} className="kn-btn-primary flex-1">
                      {isAdmin ? (
                        <ShieldCheck className="h-4 w-4 shrink-0" />
                      ) : (
                        <LayoutDashboard className="h-4 w-4 shrink-0" />
                      )}
                      {isAdmin ? t('nav.adminPanel') : t('nav.farmerDashboard')}
                    </Link>
                    <button
                      type="button"
                      onClick={handleLogout}
                      className="inline-flex items-center justify-center gap-2 rounded-xl px-4 py-2.5 text-sm font-semibold text-[#FAF4E8] border border-[#D8C39A]/45 bg-[#164E4A] hover:bg-[#C47752]/35 transition-colors flex-1 cursor-pointer"
                    >
                      <LogOut className="h-4 w-4 shrink-0" />
                      <span>{t('nav.logout')}</span>
                    </button>
                  </>
                ) : (
                  <>
                    <Link to="/login" onClick={() => setMobileOpen(false)} className="kn-btn-secondary flex-1">
                      {t('nav.login')}
                    </Link>
                    <Link to="/register" onClick={() => setMobileOpen(false)} className="kn-btn-primary flex-1">
                      {t('nav.getStarted')}
                    </Link>
                  </>
                )}
              </div>
            </motion.div>
          )}
        </AnimatePresence>
      </header>

      {/* Agricultural Hero */}
      <section className="relative min-h-[88vh] flex items-center overflow-hidden bg-[#164E4A]">
        <SlowZoomImage
          src={wheatHarvestImg}
          fallbackSrc={indianFarmerHero}
          alt={t('landing.heroBgAlt')}
          className="absolute inset-0 h-full w-full object-cover"
        />
        <div className="absolute inset-0 bg-gradient-to-r from-[#113C39]/92 via-[#164E4A]/82 to-[#373B32]/72" />
        <div className="absolute inset-0 bg-gradient-to-t from-[#164E4A] via-transparent to-transparent" />

        {/* Subtle Floating Wheat & Leaf Decorations */}
        <FloatingBotanical duration={8} yOffset={6} className="pointer-events-none hidden lg:block absolute top-14 right-12 opacity-25">
          <WheatStalkIllustration className="h-36 w-36 text-[#D8C39A]" />
        </FloatingBotanical>
        <FloatingBotanical duration={9} yOffset={5} className="pointer-events-none hidden md:block absolute bottom-20 left-8 opacity-20">
          <BotanicalLeafSilhouette className="h-28 w-28 text-[#657C52]" />
        </FloatingBotanical>

        <div className="relative z-10 mx-auto grid max-w-7xl items-center gap-10 px-4 py-14 sm:px-6 lg:grid-cols-12 lg:px-8">
          <motion.div
            initial={{ opacity: 0, y: 24 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.6, ease: [0.22, 1, 0.36, 1] }}
            className="lg:col-span-7"
          >
            <span className="inline-flex items-center gap-2 rounded-full border border-[#D8C39A]/45 bg-[#C47752]/25 px-3.5 py-1.5 text-xs font-bold text-[#FAF4E8] backdrop-blur-sm">
              <Wheat className="h-3.5 w-3.5 text-[#D8C39A]" />
              {t('landing.heroBadge')}
            </span>

            <h1 className="mt-5 text-4xl font-extrabold tracking-tight text-[#FAF4E8] sm:text-5xl lg:text-[3.5rem] lg:leading-[1.08]">
              {t('landing.heroTitleStart')}{' '}
              <span className="text-[#D8C39A]">{t('landing.heroTitleHighlight')}</span>
            </h1>

            <p className="mt-5 text-base sm:text-lg leading-relaxed text-[#E8DCC4]/95 max-w-2xl">
              {t('landing.heroSubtitle')}
            </p>

            <div className="mt-8 flex flex-wrap items-center gap-3.5">
              <Link to={isAuthenticated ? dashboardPath : '/register'} className="kn-btn-primary px-6 py-3.5 text-base">
                {isAuthenticated ? t('landing.openWorkspace') : t('landing.getStartedFree')}
                <ArrowRight className="h-4 w-4" />
              </Link>
              <a
                href="#features"
                className="inline-flex items-center gap-2 rounded-xl border border-[#D8C39A]/45 bg-[#373B32]/55 px-6 py-3.5 text-base font-semibold text-[#FAF4E8] hover:bg-[#657C52]/65 transition-colors backdrop-blur-sm"
              >
                {t('landing.exploreFeatures')}
              </a>
            </div>

            {/* Animated Agricultural Metrics */}
            <div className="mt-10 grid grid-cols-3 gap-4 border-t border-[#D8C39A]/25 pt-6 max-w-lg">
              <div>
                <p className="text-2xl font-extrabold text-[#D8C39A]">
                  <AnimatedCounter value={18} suffix="+" />
                </p>
                <p className="text-xs text-[#E8DCC4]/85">{t('landing.statModules')}</p>
              </div>
              <div>
                <p className="text-2xl font-extrabold text-[#D8C39A]">
                  <AnimatedCounter value={4} />
                </p>
                <p className="text-xs text-[#E8DCC4]/85">{t('landing.statSeasons')}</p>
              </div>
              <div>
                <p className="text-2xl font-extrabold text-[#D8C39A]">
                  <AnimatedCounter value={100} suffix="%" />
                </p>
                <p className="text-xs text-[#E8DCC4]/85">{t('landing.statSecurity')}</p>
              </div>
            </div>
          </motion.div>

          {/* Hero Featured Indian Agriculture Image Slider */}
          <motion.div
            initial={{ opacity: 0, scale: 0.97 }}
            animate={{ opacity: 1, scale: 1 }}
            transition={{ duration: 0.65, delay: 0.12, ease: [0.22, 1, 0.36, 1] }}
            className="lg:col-span-5"
          >
            <HeroImageSlider />
          </motion.div>
        </div>

        <SoilContourDivider fill="#E8DCC4" className="absolute bottom-0 left-0 right-0 z-10" />
      </section>

      {/* Grain & Harvest Photography Showcase */}
      <section id="crops-gallery" className="py-16 sm:py-20 bg-[#E8DCC4] kn-grain-pattern">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <RevealSection className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 mb-10">
            <div>
              <p className="text-xs font-bold uppercase tracking-widest text-[#657C52]">{t('landing.galleryKicker')}</p>
              <h2 className="mt-2 text-3xl font-extrabold text-[#164E4A]">
                {t('landing.galleryTitle')}
              </h2>
            </div>
            <p className="text-sm text-[#373B32]/85 max-w-md">
              {t('landing.gallerySubtitle')}
            </p>
          </RevealSection>

          <StaggerGrid className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
            {GALLERY_CROPS.map((item) => (
              <StaggerItem key={item.labelKey} className="kn-card overflow-hidden group">
                <div className="relative aspect-[16/10] overflow-hidden bg-[#164E4A]">
                  <SafeAgriImage
                    src={item.image}
                    fallbackSrc={AGRI_MEDIA.farmerHero}
                    alt={t(item.labelKey)}
                    loading="lazy"
                    className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-105"
                  />
                  <div className="absolute inset-0 bg-gradient-to-t from-[#164E4A]/85 via-[#164E4A]/20 to-transparent" />
                  <span className="absolute bottom-3 left-3 rounded-lg bg-[#C47752] px-2.5 py-1 text-xs font-bold text-[#FAF4E8]">
                    {t(item.labelKey)}
                  </span>
                </div>
                <div className="p-4">
                  <p className="text-xs font-medium text-[#373B32]/85 leading-relaxed">{t(item.captionKey)}</p>
                </div>
              </StaggerItem>
            ))}
          </StaggerGrid>
        </div>
      </section>

      {/* Platform Features on Warm Sand Surface */}
      <section id="features" className="py-16 sm:py-20 bg-[#D8C39A]/55 border-y border-[#D8C39A]">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <RevealSection className="max-w-2xl">
            <p className="text-xs font-bold uppercase tracking-widest text-[#657C52]">{t('landing.featuresKicker')}</p>
            <h2 className="mt-2 text-3xl font-extrabold text-[#164E4A]">
              {t('landing.featuresTitle')}
            </h2>
            <p className="mt-3 text-sm sm:text-base text-[#373B32]/85">
              {t('landing.featuresSubtitle')}
            </p>
          </RevealSection>

          <StaggerGrid className="mt-10 grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
            {FEATURES.map((feat) => {
              const Icon = feat.icon;
              return (
                <StaggerItem key={feat.titleKey} className="kn-card p-6 hover:border-[#657C52] transition-colors">
                  <div className="h-11 w-11 rounded-xl bg-[#164E4A] text-[#D8C39A] flex items-center justify-center shadow-sm">
                    <Icon className="h-5 w-5" />
                  </div>
                  <h3 className="mt-4 text-base font-bold text-[#164E4A]">{t(feat.titleKey)}</h3>
                  <p className="mt-2 text-sm leading-relaxed text-[#373B32]/85">{t(feat.descKey)}</p>
                </StaggerItem>
              );
            })}
          </StaggerGrid>
        </div>
      </section>

      {/* How It Works */}
      <section id="how-it-works" className="py-16 sm:py-20 bg-[#E8DCC4] kn-grain-pattern">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <RevealSection className="text-center max-w-2xl mx-auto">
            <p className="text-xs font-bold uppercase tracking-widest text-[#657C52]">{t('landing.stepsKicker')}</p>
            <h2 className="mt-2 text-3xl font-extrabold text-[#164E4A]">{t('landing.stepsTitle')}</h2>
          </RevealSection>

          <StaggerGrid className="mt-12 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
            {STEPS.map((step) => (
              <StaggerItem key={step.num} className="kn-card p-6">
                <span className="inline-flex h-10 w-10 items-center justify-center rounded-xl bg-[#C47752] text-sm font-extrabold text-[#FAF4E8] shadow-sm">
                  {formatNumber(step.num, { minimumIntegerDigits: 2 })}
                </span>
                <h3 className="mt-4 text-base font-bold text-[#164E4A]">{t(step.titleKey)}</h3>
                <p className="mt-2 text-sm text-[#373B32]/85 leading-relaxed">{t(step.descKey)}</p>
              </StaggerItem>
            ))}
          </StaggerGrid>
        </div>
      </section>

      {/* Charcoal Soil Illustrative Preview Panel */}
      <section className="py-16 sm:py-20 bg-[#373B32] text-[#E8DCC4] border-y border-[#657C52]/50">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <RevealSection className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 mb-8">
            <div>
              <span className="inline-flex items-center gap-1.5 rounded-full bg-[#C47752]/25 border border-[#C47752]/55 px-3 py-1 text-xs font-bold text-[#FAF4E8]">
                {t('landing.previewBadge')}
              </span>
              <h2 className="mt-3 text-3xl font-extrabold text-[#FAF4E8]">
                {t('landing.previewTitle')}
              </h2>
            </div>
            <Link to={isAuthenticated ? dashboardPath : '/register'} className="kn-btn-primary">
              {isAuthenticated ? t('landing.previewGoWorkspace') : t('landing.previewCreateFree')}
            </Link>
          </RevealSection>

          <StaggerGrid className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <StaggerItem className="rounded-2xl border border-[#657C52]/50 bg-[#164E4A]/70 p-5">
              <p className="text-xs font-bold uppercase text-[#D8C39A]">{t('landing.previewCard1Title')}</p>
              <p className="mt-2 text-2xl font-extrabold text-[#FAF4E8]">{t('landing.previewCard1Value')}</p>
              <p className="mt-1 text-xs text-[#E8DCC4] font-semibold">{t('landing.previewCard1Sub')}</p>
            </StaggerItem>
            <StaggerItem className="rounded-2xl border border-[#657C52]/50 bg-[#164E4A]/70 p-5">
              <p className="text-xs font-bold uppercase text-[#D8C39A]">{t('landing.previewCard2Title')}</p>
              <p className="mt-2 text-2xl font-extrabold text-[#FAF4E8]">{t('landing.previewCard2Value')}</p>
              <p className="mt-1 text-xs text-[#E8DCC4]/85">{t('landing.previewCard2Sub')}</p>
            </StaggerItem>
            <StaggerItem className="rounded-2xl border border-[#657C52]/50 bg-[#164E4A]/70 p-5">
              <p className="text-xs font-bold uppercase text-[#D8C39A]">{t('landing.previewCard3Title')}</p>
              <p className="mt-2 text-2xl font-extrabold text-[#C47752]">{t('landing.previewCard3Value')}</p>
              <p className="mt-1 text-xs text-[#E8DCC4] font-semibold">{t('landing.previewCard3Sub')}</p>
            </StaggerItem>
            <StaggerItem className="rounded-2xl border border-[#657C52]/50 bg-[#164E4A]/70 p-5">
              <p className="text-xs font-bold uppercase text-[#D8C39A]">{t('landing.previewCard4Title')}</p>
              <p className="mt-2 text-2xl font-extrabold text-[#D8C39A]">{t('landing.previewCard4Value')}</p>
              <p className="mt-1 text-xs text-[#E8DCC4]/85">{t('landing.previewCard4Sub')}</p>
            </StaggerItem>
          </StaggerGrid>
        </div>
      </section>

      {/* About + CTA */}
      <section id="about" className="relative overflow-hidden py-16 sm:py-20 bg-[#164E4A] text-[#FAF4E8]">
        <FloatingBotanical className="pointer-events-none hidden md:block absolute -left-8 top-8 opacity-20">
          <WheatStalkIllustration className="h-44 w-44 text-[#D8C39A]" />
        </FloatingBotanical>
        <RevealSection className="relative z-10 mx-auto max-w-5xl px-4 text-center sm:px-6 lg:px-8">
          <div className="inline-flex items-center gap-2 rounded-full bg-[#C47752]/25 border border-[#C47752]/55 px-3.5 py-1 text-xs font-bold text-[#FAF4E8]">
            <ShieldCheck className="h-4 w-4 text-[#D8C39A]" />
            {t('landing.aboutBadge')}
          </div>
          <h2 className="mt-4 text-3xl sm:text-4xl font-extrabold text-[#FAF4E8]">
            {t('landing.aboutTitle')}
          </h2>
          <p className="mt-4 text-base text-[#E8DCC4]/90 max-w-2xl mx-auto">
            {t('landing.aboutSubtitle')}
          </p>
          <div className="mt-8 flex flex-wrap justify-center gap-4">
            <Link to={isAuthenticated ? dashboardPath : '/register'} className="kn-btn-primary px-6 py-3 text-sm">
              {isAuthenticated ? t('landing.aboutReturnDashboard') : t('landing.getStartedFree')}
              <ArrowRight className="h-4 w-4" />
            </Link>
            {!isAuthenticated && (
              <Link
                to="/login"
                className="inline-flex items-center gap-2 rounded-xl border border-[#D8C39A]/50 px-6 py-3 text-sm font-semibold text-[#FAF4E8] hover:bg-[#657C52]/40 transition-colors"
              >
                {t('landing.aboutSignIn')}
              </Link>
            )}
          </div>
        </RevealSection>
      </section>

      {/* Meet the Developer */}
      <section
        id="developer"
        aria-labelledby="developer-heading"
        className="relative overflow-hidden bg-[#E8DCC4] kn-grain-pattern py-16 sm:py-20 border-t border-[#D8C39A]"
      >
        <FloatingBotanical
          className="pointer-events-none hidden md:block absolute right-8 top-8 opacity-20"
          duration={8}
          yOffset={6}
        >
          <BotanicalLeafSilhouette className="h-28 w-28 text-[#657C52]" />
        </FloatingBotanical>
        <FloatingBotanical
          className="pointer-events-none hidden md:block absolute left-6 bottom-6 opacity-15"
          duration={9}
          yOffset={5}
        >
          <WheatStalkIllustration className="h-32 w-32 text-[#657C52]" />
        </FloatingBotanical>

        <div className="relative z-10 mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
          <RevealSection className="rounded-3xl border border-[#D8C39A] bg-gradient-to-br from-[#F6EFE0] via-[#F2E9D6] to-[#E8DCC4] p-6 sm:p-10 lg:p-12 shadow-[0_18px_40px_-20px_rgba(22,78,74,0.28)]">
            <div className="grid gap-8 lg:grid-cols-12 lg:items-center lg:gap-12">
              <div className="lg:col-span-5 flex justify-center">
                <motion.div
                  whileHover={{ y: -3 }}
                  transition={{ duration: 0.25, ease: [0.22, 1, 0.36, 1] }}
                  className="relative w-full max-w-[300px] sm:max-w-[330px]"
                >
                  <div
                    className="pointer-events-none absolute -inset-2.5 rounded-[1.9rem] bg-gradient-to-br from-[#D8C39A]/65 via-[#657C52]/20 to-[#C47752]/25 -rotate-2"
                    aria-hidden="true"
                  />
                  <div className="relative overflow-hidden rounded-3xl border-2 border-[#164E4A]/20 bg-[#D8C39A]/40 shadow-xl aspect-[4/5]">
                    <img
                      src="/images/developer-photo.webp"
                      alt={t('landing.developer.photoAlt')}
                      loading="lazy"
                      decoding="async"
                      className="h-full w-full object-cover object-top transition-transform duration-700 hover:scale-[1.03]"
                    />
                    <div
                      className="pointer-events-none absolute inset-x-0 bottom-0 h-20 bg-gradient-to-t from-[#164E4A]/55 via-[#164E4A]/15 to-transparent"
                      aria-hidden="true"
                    />
                    <span className="absolute bottom-3.5 left-3.5 inline-flex items-center gap-1.5 rounded-full bg-[#164E4A]/92 border border-[#D8C39A]/50 px-3.5 py-1 text-xs font-semibold text-[#FAF4E8] shadow-sm backdrop-blur-sm">
                      {t('landing.developer.passion')}
                    </span>
                  </div>
                </motion.div>
              </div>

              <div className="lg:col-span-7 text-center lg:text-left">
                <p className="text-xs font-bold uppercase tracking-[0.18em] text-[#657C52]">
                  {t('landing.developer.label')}
                </p>
                <h2
                  id="developer-heading"
                  className="mt-2 text-3xl sm:text-4xl font-extrabold tracking-tight text-[#164E4A]"
                >
                  {t('landing.developer.heading')}
                </h2>

                <div className="mt-5 flex flex-wrap items-center justify-center lg:justify-start gap-3">
                  <h3 className="text-xl sm:text-2xl font-extrabold text-[#164E4A]">
                    {t('landing.developer.name')}
                  </h3>
                  <span className="inline-flex items-center rounded-full bg-[#C47752]/15 border border-[#C47752]/45 px-3.5 py-1 text-xs font-bold text-[#9D5332]">
                    {t('landing.developer.role')}
                  </span>
                </div>

                <p className="mt-3 text-base font-semibold text-[#373B32]">
                  {t('landing.developer.description')}
                </p>

                <blockquote className="mt-6 rounded-2xl border-l-4 border-[#C47752] bg-[#FAF4E8]/85 px-5 py-4 text-left shadow-sm">
                  <p className="text-lg sm:text-xl font-bold leading-snug text-[#164E4A]">
                    {t('landing.developer.mainMessage')}
                  </p>
                </blockquote>

                <p className="mt-5 text-base leading-relaxed text-[#373B32]/90">
                  {t('landing.developer.supportingText')}
                </p>

                <div className="mt-6 pt-5 border-t border-[#D8C39A] flex flex-wrap items-center justify-center lg:justify-between gap-3 text-sm">
                  <span className="inline-flex items-center gap-2 font-semibold text-[#657C52]">
                    <Sprout className="h-4 w-4 text-[#C47752]" />
                    <span>{t('landing.developer.passion')}</span>
                  </span>
                  <span className="text-xs font-semibold uppercase tracking-wider text-[#373B32]/70">
                    {t('brand.name')} {t('brand.ai')}
                  </span>
                </div>
              </div>
            </div>
          </RevealSection>
        </div>
      </section>

      {/* Admin Access Request */}
      <section
        id="admin-access"
        className="relative overflow-hidden bg-[#164E4A] py-14 sm:py-16 border-t border-[#D8C39A]/25"
      >
        <div
          className="pointer-events-none absolute inset-0 opacity-20"
          style={{
            backgroundImage:
              'radial-gradient(circle at 12% 20%, rgba(101, 124, 82, 0.55) 0%, transparent 45%), radial-gradient(circle at 88% 82%, rgba(196, 119, 82, 0.35) 0%, transparent 48%)',
          }}
        />
        <FloatingBotanical
          className="pointer-events-none hidden lg:block absolute right-6 top-6 opacity-20"
          duration={8}
          yOffset={5}
        >
          <BotanicalLeafSilhouette className="h-28 w-28 text-[#D8C39A]" />
        </FloatingBotanical>

        <div className="relative z-10 mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
          <RevealSection className="relative overflow-hidden rounded-3xl border border-[#D8C39A]/35 bg-gradient-to-br from-[#113F3C] via-[#164E4A] to-[#234A3F] p-7 sm:p-10 lg:p-12 shadow-2xl">
            <div className="pointer-events-none hidden sm:block absolute -left-6 -bottom-8 opacity-15">
              <WheatStalkIllustration className="h-40 w-40 text-[#D8C39A]" />
            </div>

            <div className="relative z-10 grid gap-8 lg:grid-cols-12 lg:items-center">
              <div className="lg:col-span-7 text-center lg:text-left">
                <div className="inline-flex items-center gap-2 rounded-full bg-[#C47752]/25 border border-[#C47752]/60 px-3.5 py-1 text-xs font-bold tracking-wide text-[#FAF4E8]">
                  <ShieldCheck className="h-4 w-4 text-[#D8C39A]" />
                  <span>{t('landing.adminAccess.badge')}</span>
                </div>

                <h2 className="mt-4 text-2xl sm:text-3xl font-extrabold tracking-tight text-[#FAF4E8]">
                  {t('landing.adminAccess.title')}
                </h2>

                <p className="mt-3 text-base text-[#E8DCC4]/95 leading-relaxed">
                  {t('landing.adminAccess.body')}
                </p>

                <p className="mt-4 text-sm text-[#D8C39A] font-medium">
                  {t('landing.adminAccess.note')}
                </p>
              </div>

              <div className="lg:col-span-5 flex justify-center lg:justify-end">
                <motion.a
                  href="mailto:krishinovaai@gmail.com"
                  whileHover={{ y: -3, scale: 1.015 }}
                  whileTap={{ scale: 0.985 }}
                  transition={{ duration: 0.18, ease: [0.22, 1, 0.36, 1] }}
                  className="group flex w-full max-w-md items-center justify-between gap-4 rounded-2xl border-2 border-[#D8C39A] bg-[#E8DCC4] px-5 py-4 text-left shadow-lg transition-colors duration-200 hover:border-[#C47752] hover:bg-[#FAF4E8] hover:shadow-xl focus:outline-none focus-visible:ring-2 focus-visible:ring-[#C47752] focus-visible:ring-offset-2 focus-visible:ring-offset-[#164E4A]"
                >
                  <div className="flex items-center gap-3.5 min-w-0">
                    <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-[#C47752] text-[#FAF4E8] shadow-sm transition-colors duration-200 group-hover:bg-[#164E4A]">
                      <Mail className="h-5 w-5" />
                    </span>
                    <span className="min-w-0">
                      <span className="block text-[11px] font-bold uppercase tracking-wider text-[#657C52]">
                        {t('landing.adminAccess.badge')}
                      </span>
                      <span className="mt-0.5 block truncate text-base sm:text-lg font-extrabold text-[#164E4A] underline decoration-[#C47752]/60 decoration-2 underline-offset-4 group-hover:text-[#373B32] group-hover:decoration-[#C47752]">
                        {t('landing.adminAccess.email')}
                      </span>
                    </span>
                  </div>
                  <ArrowUpRight className="h-5 w-5 shrink-0 text-[#C47752] transition-transform duration-200 group-hover:translate-x-0.5 group-hover:-translate-y-0.5 group-hover:text-[#164E4A]" />
                </motion.a>
              </div>
            </div>
          </RevealSection>
        </div>
      </section>

      {/* Footer */}
      <footer className="bg-[#2B2F27] text-[#E8DCC4]/85 py-10 border-t border-[#657C52]/40">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 flex flex-col sm:flex-row items-center justify-between gap-4 text-sm">
          <div className="flex items-center gap-2 text-[#FAF4E8] font-semibold">
            <Sprout className="h-5 w-5 text-[#C47752]" />
            <span>{t('brand.name')} {t('brand.ai')}</span>
            <span className="text-[#D8C39A] font-normal">· {t('brand.tagline')}</span>
          </div>
          <div className="flex flex-wrap items-center justify-center gap-6">
            <a href="#features" className="hover:text-[#C47752]">{t('nav.features')}</a>
            <a href="#crops-gallery" className="hover:text-[#C47752]">{t('nav.crops')}</a>
            <a href="#how-it-works" className="hover:text-[#C47752]">{t('nav.howItWorks')}</a>
            <Link to="/login" className="hover:text-[#C47752]">{t('nav.login')}</Link>
            <Link to="/register" className="hover:text-[#C47752]">{t('nav.register')}</Link>
          </div>
          <p className="text-xs text-[#D8C39A]/80">
            {t('landing.copyright', { year: new Date().getFullYear() })}
          </p>
        </div>
      </footer>
    </div>
  );
}
