import { useState } from 'react';
import { motion } from 'framer-motion';
import fallbackFarmerImg from '../assets/indian-farmer-hero.jpg';

export function WheatStalkIllustration({ className = 'h-24 w-24 text-[#D8C39A]' }) {
  return (
    <svg viewBox="0 0 120 140" fill="none" className={className} aria-hidden="true">
      <path d="M60 132V22" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" />
      <path d="M60 20C54 12 58 4 60 2C62 4 66 12 60 20Z" fill="currentColor" opacity="0.9" />
      <path d="M58 38C45 35 37 26 39 20C46 21 55 29 58 38Z" fill="currentColor" opacity="0.85" />
      <path d="M62 38C75 35 83 26 81 20C74 21 65 29 62 38Z" fill="currentColor" opacity="0.85" />
      <path d="M58 58C43 54 34 44 37 37C45 38 55 48 58 58Z" fill="currentColor" opacity="0.78" />
      <path d="M62 58C77 54 86 44 83 37C75 38 65 48 62 58Z" fill="currentColor" opacity="0.78" />
      <path d="M58 78C43 74 34 64 37 57C45 58 55 68 58 78Z" fill="currentColor" opacity="0.68" />
      <path d="M62 78C77 74 86 64 83 57C75 58 65 68 62 78Z" fill="currentColor" opacity="0.68" />
      <path d="M60 105C44 96 32 98 25 107C38 112 50 112 60 105Z" fill="currentColor" opacity="0.45" />
      <path d="M60 95C76 86 88 88 95 97C82 102 70 102 60 95Z" fill="currentColor" opacity="0.45" />
    </svg>
  );
}

export function BotanicalLeafSilhouette({ className = 'h-20 w-20 text-[#657C52]' }) {
  return (
    <svg viewBox="0 0 100 100" fill="none" className={className} aria-hidden="true">
      <path
        d="M84 16C48 16 20 42 18 82C58 80 84 52 84 16Z"
        stroke="currentColor"
        strokeWidth="2.2"
        fill="currentColor"
        fillOpacity="0.16"
      />
      <path d="M18 82C38 62 58 42 84 16" stroke="currentColor" strokeWidth="2" strokeLinecap="round" />
      <path d="M40 60L36 42M54 46L50 30M54 46L70 50" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" />
    </svg>
  );
}

export function SoilContourDivider({ fill = '#E8DCC4', className = '' }) {
  return (
    <div className={`w-full overflow-hidden leading-none ${className}`} aria-hidden="true">
      <svg viewBox="0 0 1440 70" preserveAspectRatio="none" className="w-full h-8 sm:h-12">
        <path
          d="M0,28 C240,68 480,0 720,34 C960,68 1200,12 1440,36 L1440,70 L0,70 Z"
          fill={fill}
        />
      </svg>
    </div>
  );
}

export function AgriModuleBanner({
  image,
  fallbackImage = fallbackFarmerImg,
  imageAlt,
  badge,
  title,
  subtitle,
  leading = null,
  action,
  tone = 'teal',
}) {
  const [src, setSrc] = useState(image || fallbackImage);
  const overlayClass =
    tone === 'soil'
      ? 'from-[#373B32]/92 via-[#164E4A]/84 to-[#C47752]/65'
      : 'from-[#164E4A]/92 via-[#164E4A]/82 to-[#657C52]/72';

  return (
    <motion.div
      initial={{ opacity: 0, y: 12 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.35 }}
      className="relative overflow-hidden rounded-2xl border border-[#D8C39A]/50 shadow-md group bg-[#164E4A]"
    >
      <img
        src={src}
        alt={imageAlt || title}
        loading="eager"
        decoding="async"
        onError={() => {
          if (src !== fallbackImage) setSrc(fallbackImage);
        }}
        className="absolute inset-0 h-full w-full object-cover transition-transform duration-700 group-hover:scale-105"
      />
      <div className={`absolute inset-0 bg-gradient-to-r ${overlayClass}`} />
      <div className="pointer-events-none absolute -right-4 -bottom-6 opacity-25">
        <WheatStalkIllustration className="h-36 w-36 text-[#D8C39A]" />
      </div>

      <div className="relative z-10 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 px-5 py-6 sm:px-7">
        <div className="flex items-start sm:items-center gap-4 max-w-2xl">
          {leading && <div className="shrink-0">{leading}</div>}
          <div>
            {badge && (
              <span className="inline-flex items-center gap-1.5 rounded-full bg-[#C47752]/25 border border-[#C47752]/60 px-3 py-0.5 text-[11px] font-bold uppercase tracking-wider text-[#F6EFE0]">
                {badge}
              </span>
            )}
            <h1 className="mt-2 text-2xl sm:text-3xl font-extrabold tracking-tight text-[#FAF4E8]">
              {title}
            </h1>
            {subtitle && (
              <p className="mt-1.5 text-sm text-[#E8DCC4]/95 leading-relaxed">
                {subtitle}
              </p>
            )}
          </div>
        </div>
        {action && <div className="shrink-0">{action}</div>}
      </div>
    </motion.div>
  );
}
