import { useCallback, useEffect, useRef, useState } from 'react';
import {
  ScanLine,
  UploadCloud,
  ShieldAlert,
  RefreshCw,
  Trash2,
  Cpu,
  Sprout,
} from 'lucide-react';
import { useTranslation } from 'react-i18next';
import LoadingSpinner from '../../components/LoadingSpinner';
import PaginationBar from '../../components/PaginationBar';
import StatusAlert from '../../components/StatusAlert';
import EmptyState from '../../components/EmptyState';
import ServiceUnavailableCard from '../../components/ServiceUnavailableCard';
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

const ALLOWED_TYPES = ['image/jpeg', 'image/jpg', 'image/png', 'image/webp'];
const ALLOWED_EXTENSIONS = ['.jpg', '.jpeg', '.png', '.webp'];
const MAX_SIZE_BYTES = 5 * 1024 * 1024;

function formatRicePercent(confidence) {
  const numeric = Number(confidence);
  if (Number.isNaN(numeric)) return '0';
  return formatNumber(Number((numeric * 100).toFixed(1)));
}

export default function DiseaseDetectionPage() {
  const { t } = useTranslation();
  const fileInputRef = useRef(null);

  const [mode, setMode] = useState('rice');
  const [farms, setFarms] = useState([]);
  const [history, setHistory] = useState([]);
  const [pageInfo, setPageInfo] = useState({ page: 0, totalPages: 0, totalElements: 0 });
  const [farmId, setFarmId] = useState('');
  const [cropName, setCropName] = useState('');
  const [imageFile, setImageFile] = useState(null);
  const [previewUrl, setPreviewUrl] = useState('');
  const [riceResult, setRiceResult] = useState(null);
  const [result, setResult] = useState(null);
  const [providerUnavailable, setProviderUnavailable] = useState('');
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const loadData = useCallback(async (page = 0) => {
    try {
      const [farmsRes, histRes] = await Promise.all([
        farmService.getAll(),
        advisoryService.getDiseaseHistory(page, 10),
      ]);
      const histPage = histRes?.data;
      setFarms(farmsRes?.data || []);
      setHistory(histPage?.content || []);
      setPageInfo({
        page: histPage?.page ?? 0,
        totalPages: histPage?.totalPages ?? 0,
        totalElements: histPage?.totalElements ?? 0,
      });
      setError('');
    } catch (err) {
      setError(extractApiError(err, t('disease.errors.load')));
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

  useEffect(() => {
    return () => {
      if (previewUrl) URL.revokeObjectURL(previewUrl);
    };
  }, [previewUrl]);

  const clearSelectedImage = () => {
    if (previewUrl) URL.revokeObjectURL(previewUrl);
    setImageFile(null);
    setPreviewUrl('');
    if (fileInputRef.current) {
      fileInputRef.current.value = '';
    }
  };

  const handleModeChange = (nextMode) => {
    if (nextMode === mode) return;
    setMode(nextMode);
    setError('');
    setProviderUnavailable('');
  };

  const handleInspect = async (id) => {
    setError('');
    setProviderUnavailable('');
    try {
      const res = await advisoryService.getDiseaseById(id);
      setResult(res?.data || null);
      setMode('general');
    } catch (err) {
      setError(extractApiError(err, t('disease.errors.detail')));
    }
  };

  const handleFileChange = (e) => {
    const file = e.target.files?.[0];
    setError('');
    setProviderUnavailable('');
    if (!file) {
      clearSelectedImage();
      return;
    }

    const fileNameLower = String(file.name || '').toLowerCase();
    const hasValidExt = ALLOWED_EXTENSIONS.some((ext) => fileNameLower.endsWith(ext));
    const mimeLower = String(file.type || '').toLowerCase().trim();
    const hasValidMime = !mimeLower || ALLOWED_TYPES.includes(mimeLower);

    if (!hasValidExt || !hasValidMime) {
      clearSelectedImage();
      setError(t('disease.errors.invalidType'));
      return;
    }
    if (file.size === 0) {
      clearSelectedImage();
      setError(t('disease.errors.emptyFile'));
      return;
    }
    if (file.size > MAX_SIZE_BYTES) {
      clearSelectedImage();
      setError(t('disease.errors.tooLarge'));
      return;
    }
    if (previewUrl) URL.revokeObjectURL(previewUrl);
    setImageFile(file);
    setPreviewUrl(URL.createObjectURL(file));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!imageFile) {
      setError(t('disease.errors.missingFile'));
      return;
    }
    setSubmitting(true);
    setError('');
    setProviderUnavailable('');
    try {
      if (mode === 'rice') {
        const res = await advisoryService.predictRiceDisease(imageFile);
        setRiceResult(res?.data || null);
      } else {
        const res = await advisoryService.detectDisease({
          imageFile,
          farmId: farmId || null,
          cropName: cropName.trim() || null,
        });
        setResult(res?.data || null);
        await loadData(0);
      }
    } catch (err) {
      if (isServiceUnavailableError(err)) {
        setProviderUnavailable(extractApiError(err));
      } else if (err?.code === 'ECONNABORTED') {
        setError(t('disease.rice.timeoutError'));
      } else {
        setError(extractApiError(err, t('disease.errors.upload')));
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.ricePaddy}
        badge={mode === 'rice' ? t('disease.rice.badge') : t('disease.badge')}
        title={mode === 'rice' ? t('disease.rice.title') : t('disease.title')}
        subtitle={mode === 'rice' ? t('disease.rice.subtitle') : t('disease.subtitle')}
      />

      <div className="flex flex-wrap items-center gap-2 rounded-2xl border border-[#C5AE82] bg-[#FAF4E8] p-1.5 w-fit">
        <button
          type="button"
          onClick={() => handleModeChange('rice')}
          className={`inline-flex items-center gap-2 rounded-xl px-4 py-2 text-sm font-semibold transition-colors cursor-pointer ${
            mode === 'rice'
              ? 'bg-[#164E4A] text-[#FAF4E8] shadow-sm'
              : 'text-[#164E4A] hover:bg-[#D8C39A]/50'
          }`}
        >
          <Sprout className="h-4 w-4" />
          <span>{t('disease.tabs.rice')}</span>
        </button>
        <button
          type="button"
          onClick={() => handleModeChange('general')}
          className={`inline-flex items-center gap-2 rounded-xl px-4 py-2 text-sm font-semibold transition-colors cursor-pointer ${
            mode === 'general'
              ? 'bg-[#164E4A] text-[#FAF4E8] shadow-sm'
              : 'text-[#164E4A] hover:bg-[#D8C39A]/50'
          }`}
        >
          <ScanLine className="h-4 w-4" />
          <span>{t('disease.tabs.general')}</span>
        </button>
      </div>

      {error && (
        <div className="space-y-2">
          <StatusAlert type="error" message={error} onClose={() => setError('')} />
          <button
            type="button"
            onClick={() => {
              setLoading(true);
              loadData(pageInfo.page);
            }}
            className="kn-btn-secondary text-xs py-1.5"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            {t('common.retry')}
          </button>
        </div>
      )}

      {loading ? (
        <LoadingSpinner label={t('disease.loading')} />
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          <form onSubmit={handleSubmit} className="lg:col-span-5 kn-card p-6 space-y-4 self-start">
            <h2 className="text-base font-bold text-[#164E4A] flex items-center gap-2">
              {mode === 'rice' ? (
                <Sprout className="h-4 w-4 text-[#C47752]" />
              ) : (
                <ScanLine className="h-4 w-4 text-[#C47752]" />
              )}
              {mode === 'rice' ? t('disease.rice.formTitle') : t('disease.formTitle')}
            </h2>

            {mode === 'rice' ? (
              <div className="rounded-xl border border-[#D8C39A] bg-[#D8C39A]/30 px-3.5 py-2.5 text-xs text-[#373B32]">
                {t('disease.rice.scopeNote')}
              </div>
            ) : (
              <>
                <div>
                  <label className="block text-sm font-medium text-[#164E4A] mb-1">
                    {t('disease.farmOptional')}
                  </label>
                  <select
                    className="kn-input"
                    value={farmId}
                    onChange={(e) => setFarmId(e.target.value)}
                  >
                    <option value="">{t('disease.notLinked')}</option>
                    {farms.map((farm) => (
                      <option key={farm.id} value={farm.id}>
                        {farm.farmName} ({farm.district})
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block text-sm font-medium text-[#164E4A] mb-1">
                    {t('disease.cropNameOptional')}
                  </label>
                  <input
                    type="text"
                    className="kn-input"
                    placeholder={t('disease.cropNamePlaceholder')}
                    value={cropName}
                    onChange={(e) => setCropName(e.target.value)}
                  />
                </div>
              </>
            )}

            <div>
              <label className="block text-sm font-medium text-[#164E4A] mb-1">
                {mode === 'rice' ? t('disease.rice.imageLabel') : t('disease.imageLabel')}
              </label>
              <label className="flex flex-col items-center justify-center rounded-xl border-2 border-dashed border-[#C5AE82] hover:border-[#164E4A] bg-[#FAF4E8] p-6 cursor-pointer transition-colors text-center">
                <UploadCloud className="h-8 w-8 text-[#C47752] mb-2" />
                <span className="text-sm font-semibold text-[#164E4A]">
                  {imageFile
                    ? imageFile.name
                    : mode === 'rice'
                      ? t('disease.rice.chooseImage')
                      : t('disease.chooseImage')}
                </span>
                <span className="text-xs text-[#657C52] mt-1">
                  {imageFile
                    ? `${formatNumber(Number((imageFile.size / 1024).toFixed(1)))} KB`
                    : t('disease.imageSpecHint')}
                </span>
                <input
                  ref={fileInputRef}
                  type="file"
                  accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp"
                  className="hidden"
                  onChange={handleFileChange}
                />
              </label>
            </div>

            {previewUrl && (
              <div className="space-y-2">
                <div className="rounded-xl overflow-hidden border border-[#C5AE82] bg-black/5">
                  <img
                    src={previewUrl}
                    alt={t('disease.previewAlt')}
                    className="w-full h-48 object-cover"
                  />
                </div>
                <button
                  type="button"
                  onClick={clearSelectedImage}
                  className="inline-flex items-center gap-1.5 text-xs font-semibold text-[#C47752] hover:text-[#9E5634] cursor-pointer"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                  <span>{t('disease.removeImage')}</span>
                </button>
              </div>
            )}

            <button type="submit" disabled={submitting} className="kn-btn-primary w-full">
              {mode === 'rice' ? <Sprout className="h-4 w-4" /> : <ScanLine className="h-4 w-4" />}
              {submitting
                ? mode === 'rice'
                  ? t('disease.rice.submitting')
                  : t('disease.submitting')
                : mode === 'rice'
                  ? t('disease.rice.submit')
                  : t('disease.submit')}
            </button>
          </form>

          <div className="lg:col-span-7 space-y-6">
            {providerUnavailable && (
              <ServiceUnavailableCard
                title={mode === 'rice' ? t('disease.rice.unavailableTitle') : t('disease.unavailableTitle')}
                message={providerUnavailable}
                hint={mode === 'rice' ? t('disease.rice.unavailableHint') : t('disease.unavailableHint')}
              />
            )}

            {mode === 'rice' ? (
              riceResult ? (
                <div className="kn-card p-6 space-y-5">
                  <div className="flex flex-wrap items-start justify-between gap-3 border-b border-[#D8C39A] pb-4">
                    <div>
                      <span className="inline-block rounded-full bg-[#657C52]/15 px-2.5 py-0.5 text-[11px] font-semibold uppercase tracking-wide text-[#164E4A] mb-1.5">
                        {t('disease.rice.resultBadge')}
                      </span>
                      <h2 className="text-xl font-bold text-[#164E4A]">
                        {riceResult.predictedDisease}
                      </h2>
                    </div>

                    <div className="flex flex-wrap gap-2">
                      <span className="rounded-full bg-[#D8C39A] px-3 py-1 text-xs font-bold text-[#164E4A]">
                        {t('disease.confidence', { value: formatRicePercent(riceResult.confidence) })}
                      </span>
                      {riceResult.modelVersion && (
                        <span className="inline-flex items-center gap-1 rounded-full border border-[#C5AE82] bg-[#FAF4E8] px-3 py-1 text-xs font-semibold text-[#373B32]">
                          <Cpu className="h-3.5 w-3.5 text-[#C47752]" />
                          {t('disease.rice.modelVersion', { version: riceResult.modelVersion })}
                        </span>
                      )}
                    </div>
                  </div>

                  {Array.isArray(riceResult.top3Predictions) && riceResult.top3Predictions.length > 0 && (
                    <div className="space-y-3">
                      <h3 className="text-sm font-bold text-[#164E4A]">
                        {t('disease.rice.topPredictionsTitle')}
                      </h3>
                      <div className="space-y-2.5">
                        {riceResult.top3Predictions.map((item, idx) => {
                          const numericConfidence = Math.min(
                            100,
                            Math.max(0, Number(item.confidence || 0) * 100),
                          );
                          return (
                            <div
                              key={`${item.disease}-${idx}`}
                              className="rounded-xl border border-[#D8C39A] bg-[#FAF4E8]/80 p-3 space-y-1.5"
                            >
                              <div className="flex items-center justify-between gap-2 text-sm">
                                <span className="font-semibold text-[#164E4A]">
                                  #{idx + 1} · {item.disease}
                                </span>
                                <span className="font-bold text-[#C47752]">
                                  {formatRicePercent(item.confidence)}%
                                </span>
                              </div>
                              <div className="h-2 w-full rounded-full bg-[#D8C39A]/50 overflow-hidden">
                                <div
                                  className={`h-full rounded-full transition-all duration-300 ${
                                    idx === 0 ? 'bg-[#164E4A]' : 'bg-[#657C52]'
                                  }`}
                                  style={{ width: `${numericConfidence.toFixed(1)}%` }}
                                />
                              </div>
                            </div>
                          );
                        })}
                      </div>
                    </div>
                  )}

                  {riceResult.warning && (
                    <StatusAlert type="warning" message={riceResult.warning} />
                  )}
                </div>
              ) : (
                !providerUnavailable && (
                  <EmptyState
                    icon={Sprout}
                    image={AGRI_MEDIA.ricePaddy}
                    title={t('disease.rice.emptyTitle')}
                    description={t('disease.rice.emptyDesc')}
                  />
                )
              )
            ) : result ? (
              <div className="kn-card p-6 space-y-4">
                <div className="flex items-start justify-between gap-3 border-b border-[#D8C39A] pb-3">
                  <div>
                    <h2 className="text-lg font-bold text-[#164E4A]">{result.diseaseName}</h2>
                    <p className="text-xs text-[#657C52]">
                      {t('disease.cropFileMeta', {
                        crop: result.cropName || t('disease.unspecifiedCrop'),
                        file: result.originalFileName,
                      })}
                    </p>
                  </div>
                  <div className="flex gap-2">
                    {result.severity && (
                      <span className="rounded-full bg-amber-50 px-2.5 py-1 text-xs font-semibold text-amber-700">
                        {t('disease.severity', { severity: formatEnumLabel(result.severity) || result.severity })}
                      </span>
                    )}
                    {result.confidence != null && (
                      <span className="rounded-full bg-[#D8C39A] px-2.5 py-1 text-xs font-semibold text-[#164E4A]">
                        {t('disease.confidence', { value: formatNumber(result.confidence) })}
                      </span>
                    )}
                  </div>
                </div>

                {result.symptoms && (
                  <div>
                    <h3 className="text-sm font-semibold text-[#164E4A]">{t('disease.symptomsTitle')}</h3>
                    <p className="text-sm text-[#657C52] mt-1">{result.symptoms}</p>
                  </div>
                )}

                {result.treatmentRecommendations && (
                  <div className="rounded-xl bg-[#D8C39A]/50 p-4">
                    <h3 className="text-sm font-semibold text-[#164E4A] flex items-center gap-1.5">
                      <ShieldAlert className="h-4 w-4 text-[#164E4A]" />
                      {t('disease.treatmentTitle')}
                    </h3>
                    <p className="text-sm text-[#164E4A] mt-1">{result.treatmentRecommendations}</p>
                  </div>
                )}
              </div>
            ) : (
              !providerUnavailable && (
                <EmptyState
                  icon={ScanLine}
                  image={AGRI_MEDIA.soilSeedlings}
                  title={t('disease.emptyTitle')}
                  description={t('disease.emptyDesc')}
                />
              )
            )}

            <div className="kn-card p-6 space-y-4">
              <h3 className="text-base font-bold text-[#164E4A]">{t('disease.historyTitle')}</h3>
              {history.length === 0 ? (
                <p className="text-sm text-[#657C52]">{t('disease.noHistory')}</p>
              ) : (
                <div className="space-y-3">
                  <div className="space-y-2.5">
                    {history.map((item) => (
                      <button
                        key={item.id}
                        type="button"
                        onClick={() => handleInspect(item.id)}
                        className="w-full text-left rounded-xl border border-[#D8C39A] hover:border-[#164E4A]/40 p-3.5 flex items-center justify-between gap-2 cursor-pointer"
                      >
                        <div>
                          <p className="text-sm font-bold text-[#164E4A]">{item.diseaseName}</p>
                          <p className="text-xs text-[#657C52]">
                            {item.cropName || t('disease.unspecifiedCrop')} · {formatDateTime(item.detectedAt)}
                          </p>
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
