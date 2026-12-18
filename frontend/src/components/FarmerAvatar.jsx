import { useState } from 'react';
import { UserRound } from 'lucide-react';
import { useTranslation } from 'react-i18next';

const SIZE_CLASSES = {
  sm: 'h-9 w-9 text-xs',
  md: 'h-12 w-12 text-sm',
  lg: 'h-16 w-16 text-lg',
  xl: 'h-20 w-20 text-xl',
};

const ICON_CLASSES = {
  sm: 'h-4 w-4',
  md: 'h-5 w-5',
  lg: 'h-7 w-7',
  xl: 'h-8 w-8',
};

export default function FarmerAvatar({
  src = '',
  name = 'Farmer',
  size = 'md',
  tone = 'teal',
  className = '',
}) {
  const { t } = useTranslation();
  const [erroredSrc, setErroredSrc] = useState('');
  const showImage = Boolean(src) && erroredSrc !== src;
  const sizeClass = SIZE_CLASSES[size] || SIZE_CLASSES.md;
  const iconClass = ICON_CLASSES[size] || ICON_CLASSES.md;
  const initial = (name || 'F').trim().charAt(0).toUpperCase();

  const fallbackClass =
    tone === 'light'
      ? 'bg-[#E8DCC4] text-[#164E4A] border-[#C47752]/70'
      : 'bg-[#164E4A] text-[#E8DCC4] border-[#C47752]/70';

  if (showImage) {
    return (
      <div
        className={`relative overflow-hidden rounded-full border-2 border-[#C47752]/80 bg-[#D8C39A] shadow-sm shrink-0 ${sizeClass} ${className}`}
      >
        <img
          src={src}
          alt={t('profile.photoAlt', { name: name || t('enums.FARMER') })}
          onError={() => setErroredSrc(src)}
          className="h-full w-full object-cover"
        />
      </div>
    );
  }

  return (
    <div
      className={`relative flex flex-col items-center justify-center rounded-full border-2 font-bold shadow-sm shrink-0 select-none ${sizeClass} ${fallbackClass} ${className}`}
      aria-label={t('profile.defaultAlt', { name: name || t('enums.FARMER') })}
    >
      {size === 'sm' ? (
        <span>{initial}</span>
      ) : (
        <UserRound className={iconClass} />
      )}
    </div>
  );
}
