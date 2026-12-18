import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Calendar,
  CalendarCheck2,
  CheckCircle2,
  Eye,
  List,
  Pencil,
  Plus,
  RefreshCw,
  Trash2,
  X,
} from 'lucide-react';
import { useTranslation } from 'react-i18next';
import ConfirmDialog from '../../components/ConfirmDialog';
import EmptyState from '../../components/EmptyState';
import LoadingSpinner from '../../components/LoadingSpinner';
import PaginationBar from '../../components/PaginationBar';
import StatusAlert from '../../components/StatusAlert';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { farmService } from '../../services/farmService';
import { cropService } from '../../services/cropService';
import { operationsService } from '../../services/operationsService';
import { ACTIVITY_STATUSES, ACTIVITY_TYPES, PRIORITIES } from '../../utils/constants';
import { extractApiError, formatDate, formatDateTime, formatEnumLabel, formatNumber } from '../../utils/formatters';

const EMPTY_FORM = {
  farmId: '',
  cropCycleId: '',
  title: '',
  description: '',
  activityType: 'IRRIGATION',
  scheduledDate: '',
  status: 'PENDING',
  priority: 'MEDIUM',
};

export default function FarmPlannerPage() {
  const { t } = useTranslation();
  const [farms, setFarms] = useState([]);
  const [cycles, setCycles] = useState([]);
  const [activities, setActivities] = useState([]);
  const [pageInfo, setPageInfo] = useState({ page: 0, totalPages: 0, totalElements: 0 });
  const [viewMode, setViewMode] = useState('list');
  const [farmFilter, setFarmFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [form, setForm] = useState(EMPTY_FORM);
  const [editingId, setEditingId] = useState(null);
  const [showForm, setShowForm] = useState(false);
  const [selectedActivity, setSelectedActivity] = useState(null);
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadData = useCallback(async (page = 0) => {
    try {
      const [farmsRes, cyclesRes, actRes] = await Promise.all([
        farmService.getAll(),
        cropService.getCropCycles(0, 50),
        operationsService.getActivities(page, 15),
      ]);
      const farmList = farmsRes?.data || [];
      const actPage = actRes?.data;
      setFarms(farmList);
      setCycles(cyclesRes?.data?.content || []);
      setActivities(actPage?.content || []);
      setPageInfo({
        page: actPage?.page ?? 0,
        totalPages: actPage?.totalPages ?? 0,
        totalElements: actPage?.totalElements ?? 0,
      });
      setError('');
      if (farmList[0]) {
        setForm((prev) => ({ ...prev, farmId: prev.farmId || String(farmList[0].id) }));
      }
    } catch (err) {
      setError(extractApiError(err, t('planner.errors.load')));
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

  const filteredActivities = useMemo(() => {
    return activities.filter((item) => {
      const matchesFarm = !farmFilter || String(item.farmId) === farmFilter;
      const matchesStatus = !statusFilter || item.status === statusFilter;
      return matchesFarm && matchesStatus;
    });
  }, [activities, farmFilter, statusFilter]);

  const groupedByDate = useMemo(() => {
    const groups = {};
    filteredActivities.forEach((item) => {
      const key = item.scheduledDate || 'Unscheduled';
      if (!groups[key]) groups[key] = [];
      groups[key].push(item);
    });
    return Object.entries(groups).sort((a, b) => a[0].localeCompare(b[0]));
  }, [filteredActivities]);

  const openCreate = () => {
    setEditingId(null);
    setForm({
      ...EMPTY_FORM,
      farmId: farms[0] ? String(farms[0].id) : '',
    });
    setShowForm(true);
  };

  const openEdit = (item) => {
    setEditingId(item.id);
    setForm({
      farmId: item.farmId ? String(item.farmId) : '',
      cropCycleId: item.cropCycleId ? String(item.cropCycleId) : '',
      title: item.title || '',
      description: item.description || '',
      activityType: item.activityType || 'IRRIGATION',
      scheduledDate: item.scheduledDate || '',
      status: item.status || 'PENDING',
      priority: item.priority || 'MEDIUM',
    });
    setSelectedActivity(null);
    setShowForm(true);
  };

  const handleViewDetail = async (id) => {
    setError('');
    try {
      const res = await operationsService.getActivityById(id);
      setSelectedActivity(res?.data || null);
    } catch (err) {
      setError(extractApiError(err, t('planner.errors.detail')));
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    setSuccess('');
    try {
      const payload = {
        farmId: Number(form.farmId),
        cropCycleId: form.cropCycleId ? Number(form.cropCycleId) : null,
        title: form.title.trim(),
        description: form.description.trim() || null,
        activityType: form.activityType,
        scheduledDate: form.scheduledDate,
        status: form.status,
        priority: form.priority,
      };
      if (editingId) {
        await operationsService.updateActivity(editingId, payload);
        setSuccess(t('planner.messages.updated'));
      } else {
        await operationsService.createActivity(payload);
        setSuccess(t('planner.messages.created'));
      }
      setShowForm(false);
      setEditingId(null);
      await loadData(0);
    } catch (err) {
      setError(extractApiError(err, t('planner.errors.save')));
    } finally {
      setSubmitting(false);
    }
  };

  const handleMarkDone = async (item) => {
    setError('');
    try {
      await operationsService.updateActivity(item.id, {
        farmId: item.farmId,
        cropCycleId: item.cropCycleId || null,
        title: item.title,
        description: item.description || null,
        activityType: item.activityType,
        scheduledDate: item.scheduledDate,
        status: 'COMPLETED',
        priority: item.priority,
      });
      setSuccess(t('planner.messages.completed', { title: item.title }));
      await loadData(pageInfo.page);
    } catch (err) {
      setError(extractApiError(err, t('planner.errors.statusUpdate')));
    }
  };

  const confirmDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    setError('');
    try {
      await operationsService.deleteActivity(deleteTarget.id);
      setSuccess(t('planner.messages.deleted'));
      if (selectedActivity?.id === deleteTarget.id) setSelectedActivity(null);
      setDeleteTarget(null);
      await loadData(pageInfo.page);
    } catch (err) {
      setError(extractApiError(err, t('planner.errors.delete')));
      setDeleteTarget(null);
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.unsplashRiceLabor}
        fallbackImage={AGRI_MEDIA.tractorFarmland}
        badge={t('planner.badge')}
        title={t('planner.title')}
        subtitle={t('planner.subtitle')}
        action={
          <button type="button" onClick={openCreate} disabled={farms.length === 0} className="kn-btn-primary">
            <Plus className="h-4 w-4" />
            {t('planner.newActivity')}
          </button>
        }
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
      <StatusAlert type="success" message={success} onClose={() => setSuccess('')} />

      <div className="kn-card p-4 flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap gap-3">
          <select
            className="kn-input w-auto"
            value={farmFilter}
            onChange={(e) => setFarmFilter(e.target.value)}
            aria-label={t('planner.filterFarmAria')}
          >
            <option value="">{t('planner.allFarms')}</option>
            {farms.map((f) => (
              <option key={f.id} value={f.id}>{f.farmName}</option>
            ))}
          </select>
          <select
            className="kn-input w-auto"
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            aria-label={t('planner.filterStatusAria')}
          >
            <option value="">{t('planner.allStatuses')}</option>
            {ACTIVITY_STATUSES.map((s) => (
              <option key={s} value={s}>{formatEnumLabel(s)}</option>
            ))}
          </select>
        </div>

        <div className="flex gap-2">
          <button
            type="button"
            onClick={() => setViewMode('list')}
            className={viewMode === 'list' ? 'kn-btn-forest py-1.5 px-3 text-xs' : 'kn-btn-secondary py-1.5 px-3 text-xs'}
          >
            <List className="h-3.5 w-3.5" />
            {t('planner.viewList')}
          </button>
          <button
            type="button"
            onClick={() => setViewMode('calendar')}
            className={viewMode === 'calendar' ? 'kn-btn-forest py-1.5 px-3 text-xs' : 'kn-btn-secondary py-1.5 px-3 text-xs'}
          >
            <Calendar className="h-3.5 w-3.5" />
            {t('planner.viewByDate')}
          </button>
        </div>
      </div>

      {showForm && (
        <form onSubmit={handleSubmit} className="kn-card p-6 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-bold text-[#164E4A]">
              {editingId ? t('planner.editActivity') : t('planner.scheduleActivity')}
            </h2>
            <button
              type="button"
              onClick={() => setShowForm(false)}
              className="p-1.5 rounded-lg text-[#657C52] hover:bg-[#D8C39A]"
            >
              <X className="h-4 w-4" />
            </button>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div>
              <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('planner.farm')}</label>
              <select
                required
                className="kn-input"
                value={form.farmId}
                onChange={(e) => setForm({ ...form, farmId: e.target.value })}
              >
                <option value="">{t('planner.selectFarm')}</option>
                {farms.map((f) => (
                  <option key={f.id} value={f.id}>{f.farmName}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('planner.cropCycleOptional')}</label>
              <select
                className="kn-input"
                value={form.cropCycleId}
                onChange={(e) => setForm({ ...form, cropCycleId: e.target.value })}
              >
                <option value="">{t('common.none')}</option>
                {cycles.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.cropName} — {c.farmName}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('planner.scheduledDate')}</label>
              <input
                type="date"
                required
                className="kn-input"
                value={form.scheduledDate}
                onChange={(e) => setForm({ ...form, scheduledDate: e.target.value })}
              />
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-4 gap-4">
            <div className="md:col-span-2">
              <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('planner.titleLabel')}</label>
              <input
                type="text"
                required
                className="kn-input"
                placeholder={t('planner.titlePlaceholder')}
                value={form.title}
                onChange={(e) => setForm({ ...form, title: e.target.value })}
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('planner.activityType')}</label>
              <select
                className="kn-input"
                value={form.activityType}
                onChange={(e) => setForm({ ...form, activityType: e.target.value })}
              >
                {ACTIVITY_TYPES.map((type) => (
                  <option key={type} value={type}>{formatEnumLabel(type)}</option>
                ))}
              </select>
            </div>
            <div className="grid grid-cols-2 gap-2">
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('planner.priority')}</label>
                <select
                  className="kn-input"
                  value={form.priority}
                  onChange={(e) => setForm({ ...form, priority: e.target.value })}
                >
                  {PRIORITIES.map((p) => (
                    <option key={p} value={p}>{formatEnumLabel(p)}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('common.status')} *</label>
                <select
                  className="kn-input"
                  value={form.status}
                  onChange={(e) => setForm({ ...form, status: e.target.value })}
                >
                  {ACTIVITY_STATUSES.map((s) => (
                    <option key={s} value={s}>{formatEnumLabel(s)}</option>
                  ))}
                </select>
              </div>
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('planner.description')}</label>
            <textarea
              rows={2}
              className="kn-input"
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
            />
          </div>

          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setShowForm(false)} className="kn-btn-secondary">{t('common.cancel')}</button>
            <button type="submit" disabled={submitting} className="kn-btn-primary">
              {submitting ? t('common.saving') : editingId ? t('planner.updateActivity') : t('planner.saveActivity')}
            </button>
          </div>
        </form>
      )}

      {selectedActivity && (
        <div className="kn-card p-5 border-[#C47752] bg-[#E8DCC4]/60 space-y-2">
          <div className="flex items-start justify-between gap-2">
            <div>
              <h2 className="text-base font-bold text-[#164E4A]">{selectedActivity.title}</h2>
              <p className="text-xs text-[#657C52]">
                {t('planner.detailMeta', {
                  farm: selectedActivity.farmName,
                  date: formatDate(selectedActivity.scheduledDate),
                  type: formatEnumLabel(selectedActivity.activityType),
                })}
              </p>
            </div>
            <button type="button" onClick={() => setSelectedActivity(null)} className="p-1.5 rounded-lg text-[#657C52] hover:bg-[#D8C39A]">
              <X className="h-4 w-4" />
            </button>
          </div>
          {selectedActivity.description && <p className="text-sm text-[#373B32]">{selectedActivity.description}</p>}
          <p className="text-[11px] text-[#657C52]">
            {t('planner.detailStatus', {
              priority: formatEnumLabel(selectedActivity.priority),
              status: formatEnumLabel(selectedActivity.status),
            })}
            {selectedActivity.completedAt ? t('planner.completedAt', { date: formatDateTime(selectedActivity.completedAt) }) : ''}
          </p>
        </div>
      )}

      {loading ? (
        <LoadingSpinner label={t('planner.loading')} />
      ) : filteredActivities.length === 0 ? (
        <EmptyState
          icon={CalendarCheck2}
          image={AGRI_MEDIA.tractorFarmland}
          title={t('planner.emptyTitle')}
          description={t('planner.emptyDesc')}
          action={
            <button type="button" onClick={openCreate} disabled={farms.length === 0} className="kn-btn-primary">
              <Plus className="h-4 w-4" />
              {t('planner.scheduleFirst')}
            </button>
          }
        />
      ) : viewMode === 'calendar' ? (
        <div className="space-y-4">
          {groupedByDate.map(([dateKey, items]) => (
            <div key={dateKey} className="kn-card p-5 space-y-3">
              <div className="flex items-center justify-between border-b border-[#D8C39A] pb-2">
                <h3 className="text-sm font-extrabold text-[#164E4A] flex items-center gap-2">
                  <Calendar className="h-4 w-4 text-[#C47752]" />
                  {dateKey === 'Unscheduled' ? t('planner.unscheduled') : formatDate(dateKey)}
                </h3>
                <span className="text-xs font-semibold text-[#657C52]">
                  {t('planner.tasksCount', { count: formatNumber(items.length) })}
                </span>
              </div>
              <div className="space-y-2">
                {items.map((item) => (
                  <div key={item.id} className="rounded-xl bg-[#E1D2B1]/65 border border-[#D8C39A] p-3 flex flex-wrap items-center justify-between gap-2">
                    <div>
                      <p className="text-sm font-bold text-[#164E4A]">{item.title}</p>
                      <p className="text-xs text-[#657C52]">{item.farmName} · {formatEnumLabel(item.activityType)} · {formatEnumLabel(item.status)}</p>
                    </div>
                    <div className="flex items-center gap-1">
                      <button type="button" onClick={() => handleViewDetail(item.id)} className="p-1.5 rounded-lg text-[#657C52] hover:bg-[#D8C39A]" title={t('common.details')}>
                        <Eye className="h-4 w-4" />
                      </button>
                      <button type="button" onClick={() => openEdit(item)} className="p-1.5 rounded-lg text-[#164E4A] hover:bg-[#D8C39A]" title={t('common.edit')}>
                        <Pencil className="h-4 w-4" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          ))}
        </div>
      ) : (
        <div className="space-y-4">
          <div className="space-y-3">
            {filteredActivities.map((item) => (
              <div key={item.id} className="kn-card p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div className="space-y-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <h3 className="font-bold text-[#164E4A]">{item.title}</h3>
                    <span className="rounded-full bg-[#164E4A] px-2.5 py-0.5 text-xs font-medium text-[#E8DCC4]">
                      {formatEnumLabel(item.activityType)}
                    </span>
                    <span
                      className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                        item.status === 'COMPLETED'
                          ? 'bg-[#657C52]/25 text-[#164E4A]'
                          : item.status === 'CANCELLED'
                            ? 'bg-[#D8C39A] text-[#373B32]'
                            : 'bg-[#C47752]/20 text-[#373B32]'
                      }`}
                    >
                      {formatEnumLabel(item.status)}
                    </span>
                    <span className="rounded-full bg-[#D8C39A] px-2 py-0.5 text-[11px] font-medium text-[#373B32]">
                      {t('planner.priorityBadge', { priority: formatEnumLabel(item.priority) })}
                    </span>
                  </div>
                  <p className="text-xs text-[#657C52]">
                    <span className="font-bold text-[#164E4A]">{item.farmName}</span> · {t('planner.dueMeta', { date: formatDate(item.scheduledDate) })}
                  </p>
                  {item.description && <p className="text-sm text-[#373B32] pt-1">{item.description}</p>}
                </div>

                <div className="flex items-center gap-2 shrink-0">
                  {item.status !== 'COMPLETED' && (
                    <button
                      type="button"
                      onClick={() => handleMarkDone(item)}
                      className="kn-btn-secondary px-3 py-1.5 text-xs"
                    >
                      <CheckCircle2 className="h-3.5 w-3.5" />
                      {t('planner.complete')}
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={() => handleViewDetail(item.id)}
                    className="p-2 rounded-lg text-[#657C52] hover:bg-[#D8C39A] hover:text-[#164E4A]"
                    title={t('common.viewDetails')}
                  >
                    <Eye className="h-4 w-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => openEdit(item)}
                    className="p-2 rounded-lg text-[#164E4A] hover:bg-[#D8C39A]"
                    title={t('common.edit')}
                  >
                    <Pencil className="h-4 w-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => setDeleteTarget(item)}
                    className="p-2 rounded-lg text-[#C47752] hover:bg-[#C47752]/15"
                    title={t('common.delete')}
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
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

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title={t('planner.deleteTitle')}
        message={
          deleteTarget
            ? t('planner.deleteMsg', { title: deleteTarget.title, farm: deleteTarget.farmName })
            : ''
        }
        confirmLabel={t('common.confirmDelete')}
        loading={deleting}
        onCancel={() => !deleting && setDeleteTarget(null)}
        onConfirm={confirmDelete}
      />
    </div>
  );
}
