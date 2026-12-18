import { useCallback, useEffect, useMemo, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { useTranslation } from 'react-i18next';
import {
  AlertTriangle,
  Droplets,
  Edit3,
  Eye,
  Layers,
  Loader2,
  MapPin,
  Plus,
  RefreshCw,
  RotateCcw,
  Search,
  Trash2,
  X,
} from 'lucide-react';
import EmptyState from '../../components/EmptyState';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatCard from '../../components/StatCard';
import StatusAlert from '../../components/StatusAlert';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { StaggerGrid, StaggerItem } from '../../components/MotionPrimitives';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { farmService } from '../../services/farmService';
import { IRRIGATION_TYPES, LAND_UNITS, SOIL_TYPES } from '../../utils/constants';
import { extractApiError, formatDateTime, formatEnumLabel } from '../../utils/formatters';

const EMPTY_FARM = {
  farmName: '',
  landArea: '',
  landUnit: 'ACRE',
  soilType: 'ALLUVIAL',
  irrigationType: 'CANAL',
  state: '',
  district: '',
  village: '',
};

const EMPTY_FILTERS = {
  search: '',
  soilType: '',
  irrigationType: '',
  landUnit: '',
};

export default function FarmsPage() {
  const { t } = useTranslation();
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [loadingDetail, setLoadingDetail] = useState(false);
  const [farms, setFarms] = useState([]);
  const [filters, setFilters] = useState(EMPTY_FILTERS);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  // Form modal/panel state
  const [showForm, setShowForm] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(EMPTY_FARM);
  const [formError, setFormError] = useState('');

  // Individual details & delete confirmation modal state
  const [selectedFarm, setSelectedFarm] = useState(null);
  const [deleteTarget, setDeleteTarget] = useState(null);

  const loadFarms = useCallback(async () => {
    try {
      const res = await farmService.getAll();
      setFarms(res?.data || []);
      setError('');
    } catch (err) {
      setError(extractApiError(err, t('farms.errors.load')));
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) loadFarms();
    });
    return () => {
      active = false;
    };
  }, [loadFarms]);

  const handleRetry = () => {
    setError('');
    setLoading(true);
    loadFarms();
  };

  const filteredFarms = useMemo(() => {
    const q = filters.search.trim().toLowerCase();
    return farms.filter((f) => {
      const matchesQuery =
        !q ||
        f.farmName?.toLowerCase().includes(q) ||
        f.village?.toLowerCase().includes(q) ||
        f.district?.toLowerCase().includes(q) ||
        f.state?.toLowerCase().includes(q);
      const matchesSoil = !filters.soilType || f.soilType === filters.soilType;
      const matchesIrrigation = !filters.irrigationType || f.irrigationType === filters.irrigationType;
      const matchesUnit = !filters.landUnit || f.landUnit === filters.landUnit;
      return matchesQuery && matchesSoil && matchesIrrigation && matchesUnit;
    });
  }, [farms, filters]);

  const landSummaryText = useMemo(() => {
    if (farms.length === 0) return t('farms.zeroAcres');
    const totals = farms.reduce((acc, f) => {
      const u = f.landUnit || 'ACRE';
      acc[u] = (acc[u] || 0) + Number(f.landArea || 0);
      return acc;
    }, {});
    return Object.entries(totals)
      .map(([u, val]) => `${val.toFixed(2).replace(/\.00$/, '')} ${formatEnumLabel(u)}`)
      .join(' · ');
  }, [farms, t]);

  const openCreate = () => {
    setEditingId(null);
    setForm(EMPTY_FARM);
    setFormError('');
    setShowForm(true);
  };

  const openEdit = (farm) => {
    setEditingId(farm.id);
    setForm({
      farmName: farm.farmName || '',
      landArea: farm.landArea != null ? String(farm.landArea) : '',
      landUnit: farm.landUnit || 'ACRE',
      soilType: farm.soilType || 'ALLUVIAL',
      irrigationType: farm.irrigationType || 'CANAL',
      state: farm.state || '',
      district: farm.district || '',
      village: farm.village || '',
    });
    setFormError('');
    setSelectedFarm(null);
    setShowForm(true);
  };

  const handleViewDetails = async (farmId) => {
    setLoadingDetail(true);
    setError('');
    try {
      const res = await farmService.getById(farmId);
      setSelectedFarm(res?.data || null);
    } catch (err) {
      setError(extractApiError(err, t('farms.errors.detail')));
    } finally {
      setLoadingDetail(false);
    }
  };

  const validateForm = () => {
    if (!form.farmName.trim()) return t('farms.errors.nameRequired');
    if (form.farmName.trim().length > 120) return t('farms.errors.nameLength');
    const areaNum = Number(form.landArea);
    if (!form.landArea || Number.isNaN(areaNum) || areaNum <= 0) {
      return t('farms.errors.areaInvalid');
    }
    if (!form.landUnit || !LAND_UNITS.includes(form.landUnit)) return t('farms.errors.unitInvalid');
    if (!form.soilType || !SOIL_TYPES.includes(form.soilType)) return t('farms.errors.soilInvalid');
    if (!form.irrigationType || !IRRIGATION_TYPES.includes(form.irrigationType)) {
      return t('farms.errors.irrigationInvalid');
    }
    if (!form.state.trim() || !form.district.trim() || !form.village.trim()) {
      return t('farms.errors.locationRequired');
    }
    if (form.state.trim().length > 100 || form.district.trim().length > 100 || form.village.trim().length > 100) {
      return t('farms.errors.locationLength');
    }
    return '';
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setFormError('');
    setError('');
    setSuccess('');

    const validationMsg = validateForm();
    if (validationMsg) {
      setFormError(validationMsg);
      return;
    }

    setSaving(true);
    try {
      const payload = {
        farmName: form.farmName.trim(),
        landArea: Number(form.landArea),
        landUnit: form.landUnit,
        soilType: form.soilType,
        irrigationType: form.irrigationType,
        state: form.state.trim(),
        district: form.district.trim(),
        village: form.village.trim(),
      };
      if (editingId) {
        await farmService.update(editingId, payload);
        setSuccess(t('farms.messages.updated'));
      } else {
        await farmService.create(payload);
        setSuccess(t('farms.messages.created'));
      }
      setShowForm(false);
      setEditingId(null);
      await loadFarms();
    } catch (err) {
      setFormError(extractApiError(err, t('farms.errors.save')));
    } finally {
      setSaving(false);
    }
  };

  const confirmDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    setError('');
    setSuccess('');
    try {
      await farmService.remove(deleteTarget.id);
      setSuccess(t('farms.messages.deleted', { name: deleteTarget.farmName }));
      if (selectedFarm?.id === deleteTarget.id) {
        setSelectedFarm(null);
      }
      setDeleteTarget(null);
      await loadFarms();
    } catch (err) {
      setError(extractApiError(err, t('farms.errors.delete')));
      setDeleteTarget(null);
    } finally {
      setDeleting(false);
    }
  };

  const hasActiveFilters =
    Boolean(filters.search || filters.soilType || filters.irrigationType || filters.landUnit);

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.unsplashSoilLines}
        fallbackImage={AGRI_MEDIA.tractorFarmland}
        badge={t('farms.badge')}
        title={t('farms.title')}
        subtitle={t('farms.subtitle')}
        action={
          <button type="button" onClick={openCreate} className="kn-btn-primary">
            <Plus className="h-4 w-4" />
            {t('farms.addFarm')}
          </button>
        }
      />

      {error && (
        <div className="space-y-2">
          <StatusAlert type="error" message={error} onClose={() => setError('')} />
          <button type="button" onClick={handleRetry} className="kn-btn-secondary text-xs py-1.5">
            <RefreshCw className="h-3.5 w-3.5" />
            {t('common.retry')}
          </button>
        </div>
      )}
      {success && <StatusAlert type="success" message={success} onClose={() => setSuccess('')} />}

      {/* Real Farm Summary Row */}
      <div className="grid gap-4 sm:grid-cols-3">
        <StatCard
          title={t('farms.statRegistered')}
          value={farms.length}
          subtitle={t('farms.statRegisteredSub')}
          icon={MapPin}
          tone="teal"
        />
        <StatCard
          title={t('farms.statLandArea')}
          value={landSummaryText}
          subtitle={t('farms.statLandAreaSub')}
          icon={Layers}
          tone="herb"
        />
        <StatCard
          title={t('farms.statShowing')}
          value={filteredFarms.length}
          subtitle={hasActiveFilters ? t('farms.statShowingFiltered') : t('farms.statShowingAll')}
          icon={Droplets}
          tone="terracotta"
        />
      </div>

      {/* Add / Edit Farm Form */}
      <AnimatePresence>
        {showForm && (
          <motion.div
            initial={{ opacity: 0, y: -10 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -10 }}
            className="kn-card p-6"
          >
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-lg font-bold text-[#164E4A]">
                {editingId ? t('farms.editFormTitle') : t('farms.createFormTitle')}
              </h2>
              <button
                type="button"
                onClick={() => setShowForm(false)}
                className="text-[#657C52] hover:text-[#164E4A] cursor-pointer"
                aria-label={t('farms.closeFormAria')}
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {formError && (
              <div className="mb-4">
                <StatusAlert type="error" message={formError} onClose={() => setFormError('')} />
              </div>
            )}

            <form onSubmit={handleSubmit} className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4" noValidate>
              <div className="sm:col-span-2">
                <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('farms.farmNameLabel')}</label>
                <input
                  type="text"
                  maxLength={120}
                  required
                  value={form.farmName}
                  onChange={(e) => setForm((p) => ({ ...p, farmName: e.target.value }))}
                  placeholder={t('farms.farmNamePlaceholder')}
                  className="kn-input"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('farms.landAreaLabel')}</label>
                <input
                  type="number"
                  step="0.01"
                  min="0.01"
                  required
                  placeholder={t('farms.landAreaPlaceholder')}
                  value={form.landArea}
                  onChange={(e) => setForm((p) => ({ ...p, landArea: e.target.value }))}
                  className="kn-input"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('farms.landUnitLabel')}</label>
                <select
                  value={form.landUnit}
                  onChange={(e) => setForm((p) => ({ ...p, landUnit: e.target.value }))}
                  className="kn-input"
                >
                  {LAND_UNITS.map((u) => (
                    <option key={u} value={u}>{formatEnumLabel(u)}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('farms.soilTypeLabel')}</label>
                <select
                  value={form.soilType}
                  onChange={(e) => setForm((p) => ({ ...p, soilType: e.target.value }))}
                  className="kn-input"
                >
                  {SOIL_TYPES.map((s) => (
                    <option key={s} value={s}>{formatEnumLabel(s)}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('farms.irrigationTypeLabel')}</label>
                <select
                  value={form.irrigationType}
                  onChange={(e) => setForm((p) => ({ ...p, irrigationType: e.target.value }))}
                  className="kn-input"
                >
                  {IRRIGATION_TYPES.map((i) => (
                    <option key={i} value={i}>{formatEnumLabel(i)}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('farms.stateLabel')}</label>
                <input
                  type="text"
                  maxLength={100}
                  required
                  placeholder={t('farms.statePlaceholder')}
                  value={form.state}
                  onChange={(e) => setForm((p) => ({ ...p, state: e.target.value }))}
                  className="kn-input"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('farms.districtLabel')}</label>
                <input
                  type="text"
                  maxLength={100}
                  required
                  placeholder={t('farms.districtPlaceholder')}
                  value={form.district}
                  onChange={(e) => setForm((p) => ({ ...p, district: e.target.value }))}
                  className="kn-input"
                />
              </div>
              <div className="sm:col-span-2">
                <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('farms.villageLabel')}</label>
                <input
                  type="text"
                  maxLength={100}
                  required
                  placeholder={t('farms.villagePlaceholder')}
                  value={form.village}
                  onChange={(e) => setForm((p) => ({ ...p, village: e.target.value }))}
                  className="kn-input"
                />
              </div>
              <div className="sm:col-span-2 lg:col-span-4 flex justify-end gap-3 pt-2">
                <button type="button" onClick={() => setShowForm(false)} className="kn-btn-secondary">
                  {t('common.cancel')}
                </button>
                <button type="submit" disabled={saving} className="kn-btn-primary">
                  {saving && <Loader2 className="h-4 w-4 animate-spin" />}
                  {editingId ? t('farms.updateFarm') : t('farms.saveFarm')}
                </button>
              </div>
            </form>
          </motion.div>
        )}
      </AnimatePresence>

      {/* Search and Attribute Filters */}
      <div className="kn-card p-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-12">
        <div className="relative lg:col-span-4">
          <Search className="h-4 w-4 text-[#657C52] absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            className="kn-input pl-10"
            placeholder={t('farms.searchPlaceholder')}
            value={filters.search}
            onChange={(e) => setFilters((p) => ({ ...p, search: e.target.value }))}
          />
        </div>
        <div className="lg:col-span-3">
          <select
            className="kn-input"
            value={filters.soilType}
            onChange={(e) => setFilters((p) => ({ ...p, soilType: e.target.value }))}
            aria-label={t('farms.allSoilTypes')}
          >
            <option value="">{t('farms.allSoilTypes')}</option>
            {SOIL_TYPES.map((s) => (
              <option key={s} value={s}>{formatEnumLabel(s)}</option>
            ))}
          </select>
        </div>
        <div className="lg:col-span-3">
          <select
            className="kn-input"
            value={filters.irrigationType}
            onChange={(e) => setFilters((p) => ({ ...p, irrigationType: e.target.value }))}
            aria-label={t('farms.allIrrigationMethods')}
          >
            <option value="">{t('farms.allIrrigationMethods')}</option>
            {IRRIGATION_TYPES.map((i) => (
              <option key={i} value={i}>{formatEnumLabel(i)}</option>
            ))}
          </select>
        </div>
        <div className="lg:col-span-2 flex gap-2">
          <select
            className="kn-input flex-1"
            value={filters.landUnit}
            onChange={(e) => setFilters((p) => ({ ...p, landUnit: e.target.value }))}
            aria-label={t('farms.allUnits')}
          >
            <option value="">{t('farms.allUnits')}</option>
            {LAND_UNITS.map((u) => (
              <option key={u} value={u}>{formatEnumLabel(u)}</option>
            ))}
          </select>
          {hasActiveFilters && (
            <button
              type="button"
              onClick={() => setFilters(EMPTY_FILTERS)}
              className="kn-btn-secondary px-3"
              title={t('farms.resetFilters')}
              aria-label={t('farms.resetFilters')}
            >
              <RotateCcw className="h-4 w-4" />
            </button>
          )}
        </div>
      </div>

      {/* Farm List */}
      {loading ? (
        <LoadingSpinner label={t('farms.loading')} />
      ) : farms.length === 0 ? (
        <EmptyState
          icon={MapPin}
          image={AGRI_MEDIA.tractorFarmland}
          title={t('farms.emptyTitle')}
          description={t('farms.emptyDesc')}
          action={
            <button type="button" onClick={openCreate} className="kn-btn-primary">
              <Plus className="h-4 w-4" />
              {t('farms.addFirstFarm')}
            </button>
          }
        />
      ) : filteredFarms.length === 0 ? (
        <EmptyState
          icon={Search}
          image={AGRI_MEDIA.maizeFarmland}
          title={t('farms.emptyFilterTitle')}
          description={t('farms.emptyFilterDesc')}
          action={
            <button type="button" onClick={() => setFilters(EMPTY_FILTERS)} className="kn-btn-secondary">
              {t('farms.clearFilters')}
            </button>
          }
        />
      ) : (
        <StaggerGrid className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {filteredFarms.map((farm) => (
            <StaggerItem key={farm.id} className="kn-card p-5 flex flex-col justify-between gap-4">
              <div>
                <div className="flex items-start justify-between gap-2">
                  <h3 className="text-base font-bold text-[#164E4A]">{farm.farmName}</h3>
                  <span className="rounded-full bg-[#164E4A] px-2.5 py-0.5 text-xs font-semibold text-[#E8DCC4] shrink-0">
                    {farm.landArea} {formatEnumLabel(farm.landUnit)}
                  </span>
                </div>
                <p className="mt-1 text-xs text-[#657C52]">
                  {farm.village}, {farm.district}, {farm.state}
                </p>
                <div className="mt-4 grid grid-cols-2 gap-2 text-xs">
                  <div className="rounded-xl bg-[#E1D2B1] border border-[#D8C39A] p-2.5">
                    <span className="text-[#657C52] block">{t('farms.soilTypeShort')}</span>
                    <span className="font-bold text-[#164E4A]">{formatEnumLabel(farm.soilType)}</span>
                  </div>
                  <div className="rounded-xl bg-[#E1D2B1] border border-[#D8C39A] p-2.5">
                    <span className="text-[#657C52] block">{t('farms.irrigationShort')}</span>
                    <span className="font-bold text-[#164E4A]">{formatEnumLabel(farm.irrigationType)}</span>
                  </div>
                </div>
              </div>
              <div className="flex flex-wrap items-center justify-between gap-2 border-t border-[#D8C39A] pt-3">
                <button
                  type="button"
                  onClick={() => handleViewDetails(farm.id)}
                  className="inline-flex items-center gap-1 rounded-lg px-2.5 py-1.5 text-xs font-bold text-[#657C52] hover:bg-[#D8C39A] hover:text-[#164E4A] cursor-pointer"
                >
                  <Eye className="h-3.5 w-3.5" />
                  {t('common.details')}
                </button>
                <div className="flex items-center gap-1">
                  <button
                    type="button"
                    onClick={() => openEdit(farm)}
                    className="inline-flex items-center gap-1 rounded-lg px-2.5 py-1.5 text-xs font-bold text-[#164E4A] hover:bg-[#D8C39A] cursor-pointer"
                  >
                    <Edit3 className="h-3.5 w-3.5" />
                    {t('common.edit')}
                  </button>
                  <button
                    type="button"
                    onClick={() => setDeleteTarget(farm)}
                    className="inline-flex items-center gap-1 rounded-lg px-2.5 py-1.5 text-xs font-bold text-[#C47752] hover:bg-[#C47752]/15 cursor-pointer"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                    {t('common.delete')}
                  </button>
                </div>
              </div>
            </StaggerItem>
          ))}
        </StaggerGrid>
      )}

      {/* Individual Farm Details Modal */}
      <AnimatePresence>
        {(selectedFarm || loadingDetail) && (
          <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              className="fixed inset-0 bg-[#373B32]/65 backdrop-blur-xs"
              onClick={() => !loadingDetail && setSelectedFarm(null)}
            />
            <motion.div
              initial={{ opacity: 0, scale: 0.96, y: 12 }}
              animate={{ opacity: 1, scale: 1, y: 0 }}
              exit={{ opacity: 0, scale: 0.96, y: 12 }}
              className="relative z-10 w-full max-w-lg kn-card p-6 space-y-5 shadow-2xl"
            >
              {loadingDetail ? (
                <LoadingSpinner label={t('farms.loadingRecord')} />
              ) : (
                selectedFarm && (
                  <>
                    <div className="flex items-start justify-between gap-3 border-b border-[#D8C39A] pb-3">
                      <div>
                        <span className="text-[11px] font-bold uppercase tracking-wider text-[#657C52]">
                          {t('farms.farmId', { id: selectedFarm.id })}
                        </span>
                        <h2 className="text-xl font-extrabold text-[#164E4A] mt-0.5">
                          {selectedFarm.farmName}
                        </h2>
                        <p className="text-xs text-[#657C52]">
                          {t('farms.owner', { name: selectedFarm.farmerName })}
                        </p>
                      </div>
                      <button
                        type="button"
                        onClick={() => setSelectedFarm(null)}
                        className="p-1.5 rounded-lg text-[#657C52] hover:bg-[#D8C39A] cursor-pointer"
                        aria-label={t('farms.closeDetailsAria')}
                      >
                        <X className="h-5 w-5" />
                      </button>
                    </div>

                    <div className="grid grid-cols-2 gap-3 text-xs">
                      <div className="rounded-xl bg-[#E1D2B1] border border-[#D8C39A] p-3">
                        <span className="text-[#657C52] block">{t('farms.landAreaCard')}</span>
                        <span className="text-sm font-bold text-[#164E4A]">
                          {selectedFarm.landArea} {formatEnumLabel(selectedFarm.landUnit)}
                        </span>
                      </div>
                      <div className="rounded-xl bg-[#E1D2B1] border border-[#D8C39A] p-3">
                        <span className="text-[#657C52] block">{t('farms.soilClassCard')}</span>
                        <span className="text-sm font-bold text-[#164E4A]">
                          {formatEnumLabel(selectedFarm.soilType)}
                        </span>
                      </div>
                      <div className="rounded-xl bg-[#E1D2B1] border border-[#D8C39A] p-3">
                        <span className="text-[#657C52] block">{t('farms.irrigationCard')}</span>
                        <span className="text-sm font-bold text-[#164E4A]">
                          {formatEnumLabel(selectedFarm.irrigationType)}
                        </span>
                      </div>
                      <div className="rounded-xl bg-[#E1D2B1] border border-[#D8C39A] p-3">
                        <span className="text-[#657C52] block">{t('farms.locationCard')}</span>
                        <span className="text-sm font-bold text-[#164E4A]">
                          {selectedFarm.village}, {selectedFarm.district}, {selectedFarm.state}
                        </span>
                      </div>
                    </div>

                    <div className="flex flex-wrap justify-between gap-2 text-[11px] text-[#657C52]">
                      <span>{t('common.created')}: {formatDateTime(selectedFarm.createdAt)}</span>
                      <span>{t('common.updated')}: {formatDateTime(selectedFarm.updatedAt)}</span>
                    </div>

                    <div className="flex justify-end gap-2 border-t border-[#D8C39A] pt-4">
                      <button
                        type="button"
                        onClick={() => openEdit(selectedFarm)}
                        className="kn-btn-secondary"
                      >
                        <Edit3 className="h-4 w-4" />
                        {t('farms.editFarmBtn')}
                      </button>
                      <button
                        type="button"
                        onClick={() => setDeleteTarget(selectedFarm)}
                        className="kn-btn-primary"
                      >
                        <Trash2 className="h-4 w-4" />
                        {t('farms.deleteFarmBtn')}
                      </button>
                    </div>
                  </>
                )
              )}
            </motion.div>
          </div>
        )}
      </AnimatePresence>

      {/* Delete Confirmation Modal */}
      <AnimatePresence>
        {deleteTarget && (
          <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              className="fixed inset-0 bg-[#373B32]/65 backdrop-blur-xs"
              onClick={() => !deleting && setDeleteTarget(null)}
            />
            <motion.div
              initial={{ opacity: 0, scale: 0.96, y: 12 }}
              animate={{ opacity: 1, scale: 1, y: 0 }}
              exit={{ opacity: 0, scale: 0.96, y: 12 }}
              className="relative z-10 w-full max-w-md kn-card p-6 space-y-4 shadow-2xl border-[#C47752]"
            >
              <div className="flex items-start gap-3">
                <div className="h-10 w-10 rounded-xl bg-[#C47752]/20 text-[#C47752] flex items-center justify-center shrink-0">
                  <AlertTriangle className="h-5 w-5" />
                </div>
                <div>
                  <h2 className="text-lg font-bold text-[#164E4A]">{t('farms.deleteTitle')}</h2>
                  <p className="mt-1 text-sm text-[#373B32]">
                    {t('farms.deletePromptPrefix')}
                    <span className="font-bold text-[#164E4A]">{deleteTarget.farmName}</span> (
                    {deleteTarget.village}, {deleteTarget.district})?
                  </p>
                </div>
              </div>

              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  disabled={deleting}
                  onClick={() => setDeleteTarget(null)}
                  className="kn-btn-secondary"
                >
                  {t('common.cancel')}
                </button>
                <button
                  type="button"
                  disabled={deleting}
                  onClick={confirmDelete}
                  className="kn-btn-primary"
                >
                  {deleting && <Loader2 className="h-4 w-4 animate-spin" />}
                  {deleting ? t('common.deleting') : t('common.confirmDelete')}
                </button>
              </div>
            </motion.div>
          </div>
        )}
      </AnimatePresence>
    </div>
  );
}
