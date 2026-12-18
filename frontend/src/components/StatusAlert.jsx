import { AlertCircle, CheckCircle2, Info, X } from 'lucide-react';
import { useTranslation } from 'react-i18next';

export default function StatusAlert({ type = 'info', message, onClose, action }) {
  const { t } = useTranslation();
  if (!message) return null;

  const styles = {
    error: 'bg-[#C47752]/16 border-[#C47752]/55 text-[#6D351A]',
    success: 'bg-[#657C52]/15 border-[#657C52]/40 text-[#164E4A]',
    warning: 'bg-[#D8C39A]/65 border-[#C47752]/55 text-[#373B32]',
    info: 'bg-[#164E4A]/10 border-[#164E4A]/30 text-[#164E4A]',
  };

  const icons = {
    error: AlertCircle,
    success: CheckCircle2,
    warning: AlertCircle,
    info: Info,
  };

  const Icon = icons[type] || Info;

  return (
    <div
      role="alert"
      className={`flex items-start justify-between gap-3 rounded-xl border px-4 py-3 text-sm ${styles[type] || styles.info}`}
    >
      <div className="flex items-start gap-2.5">
        <Icon className="h-4 w-4 mt-0.5 shrink-0" />
        <span className="font-medium">{message}</span>
      </div>
      <div className="flex items-center gap-2 shrink-0">
        {action}
        {onClose && (
          <button
            type="button"
            onClick={onClose}
            className="opacity-70 hover:opacity-100 cursor-pointer"
            aria-label={t('common.dismiss')}
          >
            <X className="h-4 w-4" />
          </button>
        )}
      </div>
    </div>
  );
}
