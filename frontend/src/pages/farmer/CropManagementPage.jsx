import { useCallback, useEffect, useMemo, useState } from 'react';
import { BookOpen, Edit3, Eye, Loader2, Plus, RefreshCw, Search, Sprout, Trash2, X } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import ConfirmDialog from '../../components/ConfirmDialog';
import EmptyState from '../../components/EmptyState';
import LoadingSpinner from '../../components/LoadingSpinner';
import PaginationBar from '../../components/PaginationBar';
import SafeAgriImage from '../../components/SafeAgriImage';
import StatusAlert from '../../components/StatusAlert';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { StaggerGrid, StaggerItem } from '../../components/MotionPrimitives';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { cropService } from '../../services/cropService';
import { farmService } from '../../services/farmService';
import { CROP_CYCLE_STATUSES, SEASONS } from '../../utils/constants';
import { extractApiError, formatDate, formatEnumLabel } from '../../utils/formatters';

const EMPTY_CYCLE = {
  farmId: '',
  cropId: '',
  sowingDate: '',
  expectedHarvestDate: '',
  actualHarvestDate: '',
  cultivatedArea: '',
  status: 'PLANNED',
  expectedYield: '',
  actualYield: '',
  yieldUnit: 'QUINTAL',
};

export default function CropManagementPage() {
  const { t } = useTranslation();
  const [tab, setTab] = useState('cycles');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [crops, setCrops] = useState([]);
  const [cropSearch, setCropSearch] = useState('');
  const [seasonFilter, setSeasonFilter] = useState('');
  const [cropPage, setCropPage] = useState({ page: 0, totalPages: 0, totalElements: 0 });
  const [cycles, setCycles] = useState([]);
  const [cyclePage, setCyclePage] = useState({ page: 0, totalPages: 0, totalElements: 0 });
  const [cycleStatusFilter, setCycleStatusFilter] = useState('');
  const [farms, setFarms] = useState([]);
  const [showForm, setShowForm] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(EMPTY_CYCLE);
  const [selectedCrop, setSelectedCrop] = useState(null);
  const [selectedCycle, setSelectedCycle] = useState(null);
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadAll = useCallback(async (season = seasonFilter, cPage = 0, cyPage = 0) => {
    try {
      const [cropsRes, cyclesRes, farmsRes] = await Promise.all([
        cropService.getCrops({ season: season || undefined, page: cPage, size: 12 }),
        cropService.getCropCycles(cyPage, 10),
        farmService.getAll(),
      ]);
      const cropPageData = cropsRes?.data;
      const cyclePageData = cyclesRes?.data;
      setCrops(cropPageData?.content || []);
      setCropPage({
        page: cropPageData?.page ?? 0,
        totalPages: cropPageData?.totalPages ?? 0,
        totalElements: cropPageData?.totalElements ?? 0,
      });
      setCycles(cyclePageData?.content || []);
      setCyclePage({
        page: cyclePageData?.page ?? 0,
        totalPages: cyclePageData?.totalPages ?? 0,
        totalElements: cyclePageData?.totalElements ?? 0,
      });
      setFarms(farmsRes?.data || []);
      setError('');
    } catch (err) {
      setError(extractApiError(err, t('crops.errors.load')));
    } finally {
      setLoading(false);
    }
  }, [seasonFilter, t]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) loadAll('', 0, 0);
    });
    return () => {
      active = false;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const filteredCrops = useMemo(() => {
    const q = cropSearch.trim().toLowerCase();
    if (!q) return crops;
    return crops.filter(
      (c) =>
        c.name?.toLowerCase().includes(q) ||
        c.scientificName?.toLowerCase().includes(q) ||
        c.category?.toLowerCase().includes(q) ||
        c.suitableSoilTypes?.toLowerCase().includes(q),
    );
  }, [crops, cropSearch]);

  const filteredCycles = useMemo(() => {
    if (!cycleStatusFilter) return cycles;
    return cycles.filter((c) => c.status === cycleStatusFilter);
  }, [cycles, cycleStatusFilter]);

  const openCreate = (preselectedCropId = '') => {
    setEditingId(null);
    setForm({
      ...EMPTY_CYCLE,
      farmId: farms[0]?.id ? String(farms[0].id) : '',
      cropId: preselectedCropId ? String(preselectedCropId) : crops[0]?.id ? String(crops[0].id) : '',
      cultivatedArea: farms[0]?.landArea ? String(farms[0].landArea) : '',
    });
    setSelectedCrop(null);
    setTab('cycles');
    setShowForm(true);
  };

  const openEdit = (c) => {
    setEditingId(c.id);
    setForm({
      farmId: String(c.farmId),
      cropId: String(c.cropId),
      sowingDate: c.sowingDate || '',
      expectedHarvestDate: c.expectedHarvestDate || '',
      actualHarvestDate: c.actualHarvestDate || '',
      cultivatedArea: c.cultivatedArea != null ? String(c.cultivatedArea) : '',
      status: c.status || 'PLANNED',
      expectedYield: c.expectedYield != null ? String(c.expectedYield) : '',
      actualYield: c.actualYield != null ? String(c.actualYield) : '',
      yieldUnit: c.yieldUnit || 'QUINTAL',
    });
    setSelectedCycle(null);
    setShowForm(true);
  };

  const handleViewCrop = async (id) => {
    setError('');
    try {
      const res = await cropService.getCropById(id);
      setSelectedCrop(res?.data || null);
    } catch (err) {
      setError(extractApiError(err, t('crops.errors.cropDetail')));
    }
  };

  const handleViewCycle = async (id) => {
    setError('');
    try {
      const res = await cropService.getCropCycleById(id);
      setSelectedCycle(res?.data || null);
    } catch (err) {
      setError(extractApiError(err, t('crops.errors.cycleDetail')));
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    setSaving(true);
    try {
      const payload = {
        farmId: Number(form.farmId),
        cropId: Number(form.cropId),
        sowingDate: form.sowingDate,
        expectedHarvestDate: form.expectedHarvestDate,
        actualHarvestDate: form.actualHarvestDate || null,
        cultivatedArea: Number(form.cultivatedArea),
        status: form.status,
        expectedYield: form.expectedYield !== '' ? Number(form.expectedYield) : null,
        actualYield: form.actualYield !== '' ? Number(form.actualYield) : null,
        yieldUnit: form.yieldUnit || 'QUINTAL',
      };
      if (editingId) {
        await cropService.updateCropCycle(editingId, payload);
        setSuccess(t('crops.messages.updated'));
      } else {
        await cropService.createCropCycle(payload);
        setSuccess(t('crops.messages.created'));
      }
      setShowForm(false);
      await loadAll(seasonFilter, cropPage.page, 0);
    } catch (err) {
      setError(extractApiError(err, t('crops.errors.save')));
    } finally {
      setSaving(false);
    }
  };

  const confirmDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    setError('');
    try {
      await cropService.deleteCropCycle(deleteTarget.id);
      setSuccess(t('crops.messages.deleted'));
      if (selectedCycle?.id === deleteTarget.id) setSelectedCycle(null);
      setDeleteTarget(null);
      await loadAll(seasonFilter, cropPage.page, cyclePage.page);
    } catch (err) {
      setError(extractApiError(err, t('crops.errors.delete')));
      setDeleteTarget(null);
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.maizeFarmland}
        badge={t('crops.badge')}
        title={t('crops.title')}
        subtitle={t('crops.subtitle')}
        action={
          <div className="flex gap-2">
            <button
              type="button"
              onClick={() => setTab('cycles')}
              className={tab === 'cycles' ? 'kn-btn-primary' : 'kn-btn-secondary'}
            >
              <Sprout className="h-4 w-4" />
              {t('crops.cyclesTab', { count: cyclePage.totalElements || cycles.length })}
            </button>
            <button
              type="button"
              onClick={() => setTab('catalog')}
              className={tab === 'catalog' ? 'kn-btn-primary' : 'kn-btn-secondary'}
            >
              <BookOpen className="h-4 w-4" />
              {t('crops.catalogTab', { count: cropPage.totalElements || crops.length })}
            </button>
          </div>
        }
      />

      {error && (
        <div className="space-y-2">
          <StatusAlert type="error" message={error} onClose={() => setError('')} />
          <button
            type="button"
            onClick={() => {
              setLoading(true);
              loadAll(seasonFilter, cropPage.page, cyclePage.page);
            }}
            className="kn-btn-secondary text-xs py-1.5"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            {t('common.retry')}
          </button>
        </div>
      )}
      {success && <StatusAlert type="success" message={success} onClose={() => setSuccess('')} />}

      {tab === 'cycles' && (
        <>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <select
              value={cycleStatusFilter}
              onChange={(e) => setCycleStatusFilter(e.target.value)}
              className="kn-input w-auto"
              aria-label={t('crops.filterCycleAria')}
            >
              <option value="">{t('crops.allCycleStatuses')}</option>
              {CROP_CYCLE_STATUSES.map((s) => (
                <option key={s} value={s}>{formatEnumLabel(s)}</option>
              ))}
            </select>
            <button type="button" onClick={() => openCreate()} disabled={farms.length === 0 || crops.length === 0} className="kn-btn-primary">
              <Plus className="h-4 w-4" />
              {t('crops.startCycle')}
            </button>
          </div>

          {showForm && (
            <div className="kn-card p-6">
              <div className="flex items-center justify-between mb-4">
                <h2 className="text-lg font-bold text-[#164E4A]">{editingId ? t('crops.editCycle') : t('crops.newCycle')}</h2>
                <button type="button" onClick={() => setShowForm(false)} className="text-[#657C52] hover:text-[#164E4A] cursor-pointer">
                  <X className="h-5 w-5" />
                </button>
              </div>
              <form onSubmit={handleSubmit} className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                <div>
                  <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('crops.farmLabel')}</label>
                  <select required value={form.farmId} onChange={(e) => setForm((p) => ({ ...p, farmId: e.target.value }))} className="kn-input">
                    {farms.map((f) => <option key={f.id} value={f.id}>{f.farmName}</option>)}
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('crops.cropLabel')}</label>
                  <select required value={form.cropId} onChange={(e) => setForm((p) => ({ ...p, cropId: e.target.value }))} className="kn-input">
                    {crops.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('crops.cultivatedArea')}</label>
                  <input type="number" step="0.01" min="0.01" required value={form.cultivatedArea} onChange={(e) => setForm((p) => ({ ...p, cultivatedArea: e.target.value }))} className="kn-input" />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('crops.statusLabel')}</label>
                  <select value={form.status} onChange={(e) => setForm((p) => ({ ...p, status: e.target.value }))} className="kn-input">
                    {CROP_CYCLE_STATUSES.map((s) => <option key={s} value={s}>{formatEnumLabel(s)}</option>)}
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('crops.sowingDate')}</label>
                  <input type="date" required value={form.sowingDate} onChange={(e) => setForm((p) => ({ ...p, sowingDate: e.target.value }))} className="kn-input" />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('crops.expectedHarvest')}</label>
                  <input type="date" required value={form.expectedHarvestDate} onChange={(e) => setForm((p) => ({ ...p, expectedHarvestDate: e.target.value }))} className="kn-input" />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('crops.actualHarvest')}</label>
                  <input type="date" value={form.actualHarvestDate} onChange={(e) => setForm((p) => ({ ...p, actualHarvestDate: e.target.value }))} className="kn-input" />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('crops.yieldLabel')}</label>
                  <div className="grid grid-cols-2 gap-2">
                    <input type="number" step="0.1" min="0" placeholder={t('crops.expPlaceholder')} value={form.expectedYield} onChange={(e) => setForm((p) => ({ ...p, expectedYield: e.target.value }))} className="kn-input" />
                    <input type="number" step="0.1" min="0" placeholder={t('crops.actualPlaceholder')} value={form.actualYield} onChange={(e) => setForm((p) => ({ ...p, actualYield: e.target.value }))} className="kn-input" />
                  </div>
                </div>
                <div className="sm:col-span-2 lg:col-span-4 flex justify-end gap-3 pt-2">
                  <button type="button" onClick={() => setShowForm(false)} className="kn-btn-secondary">{t('common.cancel')}</button>
                  <button type="submit" disabled={saving} className="kn-btn-primary">
                    {saving && <Loader2 className="h-4 w-4 animate-spin" />}
                    {t('crops.saveCycle')}
                  </button>
                </div>
              </form>
            </div>
          )}

          {selectedCycle && (
            <div className="kn-card p-5 border-[#C47752] bg-[#E8DCC4]/60">
              <div className="flex items-start justify-between gap-2 mb-3">
                <div>
                  <h2 className="text-base font-bold text-[#164E4A]">
                    {selectedCycle.cropName} — {selectedCycle.farmName}
                  </h2>
                  <p className="text-xs text-[#657C52]">
                    {t('crops.cycleIdLine', { id: selectedCycle.id, status: formatEnumLabel(selectedCycle.status) })}
                  </p>
                </div>
                <button type="button" onClick={() => setSelectedCycle(null)} className="p-1.5 rounded-lg text-[#657C52] hover:bg-[#D8C39A]">
                  <X className="h-4 w-4" />
                </button>
              </div>
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
                <div><span className="text-[#657C52] block">{t('crops.colDates')}</span><strong className="text-[#164E4A]">{formatDate(selectedCycle.sowingDate)}</strong></div>
                <div><span className="text-[#657C52] block">{t('crops.expectedHarvest')}</span><strong className="text-[#164E4A]">{formatDate(selectedCycle.expectedHarvestDate)}</strong></div>
                <div><span className="text-[#657C52] block">{t('crops.colArea')}</span><strong className="text-[#164E4A]">{selectedCycle.cultivatedArea}</strong></div>
                <div><span className="text-[#657C52] block">{t('crops.expActualYield')}</span><strong className="text-[#164E4A]">{selectedCycle.expectedYield ?? '-'} / {selectedCycle.actualYield ?? '-'} {selectedCycle.yieldUnit}</strong></div>
              </div>
            </div>
          )}

          {loading ? (
            <LoadingSpinner label={t('crops.loadingCycles')} />
          ) : filteredCycles.length === 0 ? (
            <EmptyState
              icon={Sprout}
              image={AGRI_MEDIA.ricePaddy}
              title={t('crops.emptyCyclesTitle')}
              description={farms.length === 0 ? t('crops.emptyCyclesNoFarms') : t('crops.emptyCyclesDesc')}
            />
          ) : (
            <div className="space-y-4">
              <div className="kn-card overflow-x-auto">
                <table className="w-full text-left text-sm">
                  <thead className="kn-table-head text-xs uppercase">
                    <tr>
                      <th className="px-4 py-3">{t('crops.colCrop')}</th>
                      <th className="px-4 py-3">{t('crops.colFarm')}</th>
                      <th className="px-4 py-3">{t('crops.colArea')}</th>
                      <th className="px-4 py-3">{t('crops.colDates')}</th>
                      <th className="px-4 py-3">{t('common.status')}</th>
                      <th className="px-4 py-3">{t('crops.colYield')}</th>
                      <th className="px-4 py-3 text-right">{t('common.actions')}</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-[#D8C39A]">
                    {filteredCycles.map((c) => (
                      <tr key={c.id} className="hover:bg-[#E8DCC4]/40">
                        <td className="px-4 py-3 font-bold text-[#164E4A]">{c.cropName}</td>
                        <td className="px-4 py-3 text-[#373B32]">{c.farmName}</td>
                        <td className="px-4 py-3 text-[#373B32]">{c.cultivatedArea}</td>
                        <td className="px-4 py-3 text-xs text-[#657C52]">
                          {formatDate(c.sowingDate)} → {formatDate(c.expectedHarvestDate)}
                        </td>
                        <td className="px-4 py-3">
                          <span className="rounded-full bg-[#164E4A] px-2.5 py-0.5 text-xs font-semibold text-[#E8DCC4]">
                            {formatEnumLabel(c.status)}
                          </span>
                        </td>
                        <td className="px-4 py-3 text-xs text-[#373B32]">
                          {c.actualYield ?? c.expectedYield ?? '-'} {c.yieldUnit}
                        </td>
                        <td className="px-4 py-3 text-right space-x-2">
                          <button type="button" onClick={() => handleViewCycle(c.id)} className="text-[#657C52] hover:underline text-xs font-bold cursor-pointer">
                            <Eye className="h-3.5 w-3.5 inline mr-1" />{t('common.view')}
                          </button>
                          <button type="button" onClick={() => openEdit(c)} className="text-[#164E4A] hover:underline text-xs font-bold cursor-pointer">
                            <Edit3 className="h-3.5 w-3.5 inline mr-1" />{t('common.edit')}
                          </button>
                          <button type="button" onClick={() => setDeleteTarget(c)} className="text-[#C47752] hover:underline text-xs font-bold cursor-pointer">
                            <Trash2 className="h-3.5 w-3.5 inline mr-1" />{t('common.delete')}
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              <PaginationBar
                page={cyclePage.page}
                totalPages={cyclePage.totalPages}
                totalElements={cyclePage.totalElements}
                onPageChange={(nextPage) => {
                  setLoading(true);
                  loadAll(seasonFilter, cropPage.page, nextPage);
                }}
              />
            </div>
          )}
        </>
      )}

      {tab === 'catalog' && (
        <div className="space-y-5">
          <div className="grid gap-4 sm:grid-cols-3">
            {[
              { img: AGRI_MEDIA.wheatHarvest, label: t('crops.bannerWheat') },
              { img: AGRI_MEDIA.ricePaddy, label: t('crops.bannerPaddy') },
              { img: AGRI_MEDIA.maizeFarmland, label: t('crops.bannerMaize') },
            ].map((banner) => (
              <div key={banner.label} className="relative h-28 rounded-2xl overflow-hidden border border-[#C5AE82] shadow-sm group bg-[#164E4A]">
                <SafeAgriImage
                  src={banner.img}
                  fallbackSrc={AGRI_MEDIA.farmerHero}
                  alt={banner.label}
                  loading="lazy"
                  className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-105"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-[#164E4A]/90 via-[#164E4A]/25 to-transparent" />
                <span className="absolute bottom-2.5 left-3 text-xs font-bold text-[#FAF4E8]">
                  {banner.label}
                </span>
              </div>
            ))}
          </div>

          <div className="kn-card p-4 flex flex-col sm:flex-row gap-3">
            <div className="relative flex-1">
              <Search className="h-4 w-4 text-[#657C52] absolute left-3.5 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                className="kn-input pl-10"
                placeholder={t('crops.searchPlaceholder')}
                value={cropSearch}
                onChange={(e) => setCropSearch(e.target.value)}
              />
            </div>
            <select
              value={seasonFilter}
              onChange={(e) => {
                setSeasonFilter(e.target.value);
                setLoading(true);
                loadAll(e.target.value, 0, cyclePage.page);
              }}
              className="kn-input sm:w-48"
            >
              <option value="">{t('crops.allSeasons')}</option>
              {SEASONS.map((s) => <option key={s} value={s}>{formatEnumLabel(s)}</option>)}
            </select>
          </div>

          {selectedCrop && (
            <div className="kn-card p-6 border-[#C47752] bg-[#E8DCC4]/60 space-y-3">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <h2 className="text-lg font-extrabold text-[#164E4A]">{selectedCrop.name}</h2>
                  {selectedCrop.scientificName && <p className="text-xs italic text-[#C47752]">{selectedCrop.scientificName}</p>}
                </div>
                <button type="button" onClick={() => setSelectedCrop(null)} className="p-1.5 rounded-lg text-[#657C52] hover:bg-[#D8C39A]">
                  <X className="h-4 w-4" />
                </button>
              </div>
              <p className="text-sm text-[#373B32]">{selectedCrop.description}</p>
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
                <div><span className="text-[#657C52] block">{t('crops.category')}</span><strong className="text-[#164E4A]">{selectedCrop.category}</strong></div>
                <div><span className="text-[#657C52] block">{t('crops.season')}</span><strong className="text-[#164E4A]">{formatEnumLabel(selectedCrop.growingSeason)}</strong></div>
                <div><span className="text-[#657C52] block">{t('crops.waterRequirement')}</span><strong className="text-[#164E4A]">{selectedCrop.waterRequirement}</strong></div>
                <div><span className="text-[#657C52] block">{t('crops.growthDuration')}</span><strong className="text-[#164E4A]">{t('common.daysCount', { count: selectedCrop.growthDurationDays })}</strong></div>
              </div>
              {farms.length > 0 && (
                <div className="pt-2">
                  <button type="button" onClick={() => openCreate(selectedCrop.id)} className="kn-btn-primary text-xs py-2">
                    <Plus className="h-3.5 w-3.5" />
                    {t('crops.startCycleWith', { name: selectedCrop.name })}
                  </button>
                </div>
              )}
            </div>
          )}

          {loading ? (
            <LoadingSpinner label={t('crops.loadingCatalog')} />
          ) : filteredCrops.length === 0 ? (
            <EmptyState
              icon={BookOpen}
              image={AGRI_MEDIA.wheatHarvest}
              title={t('crops.emptyCatalogTitle')}
              description={t('crops.emptyCatalogDesc')}
            />
          ) : (
            <div className="space-y-4">
              <StaggerGrid className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
                {filteredCrops.map((crop) => (
                  <StaggerItem key={crop.id} className="kn-card p-5 flex flex-col justify-between gap-4">
                    <div>
                      <div className="flex items-start justify-between gap-2">
                        <div>
                          <h3 className="text-base font-bold text-[#164E4A]">{crop.name}</h3>
                          {crop.scientificName && (
                            <p className="text-xs italic text-[#C47752]">{crop.scientificName}</p>
                          )}
                        </div>
                        <span className="rounded-full bg-[#164E4A] px-2.5 py-0.5 text-xs font-semibold text-[#E8DCC4]">
                          {formatEnumLabel(crop.growingSeason)}
                        </span>
                      </div>
                      <p className="mt-2 text-xs text-[#657C52]">{crop.description}</p>
                      <div className="mt-4 space-y-1 text-xs text-[#373B32]">
                        <p><span className="font-semibold text-[#C47752]">{t('crops.category')}:</span> {crop.category}</p>
                        <p><span className="font-semibold text-[#C47752]">{t('crops.soils')}</span> {crop.suitableSoilTypes}</p>
                        <p><span className="font-semibold text-[#C47752]">{t('crops.temp')}</span> {crop.suitableTemperatureRange}</p>
                        <p><span className="font-semibold text-[#C47752]">{t('crops.water')}</span> {crop.waterRequirement}</p>
                        <p><span className="font-semibold text-[#C47752]">{t('crops.duration')}</span> {t('common.daysCount', { count: crop.growthDurationDays })}</p>
                      </div>
                    </div>
                    <div className="flex items-center justify-between border-t border-[#D8C39A] pt-3">
                      <button type="button" onClick={() => handleViewCrop(crop.id)} className="text-xs font-bold text-[#657C52] hover:text-[#164E4A] cursor-pointer">
                        <Eye className="h-3.5 w-3.5 inline mr-1" />
                        {t('common.details')}
                      </button>
                      {farms.length > 0 && (
                        <button type="button" onClick={() => openCreate(crop.id)} className="text-xs font-bold text-[#C47752] hover:underline cursor-pointer">
                          {t('crops.startCycleShort')}
                        </button>
                      )}
                    </div>
                  </StaggerItem>
                ))}
              </StaggerGrid>

              <PaginationBar
                page={cropPage.page}
                totalPages={cropPage.totalPages}
                totalElements={cropPage.totalElements}
                onPageChange={(nextPage) => {
                  setLoading(true);
                  loadAll(seasonFilter, nextPage, cyclePage.page);
                }}
              />
            </div>
          )}
        </div>
      )}

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title={t('crops.deleteTitle')}
        message={deleteTarget ? t('crops.deleteMsg', { crop: deleteTarget.cropName, farm: deleteTarget.farmName }) : ''}
        confirmLabel={t('common.confirmDelete')}
        loading={deleting}
        onCancel={() => !deleting && setDeleteTarget(null)}
        onConfirm={confirmDelete}
      />
    </div>
  );
}
