import { useCallback, useEffect, useState } from 'react';
import { Sparkles, Sprout, Droplets, AlertTriangle, Info, RefreshCw } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import LoadingSpinner from '../../components/LoadingSpinner';
import PaginationBar from '../../components/PaginationBar';
import ServiceUnavailableCard from '../../components/ServiceUnavailableCard';
import StatusAlert from '../../components/StatusAlert';
import EmptyState from '../../components/EmptyState';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { AnimatedProgressBar } from '../../components/MotionPrimitives';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { farmService } from '../../services/farmService';
import { advisoryService } from '../../services/advisoryService';
import { SEASONS } from '../../utils/constants';
import {
  extractApiError,
  formatDateTime,
  formatEnumLabel,
  formatNumber,
  isServiceUnavailableError,
} from '../../utils/formatters';

const INITIAL_FORM = {
  farmId: '',
  soilPh: '6.5',
  nitrogen: '80',
  phosphorus: '45',
  potassium: '40',
  temperature: '28',
  humidity: '72',
  rainfall: '180',
  season: 'KHARIF',
  irrigationAvailable: true,
};

export default function CropRecommendationPage() {
  const { t } = useTranslation();
  const [farms, setFarms] = useState([]);
  const [history, setHistory] = useState([]);
  const [pageInfo, setPageInfo] = useState({ page: 0, totalPages: 0, totalElements: 0 });
  const [result, setResult] = useState(null);
  const [providerUnavailable, setProviderUnavailable] = useState('');
  const [form, setForm] = useState(INITIAL_FORM);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const loadData = useCallback(async (page = 0) => {
    try {
      const [farmsRes, recRes] = await Promise.all([
        farmService.getAll(),
        advisoryService.getRecommendations(page, 10),
      ]);
      setError('');
      const farmList = farmsRes?.data || [];
      const recPage = recRes?.data;
      setFarms(farmList);
      setHistory(recPage?.content || []);
      setPageInfo({
        page: recPage?.page ?? 0,
        totalPages: recPage?.totalPages ?? 0,
        totalElements: recPage?.totalElements ?? 0,
      });
      if (farmList.length > 0) {
        setForm((prev) => ({
          ...prev,
          farmId: prev.farmId || String(farmList[0].id),
        }));
      }
    } catch (err) {
      setError(extractApiError(err, t('recommendations.errors.load')));
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) loadData(0);
    });
    return () => {
      active = false;
    };
  }, [loadData]);

  const handleInspect = async (id) => {
    setError('');
    try {
      const res = await advisoryService.getRecommendationById(id);
      setResult(res?.data || null);
    } catch (err) {
      setError(extractApiError(err, t('recommendations.errors.detail')));
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    setProviderUnavailable('');
    try {
      const payload = {
        farmId: form.farmId ? Number(form.farmId) : null,
        soilPh: Number(form.soilPh),
        nitrogen: Number(form.nitrogen),
        phosphorus: Number(form.phosphorus),
        potassium: Number(form.potassium),
        temperature: Number(form.temperature),
        humidity: Number(form.humidity),
        rainfall: Number(form.rainfall),
        season: form.season,
        irrigationAvailable: Boolean(form.irrigationAvailable),
      };
      const res = await advisoryService.recommendCrop(payload);
      setResult(res?.data || null);
      await loadData(0);
    } catch (err) {
      if (isServiceUnavailableError(err)) {
        setProviderUnavailable(extractApiError(err));
      } else {
        setError(extractApiError(err, t('recommendations.errors.submit')));
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.mustardField}
        badge={t('recommendations.badge')}
        title={t('recommendations.title')}
        subtitle={t('recommendations.subtitle')}
      />

      {error && (
        <div className="space-y-2">
          <StatusAlert type="error" message={error} onClose={() => setError('')} />
          <button type="button" onClick={() => { setLoading(true); loadData(pageInfo.page); }} className="kn-btn-secondary text-xs py-1.5">
            <RefreshCw className="h-3.5 w-3.5" />
            {t('common.retry')}
          </button>
        </div>
      )}
      {providerUnavailable && (
        <ServiceUnavailableCard
          title={t('recommendations.unavailableTitle')}
          message={providerUnavailable}
          hint={t('recommendations.unavailableHint')}
        />
      )}

      {loading ? (
        <LoadingSpinner label={t('recommendations.loading')} />
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          {/* Input Form */}
          <form onSubmit={handleSubmit} className="lg:col-span-5 kn-card p-6 space-y-4 self-start">
            <h2 className="text-base font-bold text-[#164E4A] flex items-center gap-2">
              <Sparkles className="h-4 w-4 text-[#C47752]" />
              {t('recommendations.formTitle')}
            </h2>

            <div>
              <label className="block text-sm font-medium text-[#164E4A] mb-1">{t('recommendations.farmOptional')}</label>
              <select
                className="kn-input"
                value={form.farmId}
                onChange={(e) => setForm({ ...form, farmId: e.target.value })}
              >
                <option value="">{t('recommendations.notLinkedFarm')}</option>
                {farms.map((farm) => (
                  <option key={farm.id} value={farm.id}>
                    {farm.farmName} ({farm.district})
                  </option>
                ))}
              </select>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('recommendations.season')}</label>
                <select
                  className="kn-input"
                  value={form.season}
                  onChange={(e) => setForm({ ...form, season: e.target.value })}
                >
                  {SEASONS.map((s) => (
                    <option key={s} value={s}>
                      {formatEnumLabel(s)}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('recommendations.soilPh')}</label>
                <input
                  type="number"
                  step="0.1"
                  min="3"
                  max="10"
                  required
                  className="kn-input"
                  value={form.soilPh}
                  onChange={(e) => setForm({ ...form, soilPh: e.target.value })}
                />
              </div>
            </div>

            <div className="grid grid-cols-3 gap-3">
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('recommendations.nitrogen')}</label>
                <input
                  type="number"
                  step="0.1"
                  min="0"
                  required
                  className="kn-input"
                  value={form.nitrogen}
                  onChange={(e) => setForm({ ...form, nitrogen: e.target.value })}
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('recommendations.phosphorus')}</label>
                <input
                  type="number"
                  step="0.1"
                  min="0"
                  required
                  className="kn-input"
                  value={form.phosphorus}
                  onChange={(e) => setForm({ ...form, phosphorus: e.target.value })}
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('recommendations.potassium')}</label>
                <input
                  type="number"
                  step="0.1"
                  min="0"
                  required
                  className="kn-input"
                  value={form.potassium}
                  onChange={(e) => setForm({ ...form, potassium: e.target.value })}
                />
              </div>
            </div>

            <div className="grid grid-cols-3 gap-3">
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('recommendations.temperature')}</label>
                <input
                  type="number"
                  step="0.1"
                  required
                  className="kn-input"
                  value={form.temperature}
                  onChange={(e) => setForm({ ...form, temperature: e.target.value })}
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('recommendations.humidity')}</label>
                <input
                  type="number"
                  step="0.1"
                  min="0"
                  max="100"
                  required
                  className="kn-input"
                  value={form.humidity}
                  onChange={(e) => setForm({ ...form, humidity: e.target.value })}
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('recommendations.rainfall')}</label>
                <input
                  type="number"
                  step="0.1"
                  min="0"
                  required
                  className="kn-input"
                  value={form.rainfall}
                  onChange={(e) => setForm({ ...form, rainfall: e.target.value })}
                />
              </div>
            </div>

            <label className="flex items-center gap-2 text-sm text-[#164E4A] pt-1 cursor-pointer">
              <input
                type="checkbox"
                checked={form.irrigationAvailable}
                onChange={(e) => setForm({ ...form, irrigationAvailable: e.target.checked })}
                className="h-4 w-4 rounded accent-[#164E4A]"
              />
              {t('recommendations.irrigationAvailable')}
            </label>

            <button type="submit" disabled={submitting} className="kn-btn-primary w-full">
              <Sparkles className="h-4 w-4" />
              {submitting ? t('recommendations.submitting') : t('recommendations.submit')}
            </button>
          </form>

          {/* Latest Recommendation Output */}
          <div className="lg:col-span-7 space-y-6">
            {result ? (
              <div className="kn-card p-6 space-y-4">
                <div className="flex flex-wrap items-center justify-between gap-2 border-b border-[#D8C39A] pb-3">
                  <div>
                    <h2 className="text-base font-bold text-[#164E4A]">{t('recommendations.resultsTitle')}</h2>
                    <p className="text-xs text-[#657C52]">
                      {t('recommendations.engineLine')}{' '}
                      <span className="font-semibold text-[#164E4A]">{result.source || t('dashboard.ruleBasedEngine')}</span>
                      {' · '}
                      {t('recommendations.aiServiceLine')}{' '}
                      {result.aiProviderConnected ? t('recommendations.connected') : t('recommendations.fallback')}
                    </p>
                  </div>
                  <span className="rounded-full bg-[#164E4A] px-3 py-1 text-xs font-semibold text-[#E8DCC4]">
                    {t('recommendations.cropsMatched', { count: formatNumber(result.recommendedCrops?.length || 0) })}
                  </span>
                </div>

                {result.notice && (
                  <div className="rounded-xl border border-[#C47752] bg-[#C47752]/20 px-3.5 py-2.5 text-xs text-[#373B32] flex items-start gap-2">
                    <Info className="h-4 w-4 shrink-0 mt-0.5" />
                    <span>{result.notice}</span>
                  </div>
                )}

                <div className="space-y-3">
                  {(result.recommendedCrops || []).map((crop, idx) => (
                    <div key={`${crop.cropName}-${idx}`} className="rounded-xl border border-[#D8C39A] p-4 bg-[#FAF4E8]">
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <div className="flex items-center gap-2">
                          <Sprout className="h-5 w-5 text-[#164E4A]" />
                          <h3 className="font-bold text-[#164E4A]">{crop.cropName}</h3>
                        </div>
                        <span className="rounded-full bg-[#C47752] px-2.5 py-0.5 text-xs font-bold text-[#FAF4E8]">
                          {t('recommendations.suitability', { score: formatNumber(crop.suitabilityScore) })}
                        </span>
                      </div>
                      <AnimatedProgressBar percent={crop.suitabilityScore} className="mt-2.5" />

                      <div className="mt-2.5 flex flex-wrap gap-4 text-xs text-[#657C52]">
                        <span>
                          {t('recommendations.durationLine', {
                            days: crop.expectedGrowingDurationDays ? formatNumber(crop.expectedGrowingDurationDays) : '-',
                          })}
                        </span>
                        <span className="flex items-center gap-1">
                          <Droplets className="h-3.5 w-3.5 text-[#164E4A]" />
                          {t('recommendations.waterLine', { water: crop.requiredWater || '-' })}
                        </span>
                        <span>
                          {t('recommendations.seasonLine', {
                            season: formatEnumLabel(crop.suitableSeason) || crop.suitableSeason || '-',
                          })}
                        </span>
                      </div>

                      {crop.explanation && (
                        <p className="mt-2 text-sm text-[#373B32]">{crop.explanation}</p>
                      )}
                      {crop.precautions && (
                        <p className="mt-2 text-xs text-[#C47752] flex items-start gap-1.5 font-medium">
                          <AlertTriangle className="h-3.5 w-3.5 shrink-0 mt-0.5" />
                          <span>{crop.precautions}</span>
                        </p>
                      )}
                    </div>
                  ))}
                </div>
              </div>
            ) : (
              <EmptyState
                icon={Sparkles}
                image={AGRI_MEDIA.maizeFarmland}
                title={t('recommendations.emptyTitle')}
                description={t('recommendations.emptyDesc')}
              />
            )}

            {/* Past Recommendations */}
            <div className="kn-card p-6">
              <h3 className="text-base font-semibold text-[#164E4A] mb-3">{t('recommendations.historyTitle')}</h3>
              {history.length === 0 ? (
                <p className="text-sm text-[#657C52]">{t('recommendations.noHistory')}</p>
              ) : (
                <div className="space-y-3">
                  <div className="space-y-2.5">
                    {history.map((item) => (
                      <button
                        key={item.id}
                        type="button"
                        onClick={() => handleInspect(item.id)}
                        className="w-full text-left rounded-xl border border-[#D8C39A] hover:border-[#164E4A]/40 hover:bg-[#D8C39A]/30 p-3.5 transition-colors flex flex-wrap items-center justify-between gap-2 cursor-pointer"
                      >
                        <div>
                          <p className="text-sm font-medium text-[#164E4A]">
                            {(item.recommendedCrops || []).map((c) => c.cropName).slice(0, 3).join(', ') ||
                              t('recommendations.fallbackItemTitle', { id: item.id })}
                          </p>
                          <p className="text-xs text-[#657C52]">
                            {t('common.source')}: {item.source} · {formatDateTime(item.createdAt)}
                          </p>
                        </div>
                        <span className="text-xs font-bold text-[#164E4A]">{t('common.viewDetails')}</span>
                      </button>
                    ))}
                  </div>
                  <PaginationBar
                    page={pageInfo.page}
                    totalPages={pageInfo.totalPages}
                    totalElements={pageInfo.totalElements}
                    onPageChange={(nextPage) => {
                      setLoading(true);
                      loadData(nextPage);
                    }}
                  />
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
