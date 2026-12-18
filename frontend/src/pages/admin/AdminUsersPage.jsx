import { useCallback, useEffect, useMemo, useState } from 'react';
import { Users, Search, Eye, Power, X, RefreshCw } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusAlert from '../../components/StatusAlert';
import EmptyState from '../../components/EmptyState';
import ConfirmDialog from '../../components/ConfirmDialog';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { useAuth } from '../../hooks/useAuth';
import { adminService } from '../../services/adminService';
import { extractApiError, formatDateTime, formatEnumLabel } from '../../utils/formatters';

export default function AdminUsersPage() {
  const { t } = useTranslation();
  const { user: currentUser } = useAuth();
  const [users, setUsers] = useState([]);
  const [search, setSearch] = useState('');
  const [roleFilter, setRoleFilter] = useState('ALL');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [statusTarget, setStatusTarget] = useState(null);
  const [selectedUser, setSelectedUser] = useState(null);
  const [loading, setLoading] = useState(true);
  const [updatingId, setUpdatingId] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadUsers = useCallback(async () => {
    try {
      const res = await adminService.getAllUsers();
      setError('');
      setUsers(res?.data || []);
    } catch (err) {
      setError(extractApiError(err, t('admin.users.errors.load')));
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) loadUsers();
    });
    return () => {
      active = false;
    };
  }, [loadUsers]);

  const filteredUsers = useMemo(() => {
    const q = search.trim().toLowerCase();
    return users.filter((u) => {
      const matchesRole = roleFilter === 'ALL' || u.role === roleFilter;
      const matchesStatus =
        statusFilter === 'ALL' ||
        (statusFilter === 'ACTIVE' && u.active) ||
        (statusFilter === 'INACTIVE' && !u.active);
      const matchesQuery =
        !q ||
        u.fullName?.toLowerCase().includes(q) ||
        u.email?.toLowerCase().includes(q) ||
        u.district?.toLowerCase().includes(q) ||
        u.state?.toLowerCase().includes(q);
      return matchesRole && matchesStatus && matchesQuery;
    });
  }, [users, search, roleFilter, statusFilter]);

  const handleViewUser = async (id) => {
    setError('');
    try {
      const res = await adminService.getUserById(id);
      setSelectedUser(res?.data || null);
    } catch (err) {
      setError(extractApiError(err, t('admin.users.errors.detail')));
    }
  };

  const handleConfirmToggleStatus = async () => {
    const u = statusTarget;
    if (!u || u.id === currentUser?.id) return;
    setUpdatingId(u.id);
    setError('');
    setSuccess('');
    try {
      const res = await adminService.updateUserStatus(u.id, !u.active);
      setSuccess(
        t('admin.users.statusChanged', {
          name: res?.data?.fullName || u.fullName,
          status: !u.active ? t('admin.users.active') : t('admin.users.inactive'),
        }),
      );
      setStatusTarget(null);
      await loadUsers();
      if (selectedUser?.id === u.id) {
        setSelectedUser(res?.data || null);
      }
    } catch (err) {
      setError(extractApiError(err, t('admin.users.errors.updateStatus')));
    } finally {
      setUpdatingId(null);
    }
  };

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.wheatHarvest}
        tone="soil"
        badge={t('admin.users.badge')}
        title={t('admin.users.title')}
        subtitle={t('admin.users.subtitle')}
      />

      <div className="kn-card p-4 flex flex-col sm:flex-row gap-3">
        <div className="relative flex-1">
          <Search className="h-4 w-4 text-[#657C52] absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            className="kn-input pl-10"
            placeholder={t('admin.users.searchPlaceholder')}
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
        <select
          className="kn-input sm:w-44"
          value={roleFilter}
          onChange={(e) => setRoleFilter(e.target.value)}
        >
          <option value="ALL">{t('admin.users.allRoles')}</option>
          <option value="FARMER">{formatEnumLabel('FARMER')}</option>
          <option value="ADMIN">{formatEnumLabel('ADMIN')}</option>
        </select>
        <select
          className="kn-input sm:w-44"
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
        >
          <option value="ALL">{t('admin.users.allStatuses')}</option>
          <option value="ACTIVE">{t('admin.users.activeOnly')}</option>
          <option value="INACTIVE">{t('admin.users.inactiveOnly')}</option>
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
              loadUsers();
            }}
            className="inline-flex items-center gap-1 rounded-lg bg-[#C47752] px-2.5 py-1 text-xs font-bold text-[#FAF4E8]"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            {t('common.retry')}
          </button>
        }
      />
      <StatusAlert type="success" message={success} onClose={() => setSuccess('')} />

      {selectedUser && (
        <div className="kn-card p-5 border-[#C47752] bg-[#E8DCC4]/45">
          <div className="flex items-start justify-between gap-2 mb-3">
            <div>
              <h2 className="text-base font-bold text-[#164E4A]">{selectedUser.fullName}</h2>
              <p className="text-xs text-[#657C52]">{selectedUser.email}</p>
            </div>
            <button
              type="button"
              onClick={() => setSelectedUser(null)}
              className="p-1.5 rounded-lg text-[#657C52] hover:bg-[#D8C39A]"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
            <div>
              <span className="text-[#657C52] block">{t('admin.users.phone')}</span>
              <span className="font-bold text-[#164E4A]">{selectedUser.phone || '-'}</span>
            </div>
            <div>
              <span className="text-[#657C52] block">{t('admin.users.role')}</span>
              <span className="font-bold text-[#164E4A]">{formatEnumLabel(selectedUser.role)}</span>
            </div>
            <div>
              <span className="text-[#657C52] block">{t('admin.users.location')}</span>
              <span className="font-bold text-[#164E4A]">
                {[selectedUser.village, selectedUser.district, selectedUser.state].filter(Boolean).join(', ') || '-'}
              </span>
            </div>
            <div>
              <span className="text-[#657C52] block">{t('admin.users.joined')}</span>
              <span className="font-bold text-[#164E4A]">{formatDateTime(selectedUser.createdAt)}</span>
            </div>
          </div>
        </div>
      )}

      {loading ? (
        <LoadingSpinner label={t('admin.users.loading')} />
      ) : filteredUsers.length === 0 ? (
        <EmptyState
          icon={Users}
          title={t('admin.users.emptyTitle')}
          description={t('admin.users.emptyDesc')}
        />
      ) : (
        <div className="kn-card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="kn-table-head text-xs uppercase">
                <tr>
                  <th className="px-4 py-3">{t('admin.users.colUser')}</th>
                  <th className="px-4 py-3">{t('admin.users.phone')}</th>
                  <th className="px-4 py-3">{t('admin.users.colLocation')}</th>
                  <th className="px-4 py-3">{t('admin.users.colRole')}</th>
                  <th className="px-4 py-3">{t('admin.users.colStatus')}</th>
                  <th className="px-4 py-3 text-right">{t('admin.users.colActions')}</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#D8C39A]">
                {filteredUsers.map((u) => {
                  const isSelf = u.id === currentUser?.id;
                  return (
                    <tr key={u.id} className="hover:bg-[#E8DCC4]/30">
                      <td className="px-4 py-3">
                        <div className="font-bold text-[#164E4A]">{u.fullName}</div>
                        <div className="text-xs text-[#657C52]">{u.email}</div>
                      </td>
                      <td className="px-4 py-3 text-[#373B32]">{u.phone}</td>
                      <td className="px-4 py-3 text-xs text-[#657C52]">
                        {[u.district, u.state].filter(Boolean).join(', ')}
                      </td>
                      <td className="px-4 py-3">
                        <span
                          className={`rounded-full px-2.5 py-0.5 text-xs font-bold ${
                            u.role === 'ADMIN'
                              ? 'bg-[#373B32] text-[#C47752]'
                              : 'bg-[#164E4A] text-[#E8DCC4]'
                          }`}
                        >
                          {formatEnumLabel(u.role)}
                        </span>
                      </td>
                      <td className="px-4 py-3">
                        <span
                          className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                            u.active ? 'bg-[#657C52]/45 text-[#164E4A]' : 'bg-[#C47752]/20 text-[#C47752]'
                          }`}
                        >
                          {u.active ? t('admin.users.active') : t('admin.users.inactive')}
                        </span>
                      </td>
                      <td className="px-4 py-3 text-right">
                        <div className="inline-flex items-center gap-1.5">
                          <button
                            type="button"
                            onClick={() => handleViewUser(u.id)}
                            className="p-2 rounded-lg text-[#657C52] hover:bg-[#D8C39A] hover:text-[#164E4A]"
                            title={t('common.viewDetails')}
                          >
                            <Eye className="h-4 w-4" />
                          </button>
                          <button
                            type="button"
                            disabled={isSelf || updatingId === u.id}
                            onClick={() => setStatusTarget(u)}
                            className={`p-2 rounded-lg transition-colors ${
                              isSelf
                                ? 'text-gray-300 cursor-not-allowed'
                                : u.active
                                  ? 'text-amber-600 hover:bg-amber-50'
                                  : 'text-[#164E4A] hover:bg-[#D8C39A]'
                            }`}
                            title={
                              isSelf
                                ? t('admin.users.selfTooltip')
                                : u.active
                                  ? t('admin.users.deactivateTooltip')
                                  : t('admin.users.activateTooltip')
                            }
                          >
                            <Power className="h-4 w-4" />
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(statusTarget)}
        title={statusTarget?.active ? t('admin.users.deactivateTitle') : t('admin.users.activateTitle')}
        message={
          statusTarget
            ? t('admin.users.confirmToggleMsg', {
                action: statusTarget.active ? t('admin.users.actionDeactivate') : t('admin.users.actionActivate'),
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
