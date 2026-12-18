import { useCallback, useEffect, useState } from 'react';
import { Landmark, Search, ExternalLink, RotateCcw, ShieldCheck, Info, Eye, X, RefreshCw } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusAlert from '../../components/StatusAlert';
import EmptyState from '../../components/EmptyState';
import PaginationBar from '../../components/PaginationBar';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { operationsService } from '../../services/operationsService';
import { extractApiError, formatDate, formatNumber } from '../../utils/formatters';

export default function SchemesPage() {
  const { t } = useTranslation();
  const [schemes, setSchemes] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [query, setQuery] = useState('');
  const [stateFilter, setStateFilter] = useState('');
  const [verifiedFilter, setVerifiedFilter] = useState('ALL');
  const [selectedScheme, setSelectedScheme] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadSchemes = useCallback(async (q = '', st = '', targetPage = 0) => {
    try {
      const res =
        q || st
          ? await operationsService.searchSchemes({ query: q, state: st, page: targetPage, size: 10 })
          : await operationsService.getSchemes(targetPage, 10);
      setError('');
      setSchemes(res?.data?.content || []);
      setPage(res?.data?.page ?? targetPage);
      setTotalPages(res?.data?.totalPages ?? 0);
      setTotalElements(res?.data?.totalElements ?? 0);
    } catch (err) {
      setError(extractApiError(err, t('schemes.errors.load')));
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) loadSchemes();
    });
    return () => {
      active = false;
    };
  }, [loadSchemes]);

  const handleSearch = (e) => {
    e.preventDefault();
    setLoading(true);
    loadSchemes(query.trim(), stateFilter.trim(), 0);
  };

  const handleReset = () => {
    setLoading(true);
    setQuery('');
    setStateFilter('');
    setVerifiedFilter('ALL');
    loadSchemes('', '', 0);
  };

  const handlePageChange = (nextPage) => {
    setLoading(true);
    loadSchemes(query.trim(), stateFilter.trim(), nextPage);
  };

  const handleInspectScheme = async (id) => {
    setDetailLoading(true);
    setError('');
    try {
      const res = await operationsService.getSchemeById(id);
      setSelectedScheme(res?.data || null);
    } catch (err) {
      setError(extractApiError(err, t('schemes.errors.detail')));
    } finally {
      setDetailLoading(false);
    }
  };

  const visibleSchemes = schemes.filter((s) => {
    if (verifiedFilter === 'VERIFIED') return Boolean(s.verifiedCurrent);
    if (verifiedFilter === 'REFERENCE') return !s.verifiedCurrent;
    return true;
  });

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.farmerHero}
        badge={t('schemes.badge')}
        title={t('schemes.title')}
        subtitle={t('schemes.subtitle')}
      />

      <form onSubmit={handleSearch} className="kn-card p-4 grid grid-cols-1 md:grid-cols-12 gap-3">
        <div className="relative md:col-span-5">
          <Search className="h-4 w-4 text-[#657C52] absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            className="kn-input pl-10"
            placeholder={t('schemes.searchPlaceholder')}
            value={query}
            onChange={(e) => setQuery(e.target.value)}
          />
        </div>
        <div className="md:col-span-3">
          <input
            type="text"
            className="kn-input"
            placeholder={t('schemes.statePlaceholder')}
            value={stateFilter}
            onChange={(e) => setStateFilter(e.target.value)}
          />
        </div>
        <div className="md:col-span-2">
          <select
            className="kn-input"
            value={verifiedFilter}
            onChange={(e) => setVerifiedFilter(e.target.value)}
            aria-label={t('schemes.filterStatusAria')}
          >
            <option value="ALL">{t('schemes.allStatuses')}</option>
            <option value="VERIFIED">{t('schemes.verifiedOnly')}</option>
            <option value="REFERENCE">{t('schemes.referenceData')}</option>
          </select>
        </div>
        <div className="md:col-span-2 flex gap-2">
          <button type="submit" className="kn-btn-primary flex-1">
            {t('common.search')}
          </button>
          <button type="button" onClick={handleReset} className="kn-btn-secondary px-3" title={t('common.reset')}>
            <RotateCcw className="h-4 w-4" />
          </button>
        </div>
      </form>

      <StatusAlert
        type="error"
        message={error}
        onClose={() => setError('')}
        action={
          <button
            type="button"
            onClick={() => {
              setLoading(true);
              loadSchemes(query.trim(), stateFilter.trim(), page);
            }}
            className="inline-flex items-center gap-1 rounded-lg bg-[#C47752] px-2.5 py-1 text-xs font-bold text-[#FAF4E8]"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            {t('common.retry')}
          </button>
        }
      />

      {detailLoading && <LoadingSpinner label={t('schemes.loadingDetails')} />}

      {selectedScheme && (
        <div className="kn-card p-6 border-2 border-[#164E4A] space-y-4">
          <div className="flex flex-wrap items-start justify-between gap-3">
            <div>
              <span className="inline-flex items-center rounded-full bg-[#D8C39A] px-2.5 py-0.5 text-[11px] font-bold text-[#164E4A]">
                {t('schemes.schemeBadge', {
                  id: formatNumber(selectedScheme.id),
                  state: selectedScheme.stateApplicability || t('schemes.allIndia'),
                })}
              </span>
              <h2 className="mt-1 text-xl font-extrabold text-[#164E4A]">{selectedScheme.name}</h2>
            </div>
            <button
              type="button"
              onClick={() => setSelectedScheme(null)}
              className="kn-btn-secondary py-1.5 px-3 text-xs"
            >
              <X className="h-3.5 w-3.5" />
              {t('common.close')}
            </button>
          </div>
          <p className="text-sm text-[#373B32]">{selectedScheme.description}</p>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-3 text-xs">
            <div className="rounded-xl bg-[#E1D2B1] border border-[#D8C39A] p-3">
              <p className="font-bold text-[#164E4A] mb-1">{t('schemes.eligibility')}</p>
              <p className="text-[#373B32]">{selectedScheme.eligibility || t('schemes.eligibilityFallback')}</p>
            </div>
            <div className="rounded-xl bg-[#E1D2B1] border border-[#D8C39A] p-3">
              <p className="font-bold text-[#164E4A] mb-1">{t('schemes.benefits')}</p>
              <p className="text-[#373B32]">{selectedScheme.benefits || t('schemes.benefitsFallback')}</p>
            </div>
            <div className="rounded-xl bg-[#E1D2B1] border border-[#D8C39A] p-3">
              <p className="font-bold text-[#164E4A] mb-1">{t('schemes.requiredDocs')}</p>
              <p className="text-[#373B32]">{selectedScheme.requiredDocuments || t('schemes.docsFallback')}</p>
            </div>
          </div>
        </div>
      )}

      {loading ? (
        <LoadingSpinner label={t('schemes.loading')} />
      ) : visibleSchemes.length === 0 ? (
        <EmptyState
          icon={Landmark}
          image={AGRI_MEDIA.wheatHarvest}
          title={t('schemes.emptyTitle')}
          description={t('schemes.emptyDesc')}
        />
      ) : (
        <>
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
            {visibleSchemes.map((scheme) => (
            <div key={scheme.id} className="kn-card p-6 flex flex-col justify-between gap-4">
              <div className="space-y-3">
                <div className="flex flex-wrap items-start justify-between gap-2">
                  <h2 className="text-lg font-bold text-[#164E4A]">{scheme.name}</h2>
                  <span
                    className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold inline-flex items-center gap-1 ${
                      scheme.verifiedCurrent
                        ? 'bg-[#164E4A] text-[#E8DCC4]'
                        : 'bg-[#C47752]/25 text-[#373B32]'
                    }`}
                  >
                    {scheme.verifiedCurrent ? (
                      <>
                        <ShieldCheck className="h-3 w-3" />
                        {t('schemes.verifiedCurrent')}
                      </>
                    ) : (
                      <>
                        <Info className="h-3 w-3" />
                        {t('schemes.referenceData')}
                      </>
                    )}
                  </span>
                </div>

                <p className="text-sm text-[#657C52]">{scheme.description}</p>

                <div className="grid grid-cols-1 gap-2 rounded-xl bg-[#E1D2B1] border border-[#D8C39A] p-3.5 text-xs">
                  <div>
                    <span className="font-bold text-[#164E4A]">{t('schemes.stateApplicability')} </span>
                    <span className="text-[#373B32]">{scheme.stateApplicability || t('schemes.allIndia')}</span>
                  </div>
                  {scheme.eligibility && (
                    <div>
                      <span className="font-bold text-[#164E4A]">{t('schemes.eligibility')}: </span>
                      <span className="text-[#373B32]">{scheme.eligibility}</span>
                    </div>
                  )}
                  {scheme.benefits && (
                    <div>
                      <span className="font-bold text-[#164E4A]">{t('schemes.benefits')}: </span>
                      <span className="text-[#373B32]">{scheme.benefits}</span>
                    </div>
                  )}
                  {scheme.requiredDocuments && (
                    <div>
                      <span className="font-bold text-[#164E4A]">{t('schemes.requiredDocs')}: </span>
                      <span className="text-[#373B32]">{scheme.requiredDocuments}</span>
                    </div>
                  )}
                </div>
              </div>

              <div className="flex flex-wrap items-center justify-between gap-2 border-t border-[#D8C39A] pt-3 text-xs text-[#657C52]">
                <span>
                  {t('common.source')}: {scheme.source || t('schemes.officialRef')}
                  {scheme.lastVerifiedDate ? t('schemes.checkedAt', { date: formatDate(scheme.lastVerifiedDate) }) : ''}
                </span>
                <div className="flex items-center gap-3">
                  <button
                    type="button"
                    onClick={() => handleInspectScheme(scheme.id)}
                    className="inline-flex items-center gap-1 font-bold text-[#164E4A] hover:underline"
                  >
                    <Eye className="h-3.5 w-3.5" />
                    {t('common.details')}
                  </button>
                  {scheme.applicationLink && /^https?:\/\//i.test(scheme.applicationLink) && (
                    <a
                      href={scheme.applicationLink}
                      target="_blank"
                      rel="noreferrer"
                      className="inline-flex items-center gap-1 font-bold text-[#C47752] hover:text-[#164E4A] hover:underline"
                    >
                      {t('schemes.officialPortal')}
                      <ExternalLink className="h-3.5 w-3.5" />
                    </a>
                  )}
                </div>
              </div>
            </div>
          ))}
        </div>
        <PaginationBar
          page={page}
          totalPages={totalPages}
          totalElements={totalElements}
          onPageChange={handlePageChange}
        />
      </>
      )}
    </div>
  );
}
