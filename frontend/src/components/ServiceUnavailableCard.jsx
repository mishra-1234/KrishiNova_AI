import { CloudOff } from 'lucide-react';
import { useTranslation } from 'react-i18next';

export default function ServiceUnavailableCard({ title, message, hint }) {
  const { t } = useTranslation();
  return (
    <div className="kn-card p-6 border-[#C47752] bg-[#D8C39A]/45">
      <div className="flex items-start gap-3">
        <div className="h-10 w-10 rounded-xl bg-[#C47752] text-[#FAF4E8] flex items-center justify-center shrink-0">
          <CloudOff className="h-5 w-5" />
        </div>
        <div>
          <h3 className="text-base font-bold text-[#164E4A]">{title || t('common.providerUnavailable')}</h3>
          <p className="mt-1 text-sm text-[#373B32]">{message}</p>
          {hint && <p className="mt-2 text-xs font-semibold text-[#8A4728]">{hint}</p>}
        </div>
      </div>
    </div>
  );
}
