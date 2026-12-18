import { useCallback, useEffect, useMemo, useState } from 'react';
import { Sprout, Search, Power, RefreshCw } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusAlert from '../../components/StatusAlert';
import EmptyState from '../../components/EmptyState';
import ConfirmDialog from '../../components/ConfirmDialog';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { adminService } from '../../services/adminService';
import { extractApiError, formatDate } from '../../utils/formatters';

export default function AdminFarmersPage() {
  const { t } = useTranslation();
  const [farmers, setFarmers] = useState([]);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [statusTarget, setStatusTarget] = useState(null);
  const [loading, setLoading] = useState(true);
  const [updatingId, setUpdatingId] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadFarmers = useCallback(async () => {
    try {
      const res = await adminService.getAllUsers();
      setError('');
      setFarmers((res?.data || []).filter((u) => u.role === 'FARMER'));
    } catch (err) {
      setError(extractApiError(err, t('admin.farmers.errors.load')));
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) loadFarmers();
    });
    return () => {
      active = false;
    };
  }, [loadFarmers]);

  const filteredFarmers = useMemo(() => {
    const q = search.trim().toLowerCase();
    return farmers.filter((f) => {
      const matchesStatus =
        statusFilter === 'ALL' ||
        (statusFilter === 'ACTIVE' && f.active) ||
        (statusFilter === 'INACTIVE' && !f.active);
      const matchesQuery =
        !q ||
        f.fullName?.toLowerCase().includes(q) ||
        f.email?.toLowerCase().includes(q) ||
        f.village?.toLowerCase().includes(q) ||
        f.district?.toLowerCase().includes(q) ||
        f.state?.toLowerCase().includes(q);
      return matchesStatus && matchesQuery;
    });
  }, [farmers, search, statusFilter]);

  const handleConfirmToggleStatus = async () => {
    const farmer = statusTarget;
    if (!farmer) return;
    setUpdatingId(farmer.id);
    setError('');
    setSuccess('');
    try {
      await adminService.updateUserStatus(farmer.id, !farmer.active);
      setSuccess(
        t('admin.farmers.statusUpdated', {
          name: farmer.fullName,
          status: !farmer.active ? t('admin.farmers.activatedWord') : t('admin.farmers.deactivatedWord'),
        }),
      );
      setStatusTarget(null);
      await loadFarmers();
    } catch (err) {
      setError(extractApiError(err, t('admin.farmers.errors.updateStatus')));
    } finally {
      setUpdatingId(null);
    }
  };

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.farmerHero}
        tone="soil"
        badge={t('admin.farmers.badge')}
        title={t('admin.farmers.title')}
        subtitle={t('admin.farmers.subtitle')}
      />

      <div className="kn-card p-4 flex flex-col sm:flex-row gap-3">
        <div className="relative flex-1">
          <Search className="h-4 w-4 text-[#657C52] absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            className="kn-input pl-10"
            placeholder={t('admin.farmers.searchPlaceholder')}
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
        <select
          className="kn-input sm:w-44"
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
        >
          <option value="ALL">{t('admin.farmers.allStatuses')}</option>
          <option value="ACTIVE">{t('admin.farmers.activeOnly')}</option>
          <option value="INACTIVE">{t('admin.farmers.inactiveOnly')}</option>
        </select>
      </div>

      <StatusAlert
        type="error"
        message={error}
        onClose={() => setError('')}
        action={
          <button
            type="button"
            onClick={() => {
              setLoading(true);
              loadFarmers();
            }}
            className="inline-flex items-center gap-1 rounded-lg bg-[#C47752] px-2.5 py-1 text-xs font-bold text-[#FAF4E8]"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            {t('common.retry')}
          </button>
        }
      />
      <StatusAlert type="success" message={success} onClose={() => setSuccess('')} />

      {loading ? (
        <LoadingSpinner label={t('admin.farmers.loading')} />
      ) : filteredFarmers.length === 0 ? (
        <EmptyState
          icon={Sprout}
          title={t('admin.farmers.emptyTitle')}
          description={t('admin.farmers.emptyDesc')}
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {filteredFarmers.map((f) => (
            <div key={f.id} className="kn-card p-5 flex flex-col justify-between gap-4">
              <div className="space-y-1.5">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <h3 className="font-bold text-[#164E4A]">{f.fullName}</h3>
                    <p className="text-xs text-[#657C52]">{f.email}</p>
                  </div>
                  <span
                    className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                      f.active ? 'bg-[#164E4A] text-[#E8DCC4]' : 'bg-[#C47752]/20 text-[#C47752]'
                    }`}
                  >
                    {f.active ? t('admin.users.active') : t('admin.users.inactive')}
                  </span>
                </div>
                <p className="text-xs text-[#373B32]">{t('admin.farmers.phone', { phone: f.phone })}</p>
                <p className="text-xs text-[#657C52]">
                  {t('admin.farmers.location', { location: [f.village, f.district, f.state].filter(Boolean).join(', ') })}
                </p>
                <p className="text-[11px] text-[#C47752]">
                  {t('admin.farmers.registered', { date: formatDate(f.createdAt) })}
                </p>
              </div>

              <button
                type="button"
                disabled={updatingId === f.id}
                onClick={() => setStatusTarget(f)}
                className="kn-btn-secondary w-full text-xs py-2"
              >
                <Power className="h-3.5 w-3.5" />
                {f.active ? t('admin.farmers.deactivateFarmer') : t('admin.farmers.activateFarmer')}
              </button>
            </div>
          ))}
        </div>
      )}

      <ConfirmDialog
        open={Boolean(statusTarget)}
        title={statusTarget?.active ? t('admin.farmers.deactivateTitle') : t('admin.farmers.activateTitle')}
        message={
          statusTarget
            ? t('admin.farmers.confirmToggleMsg', {
                action: statusTarget.active ? t('admin.farmers.actionDeactivation') : t('admin.farmers.actionActivation'),
                name: statusTarget.fullName,
                email: statusTarget.email,
              })
            : ''
        }
        confirmLabel={statusTarget?.active ? t('admin.users.deactivateBtn') : t('admin.users.activateBtn')}
        loading={Boolean(statusTarget && updatingId === statusTarget.id)}
        onConfirm={handleConfirmToggleStatus}
        onCancel={() => setStatusTarget(null)}
      />
    </div>
  );
}
