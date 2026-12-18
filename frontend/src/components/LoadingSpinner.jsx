import { motion } from 'framer-motion';
import { Sprout } from 'lucide-react';
import { useTranslation } from 'react-i18next';

export default function LoadingSpinner({ label }) {
  const { t } = useTranslation();
  return (
    <div className="flex flex-col items-center justify-center py-14 gap-3 text-center">
      <div className="relative flex h-12 w-12 items-center justify-center">
        <motion.span
          animate={{ rotate: 360 }}
          transition={{ duration: 1.6, repeat: Infinity, ease: 'linear' }}
          className="absolute inset-0 rounded-full border-2 border-[#D8C39A] border-t-[#164E4A] border-r-[#C47752]"
        />
        <motion.div
          animate={{ scale: [0.92, 1.08, 0.92] }}
          transition={{ duration: 1.8, repeat: Infinity, ease: 'easeInOut' }}
          className="text-[#164E4A]"
        >
          <Sprout className="h-5 w-5" />
        </motion.div>
      </div>
      <p className="text-sm font-medium text-[#657C52]">{label || t('common.loading')}</p>
    </div>
  );
}
