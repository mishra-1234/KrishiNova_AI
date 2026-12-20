import { useCallback, useEffect, useState } from 'react';
import {
  ArrowDownRight,
  ArrowUpRight,
  Calendar,
  Info,
  RefreshCw,
  RotateCcw,
  Search,
  Store,
  TrendingUp,
} from 'lucide-react';
import { useTranslation } from 'react-i18next';
import PaginationBar from '../../components/PaginationBar';
import StatusAlert from '../../components/StatusAlert';
import EmptyState from '../../components/EmptyState';
import ServiceUnavailableCard from '../../components/ServiceUnavailableCard';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { AnimatedProgressBar } from '../../components/MotionPrimitives';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { mandiService } from '../../services/mandiService';
import {
  extractApiError,
  formatCurrency,
  formatDate,
  formatNumber,
  isServiceUnavailableError,
} from '../../utils/formatters';

const EMPTY_FILTERS = {
  state: '',
  district: '',
  market: '',
  commodity: '',
  date: '',
};

function rowKey(row, index) {
  return `${row.state || ''}-${row.district || ''}-${row.market || ''}-${row.commodity || ''}-${row.variety || ''}-${row.rawArrivalDate || index}`;
}

function formatMandiAmount(value, priceUnit) {
  if (value === null || value === undefined || Number.isNaN(Number(value))) {
    return '-';
  }
  if (priceUnit === 'INR/QUINTAL') {
    return formatCurrency(value);
  }
  return formatNumber(value);
}

function unitSuffix(priceUnit, t) {
  if (priceUnit === 'INR/QUINTAL') {
    return t('mandi.perUnit', { unit: t('mandi.quintal') });
  }
  return priceUnit || t('mandi.unitNotConfirmed');
}

function MandiSkeleton() {
  return (
    <div className="space-y-6 animate-pulse" aria-busy="true">
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        {[0, 1, 2].map((item) => (
          <div key={item} className="kn-card p-5 space-y-2">
            <div className="h-3 w-28 rounded bg-[#D8C39A]" />
            <div className="h-6 w-36 rounded bg-[#D8C39A]/80" />
            <div className="h-3 w-44 rounded bg-[#D8C39A]/60" />
          </div>
        ))}
      </div>
      <div className="kn-card p-6 space-y-3">
        <div className="h-4 w-48 rounded bg-[#D8C39A]" />
        {[0, 1, 2, 3, 4].map((row) => (
          <div key={row} className="h-10 rounded-xl bg-[#D8C39A]/50" />
        ))}
      </div>
    </div>
  );
}

export default function MandiPricesPage() {
  const { t } = useTranslation();

  const [filters, setFilters] = useState(EMPTY_FILTERS);
  const [appliedFilters, setAppliedFilters] = useState(EMPTY_FILTERS);

  const [states, setStates] = useState([]);
  const [districts, setDistricts] = useState([]);
  const [markets, setMarkets] = useState([]);
  const [commodities, setCommodities] = useState([]);

  const [records, setRecords] = useState([]);
  const [comparison, setComparison] = useState(null);
  const [meta, setMeta] = useState({
    latestArrivalDate: null,
    source: 'data.gov.in (AGMARKNET)',
    datasetName: '',
    resourceId: '',
  });
  const [pageInfo, setPageInfo] = useState({ page: 0, totalPages: 0, totalElements: 0 });
  const [selectedMandis, setSelectedMandis] = useState({});

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [unavailableMsg, setUnavailableMsg] = useState('');

  const loadFilterOptions = useCallback(async (stateVal, districtVal) => {
    try {
      const [statesRes, commRes, marketsRes] = await Promise.all([
        mandiService.getStates(),
        mandiService.getCommodities(stateVal || undefined),
        mandiService.getMarkets(stateVal || undefined, districtVal || undefined),
      ]);
      setStates(statesRes?.data || []);
      setCommodities(commRes?.data || []);
      setMarkets(marketsRes?.data || []);
      if (stateVal) {
        const distRes = await mandiService.getDistricts(stateVal);
        setDistricts(distRes?.data || []);
      } else {
        setDistricts([]);
      }
    } catch {
      // Filter suggestion lists degrade silently; main query surfaces provider status clearly.
    }
  }, []);

  const loadPrices = useCallback(async (activeFilters, page = 0) => {
    setLoading(true);
    setError('');
    setUnavailableMsg('');
    try {
      const queryPayload = {
        state: activeFilters.state || undefined,
        district: activeFilters.district || undefined,
        market: activeFilters.market || undefined,
        commodity: activeFilters.commodity || undefined,
        fromDate: activeFilters.date || undefined,
        toDate: activeFilters.date || undefined,
        page,
        size: 15,
      };

      const pricePromise = mandiService.getMandiPrices(queryPayload);
      const comparePromise = activeFilters.commodity?.trim()
        ? mandiService.compareMandiPrices({
            commodity: activeFilters.commodity.trim(),
            state: activeFilters.state || undefined,
            district: activeFilters.district || undefined,
            fromDate: activeFilters.date || undefined,
            toDate: activeFilters.date || undefined,
          })
        : Promise.resolve(null);

      const [priceRes, compareRes] = await Promise.all([pricePromise, comparePromise]);
      const data = priceRes?.data;
      const list = data?.records || [];

      setRecords(list);
      setComparison(compareRes?.data || null);
      setMeta({
        latestArrivalDate: data?.latestArrivalDate || null,
        source: data?.source || 'data.gov.in (AGMARKNET)',
        datasetName: data?.datasetName || '',
        resourceId: data?.resourceId || '',
      });
      setPageInfo({
        page: data?.page ?? 0,
        totalPages: data?.totalPages ?? 0,
        totalElements: data?.totalElements ?? 0,
      });
      setSelectedMandis({});
    } catch (err) {
      setRecords([]);
      setComparison(null);
      if (isServiceUnavailableError(err)) {
        setUnavailableMsg(extractApiError(err));
      } else {
        setError(extractApiError(err, t('mandi.errors.load')));
      }
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) {
        loadFilterOptions('', '');
        loadPrices(EMPTY_FILTERS, 0);
      }
    });
    return () => {
      active = false;
    };
  }, [loadFilterOptions, loadPrices]);

  const handleStateChange = (nextState) => {
    setFilters((prev) => ({
      ...prev,
      state: nextState,
      district: '',
      market: '',
    }));
    loadFilterOptions(nextState, '');
  };

  const handleDistrictChange = (nextDistrict) => {
    setFilters((prev) => ({
      ...prev,
      district: nextDistrict,
      market: '',
    }));
    loadFilterOptions(filters.state, nextDistrict);
  };

  const handleSearch = (e) => {
    e.preventDefault();
    setAppliedFilters(filters);
    loadPrices(filters, 0);
  };

  const handleReset = () => {
    setFilters(EMPTY_FILTERS);
    setAppliedFilters(EMPTY_FILTERS);
    loadFilterOptions('', '');
    loadPrices(EMPTY_FILTERS, 0);
  };

  const toggleMandiSelection = (key) => {
    setSelectedMandis((prev) => ({
      ...prev,
      [key]: !prev[key],
    }));
  };

  const selectedRows = records.filter((row, idx) => selectedMandis[rowKey(row, idx)]);
  const comparisonSourceRows =
    selectedRows.length > 0
      ? selectedRows
      : comparison?.markets?.length > 0
        ? comparison.markets
        : records;

  const sortedComparisonRows = [...comparisonSourceRows]
    .filter((item) => item.modalPrice != null)
    .sort((a, b) => Number(b.modalPrice) - Number(a.modalPrice));

  const highestRow =
    selectedRows.length === 0 && comparison?.highestModalMandi
      ? comparison.highestModalMandi
      : sortedComparisonRows[0] || null;

  const lowestRow =
    selectedRows.length === 0 && comparison?.lowestModalMandi
      ? comparison.lowestModalMandi
      : sortedComparisonRows.length > 0
        ? sortedComparisonRows[sortedComparisonRows.length - 1]
        : null;

  const maxModalPrice = sortedComparisonRows.reduce(
    (maxVal, row) => Math.max(maxVal, Number(row.modalPrice) || 0),
    0
  );

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.mandiGrains}
        badge={t('mandi.badge')}
        title={t('mandi.title')}
        subtitle={t('mandi.subtitle')}
      />

      {/* Search and Filters */}
      <form onSubmit={handleSearch} className="kn-card p-5 space-y-3">
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
          <select
            className="kn-input"
            aria-label={t('mandi.stateLabel')}
            value={filters.state}
            onChange={(e) => handleStateChange(e.target.value)}
          >
            <option value="">{t('mandi.allStates')}</option>
            {states.map((st) => (
              <option key={st} value={st}>
                {st}
              </option>
            ))}
          </select>

          <select
            className="kn-input"
            aria-label={t('mandi.districtLabel')}
            value={filters.district}
            disabled={!filters.state}
            onChange={(e) => handleDistrictChange(e.target.value)}
          >
            <option value="">{t('mandi.allDistricts')}</option>
            {districts.map((dist) => (
              <option key={dist} value={dist}>
                {dist}
              </option>
            ))}
          </select>

          <select
            className="kn-input"
            aria-label={t('mandi.marketLabel')}
            value={filters.market}
            onChange={(e) => setFilters((prev) => ({ ...prev, market: e.target.value }))}
          >
            <option value="">{t('mandi.allMarkets')}</option>
            {markets.map((mkt) => (
              <option key={mkt} value={mkt}>
                {mkt}
              </option>
            ))}
          </select>

          <div>
            <input
              type="text"
              list="mandi-commodities-list"
              className="kn-input"
              aria-label={t('mandi.commodityLabel')}
              placeholder={t('mandi.cropPlaceholder')}
              value={filters.commodity}
              onChange={(e) => setFilters((prev) => ({ ...prev, commodity: e.target.value }))}
            />
            <datalist id="mandi-commodities-list">
              {commodities.map((comm) => (
                <option key={comm} value={comm} />
              ))}
            </datalist>
          </div>

          <input
            type="date"
            className="kn-input"
            aria-label={t('mandi.dateLabel')}
            value={filters.date}
            onChange={(e) => setFilters((prev) => ({ ...prev, date: e.target.value }))}
          />
        </div>

        <div className="flex flex-wrap items-center justify-end gap-2 pt-1">
          <button type="button" onClick={handleReset} className="kn-btn-secondary">
            <RotateCcw className="h-4 w-4" />
            {t('mandi.resetFilters')}
          </button>
          <button type="submit" disabled={loading} className="kn-btn-primary">
            <Search className="h-4 w-4" />
            {t('mandi.searchButton')}
          </button>
        </div>
      </form>

      {error && (
        <div className="space-y-2">
          <StatusAlert type="error" message={error} onClose={() => setError('')} />
          <button
            type="button"
            onClick={() => loadPrices(appliedFilters, pageInfo.page)}
            className="kn-btn-secondary text-xs py-1.5"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            {t('common.retry')}
          </button>
        </div>
      )}

      {loading ? (
        <MandiSkeleton />
      ) : unavailableMsg ? (
        <div className="space-y-3">
          <ServiceUnavailableCard
            title={t('mandi.unavailableTitle')}
            message={unavailableMsg}
            hint={t('mandi.unavailableHint')}
          />
          <button
            type="button"
            onClick={() => loadPrices(appliedFilters, 0)}
            className="kn-btn-secondary text-xs py-1.5"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            {t('mandi.retryFeed')}
          </button>
        </div>
      ) : records.length === 0 ? (
        <EmptyState
          icon={Store}
          image={AGRI_MEDIA.farmerGrains}
          title={t('mandi.emptyTitle')}
          description={t('mandi.emptyDesc')}
        />
      ) : (
        <div className="space-y-6">
          {/* Farmer-Friendly Insights */}
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div className="kn-card p-5 space-y-1.5">
              <p className="text-xs font-bold uppercase tracking-wide text-[#657C52] flex items-center gap-1.5">
                <ArrowUpRight className="h-4 w-4 text-[#164E4A]" />
                {t('mandi.highestModalLabel')}
              </p>
              {highestRow ? (
                <>
                  <p className="text-2xl font-extrabold text-[#164E4A]">
                    {formatMandiAmount(highestRow.modalPrice, highestRow.priceUnit)}
                  </p>
                  <p className="text-xs font-semibold text-[#373B32]">
                    {highestRow.market} ({highestRow.district}, {highestRow.state})
                  </p>
                  <p className="text-[11px] text-[#657C52]">
                    {highestRow.commodity}
                    {highestRow.arrivalDate ? ` · ${formatDate(highestRow.arrivalDate)}` : ''}
                  </p>
                </>
              ) : (
                <p className="text-sm text-[#657C52]">-</p>
              )}
            </div>

            <div className="kn-card p-5 space-y-1.5">
              <p className="text-xs font-bold uppercase tracking-wide text-[#657C52] flex items-center gap-1.5">
                <ArrowDownRight className="h-4 w-4 text-[#C47752]" />
                {t('mandi.lowestModalLabel')}
              </p>
              {lowestRow ? (
                <>
                  <p className="text-2xl font-extrabold text-[#C47752]">
                    {formatMandiAmount(lowestRow.modalPrice, lowestRow.priceUnit)}
                  </p>
                  <p className="text-xs font-semibold text-[#373B32]">
                    {lowestRow.market} ({lowestRow.district}, {lowestRow.state})
                  </p>
                  <p className="text-[11px] text-[#657C52]">
                    {lowestRow.commodity}
                    {lowestRow.arrivalDate ? ` · ${formatDate(lowestRow.arrivalDate)}` : ''}
                  </p>
                </>
              ) : (
                <p className="text-sm text-[#657C52]">-</p>
              )}
            </div>

            <div className="kn-card p-5 space-y-1.5">
              <p className="text-xs font-bold uppercase tracking-wide text-[#657C52] flex items-center gap-1.5">
                <Calendar className="h-4 w-4 text-[#164E4A]" />
                {t('mandi.latestArrivalLabel')}
              </p>
              <p className="text-2xl font-extrabold text-[#164E4A]">
                {meta.latestArrivalDate ? formatDate(meta.latestArrivalDate) : '-'}
              </p>
              <p className="text-xs font-semibold text-[#373B32]">{meta.source}</p>
              <p className="text-[11px] text-[#657C52]">{t('mandi.dailyReportedNote')}</p>
            </div>
          </div>

          {/* Wholesale Price Explanation & Transparency Disclaimer */}
          <div className="kn-card p-4 bg-[#D8C39A]/35 border-[#C5AE82] flex items-start gap-3">
            <Info className="h-5 w-5 text-[#164E4A] shrink-0 mt-0.5" />
            <div className="space-y-1 text-xs text-[#373B32]">
              <p className="font-bold text-[#164E4A]">{t('mandi.priceGuideTitle')}</p>
              <p>{t('mandi.priceGuideDesc')}</p>
              <p className="font-semibold text-[#8A4728]">{t('mandi.wholesaleDisclaimer')}</p>
            </div>
          </div>

          {/* Mandi Price Comparison */}
          {sortedComparisonRows.length > 0 && (
            <div className="kn-card p-6 space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h2 className="text-base font-bold text-[#164E4A] flex items-center gap-2">
                  <TrendingUp className="h-4 w-4 text-[#C47752]" />
                  {selectedRows.length > 0
                    ? t('mandi.comparisonSelectedTitle', { count: selectedRows.length })
                    : t('mandi.comparisonTitle', {
                        scope: appliedFilters.commodity
                          ? t('mandi.scopeCrop', { crop: appliedFilters.commodity })
                          : t('mandi.scopeReturned'),
                      })}
                </h2>
                {selectedRows.length > 0 && (
                  <button
                    type="button"
                    onClick={() => setSelectedMandis({})}
                    className="text-xs font-semibold text-[#C47752] hover:underline cursor-pointer"
                  >
                    {t('mandi.clearSelection')}
                  </button>
                )}
              </div>

              <div className="space-y-3">
                {sortedComparisonRows.slice(0, 8).map((row, idx) => {
                  const pct =
                    maxModalPrice > 0
                      ? Math.round(((Number(row.modalPrice) || 0) / maxModalPrice) * 100)
                      : 0;
                  return (
                    <div key={`${rowKey(row, idx)}-cmp`} className="space-y-1.5">
                      <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                        <span className="font-semibold text-[#164E4A]">
                          {row.market} ({row.district}, {row.state}) · {row.commodity}
                          {row.arrivalDate ? ` · ${formatDate(row.arrivalDate)}` : ''}
                        </span>
                        <span className="font-bold text-[#C47752]">
                          {t('mandi.compareInlineRange', {
                            min: formatMandiAmount(row.minPrice, row.priceUnit),
                            modal: formatMandiAmount(row.modalPrice, row.priceUnit),
                            max: formatMandiAmount(row.maxPrice, row.priceUnit),
                          })}
                        </span>
                      </div>
                      <AnimatedProgressBar percent={pct} />
                    </div>
                  );
                })}
              </div>
            </div>
          )}

          {/* Desktop Table */}
          <div className="kn-card overflow-hidden hidden md:block">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="kn-table-head text-xs uppercase">
                  <tr>
                    <th className="px-3 py-3">{t('mandi.colCompare')}</th>
                    <th className="px-4 py-3">{t('mandi.colCrop')}</th>
                    <th className="px-4 py-3">{t('mandi.colMarket')}</th>
                    <th className="px-4 py-3">{t('mandi.colMin')}</th>
                    <th className="px-4 py-3">{t('mandi.colMax')}</th>
                    <th className="px-4 py-3">{t('mandi.colModal')}</th>
                    <th className="px-4 py-3">{t('mandi.colDateSource')}</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#D8C39A]">
                  {records.map((row, idx) => {
                    const key = rowKey(row, idx);
                    return (
                      <tr key={key} className="hover:bg-[#E8DCC4]/40">
                        <td className="px-3 py-3">
                          <input
                            type="checkbox"
                            checked={Boolean(selectedMandis[key])}
                            onChange={() => toggleMandiSelection(key)}
                            aria-label={t('mandi.selectForCompare', { market: row.market })}
                            className="h-4 w-4 accent-[#164E4A] cursor-pointer"
                          />
                        </td>
                        <td className="px-4 py-3">
                          <div className="font-bold text-[#164E4A]">{row.commodity}</div>
                          {(row.variety || row.grade) && (
                            <div className="text-xs text-[#657C52]">
                              {[row.variety, row.grade].filter(Boolean).join(' · ')}
                            </div>
                          )}
                        </td>
                        <td className="px-4 py-3 text-[#373B32]">
                          <div className="font-semibold">{row.market}</div>
                          <div className="text-xs text-[#657C52]">
                            {row.district}, {row.state}
                          </div>
                        </td>
                        <td className="px-4 py-3 text-[#657C52]">
                          {formatMandiAmount(row.minPrice, row.priceUnit)}
                        </td>
                        <td className="px-4 py-3 text-[#657C52]">
                          {formatMandiAmount(row.maxPrice, row.priceUnit)}
                        </td>
                        <td className="px-4 py-3 font-bold text-[#164E4A]">
                          {formatMandiAmount(row.modalPrice, row.priceUnit)}
                          <span className="block text-[11px] font-normal text-[#657C52]">
                            {unitSuffix(row.priceUnit, t)}
                          </span>
                        </td>
                        <td className="px-4 py-3 text-xs text-[#657C52]">
                          <div>
                            {row.arrivalDate ? formatDate(row.arrivalDate) : row.rawArrivalDate || '-'}
                          </div>
                          <div>{row.source || meta.source}</div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          </div>

          {/* Mobile Responsive Cards */}
          <div className="space-y-3 md:hidden">
            {records.map((row, idx) => {
              const key = rowKey(row, idx);
              return (
                <div key={`${key}-mobile`} className="kn-card p-4 space-y-2.5">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <h3 className="text-base font-bold text-[#164E4A]">{row.commodity}</h3>
                      <p className="text-xs text-[#657C52]">
                        {[row.variety, row.grade].filter(Boolean).join(' · ') || row.market}
                      </p>
                    </div>
                    <label className="inline-flex items-center gap-1.5 text-xs font-semibold text-[#164E4A]">
                      <input
                        type="checkbox"
                        checked={Boolean(selectedMandis[key])}
                        onChange={() => toggleMandiSelection(key)}
                        className="h-4 w-4 accent-[#164E4A]"
                      />
                      {t('mandi.colCompare')}
                    </label>
                  </div>
                  <p className="text-xs font-semibold text-[#373B32]">
                    {row.market} · {row.district}, {row.state}
                  </p>
                  <div className="grid grid-cols-3 gap-2 rounded-xl bg-[#FAF4E8] border border-[#D8C39A] p-2.5 text-center">
                    <div>
                      <p className="text-[11px] text-[#657C52]">{t('mandi.colMin')}</p>
                      <p className="text-xs font-bold text-[#373B32]">
                        {formatMandiAmount(row.minPrice, row.priceUnit)}
                      </p>
                    </div>
                    <div>
                      <p className="text-[11px] text-[#657C52]">{t('mandi.colModal')}</p>
                      <p className="text-xs font-extrabold text-[#164E4A]">
                        {formatMandiAmount(row.modalPrice, row.priceUnit)}
                      </p>
                    </div>
                    <div>
                      <p className="text-[11px] text-[#657C52]">{t('mandi.colMax')}</p>
                      <p className="text-xs font-bold text-[#373B32]">
                        {formatMandiAmount(row.maxPrice, row.priceUnit)}
                      </p>
                    </div>
                  </div>
                  <div className="flex items-center justify-between text-[11px] text-[#657C52]">
                    <span>{unitSuffix(row.priceUnit, t)}</span>
                    <span>
                      {row.arrivalDate ? formatDate(row.arrivalDate) : row.rawArrivalDate || '-'} ·{' '}
                      {row.source || meta.source}
                    </span>
                  </div>
                </div>
              );
            })}
          </div>

          <PaginationBar
            page={pageInfo.page}
            totalPages={pageInfo.totalPages}
            totalElements={pageInfo.totalElements}
            onPageChange={(nextPage) => loadPrices(appliedFilters, nextPage)}
          />
        </div>
      )}
    </div>
  );
}
