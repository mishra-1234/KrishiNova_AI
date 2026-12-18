import { WheatStalkIllustration } from './AgriDecorations';

export default function PageHeader({ title, subtitle, action, badge }) {
  return (
    <div className="relative overflow-hidden rounded-2xl border border-[#D8C39A]/50 bg-gradient-to-r from-[#164E4A] via-[#1C5B56] to-[#657C52] px-5 py-5 sm:px-7 shadow-sm">
      <div className="pointer-events-none absolute -right-3 -bottom-6 opacity-25">
        <WheatStalkIllustration className="h-28 w-28 text-[#D8C39A]" />
      </div>
      <div className="relative z-10 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          {badge && (
            <span className="inline-block rounded-full bg-[#C47752]/25 border border-[#C47752]/50 px-2.5 py-0.5 text-[11px] font-bold uppercase tracking-wider text-[#FAF4E8] mb-1.5">
              {badge}
            </span>
          )}
          <h1 className="text-2xl font-extrabold tracking-tight text-[#FAF4E8]">{title}</h1>
          {subtitle && <p className="mt-1 text-sm text-[#E8DCC4]/90">{subtitle}</p>}
        </div>
        {action && <div className="shrink-0">{action}</div>}
      </div>
    </div>
  );
}
