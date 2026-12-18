import { useEffect, useRef, useState } from 'react';
import { motion, useInView } from 'framer-motion';
import { useTranslation } from 'react-i18next';
import { formatNumber } from '../utils/formatters';

export function RevealSection({ children, className = '', delay = 0 }) {
  return (
    <motion.div
      initial={{ opacity: 0, y: 18 }}
      whileInView={{ opacity: 1, y: 0 }}
      viewport={{ once: true, amount: 0.15 }}
      transition={{ duration: 0.45, delay, ease: [0.22, 1, 0.36, 1] }}
      className={className}
    >
      {children}
    </motion.div>
  );
}

export function StaggerGrid({ children, className = '' }) {
  return (
    <motion.div
      initial="hidden"
      whileInView="visible"
      viewport={{ once: true, amount: 0.1 }}
      variants={{
        hidden: {},
        visible: {
          transition: { staggerChildren: 0.06 },
        },
      }}
      className={className}
    >
      {children}
    </motion.div>
  );
}

export function StaggerItem({ children, className = '' }) {
  return (
    <motion.div
      variants={{
        hidden: { opacity: 0, y: 16 },
        visible: {
          opacity: 1,
          y: 0,
          transition: { duration: 0.38, ease: [0.22, 1, 0.36, 1] },
        },
      }}
      whileHover={{ y: -3 }}
      transition={{ duration: 0.18 }}
      className={className}
    >
      {children}
    </motion.div>
  );
}

export function PageTransition({ children, className = '' }) {
  return (
    <motion.div
      initial={{ opacity: 0, y: 10 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.28, ease: [0.22, 1, 0.36, 1] }}
      className={className}
    >
      {children}
    </motion.div>
  );
}

export function SlowZoomImage({ src, alt, className = '', fallbackSrc }) {
  const [failedSrc, setFailedSrc] = useState(null);
  const resolvedSrc = failedSrc === src && fallbackSrc ? fallbackSrc : src;

  return (
    <motion.img
      src={resolvedSrc}
      alt={alt}
      loading="eager"
      decoding="async"
      onError={() => {
        if (fallbackSrc && failedSrc !== src) {
          setFailedSrc(src);
        }
      }}
      initial={{ scale: 1.04 }}
      animate={{ scale: 1 }}
      transition={{ duration: 1.4, ease: [0.22, 1, 0.36, 1] }}
      className={className}
    />
  );
}

export function FloatingBotanical({ children, className = '', duration = 7, yOffset = 6 }) {
  return (
    <motion.div
      animate={{ y: [-yOffset, yOffset, -yOffset], rotate: [-1.2, 1.2, -1.2] }}
      transition={{ duration, repeat: Infinity, ease: 'easeInOut' }}
      className={className}
    >
      {children}
    </motion.div>
  );
}

export function AnimatedCounter({ value, suffix = '', prefix = '', duration = 850 }) {
  useTranslation();
  const ref = useRef(null);
  const inView = useInView(ref, { once: true, amount: 0.4 });
  const numericTarget = typeof value === 'number' ? value : Number(value);
  const isNumeric = Number.isFinite(numericTarget) && value !== '' && value !== null && value !== undefined;
  const [display, setDisplay] = useState(0);

  useEffect(() => {
    if (!inView || !isNumeric) return undefined;
    let rafId;
    const start = performance.now();
    const isFloat = !Number.isInteger(numericTarget);

    const tick = (now) => {
      const elapsed = now - start;
      const progress = Math.min(elapsed / duration, 1);
      const eased = 1 - Math.pow(1 - progress, 3);
      const current = numericTarget * eased;
      setDisplay(isFloat ? Number(current.toFixed(1)) : Math.round(current));
      if (progress < 1) {
        rafId = requestAnimationFrame(tick);
      }
    };

    rafId = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(rafId);
  }, [inView, isNumeric, numericTarget, duration]);

  if (!isNumeric) {
    return (
      <span ref={ref}>
        {prefix}
        {value}
        {suffix}
      </span>
    );
  }

  return (
    <span ref={ref}>
      {prefix}
      {formatNumber(display)}
      {suffix}
    </span>
  );
}

export function AnimatedProgressBar({ percent = 0, className = '' }) {
  const clamped = Math.max(0, Math.min(100, Number(percent) || 0));
  return (
    <div className={`h-2.5 w-full rounded-full bg-[#D8C39A] overflow-hidden ${className}`}>
      <motion.div
        initial={{ width: 0 }}
        whileInView={{ width: `${clamped}%` }}
        viewport={{ once: true }}
        transition={{ duration: 0.7, ease: [0.22, 1, 0.36, 1] }}
        className="h-full rounded-full bg-gradient-to-r from-[#164E4A] via-[#657C52] to-[#C47752]"
      />
    </div>
  );
}
