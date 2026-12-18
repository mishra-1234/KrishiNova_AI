import { useCallback, useEffect, useState } from 'react';
import { Store, Search, RotateCcw, RefreshCw, TrendingUp } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import LoadingSpinner from '../../components/LoadingSpinner';
import PaginationBar from '../../components/PaginationBar';
import StatusAlert from '../../components/StatusAlert';
import EmptyState from '../../components/EmptyState';
import ServiceUnavailableCard from '../../components/ServiceUnavailableCard';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { AnimatedProgressBar } from '../../components/MotionPrimitives';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { operationsService } from '../../services/operationsService';
import {
  extractApiError,
  formatCurrency,
  formatDate,
  formatDateTime,
  isServiceUnavailableError,
} from '../../utils/formatters';

const EMPTY_FILTERS = {
  crop: '',
  state: '',
  district: '',
  market: '',
  date: '',
};

export default function MandiPricesPage() {
  const { t } = useTranslation();
  const [filters, setFilters] = useState(EMPTY_FILTERS);
  const [prices, setPrices] = useState([]);
  const [pageInfo, setPageInfo] = useState({ page: 0, totalPages: 0, totalElements: 0 });
  const [markets, setMarkets] = useState([]);
  const [cropLookupMode, setCropLookupMode] = useState(false);
  const [unavailableMsg, setUnavailableMsg] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadPrices = useCallback(async (activeFilters, page = 0) => {
    try {
      setCropLookupMode(false);
      const [priceRes, marketRes] = await Promise.all([
        operationsService.getMandiPrices({ ...activeFilters, page, size: 15 }),
        operationsService.getMandiMarkets(activeFilters.state, activeFilters.district),
      ]);
      const pageData = priceRes?.data;
      setError('');
      setUnavailableMsg('');
      setPrices(pageData?.content || []);
      setPageInfo({
        page: pageData?.page ?? 0,
        totalPages: pageData?.totalPages ?? 0,
        totalElements: pageData?.totalElements ?? 0,
      });
      setMarkets(marketRes?.data || []);
    } catch (err) {
      setPrices([]);
      if (isServiceUnavailableError(err)) {
        setError('');
        setUnavailableMsg(extractApiError(err));
      } else {
        setUnavailableMsg('');
        setError(extractApiError(err, t('mandi.errors.load')));
      }
    } finally {
      setLoading(false);
    }
  }, [t]);

  const handleCropSpecificLookup = async () => {
    if (!filters.crop.trim()) {
      setError(t('mandi.errors.cropRequired'));
      return;
    }
    setLoading(true);
    setCropLookupMode(true);
    try {
      const res = await operationsService.getMandiPricesByCrop(filters.crop.trim(), {
        state: filters.state,
        district: filters.district,
        date: filters.date,
      });
      const list = res?.data || [];
      setPrices(list);
      setPageInfo({ page: 0, totalPages: 1, totalElements: list.length });
      setError('');
      setUnavailableMsg('');
    } catch (err) {
      setPrices([]);
      if (isServiceUnavailableError(err)) {
        setError('');
        setUnavailableMsg(extractApiError(err));
      } else {
        setUnavailableMsg('');
        setError(extractApiError(err, t('mandi.errors.cropLoad')));
      }
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) loadPrices(EMPTY_FILTERS, 0);
    });
    return () => {
      active = false;
    };
  }, [loadPrices]);

  const handleSearch = (e) => {
    e.preventDefault();
    setLoading(true);
    loadPrices(filters, 0);
  };

  const handleReset = () => {
    setLoading(true);
    setFilters(EMPTY_FILTERS);
    loadPrices(EMPTY_FILTERS, 0);
  };

  const maxModalPrice = prices.reduce((m, r) => Math.max(m, Number(r.modalPrice) || 0), 0);

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.mandiGrains}
        badge={t('mandi.badge')}
        title={t('mandi.title')}
        subtitle={t('mandi.subtitle')}
      />

      <form onSubmit={handleSearch} className="kn-card p-5 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-6 gap-3">
        <input
          type="text"
          className="kn-input"
          placeholder={t('mandi.cropPlaceholder')}
          value={filters.crop}
          onChange={(e) => setFilters({ ...filters, crop: e.target.value })}
        />
        <input
          type="text"
          className="kn-input"
          placeholder={t('mandi.statePlaceholder')}
          value={filters.state}
          onChange={(e) => setFilters({ ...filters, state: e.target.value })}
        />
        <input
          type="text"
          className="kn-input"
          placeholder={t('mandi.districtPlaceholder')}
          value={filters.district}
          onChange={(e) => setFilters({ ...filters, district: e.target.value })}
        />
        <input
          type="text"
          list="mandi-markets-list"
          className="kn-input"
          placeholder={t('mandi.marketPlaceholder')}
          value={filters.market}
          onChange={(e) => setFilters({ ...filters, market: e.target.value })}
        />
        <datalist id="mandi-markets-list">
          {markets.map((m, idx) => (
            <option key={idx} value={m} />
          ))}
        </datalist>
        <input
          type="date"
          className="kn-input"
          value={filters.date}
          onChange={(e) => setFilters({ ...filters, date: e.target.value })}
        />
        <div className="flex gap-2">
          <button type="submit" className="kn-btn-primary flex-1">
            <Search className="h-4 w-4" />
            {t('common.filter')}
          </button>
          <button type="button" onClick={handleCropSpecificLookup} className="kn-btn-secondary px-2.5 text-xs" title={t('mandi.byCropTitle')}>
            {t('mandi.byCrop')}
          </button>
          <button type="button" onClick={handleReset} className="kn-btn-secondary px-2.5" title={t('mandi.resetTitle')}>
            <RotateCcw className="h-4 w-4" />
          </button>
        </div>
      </form>

      {error && (
        <div className="space-y-2">
          <StatusAlert type="error" message={error} onClose={() => setError('')} />
          <button type="button" onClick={() => { setLoading(true); loadPrices(filters, pageInfo.page); }} className="kn-btn-secondary text-xs py-1.5">
            <RefreshCw className="h-3.5 w-3.5" />
            {t('common.retry')}
          </button>
        </div>
      )}

      {loading ? (
        <LoadingSpinner label={t('mandi.loading')} />
      ) : unavailableMsg ? (
        <div className="space-y-3">
          <ServiceUnavailableCard
            title={t('mandi.unavailableTitle')}
            message={unavailableMsg}
            hint={t('mandi.unavailableHint')}
          />
          <button type="button" onClick={() => { setLoading(true); loadPrices(filters, 0); }} className="kn-btn-secondary text-xs py-1.5">
            <RefreshCw className="h-3.5 w-3.5" />
            {t('mandi.retryFeed')}
          </button>
        </div>
      ) : prices.length === 0 ? (
        <EmptyState
          icon={Store}
          image={AGRI_MEDIA.farmerGrains}
          title={t('mandi.emptyTitle')}
          description={t('mandi.emptyDesc')}
        />
      ) : (
        <div className="space-y-6">
          {/* Price comparison bars built strictly from returned rows */}
          <div className="kn-card p-6 space-y-3">
            <h2 className="text-base font-bold text-[#164E4A] flex items-center gap-2">
              <TrendingUp className="h-4 w-4 text-[#C47752]" />
              {t('mandi.comparisonTitle', {
                scope: cropLookupMode ? t('mandi.scopeCrop', { crop: filters.crop }) : t('mandi.scopeReturned'),
              })}
            </h2>
            <div className="space-y-2.5">
              {prices.slice(0, 6).map((row) => {
                const pct = maxModalPrice > 0 ? Math.round(((Number(row.modalPrice) || 0) / maxModalPrice) * 100) : 0;
                return (
                  <div key={row.id} className="space-y-1">
                    <div className="flex justify-between text-xs">
                      <span className="font-semibold text-[#164E4A]">{row.cropName} · {row.marketName}</span>
                      <span className="font-bold text-[#C47752]">{formatCurrency(row.modalPrice)}</span>
                    </div>
                    <AnimatedProgressBar percent={pct} />
                  </div>
                );
              })}
            </div>
          </div>

          <div className="kn-card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="kn-table-head text-xs uppercase">
                  <tr>
                    <th className="px-4 py-3">{t('mandi.colCrop')}</th>
                    <th className="px-4 py-3">{t('mandi.colMarket')}</th>
                    <th className="px-4 py-3">{t('mandi.colMin')}</th>
                    <th className="px-4 py-3">{t('mandi.colMax')}</th>
                    <th className="px-4 py-3">{t('mandi.colModal')}</th>
                    <th className="px-4 py-3">{t('mandi.colDateSource')}</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#D8C39A]">
                  {prices.map((row) => (
                    <tr key={row.id} className="hover:bg-[#E8DCC4]/40">
                      <td className="px-4 py-3 font-bold text-[#164E4A]">{row.cropName}</td>
                      <td className="px-4 py-3 text-[#373B32]">
                        <div>{row.marketName}</div>
                        <div className="text-xs text-[#657C52]">
                          {row.district}, {row.state}
                        </div>
                      </td>
                      <td className="px-4 py-3 text-[#657C52]">{formatCurrency(row.minPrice)}</td>
                      <td className="px-4 py-3 text-[#657C52]">{formatCurrency(row.maxPrice)}</td>
                      <td className="px-4 py-3 font-bold text-[#164E4A]">
                        {formatCurrency(row.modalPrice)}
                        <span className="block text-[11px] font-normal text-[#657C52]">
                          {t('mandi.perUnit', { unit: row.priceUnit || t('mandi.quintal') })}
                        </span>
                      </td>
                      <td className="px-4 py-3 text-xs text-[#657C52]">
                        <div>{formatDate(row.recordedDate)}</div>
                        <div>{row.source || t('mandi.verifiedFeed')}</div>
                        {row.lastUpdatedAt && (
                          <div className="text-[11px]">{t('mandi.updatedAt', { date: formatDateTime(row.lastUpdatedAt) })}</div>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          {!cropLookupMode && (
            <PaginationBar
              page={pageInfo.page}
              totalPages={pageInfo.totalPages}
              totalElements={pageInfo.totalElements}
              onPageChange={(nextPage) => {
                setLoading(true);
                loadPrices(filters, nextPage);
              }}
            />
          )}
        </div>
      )}
    </div>
  );
}
