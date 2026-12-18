import { useCallback, useEffect, useState } from 'react';
import { AnimatePresence, motion, useReducedMotion } from 'framer-motion';
import { ChevronLeft, ChevronRight, Pause, Sparkles } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import SafeAgriImage from './SafeAgriImage';
import { AGRI_MEDIA } from '../utils/agriMedia';
import { formatNumber } from '../utils/formatters';

const HERO_SLIDES = [
  {
    id: 'indian-farmers',
    src: AGRI_MEDIA.farmerHero,
    titleKey: 'landing.slider.slides.farmersTitle',
    subtitleKey: 'landing.slider.slides.farmersSubtitle',
    altKey: 'landing.slider.slides.farmersAlt',
  },
  {
    id: 'rice-paddy',
    src: AGRI_MEDIA.ricePaddy,
    titleKey: 'landing.slider.slides.paddyTitle',
    subtitleKey: 'landing.slider.slides.paddySubtitle',
    altKey: 'landing.slider.slides.paddyAlt',
  },
  {
    id: 'wheat-fields',
    src: AGRI_MEDIA.wheatHarvest,
    titleKey: 'landing.slider.slides.wheatTitle',
    subtitleKey: 'landing.slider.slides.wheatSubtitle',
    altKey: 'landing.slider.slides.wheatAlt',
  },
  {
    id: 'harvest-crops',
    src: AGRI_MEDIA.farmerGrains,
    titleKey: 'landing.slider.slides.harvestTitle',
    subtitleKey: 'landing.slider.slides.harvestSubtitle',
    altKey: 'landing.slider.slides.harvestAlt',
  },
  {
    id: 'modern-irrigation',
    src: AGRI_MEDIA.sprinklerIrrigation,
    titleKey: 'landing.slider.slides.irrigationTitle',
    subtitleKey: 'landing.slider.slides.irrigationSubtitle',
    altKey: 'landing.slider.slides.irrigationAlt',
  },
  {
    id: 'tractor-farmland',
    src: AGRI_MEDIA.tractorFarmland,
    titleKey: 'landing.slider.slides.tractorTitle',
    subtitleKey: 'landing.slider.slides.tractorSubtitle',
    altKey: 'landing.slider.slides.tractorAlt',
  },
  {
    id: 'field-sunrise',
    src: AGRI_MEDIA.agriculturalSunrise,
    titleKey: 'landing.slider.slides.sunriseTitle',
    subtitleKey: 'landing.slider.slides.sunriseSubtitle',
    altKey: 'landing.slider.slides.sunriseAlt',
  },
];

const AUTOPLAY_INTERVAL_MS = 4500;

export default function HeroImageSlider({ onSlideChange }) {
  const { t } = useTranslation();
  const shouldReduceMotion = useReducedMotion();
  const [activeIndex, setActiveIndex] = useState(0);
  const [isHovered, setIsHovered] = useState(false);

  const totalSlides = HERO_SLIDES.length;

  const goTo = useCallback(
    (nextIndex) => {
      const normalized = ((nextIndex % totalSlides) + totalSlides) % totalSlides;
      setActiveIndex(normalized);
      if (onSlideChange) {
        onSlideChange(HERO_SLIDES[normalized], normalized);
      }
    },
    [onSlideChange, totalSlides],
  );

  const handleNext = useCallback(() => {
    goTo(activeIndex + 1);
  }, [activeIndex, goTo]);

  const handlePrev = useCallback(() => {
    goTo(activeIndex - 1);
  }, [activeIndex, goTo]);

  useEffect(() => {
    if (isHovered || shouldReduceMotion) {
      return undefined;
    }
    const timer = window.setInterval(() => {
      setActiveIndex((prev) => {
        const next = (prev + 1) % totalSlides;
        if (onSlideChange) {
          onSlideChange(HERO_SLIDES[next], next);
        }
        return next;
      });
    }, AUTOPLAY_INTERVAL_MS);

    return () => window.clearInterval(timer);
  }, [isHovered, onSlideChange, shouldReduceMotion, totalSlides]);

  const activeSlide = HERO_SLIDES[activeIndex];

  const handleKeyDown = (e) => {
    if (e.key === 'ArrowLeft') {
      e.preventDefault();
      handlePrev();
    } else if (e.key === 'ArrowRight') {
      e.preventDefault();
      handleNext();
    }
  };

  return (
    <div
      role="region"
      aria-roledescription="carousel"
      aria-label={t('landing.slider.regionAria')}
      tabIndex={0}
      onKeyDown={handleKeyDown}
      onMouseEnter={() => setIsHovered(true)}
      onMouseLeave={() => setIsHovered(false)}
      onFocusCapture={() => setIsHovered(true)}
      onBlurCapture={() => setIsHovered(false)}
      className="relative rounded-3xl overflow-hidden border-2 border-[#D8C39A]/55 bg-[#164E4A] shadow-2xl select-none focus:outline-none focus-visible:ring-2 focus-visible:ring-[#D8C39A]"
    >
      {/* Fixed aspect container prevents CLS across slides and viewports */}
      <div className="relative w-full h-[340px] sm:h-[420px] lg:h-[460px] bg-[#164E4A] overflow-hidden">
        <AnimatePresence initial={false} mode="sync">
          <motion.div
            key={activeSlide.id}
            initial={shouldReduceMotion ? { opacity: 0 } : { opacity: 0, scale: 1.07 }}
            animate={shouldReduceMotion ? { opacity: 1 } : { opacity: 1, scale: 1 }}
            exit={{ opacity: 0 }}
            transition={{
              opacity: { duration: 0.75, ease: [0.22, 1, 0.36, 1] },
              scale: { duration: 4.8, ease: 'easeOut' },
            }}
            className="absolute inset-0"
          >
            <SafeAgriImage
              src={activeSlide.src}
              fallbackSrc={AGRI_MEDIA.farmerHero}
              alt={t(activeSlide.altKey)}
              loading="eager"
              className="h-full w-full object-cover"
            />
          </motion.div>
        </AnimatePresence>

        {/* Rich Gradient Overlays for Readability */}
        <div className="pointer-events-none absolute inset-0 bg-gradient-to-t from-[#113C39]/95 via-[#164E4A]/25 to-[#113C39]/40" />

        {/* Top Floating Insight Badge & Pause Pill */}
        <div className="absolute top-3.5 left-3.5 right-3.5 z-10 flex items-center justify-between gap-2">
          <div className="flex items-center gap-2 rounded-2xl bg-[#164E4A]/90 backdrop-blur-md px-3.5 py-2 border border-[#D8C39A]/45 shadow-lg max-w-[82%]">
            <Sparkles className="h-4 w-4 text-[#C47752] shrink-0" />
            <div className="min-w-0">
              <p className="text-[10px] font-bold uppercase tracking-wider text-[#D8C39A] truncate">
                {t('landing.heroCardMatchLabel')}
              </p>
              <p className="text-xs font-bold text-[#FAF4E8] truncate">
                {t('landing.heroCardMatchValue')}
              </p>
            </div>
          </div>

          {isHovered && (
            <span className="inline-flex items-center gap-1 rounded-full bg-[#373B32]/85 backdrop-blur-sm border border-[#D8C39A]/40 px-2.5 py-1 text-[10px] font-bold text-[#E8DCC4]">
              <Pause className="h-3 w-3 text-[#C47752]" />
              {t('landing.slider.paused')}
            </span>
          )}
        </div>

        {/* Previous / Next Navigation Arrows */}
        <button
          type="button"
          onClick={handlePrev}
          aria-label={t('landing.slider.prev')}
          className="absolute left-3 top-1/2 -translate-y-1/2 z-10 h-9 w-9 sm:h-10 sm:w-10 rounded-full bg-[#164E4A]/80 hover:bg-[#C47752] text-[#FAF4E8] border border-[#D8C39A]/45 backdrop-blur-md flex items-center justify-center shadow-lg transition-colors cursor-pointer"
        >
          <ChevronLeft className="h-5 w-5" />
        </button>

        <button
          type="button"
          onClick={handleNext}
          aria-label={t('landing.slider.next')}
          className="absolute right-3 top-1/2 -translate-y-1/2 z-10 h-9 w-9 sm:h-10 sm:w-10 rounded-full bg-[#164E4A]/80 hover:bg-[#C47752] text-[#FAF4E8] border border-[#D8C39A]/45 backdrop-blur-md flex items-center justify-center shadow-lg transition-colors cursor-pointer"
        >
          <ChevronRight className="h-5 w-5" />
        </button>

        {/* Bottom Readable Caption Overlay + Slide Indicator Dots */}
        <div className="absolute bottom-3.5 left-3.5 right-3.5 z-10 rounded-2xl bg-[#113C39]/88 backdrop-blur-md border border-[#D8C39A]/40 px-4 py-3 shadow-xl">
          <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-2.5">
            <div className="min-w-0">
              <p className="text-[11px] font-bold uppercase tracking-wider text-[#D8C39A]">
                {t('landing.slider.counter', {
                  current: formatNumber(activeIndex + 1),
                  total: formatNumber(totalSlides),
                })}
              </p>
              <h3 className="text-sm sm:text-base font-extrabold text-[#FAF4E8] truncate">
                {t(activeSlide.titleKey)}
              </h3>
              <p className="text-xs text-[#E8DCC4]/90 line-clamp-1">
                {t(activeSlide.subtitleKey)}
              </p>
            </div>

            {/* Slide Indicator Dots */}
            <div
              role="tablist"
              aria-label={t('landing.slider.dotsAria')}
              className="flex items-center gap-1.5 shrink-0 pt-1 sm:pt-0"
            >
              {HERO_SLIDES.map((slide, idx) => {
                const isActive = idx === activeIndex;
                return (
                  <button
                    key={slide.id}
                    type="button"
                    role="tab"
                    aria-selected={isActive}
                    aria-label={t('landing.slider.goToSlide', { number: formatNumber(idx + 1) })}
                    onClick={() => goTo(idx)}
                    className={`h-2 rounded-full transition-all duration-300 cursor-pointer ${
                      isActive
                        ? 'w-6 bg-[#C47752]'
                        : 'w-2 bg-[#E8DCC4]/50 hover:bg-[#D8C39A]'
                    }`}
                  />
                );
              })}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
