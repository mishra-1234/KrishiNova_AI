import { useCallback, useEffect, useState } from 'react';
import { FlaskConical, AlertTriangle, Clock, Sprout, RefreshCw } from 'lucide-react';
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
  nitrogen: '55',
  phosphorus: '25',
  potassium: '30',
  soilPh: '6.4',
  cultivatedArea: '2.0',
};

export default function FertilizerAdvisorPage() {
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
        advisoryService.getFertilizerHistory(page, 10),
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
          cultivatedArea: prev.farmId ? prev.cultivatedArea : String(farmList[0].landArea),
        }));
      }
    } catch (err) {
      setError(extractApiError(err, t('fertilizer.errors.load')));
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
      const res = await advisoryService.getFertilizerById(id);
      setResult(res?.data || null);
    } catch (err) {
      setError(extractApiError(err, t('fertilizer.errors.detail')));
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
        cropName: form.cropName.trim(),
        nitrogen: Number(form.nitrogen),
        phosphorus: Number(form.phosphorus),
        potassium: Number(form.potassium),
        soilPh: Number(form.soilPh),
        cultivatedArea: Number(form.cultivatedArea),
      };
      const res = await advisoryService.recommendFertilizer(payload);
      setResult(res?.data || null);
      await loadData(0);
    } catch (err) {
      if (isServiceUnavailableError(err)) {
        setProviderUnavailable(extractApiError(err));
      } else {
        setError(extractApiError(err, t('fertilizer.errors.submit')));
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.soilSeedlings}
        badge={t('fertilizer.badge')}
        title={t('fertilizer.title')}
        subtitle={t('fertilizer.subtitle')}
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
          title={t('fertilizer.unavailableTitle')}
          message={providerUnavailable}
          hint={t('fertilizer.unavailableHint')}
        />
      )}

      {loading ? (
        <LoadingSpinner label={t('fertilizer.loading')} />
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          <form onSubmit={handleSubmit} className="lg:col-span-5 kn-card p-6 space-y-4 self-start">
            <h2 className="text-base font-bold text-[#164E4A] flex items-center gap-2">
              <FlaskConical className="h-4 w-4 text-[#C47752]" />
              {t('fertilizer.formTitle')}
            </h2>

            <div>
              <label className="block text-sm font-medium text-[#164E4A] mb-1">{t('fertilizer.farmOptional')}</label>
              <select
                className="kn-input"
                value={form.farmId}
                onChange={(e) => {
                  const selected = farms.find((f) => String(f.id) === e.target.value);
                  setForm({
                    ...form,
                    farmId: e.target.value,
                    cultivatedArea: selected?.landArea ? String(selected.landArea) : form.cultivatedArea,
                  });
                }}
              >
                <option value="">{t('fertilizer.generalPlot')}</option>
                {farms.map((farm) => (
                  <option key={farm.id} value={farm.id}>
                    {farm.farmName} ({formatNumber(farm.landArea)} {formatEnumLabel(farm.landUnit)})
                  </option>
                ))}
              </select>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('fertilizer.cropName')}</label>
                <input
                  type="text"
                  required
                  className="kn-input"
                  value={form.cropName}
                  onChange={(e) => setForm({ ...form, cropName: e.target.value })}
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('fertilizer.areaAcres')}</label>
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
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('fertilizer.nitrogen')}</label>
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
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('fertilizer.phosphorus')}</label>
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
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('fertilizer.potassium')}</label>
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
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('fertilizer.soilPh')}</label>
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

            <button type="submit" disabled={submitting} className="kn-btn-primary w-full">
              <FlaskConical className="h-4 w-4" />
              {submitting ? t('fertilizer.submitting') : t('fertilizer.submit')}
            </button>
          </form>

          <div className="lg:col-span-7 space-y-6">
            {result ? (
              <div className="kn-card p-6 space-y-4">
                <div className="flex flex-wrap items-start justify-between gap-3 border-b border-[#D8C39A] pb-4">
                  <div>
                    <span className="text-xs font-bold uppercase text-[#C47752] flex items-center gap-1">
                      <Sprout className="h-3.5 w-3.5" />
                      {result.cropName}
                    </span>
                    <h2 className="text-xl font-extrabold text-[#164E4A] mt-1">{result.fertilizerName}</h2>
                    <p className="text-xs text-[#657C52] mt-1">
                      {t('fertilizer.npkSource', { npk: result.npkComposition || '-', source: result.source })}
                    </p>
                  </div>
                  <div className="rounded-xl bg-[#164E4A] px-4 py-2 text-right">
                    <p className="text-xs text-[#E8DCC4]">{t('fertilizer.suggestedQty')}</p>
                    <p className="text-lg font-extrabold text-[#C47752]">
                      {formatNumber(result.suggestedQuantity)} {result.unit}
                    </p>
                  </div>
                </div>

                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                  <div className="rounded-xl bg-[#E1D2B1] border border-[#D8C39A] p-4">
                    <h3 className="text-xs font-bold uppercase text-[#657C52]">{t('fertilizer.applicationMethod')}</h3>
                    <p className="text-sm text-[#164E4A] mt-1">{result.applicationMethod || '-'}</p>
                  </div>
                  <div className="rounded-xl bg-[#E1D2B1] border border-[#D8C39A] p-4">
                    <h3 className="text-xs font-bold uppercase text-[#657C52] flex items-center gap-1">
                      <Clock className="h-3.5 w-3.5" />
                      {t('fertilizer.applicationTiming')}
                    </h3>
                    <p className="text-sm text-[#164E4A] mt-1">{result.applicationTiming || '-'}</p>
                  </div>
                </div>

                {result.explanation && (
                  <div>
                    <h3 className="text-sm font-semibold text-[#164E4A]">{t('fertilizer.rationale')}</h3>
                    <p className="text-sm text-[#657C52] mt-1">{result.explanation}</p>
                  </div>
                )}

                {result.precautions && (
                  <div className="rounded-xl border border-amber-200 bg-amber-50/70 px-4 py-3 text-xs text-amber-800 flex items-start gap-2">
                    <AlertTriangle className="h-4 w-4 shrink-0 mt-0.5" />
                    <span>{result.precautions}</span>
                  </div>
                )}
              </div>
            ) : (
              <EmptyState
                icon={FlaskConical}
                image={AGRI_MEDIA.farmerGrains}
                title={t('fertilizer.emptyTitle')}
                description={t('fertilizer.emptyDesc')}
              />
            )}

            <div className="kn-card p-6 space-y-4">
              <h3 className="text-base font-bold text-[#164E4A]">{t('fertilizer.historyTitle')}</h3>
              {history.length === 0 ? (
                <p className="text-sm text-[#657C52]">{t('fertilizer.noHistory')}</p>
              ) : (
                <div className="space-y-3">
                  <div className="space-y-2.5">
                    {history.map((item) => (
                      <button
                        key={item.id}
                        type="button"
                        onClick={() => handleInspect(item.id)}
                        className="w-full text-left rounded-xl border border-[#D8C39A] hover:border-[#164E4A]/40 p-3.5 flex items-center justify-between gap-3 cursor-pointer"
                      >
                        <div>
                          <p className="text-sm font-bold text-[#164E4A]">
                            {item.cropName} — {item.fertilizerName} ({formatNumber(item.suggestedQuantity)} {item.unit})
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
