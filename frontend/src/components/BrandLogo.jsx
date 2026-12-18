import { Sprout } from 'lucide-react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';

export default function BrandLogo({ to = '/', compact = false, light = false }) {
  const { t } = useTranslation();
  return (
    <Link to={to} className="inline-flex items-center gap-2.5 group">
      <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#C47752] text-[#FAF4E8] border border-[#D8C39A]/50 shadow-sm group-hover:bg-[#B46540] transition-colors">
        <Sprout className="h-5 w-5" />
      </span>
      {!compact && (
        <span className="flex flex-col leading-tight">
          <span className={`font-bold text-lg tracking-tight ${light ? 'text-[#FAF4E8]' : 'text-[#164E4A]'}`}>
            {t('brand.name')} <span className={light ? 'text-[#D8C39A]' : 'text-[#C47752]'}>{t('brand.ai')}</span>
          </span>
          <span className={`text-[11px] font-medium ${light ? 'text-[#E8DCC4]/85' : 'text-[#657C52]'}`}>
            {t('brand.tagline')}
          </span>
        </span>
      )}
    </Link>
  );
}
