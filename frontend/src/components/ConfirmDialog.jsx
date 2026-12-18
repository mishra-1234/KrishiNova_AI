import { AnimatePresence, motion } from 'framer-motion';
import { AlertTriangle, Loader2 } from 'lucide-react';
import { useTranslation } from 'react-i18next';

export default function ConfirmDialog({
  open,
  title,
  message,
  confirmLabel,
  cancelLabel,
  loading = false,
  onConfirm,
  onCancel,
}) {
  const { t } = useTranslation();
  return (
    <AnimatePresence>
      {open && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 bg-[#373B32]/65 backdrop-blur-xs"
            onClick={() => !loading && onCancel?.()}
          />
          <motion.div
            initial={{ opacity: 0, scale: 0.96, y: 12 }}
            animate={{ opacity: 1, scale: 1, y: 0 }}
            exit={{ opacity: 0, scale: 0.96, y: 12 }}
            className="relative z-10 w-full max-w-md kn-card p-6 space-y-4 shadow-2xl border-[#C47752]"
          >
            <div className="flex items-start gap-3">
              <div className="h-10 w-10 rounded-xl bg-[#C47752]/20 text-[#C47752] flex items-center justify-center shrink-0">
                <AlertTriangle className="h-5 w-5" />
              </div>
              <div>
                <h2 className="text-lg font-bold text-[#164E4A]">{title || t('common.confirm')}</h2>
                <p className="mt-1 text-sm text-[#373B32]">{message}</p>
              </div>
            </div>

            <div className="flex justify-end gap-2 pt-2">
              <button
                type="button"
                disabled={loading}
                onClick={onCancel}
                className="kn-btn-secondary"
              >
                {cancelLabel || t('common.cancel')}
              </button>
              <button
                type="button"
                disabled={loading}
                onClick={onConfirm}
                className="kn-btn-primary"
              >
                {loading && <Loader2 className="h-4 w-4 animate-spin" />}
                {loading ? t('common.processing') : confirmLabel || t('common.confirm')}
              </button>
            </div>
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  );
}
