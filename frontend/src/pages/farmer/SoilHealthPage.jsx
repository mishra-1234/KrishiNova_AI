import { useCallback, useEffect, useState } from 'react';
import { Edit3, Eye, Layers, Loader2, Plus, RefreshCw, Trash2, X } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import ConfirmDialog from '../../components/ConfirmDialog';
import EmptyState from '../../components/EmptyState';
import LoadingSpinner from '../../components/LoadingSpinner';
import PaginationBar from '../../components/PaginationBar';
import StatusAlert from '../../components/StatusAlert';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { farmService } from '../../services/farmService';
import { soilService } from '../../services/soilService';
import { SOIL_TYPES } from '../../utils/constants';
import { extractApiError, formatDateTime, formatEnumLabel } from '../../utils/formatters';

const INITIAL_SOIL = {
  farmId: '',
  soilType: 'ALLUVIAL',
  phValue: '',
  nitrogen: '',
  phosphorus: '',
  potassium: '',
  organicCarbon: '',
  electricalConductivity: '',
  moisture: '',
};

export default function SoilHealthPage() {
  const { t } = useTranslation();
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [farms, setFarms] = useState([]);
  const [records, setRecords] = useState([]);
  const [pageInfo, setPageInfo] = useState({ page: 0, totalPages: 0, totalElements: 0 });
  const [filterFarmId, setFilterFarmId] = useState('');
  const [showForm, setShowForm] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(INITIAL_SOIL);
  const [selectedRecord, setSelectedRecord] = useState(null);
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadData = useCallback(async (farmFilter = filterFarmId, page = 0) => {
    try {
      const farmsRes = await farmService.getAll();
      const farmList = farmsRes?.data || [];
      setFarms(farmList);

      if (farmFilter) {
        const res = await soilService.getByFarm(farmFilter);
        const list = res?.data || [];
        setRecords(list);
        setPageInfo({ page: 0, totalPages: 1, totalElements: list.length });
      } else {
        const res = await soilService.getAll(page, 10);
        const pageData = res?.data;
        setRecords(pageData?.content || []);
        setPageInfo({
          page: pageData?.page ?? 0,
          totalPages: pageData?.totalPages ?? 0,
          totalElements: pageData?.totalElements ?? 0,
        });
      }
      setError('');
    } catch (err) {
      setError(extractApiError(err, t('soil.errors.load')));
    } finally {
      setLoading(false);
    }
  }, [filterFarmId, t]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) loadData('', 0);
    });
    return () => {
      active = false;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleRetry = () => {
    setError('');
    setLoading(true);
    loadData(filterFarmId, pageInfo.page);
  };

  const openCreate = () => {
    setEditingId(null);
    setForm({
      ...INITIAL_SOIL,
      farmId: farms[0]?.id ? String(farms[0].id) : '',
      soilType: farms[0]?.soilType || 'ALLUVIAL',
    });
    setShowForm(true);
  };

  const openEdit = (rec) => {
    setEditingId(rec.id);
    setForm({
      farmId: String(rec.farmId),
      soilType: rec.soilType,
      phValue: String(rec.phValue),
      nitrogen: String(rec.nitrogen),
      phosphorus: String(rec.phosphorus),
      potassium: String(rec.potassium),
      organicCarbon: rec.organicCarbon != null ? String(rec.organicCarbon) : '',
      electricalConductivity: rec.electricalConductivity != null ? String(rec.electricalConductivity) : '',
      moisture: rec.moisture != null ? String(rec.moisture) : '',
    });
    setSelectedRecord(null);
    setShowForm(true);
  };

  const handleViewDetail = async (id) => {
    setError('');
    try {
      const res = await soilService.getById(id);
      setSelectedRecord(res?.data || null);
    } catch (err) {
      setError(extractApiError(err, t('soil.errors.detail')));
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
        soilType: form.soilType,
        phValue: Number(form.phValue),
        nitrogen: Number(form.nitrogen),
        phosphorus: Number(form.phosphorus),
        potassium: Number(form.potassium),
        organicCarbon: form.organicCarbon !== '' ? Number(form.organicCarbon) : null,
        electricalConductivity: form.electricalConductivity !== '' ? Number(form.electricalConductivity) : null,
        moisture: form.moisture !== '' ? Number(form.moisture) : null,
      };
      if (editingId) {
        await soilService.update(editingId, payload);
        setSuccess(t('soil.messages.updated'));
      } else {
        await soilService.create(payload);
        setSuccess(t('soil.messages.created'));
      }
      setShowForm(false);
      await loadData(filterFarmId, 0);
    } catch (err) {
      setError(extractApiError(err, t('soil.errors.save')));
    } finally {
      setSaving(false);
    }
  };

  const confirmDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    setError('');
    try {
      await soilService.remove(deleteTarget.id);
      setSuccess(t('soil.messages.deleted'));
      if (selectedRecord?.id === deleteTarget.id) setSelectedRecord(null);
      setDeleteTarget(null);
      await loadData(filterFarmId, pageInfo.page);
    } catch (err) {
      setError(extractApiError(err, t('soil.errors.delete')));
      setDeleteTarget(null);
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.soilSeedlings}
        badge={t('soil.badge')}
        title={t('soil.title')}
        subtitle={t('soil.subtitle')}
        action={
          <div className="flex flex-wrap items-center gap-2">
            <select
              value={filterFarmId}
              onChange={(e) => {
                setFilterFarmId(e.target.value);
                setLoading(true);
                loadData(e.target.value, 0);
              }}
              className="kn-input w-auto"
              aria-label={t('soil.filterFarmAria')}
            >
              <option value="">{t('soil.allFarms')}</option>
              {farms.map((f) => (
                <option key={f.id} value={f.id}>{f.farmName}</option>
              ))}
            </select>
            <button type="button" onClick={openCreate} disabled={farms.length === 0} className="kn-btn-primary">
              <Plus className="h-4 w-4" />
              {t('soil.logTest')}
            </button>
          </div>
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

      {showForm && (
        <div className="kn-card p-6">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-lg font-bold text-[#164E4A]">{editingId ? t('soil.editRecord') : t('soil.newTest')}</h2>
            <button type="button" onClick={() => setShowForm(false)} className="text-[#657C52] hover:text-[#164E4A] cursor-pointer">
              <X className="h-5 w-5" />
            </button>
          </div>
          <form onSubmit={handleSubmit} className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <div>
              <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('soil.farmLabel')}</label>
              <select
                required
                value={form.farmId}
                onChange={(e) => setForm((p) => ({ ...p, farmId: e.target.value }))}
                className="kn-input"
              >
                {farms.map((f) => (
                  <option key={f.id} value={f.id}>{f.farmName}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('soil.soilTypeLabel')}</label>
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
              <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('soil.phLabel')}</label>
              <input
                type="number" step="0.1" min="0" max="14" required
                value={form.phValue}
                onChange={(e) => setForm((p) => ({ ...p, phValue: e.target.value }))}
                className="kn-input"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('soil.nitrogenLabel')}</label>
              <input
                type="number" step="0.1" min="0" required
                value={form.nitrogen}
                onChange={(e) => setForm((p) => ({ ...p, nitrogen: e.target.value }))}
                className="kn-input"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('soil.phosphorusLabel')}</label>
              <input
                type="number" step="0.1" min="0" required
                value={form.phosphorus}
                onChange={(e) => setForm((p) => ({ ...p, phosphorus: e.target.value }))}
                className="kn-input"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('soil.potassiumLabel')}</label>
              <input
                type="number" step="0.1" min="0" required
                value={form.potassium}
                onChange={(e) => setForm((p) => ({ ...p, potassium: e.target.value }))}
                className="kn-input"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('soil.organicCarbonLabel')}</label>
              <input
                type="number" step="0.01" min="0"
                value={form.organicCarbon}
                onChange={(e) => setForm((p) => ({ ...p, organicCarbon: e.target.value }))}
                className="kn-input"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-[#657C52] mb-1">{t('soil.ecMoistureLabel')}</label>
              <div className="grid grid-cols-2 gap-2">
                <input
                  type="number" step="0.01" min="0" placeholder={t('soil.ecPlaceholder')}
                  value={form.electricalConductivity}
                  onChange={(e) => setForm((p) => ({ ...p, electricalConductivity: e.target.value }))}
                  className="kn-input"
                />
                <input
                  type="number" step="0.1" min="0" max="100" placeholder={t('soil.moisturePlaceholder')}
                  value={form.moisture}
                  onChange={(e) => setForm((p) => ({ ...p, moisture: e.target.value }))}
                  className="kn-input"
                />
              </div>
            </div>
            <div className="sm:col-span-2 lg:col-span-4 flex justify-end gap-3 pt-2">
              <button type="button" onClick={() => setShowForm(false)} className="kn-btn-secondary">{t('common.cancel')}</button>
              <button type="submit" disabled={saving} className="kn-btn-primary">
                {saving && <Loader2 className="h-4 w-4 animate-spin" />}
                {t('soil.saveRecord')}
              </button>
            </div>
          </form>
        </div>
      )}

      {selectedRecord && (
        <div className="kn-card p-5 border-[#C47752] bg-[#E8DCC4]/60">
          <div className="flex items-start justify-between gap-2 mb-3">
            <div>
              <h2 className="text-base font-bold text-[#164E4A]">
                {t('soil.detailTitle', { id: selectedRecord.id, farm: selectedRecord.farmName })}
              </h2>
              <p className="text-xs text-[#657C52]">
                {t('soil.recordedAt', { date: formatDateTime(selectedRecord.recordedAt) })}
              </p>
            </div>
            <button
              type="button"
              onClick={() => setSelectedRecord(null)}
              className="p-1.5 rounded-lg text-[#657C52] hover:bg-[#D8C39A]"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
            <div className="rounded-xl bg-[#E1D2B1] border border-[#D8C39A] p-2.5">
              <span className="text-[#657C52] block">{t('soil.soilAndPh')}</span>
              <span className="font-bold text-[#164E4A]">{formatEnumLabel(selectedRecord.soilType)} · pH {selectedRecord.phValue}</span>
            </div>
            <div className="rounded-xl bg-[#E1D2B1] border border-[#D8C39A] p-2.5">
              <span className="text-[#657C52] block">{t('soil.npkUnit')}</span>
              <span className="font-bold text-[#164E4A]">{selectedRecord.nitrogen} / {selectedRecord.phosphorus} / {selectedRecord.potassium}</span>
            </div>
            <div className="rounded-xl bg-[#E1D2B1] border border-[#D8C39A] p-2.5">
              <span className="text-[#657C52] block">{t('soil.ocAndEc')}</span>
              <span className="font-bold text-[#164E4A]">
                {selectedRecord.organicCarbon ?? '-'}% / {selectedRecord.electricalConductivity ?? '-'}
              </span>
            </div>
            <div className="rounded-xl bg-[#E1D2B1] border border-[#D8C39A] p-2.5">
              <span className="text-[#657C52] block">{t('soil.moisture')}</span>
              <span className="font-bold text-[#164E4A]">{selectedRecord.moisture != null ? `${selectedRecord.moisture}%` : '-'}</span>
            </div>
          </div>
        </div>
      )}

      {loading ? (
        <LoadingSpinner label={t('soil.loading')} />
      ) : records.length === 0 ? (
        <EmptyState
          icon={Layers}
          image={AGRI_MEDIA.unsplashSoilLines}
          fallbackImage={AGRI_MEDIA.soilSeedlings}
          title={t('soil.emptyTitle')}
          description={farms.length === 0 ? t('soil.emptyDescNoFarms') : t('soil.emptyDescWithFarms')}
        />
      ) : (
        <div className="space-y-4">
          <div className="kn-card overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="kn-table-head text-xs uppercase">
                <tr>
                  <th className="px-4 py-3">{t('soil.colFarm')}</th>
                  <th className="px-4 py-3">{t('soil.colSoil')}</th>
                  <th className="px-4 py-3">{t('soil.colPh')}</th>
                  <th className="px-4 py-3">{t('soil.colNpk')}</th>
                  <th className="px-4 py-3">{t('soil.colMoisture')}</th>
                  <th className="px-4 py-3">{t('soil.colRecorded')}</th>
                  <th className="px-4 py-3 text-right">{t('common.actions')}</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#D8C39A]">
                {records.map((rec) => (
                  <tr key={rec.id} className="hover:bg-[#E8DCC4]/40">
                    <td className="px-4 py-3 font-bold text-[#164E4A]">{rec.farmName}</td>
                    <td className="px-4 py-3 text-[#373B32]">{formatEnumLabel(rec.soilType)}</td>
                    <td className="px-4 py-3 font-bold text-[#C47752]">{rec.phValue}</td>
                    <td className="px-4 py-3 text-[#373B32]">{rec.nitrogen} / {rec.phosphorus} / {rec.potassium}</td>
                    <td className="px-4 py-3 text-[#373B32]">{rec.moisture != null ? `${rec.moisture}%` : '-'}</td>
                    <td className="px-4 py-3 text-xs text-[#657C52]">{formatDateTime(rec.recordedAt)}</td>
                    <td className="px-4 py-3 text-right space-x-2">
                      <button type="button" onClick={() => handleViewDetail(rec.id)} className="text-[#657C52] hover:underline text-xs font-bold cursor-pointer">
                        <Eye className="h-3.5 w-3.5 inline mr-1" />{t('common.view')}
                      </button>
                      <button type="button" onClick={() => openEdit(rec)} className="text-[#164E4A] hover:underline text-xs font-bold cursor-pointer">
                        <Edit3 className="h-3.5 w-3.5 inline mr-1" />{t('common.edit')}
                      </button>
                      <button type="button" onClick={() => setDeleteTarget(rec)} className="text-[#C47752] hover:underline text-xs font-bold cursor-pointer">
                        <Trash2 className="h-3.5 w-3.5 inline mr-1" />{t('common.delete')}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {!filterFarmId && (
            <PaginationBar
              page={pageInfo.page}
              totalPages={pageInfo.totalPages}
              totalElements={pageInfo.totalElements}
              onPageChange={(nextPage) => {
                setLoading(true);
                loadData('', nextPage);
              }}
            />
          )}
        </div>
      )}

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title={t('soil.deleteTitle')}
        message={deleteTarget ? t('soil.deleteMsg', { id: deleteTarget.id, farm: deleteTarget.farmName }) : ''}
        confirmLabel={t('common.confirmDelete')}
        loading={deleting}
        onCancel={() => !deleting && setDeleteTarget(null)}
        onConfirm={confirmDelete}
      />
    </div>
  );
}
