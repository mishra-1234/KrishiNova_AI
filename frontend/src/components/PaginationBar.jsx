import { ChevronLeft, ChevronRight } from 'lucide-react';
import { Trans, useTranslation } from 'react-i18next';
import { formatNumber } from '../utils/formatters';

export default function PaginationBar({
  page = 0,
  totalPages = 0,
  totalElements = 0,
  onPageChange,
}) {
  const { t } = useTranslation();
  if (!totalPages || totalPages <= 1) return null;

  return (
    <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-[#D8C39A] bg-[#F2E9D6] px-4 py-3 text-xs text-[#373B32]">
      <span>
        <Trans
          i18nKey="common.pageOf"
          values={{
            page: formatNumber(page + 1),
            totalPages: formatNumber(totalPages),
            totalElements: formatNumber(totalElements),
          }}
          components={[<strong key="0" className="text-[#164E4A]" />]}
        >
          Page <strong className="text-[#164E4A]">{formatNumber(page + 1)}</strong> of{' '}
          <strong className="text-[#164E4A]">{formatNumber(totalPages)}</strong> ·{' '}
          {formatNumber(totalElements)} total record(s)
        </Trans>
      </span>
      <div className="flex items-center gap-2">
        <button
          type="button"
          disabled={page <= 0}
          onClick={() => onPageChange(page - 1)}
          className="kn-btn-secondary py-1.5 px-3 text-xs disabled:opacity-50"
        >
          <ChevronLeft className="h-3.5 w-3.5" />
          {t('common.previous')}
        </button>
        <button
          type="button"
          disabled={page + 1 >= totalPages}
          onClick={() => onPageChange(page + 1)}
          className="kn-btn-secondary py-1.5 px-3 text-xs disabled:opacity-50"
        >
          {t('common.next')}
          <ChevronRight className="h-3.5 w-3.5" />
        </button>
      </div>
    </div>
  );
}
