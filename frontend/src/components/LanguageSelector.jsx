import { useEffect, useRef, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { Check, ChevronDown, Globe } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { SUPPORTED_LANGUAGES } from '../i18n';

export default function LanguageSelector({ variant = 'surface', className = '' }) {
  const { i18n, t } = useTranslation();
  const [open, setOpen] = useState(false);
  const containerRef = useRef(null);

  const activeCode = (i18n.resolvedLanguage || i18n.language || 'en').split('-')[0];
  const currentLang =
    SUPPORTED_LANGUAGES.find((item) => item.code === activeCode) || SUPPORTED_LANGUAGES[0];

  useEffect(() => {
    const handlePointerDown = (event) => {
      if (containerRef.current && !containerRef.current.contains(event.target)) {
        setOpen(false);
      }
    };
    const handleKeyDown = (event) => {
      if (event.key === 'Escape') {
        setOpen(false);
      }
    };
    document.addEventListener('mousedown', handlePointerDown);
    document.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('mousedown', handlePointerDown);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, []);

  const handleSelect = (code) => {
    i18n.changeLanguage(code);
    setOpen(false);
  };

  const handleTriggerKeyDown = (event) => {
    if (event.key === 'ArrowDown' || event.key === 'Enter' || event.key === ' ') {
      event.preventDefault();
      setOpen((prev) => !prev);
    }
  };

  const buttonClasses =
    variant === 'light'
      ? 'border-[#D8C39A]/45 bg-[#12403D]/80 text-[#FAF4E8] hover:bg-[#657C52]/40'
      : 'border-[#C5AE82] bg-[#F2E9D6] text-[#164E4A] hover:bg-[#E8DCC4]';

  return (
    <div ref={containerRef} className={`relative inline-block ${className}`}>
      <button
        type="button"
        onClick={() => setOpen((prev) => !prev)}
        onKeyDown={handleTriggerKeyDown}
        aria-haspopup="listbox"
        aria-expanded={open}
        aria-label={t('language.ariaLabel')}
        className={`inline-flex items-center gap-1.5 rounded-xl border px-2.5 py-1.5 sm:px-3 text-xs font-bold transition-colors cursor-pointer shadow-xs ${buttonClasses}`}
      >
        <Globe className="h-3.5 w-3.5 text-[#C47752] shrink-0" />
        <span className="truncate max-w-[74px] sm:max-w-none">{currentLang.nativeLabel}</span>
        <ChevronDown
          className={`h-3.5 w-3.5 opacity-80 transition-transform duration-200 ${open ? 'rotate-180' : ''}`}
        />
      </button>

      <AnimatePresence>
        {open && (
          <motion.ul
            role="listbox"
            aria-label={t('language.ariaLabel')}
            initial={{ opacity: 0, y: 6, scale: 0.97 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 6, scale: 0.97 }}
            transition={{ duration: 0.16 }}
            className="absolute right-0 mt-2 w-44 rounded-xl border border-[#C5AE82] bg-[#F2E9D6] p-1.5 shadow-xl z-50"
          >
            {SUPPORTED_LANGUAGES.map((lang) => {
              const selected = lang.code === currentLang.code;
              return (
                <li key={lang.code} role="option" aria-selected={selected}>
                  <button
                    type="button"
                    onClick={() => handleSelect(lang.code)}
                    className={`flex w-full items-center justify-between rounded-lg px-3 py-2 text-left text-xs font-semibold transition-colors cursor-pointer ${
                      selected
                        ? 'bg-[#164E4A] text-[#FAF4E8]'
                        : 'text-[#164E4A] hover:bg-[#D8C39A]/65'
                    }`}
                  >
                    <span className="flex flex-col">
                      <span className="font-bold">{lang.nativeLabel}</span>
                      {lang.name !== lang.nativeLabel && (
                        <span
                          className={`text-[10px] ${
                            selected ? 'text-[#E8DCC4]/85' : 'text-[#657C52]'
                          }`}
                        >
                          {lang.name}
                        </span>
                      )}
                    </span>
                    {selected && <Check className="h-3.5 w-3.5 text-[#C47752] shrink-0" />}
                  </button>
                </li>
              );
            })}
          </motion.ul>
        )}
      </AnimatePresence>
    </div>
  );
}
