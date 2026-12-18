import { useCallback, useEffect, useState } from 'react';
import { LineChart, TrendingUp, Info, CheckCircle2, RefreshCw } from 'lucide-react';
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
import { cropService } from '../../services/cropService';
import { advisoryService } from '../../services/advisoryService';
import { IRRIGATION_TYPES } from '../../utils/constants';
import {
  extractApiError,
  formatDate,
  formatDateTime,
  formatEnumLabel,
  formatNumber,
  isServiceUnavailableError,
} from '../../utils/formatters';

const TODAY = new Date().toISOString().slice(0, 10);

const INITIAL_FORM = {
  farmId: '',
  cropId: '',
  cultivatedArea: '2.5',
  soilPh: '6.5',
  nitrogen: '85',
  phosphorus: '42',
  potassium: '45',
  rainfall: '190',
  temperature: '27',
  irrigationType: 'CANAL',
  fertilizerUsageKgPerAcre: '60',
  sowingDate: TODAY,
};

export default function YieldPredictionPage() {
  const { t } = useTranslation();
  const [farms, setFarms] = useState([]);
  const [crops, setCrops] = useState([]);
  const [cycles, setCycles] = useState([]);
  const [selectedCycleId, setSelectedCycleId] = useState('');
  const [history, setHistory] = useState([]);
  const [pageInfo, setPageInfo] = useState({ page: 0, totalPages: 0, totalElements: 0 });
  const [prediction, setPrediction] = useState(null);
  const [providerUnavailable, setProviderUnavailable] = useState('');
  const [form, setForm] = useState(INITIAL_FORM);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const loadData = useCallback(async (page = 0) => {
    try {
      const [farmsRes, cropsRes, cyclesRes, yieldRes] = await Promise.all([
        farmService.getAll(),
        cropService.getCrops({ page: 0, size: 100 }),
        cropService.getCropCycles(0, 50),
        advisoryService.getYieldHistory(page, 10),
      ]);
      setError('');
      const farmList = farmsRes?.data || [];
      const cropList = cropsRes?.data?.content || [];
      const yieldPage = yieldRes?.data;
      setFarms(farmList);
      setCrops(cropList);
      setCycles(cyclesRes?.data?.content || []);
      setHistory(yieldPage?.content || []);
      setPageInfo({
        page: yieldPage?.page ?? 0,
        totalPages: yieldPage?.totalPages ?? 0,
        totalElements: yieldPage?.totalElements ?? 0,
      });
      setForm((prev) => ({
        ...prev,
        farmId: prev.farmId || (farmList[0] ? String(farmList[0].id) : ''),
        cropId: prev.cropId || (cropList[0] ? String(cropList[0].id) : ''),
        irrigationType: prev.farmId
          ? prev.irrigationType
          : farmList[0]?.irrigationType || prev.irrigationType,
        cultivatedArea: prev.farmId
          ? prev.cultivatedArea
          : farmList[0]?.landArea
            ? String(farmList[0].landArea)
            : prev.cultivatedArea,
      }));
    } catch (err) {
      setError(extractApiError(err, t('yield.errors.load')));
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

  const handleCycleChange = (cycleId) => {
    setSelectedCycleId(cycleId);
    const cy = cycles.find((c) => String(c.id) === cycleId);
    if (!cy) return;
    const matchedFarm = farms.find((f) => String(f.id) === String(cy.farmId));
    setForm((prev) => ({
      ...prev,
      farmId: String(cy.farmId),
      cropId: String(cy.cropId),
      cultivatedArea: cy.cultivatedArea ? String(cy.cultivatedArea) : prev.cultivatedArea,
      sowingDate: cy.sowingDate || prev.sowingDate,
      irrigationType: matchedFarm?.irrigationType || prev.irrigationType,
    }));
  };

  const handleInspect = async (id) => {
    setError('');
    try {
      const res = await advisoryService.getYieldById(id);
      setPrediction(res?.data || null);
    } catch (err) {
      setError(extractApiError(err, t('yield.errors.detail')));
    }
  };

  const handleFarmChange = (farmId) => {
    const selected = farms.find((f) => String(f.id) === farmId);
    setForm((prev) => ({
      ...prev,
      farmId,
      cultivatedArea: selected?.landArea ? String(selected.landArea) : prev.cultivatedArea,
      irrigationType: selected?.irrigationType || prev.irrigationType,
    }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!form.farmId || !form.cropId || !form.sowingDate) {
      setError(t('yield.errors.missingInputs'));
      return;
    }
    setSubmitting(true);
    setError('');
    setProviderUnavailable('');
    try {
      const payload = {
        farmId: Number(form.farmId),
        cropId: Number(form.cropId),
        cultivatedArea: Number(form.cultivatedArea),
        soilPh: Number(form.soilPh),
        nitrogen: Number(form.nitrogen),
        phosphorus: Number(form.phosphorus),
        potassium: Number(form.potassium),
        rainfall: Number(form.rainfall),
        temperature: Number(form.temperature),
        irrigationType: form.irrigationType,
        fertilizerUsageKgPerAcre: form.fertilizerUsageKgPerAcre
          ? Number(form.fertilizerUsageKgPerAcre)
          : null,
        sowingDate: form.sowingDate,
      };
      const res = await advisoryService.predictYield(payload);
      setPrediction(res?.data || null);
      await loadData(0);
    } catch (err) {
      if (isServiceUnavailableError(err)) {
        setProviderUnavailable(extractApiError(err));
      } else {
        setError(extractApiError(err, t('yield.errors.submit')));
      }
    } finally {
      setSubmitting(false);
    }
  };

  const maxYield = history.reduce((m, item) => Math.max(m, Number(item.estimatedYield) || 0), 0);

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.unsplashWheatEars}
        fallbackImage={AGRI_MEDIA.wheatHarvest}
        badge={t('yield.badge')}
        title={t('yield.title')}
        subtitle={t('yield.subtitle')}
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
          title={t('yield.unavailableTitle')}
          message={providerUnavailable}
          hint={t('yield.unavailableHint')}
        />
      )}

      {loading ? (
        <LoadingSpinner label={t('yield.loading')} />
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          <form onSubmit={handleSubmit} className="lg:col-span-5 kn-card p-6 space-y-4 self-start">
            <h2 className="text-base font-bold text-[#164E4A] flex items-center gap-2">
              <LineChart className="h-4 w-4 text-[#C47752]" />
              {t('yield.formTitle')}
            </h2>

            {cycles.length > 0 && (
              <div>
                <label className="block text-xs font-semibold text-[#657C52] mb-1">
                  {t('yield.cycleAutofill')}
                </label>
                <select
                  className="kn-input"
                  value={selectedCycleId}
                  onChange={(e) => handleCycleChange(e.target.value)}
                >
                  <option value="">{t('yield.manualEntry')}</option>
                  {cycles.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.cropName} — {c.farmName} ({c.sowingDate})
                    </option>
                  ))}
                </select>
              </div>
            )}

            <div>
              <label className="block text-sm font-medium text-[#164E4A] mb-1">{t('yield.farm')}</label>
              <select
                className="kn-input"
                required
                value={form.farmId}
                onChange={(e) => handleFarmChange(e.target.value)}
              >
                <option value="">{t('yield.selectFarm')}</option>
                {farms.map((farm) => (
                  <option key={farm.id} value={farm.id}>
                    {farm.farmName} ({formatNumber(farm.landArea)} {formatEnumLabel(farm.landUnit)})
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-sm font-medium text-[#164E4A] mb-1">{t('yield.crop')}</label>
              <select
                className="kn-input"
                required
                value={form.cropId}
                onChange={(e) => setForm({ ...form, cropId: e.target.value })}
              >
                <option value="">{t('yield.selectCrop')}</option>
                {crops.map((crop) => (
                  <option key={crop.id} value={crop.id}>
                    {crop.name} ({formatEnumLabel(crop.growingSeason)})
                  </option>
                ))}
              </select>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('yield.cultivatedArea')}</label>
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
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('yield.irrigationType')}</label>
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
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('yield.soilPh')}</label>
                <input
                  type="number"
                  step="0.1"
                  required
                  className="kn-input"
                  value={form.soilPh}
                  onChange={(e) => setForm({ ...form, soilPh: e.target.value })}
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('yield.fertilizerUsage')}</label>
                <input
                  type="number"
                  step="0.1"
                  min="0"
                  className="kn-input"
                  value={form.fertilizerUsageKgPerAcre}
                  onChange={(e) => setForm({ ...form, fertilizerUsageKgPerAcre: e.target.value })}
                />
              </div>
            </div>

            <div className="grid grid-cols-3 gap-3">
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('yield.nitrogen')}</label>
                <input
                  type="number"
                  step="0.1"
                  required
                  className="kn-input"
                  value={form.nitrogen}
                  onChange={(e) => setForm({ ...form, nitrogen: e.target.value })}
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('yield.phosphorus')}</label>
                <input
                  type="number"
                  step="0.1"
                  required
                  className="kn-input"
                  value={form.phosphorus}
                  onChange={(e) => setForm({ ...form, phosphorus: e.target.value })}
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('yield.potassium')}</label>
                <input
                  type="number"
                  step="0.1"
                  required
                  className="kn-input"
                  value={form.potassium}
                  onChange={(e) => setForm({ ...form, potassium: e.target.value })}
                />
              </div>
            </div>

            <div className="grid grid-cols-3 gap-3">
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('yield.rainfall')}</label>
                <input
                  type="number"
                  step="0.1"
                  required
                  className="kn-input"
                  value={form.rainfall}
                  onChange={(e) => setForm({ ...form, rainfall: e.target.value })}
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('yield.temperature')}</label>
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
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('yield.sowingDate')}</label>
                <input
                  type="date"
                  required
                  className="kn-input"
                  value={form.sowingDate}
                  onChange={(e) => setForm({ ...form, sowingDate: e.target.value })}
                />
              </div>
            </div>

            <button type="submit" disabled={submitting} className="kn-btn-primary w-full">
              <TrendingUp className="h-4 w-4" />
              {submitting ? t('yield.submitting') : t('yield.submit')}
            </button>
          </form>

          <div className="lg:col-span-7 space-y-6">
            {prediction ? (
              <div className="kn-card p-6 space-y-4">
                <div className="flex flex-wrap items-start justify-between gap-3 border-b border-[#D8C39A] pb-4">
                  <div>
                    <p className="text-xs font-bold uppercase tracking-wide text-[#C47752]">
                      {prediction.cropName}
                    </p>
                    <h2 className="text-2xl font-extrabold text-[#164E4A] mt-1">
                      {formatNumber(prediction.estimatedYield)} {prediction.yieldUnit}
                    </h2>
                    <p className="text-xs text-[#657C52] mt-1">
                      {t('yield.areaIrrigationMeta', {
                        area: formatNumber(prediction.cultivatedArea),
                        irrigation: formatEnumLabel(prediction.irrigationType),
                      })}
                      {prediction.sowingDate
                        ? t('yield.sownMeta', { date: formatDate(prediction.sowingDate) })
                        : ''}
                    </p>
                  </div>
                  <div className="text-right">
                    <span className="inline-block rounded-full bg-[#164E4A] px-3 py-1 text-xs font-semibold text-[#E8DCC4]">
                      {prediction.source || t('dashboard.baselineEstimator')}
                    </span>
                    <p className="text-xs text-[#657C52] mt-1">
                      {t('yield.confidenceValue', {
                        value:
                          prediction.predictionConfidence != null
                            ? `${formatNumber(prediction.predictionConfidence)}%`
                            : t('yield.confidenceNa'),
                      })}
                    </p>
                  </div>
                </div>

                {prediction.limitations && (
                  <div className="rounded-xl border border-[#C47752] bg-[#C47752]/20 px-3.5 py-2.5 text-xs text-[#373B32] flex items-start gap-2">
                    <Info className="h-4 w-4 shrink-0 mt-0.5" />
                    <span>{prediction.limitations}</span>
                  </div>
                )}

                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                  <div className="rounded-xl bg-[#E1D2B1] p-4">
                    <h3 className="text-sm font-semibold text-[#164E4A] mb-2">{t('yield.factorsTitle')}</h3>
                    <ul className="space-y-1.5 text-xs text-[#657C52]">
                      {(prediction.influencingFactors || []).map((factor, i) => (
                        <li key={i} className="flex items-start gap-1.5">
                          <span className="h-1.5 w-1.5 rounded-full bg-[#164E4A] mt-1.5 shrink-0" />
                          <span>{factor}</span>
                        </li>
                      ))}
                    </ul>
                  </div>

                  <div className="rounded-xl bg-[#D8C39A]/50 p-4">
                    <h3 className="text-sm font-semibold text-[#164E4A] mb-2">{t('yield.suggestionsTitle')}</h3>
                    <ul className="space-y-1.5 text-xs text-[#164E4A]">
                      {(prediction.improvementSuggestions || []).map((tip, i) => (
                        <li key={i} className="flex items-start gap-1.5">
                          <CheckCircle2 className="h-3.5 w-3.5 text-[#164E4A] mt-0.5 shrink-0" />
                          <span>{tip}</span>
                        </li>
                      ))}
                    </ul>
                  </div>
                </div>
              </div>
            ) : (
              <EmptyState
                icon={LineChart}
                image={AGRI_MEDIA.wheatHarvest}
                title={t('yield.emptyTitle')}
                description={t('yield.emptyDesc')}
              />
            )}

            <div className="kn-card p-6 space-y-4">
              <h3 className="text-base font-bold text-[#164E4A]">{t('yield.historyTitle')}</h3>
              {history.length === 0 ? (
                <p className="text-sm text-[#657C52]">{t('yield.noHistory')}</p>
              ) : (
                <div className="space-y-4">
                  <div className="space-y-2.5">
                    {history.map((item) => {
                      const pct = maxYield > 0 ? Math.round(((Number(item.estimatedYield) || 0) / maxYield) * 100) : 0;
                      return (
                        <button
                          key={item.id}
                          type="button"
                          onClick={() => handleInspect(item.id)}
                          className="w-full text-left rounded-xl border border-[#D8C39A] hover:border-[#164E4A]/40 hover:bg-[#D8C39A]/30 p-3.5 transition-colors space-y-2 cursor-pointer"
                        >
                          <div className="flex items-center justify-between gap-3">
                            <div>
                              <p className="text-sm font-bold text-[#164E4A]">
                                {item.cropName} — {formatNumber(item.estimatedYield)} {item.yieldUnit}
                              </p>
                              <p className="text-xs text-[#657C52]">
                                {item.source} · {formatDateTime(item.createdAt)}
                              </p>
                            </div>
                            <span className="text-xs font-bold text-[#C47752]">{t('common.inspect')}</span>
                          </div>
                          <AnimatedProgressBar percent={pct} />
                        </button>
                      );
                    })}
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
