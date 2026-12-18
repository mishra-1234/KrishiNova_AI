import { useCallback, useEffect, useState } from 'react';
import { Droplets, Info, CheckCircle2, AlertCircle, RefreshCw } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import LoadingSpinner from '../../components/LoadingSpinner';
import PaginationBar from '../../components/PaginationBar';
import ServiceUnavailableCard from '../../components/ServiceUnavailableCard';
import StatusAlert from '../../components/StatusAlert';
import EmptyState from '../../components/EmptyState';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { farmService } from '../../services/farmService';
import { advisoryService } from '../../services/advisoryService';
import { IRRIGATION_TYPES, SOIL_TYPES } from '../../utils/constants';
import {
  extractApiError,
  formatDateTime,
  formatEnumLabel,
  formatNumber,
  isServiceUnavailableError,
} from '../../utils/formatters';

const INITIAL_FORM = {
  farmId: '',
  cropName: 'Rice',
  soilType: 'ALLUVIAL',
  soilMoisture: '32',
  temperature: '30',
  humidity: '65',
  rainfall: '12',
  cultivatedArea: '2.0',
  irrigationType: 'DRIP',
};

export default function IrrigationAdvisorPage() {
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
      const [farmsRes, histRes] = await Promise.all([
        farmService.getAll(),
        advisoryService.getIrrigationHistory(page, 10),
      ]);
      const farmList = farmsRes?.data || [];
      const histPage = histRes?.data;
      setFarms(farmList);
      setHistory(histPage?.content || []);
      setPageInfo({
        page: histPage?.page ?? 0,
        totalPages: histPage?.totalPages ?? 0,
        totalElements: histPage?.totalElements ?? 0,
      });
      setError('');
      if (farmList[0]) {
        setForm((prev) => ({
          ...prev,
          farmId: prev.farmId || String(farmList[0].id),
          soilType: prev.farmId ? prev.soilType : farmList[0].soilType || prev.soilType,
          irrigationType: prev.farmId ? prev.irrigationType : farmList[0].irrigationType || prev.irrigationType,
          cultivatedArea: prev.farmId ? prev.cultivatedArea : String(farmList[0].landArea),
        }));
      }
    } catch (err) {
      setError(extractApiError(err, t('irrigation.errors.load')));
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

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    setProviderUnavailable('');
    try {
      const payload = {
        farmId: form.farmId ? Number(form.farmId) : null,
        cropName: form.cropName.trim(),
        soilType: form.soilType,
        soilMoisture: Number(form.soilMoisture),
        temperature: Number(form.temperature),
        humidity: Number(form.humidity),
        rainfall: Number(form.rainfall),
        cultivatedArea: Number(form.cultivatedArea),
        irrigationType: form.irrigationType,
      };
      const res = await advisoryService.recommendIrrigation(payload);
      setResult(res?.data || null);
      await loadData(0);
    } catch (err) {
      if (isServiceUnavailableError(err)) {
        setProviderUnavailable(extractApiError(err));
      } else {
        setError(extractApiError(err, t('irrigation.errors.submit')));
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.sprinklerIrrigation}
        badge={t('irrigation.badge')}
        title={t('irrigation.title')}
        subtitle={t('irrigation.subtitle')}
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
          title={t('irrigation.unavailableTitle')}
          message={providerUnavailable}
        />
      )}

      {loading ? (
        <LoadingSpinner label={t('irrigation.loading')} />
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          <form onSubmit={handleSubmit} className="lg:col-span-5 kn-card p-6 space-y-4 self-start">
            <h2 className="text-base font-bold text-[#164E4A] flex items-center gap-2">
              <Droplets className="h-4 w-4 text-[#C47752]" />
              {t('irrigation.formTitle')}
            </h2>

            <div>
              <label className="block text-sm font-medium text-[#164E4A] mb-1">{t('irrigation.farmOptional')}</label>
              <select
                className="kn-input"
                value={form.farmId}
                onChange={(e) => {
                  const selected = farms.find((f) => String(f.id) === e.target.value);
                  setForm({
                    ...form,
                    farmId: e.target.value,
                    soilType: selected?.soilType || form.soilType,
                    irrigationType: selected?.irrigationType || form.irrigationType,
                    cultivatedArea: selected?.landArea ? String(selected.landArea) : form.cultivatedArea,
                  });
                }}
              >
                <option value="">{t('irrigation.generalPlot')}</option>
                {farms.map((farm) => (
                  <option key={farm.id} value={farm.id}>
                    {farm.farmName} ({farm.district})
                  </option>
                ))}
              </select>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('irrigation.cropName')}</label>
                <input
                  type="text"
                  required
                  className="kn-input"
                  value={form.cropName}
                  onChange={(e) => setForm({ ...form, cropName: e.target.value })}
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('irrigation.areaAcres')}</label>
                <input
                  type="number"
                  step="0.01"
                  min="0.01"
                  required
                  className="kn-input"
                  value={form.cultivatedArea}
                  onChange={(e) => setForm({ ...form, cultivatedArea: e.target.value })}
                />
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('irrigation.soilType')}</label>
                <select
                  className="kn-input"
                  value={form.soilType}
                  onChange={(e) => setForm({ ...form, soilType: e.target.value })}
                >
                  {SOIL_TYPES.map((type) => (
                    <option key={type} value={type}>
                      {formatEnumLabel(type)}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('irrigation.irrigationMethod')}</label>
                <select
                  className="kn-input"
                  value={form.irrigationType}
                  onChange={(e) => setForm({ ...form, irrigationType: e.target.value })}
                >
                  {IRRIGATION_TYPES.map((type) => (
                    <option key={type} value={type}>
                      {formatEnumLabel(type)}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('irrigation.soilMoisture')}</label>
                <input
                  type="number"
                  step="0.1"
                  min="0"
                  max="100"
                  required
                  className="kn-input"
                  value={form.soilMoisture}
                  onChange={(e) => setForm({ ...form, soilMoisture: e.target.value })}
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('irrigation.recentRainfall')}</label>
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

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('irrigation.temperature')}</label>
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
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('irrigation.humidity')}</label>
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
            </div>

            <button type="submit" disabled={submitting} className="kn-btn-primary w-full">
              <Droplets className="h-4 w-4" />
              {submitting ? t('irrigation.submitting') : t('irrigation.submit')}
            </button>
          </form>

          <div className="lg:col-span-7 space-y-6">
            {result ? (
              <div className="kn-card p-6 space-y-4">
                <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#D8C39A] pb-4">
                  <div>
                    <p className="text-xs font-bold uppercase text-[#C47752]">
                      {t('irrigation.cropSoilMeta', {
                        crop: result.cropName,
                        soil: formatEnumLabel(result.soilType),
                      })}
                    </p>
                    <h2 className="text-xl font-extrabold text-[#164E4A] mt-1">
                      {t('irrigation.litersPerAcre', { amount: formatNumber(result.suggestedWaterLitersPerAcre) })}
                    </h2>
                    <p className="text-xs text-[#657C52] mt-1">
                      {t('irrigation.frequencyMeta', {
                        days: formatNumber(result.irrigationFrequencyDays),
                        method: formatEnumLabel(result.irrigationType),
                      })}
                    </p>
                  </div>
                  <span
                    className={`rounded-full px-3 py-1 text-xs font-bold inline-flex items-center gap-1.5 ${
                      result.irrigationNeededNow
                        ? 'bg-[#C47752] text-[#FAF4E8]'
                        : 'bg-[#164E4A] text-[#E8DCC4]'
                    }`}
                  >
                    {result.irrigationNeededNow ? (
                      <>
                        <AlertCircle className="h-3.5 w-3.5" />
                        {t('irrigation.irrigateSoon')}
                      </>
                    ) : (
                      <>
                        <CheckCircle2 className="h-3.5 w-3.5" />
                        {t('irrigation.moistureAdequate')}
                      </>
                    )}
                  </span>
                </div>

                {result.explanation && (
                  <p className="text-sm text-[#164E4A]">{result.explanation}</p>
                )}

                {result.limitations && (
                  <div className="rounded-xl border border-amber-200 bg-amber-50/70 px-4 py-3 text-xs text-amber-800 flex items-start gap-2">
                    <Info className="h-4 w-4 shrink-0 mt-0.5" />
                    <span>{result.limitations}</span>
                  </div>
                )}
              </div>
            ) : (
              <EmptyState
                icon={Droplets}
                image={AGRI_MEDIA.ricePaddy}
                title={t('irrigation.emptyTitle')}
                description={t('irrigation.emptyDesc')}
              />
            )}

            <div className="kn-card p-6 space-y-4">
              <h3 className="text-base font-bold text-[#164E4A]">{t('irrigation.historyTitle')}</h3>
              {history.length === 0 ? (
                <p className="text-sm text-[#657C52]">{t('irrigation.noHistory')}</p>
              ) : (
                <div className="space-y-3">
                  <div className="space-y-2.5">
                    {history.map((item) => (
                      <button
                        key={item.id}
                        type="button"
                        onClick={() => setResult(item)}
                        className="w-full text-left rounded-xl border border-[#D8C39A] hover:border-[#164E4A]/40 p-3.5 flex items-center justify-between gap-3 cursor-pointer"
                      >
                        <div>
                          <p className="text-sm font-bold text-[#164E4A]">
                            {t('irrigation.historyItemMeta', {
                              crop: item.cropName,
                              amount: formatNumber(item.suggestedWaterLitersPerAcre),
                              days: formatNumber(item.irrigationFrequencyDays),
                            })}
                          </p>
                          <p className="text-xs text-[#657C52]">{formatDateTime(item.createdAt)}</p>
                        </div>
                        <span className="text-xs font-bold text-[#C47752]">{t('common.view')}</span>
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
