import { motion } from 'framer-motion';
import { AnimatedCounter } from './MotionPrimitives';

export default function StatCard({ title, value, subtitle, icon: Icon, tone = 'teal', suffix = '', prefix = '' }) {
  const toneClasses = {
    teal: 'bg-[#164E4A]/12 text-[#164E4A] border-[#164E4A]/25',
    forest: 'bg-[#164E4A]/12 text-[#164E4A] border-[#164E4A]/25',
    emerald: 'bg-[#164E4A]/12 text-[#164E4A] border-[#164E4A]/25',
    terracotta: 'bg-[#C47752]/18 text-[#8C4828] border-[#C47752]/40',
    gold: 'bg-[#C47752]/18 text-[#8C4828] border-[#C47752]/40',
    amber: 'bg-[#C47752]/18 text-[#8C4828] border-[#C47752]/40',
    herb: 'bg-[#657C52]/15 text-[#4A5E3B] border-[#657C52]/30',
    olive: 'bg-[#657C52]/15 text-[#4A5E3B] border-[#657C52]/30',
    blue: 'bg-[#657C52]/15 text-[#164E4A] border-[#657C52]/30',
    red: 'bg-[#C47752]/20 text-[#7A3B1E] border-[#C47752]/45',
  };

  return (
    <motion.div
      whileHover={{ y: -3 }}
      transition={{ duration: 0.18 }}
      className="kn-card p-5 flex items-start justify-between gap-4"
    >
      <div className="min-w-0">
        <p className="text-xs font-bold uppercase tracking-wider text-[#657C52]">{title}</p>
        <p className="mt-1.5 text-2xl font-extrabold text-[#164E4A] truncate">
          <AnimatedCounter value={value} suffix={suffix} prefix={prefix} />
        </p>
        {subtitle && <p className="mt-1 text-xs text-[#373B32]/80 font-medium truncate">{subtitle}</p>}
      </div>
      {Icon && (
        <div
          className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-xl border ${
            toneClasses[tone] || toneClasses.teal
          }`}
        >
          <Icon className="h-5 w-5" />
        </div>
      )}
    </motion.div>
  );
}
