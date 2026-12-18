import { useCallback, useEffect, useState } from 'react';
import { Bell, CheckCheck, Check, Trash2, RefreshCw } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusAlert from '../../components/StatusAlert';
import EmptyState from '../../components/EmptyState';
import ConfirmDialog from '../../components/ConfirmDialog';
import PaginationBar from '../../components/PaginationBar';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { operationsService } from '../../services/operationsService';
import { extractApiError, formatDateTime, formatEnumLabel, formatNumber } from '../../utils/formatters';

export default function NotificationsPage() {
  const { t } = useTranslation();
  const [notifications, setNotifications] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [unreadOnly, setUnreadOnly] = useState(false);
  const [typeFilter, setTypeFilter] = useState('ALL');
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadNotifications = useCallback(async (onlyUnread, targetPage = 0) => {
    try {
      if (onlyUnread) {
        const res = await operationsService.getUnreadNotifications();
        const items = res?.data || [];
        setError('');
        setNotifications(items);
        setPage(0);
        setTotalPages(1);
        setTotalElements(items.length);
      } else {
        const res = await operationsService.getNotifications(targetPage, 12);
        setError('');
        setNotifications(res?.data?.content || []);
        setPage(res?.data?.page ?? targetPage);
        setTotalPages(res?.data?.totalPages ?? 0);
        setTotalElements(res?.data?.totalElements ?? 0);
      }
    } catch (err) {
      setError(extractApiError(err, t('notifications.errors.load')));
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) loadNotifications(unreadOnly, 0);
    });
    return () => {
      active = false;
    };
  }, [loadNotifications, unreadOnly]);

  const handleMarkRead = async (id) => {
    setError('');
    try {
      await operationsService.markNotificationRead(id);
      await loadNotifications(unreadOnly, page);
    } catch (err) {
      setError(extractApiError(err, t('notifications.errors.markRead')));
    }
  };

  const handleMarkAllRead = async () => {
    setError('');
    setSuccess('');
    try {
      const res = await operationsService.markAllNotificationsRead();
      const count = res?.data?.updatedCount ?? 0;
      setSuccess(t('notifications.messages.markedAll', { count: formatNumber(count) }));
      await loadNotifications(unreadOnly, page);
    } catch (err) {
      setError(extractApiError(err, t('notifications.errors.markAllRead')));
    }
  };

  const handleDeleteConfirm = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    setError('');
    try {
      await operationsService.deleteNotification(deleteTarget);
      setSuccess(t('notifications.messages.deleted'));
      setDeleteTarget(null);
      await loadNotifications(unreadOnly, page);
    } catch (err) {
      setError(extractApiError(err, t('notifications.errors.delete')));
    } finally {
      setDeleting(false);
    }
  };

  const notificationTypes = Array.from(
    new Set(notifications.map((n) => n.notificationType).filter(Boolean))
  );
  const visibleNotifications =
    typeFilter === 'ALL'
      ? notifications
      : notifications.filter((n) => n.notificationType === typeFilter);
  const unreadCount = notifications.filter((n) => !n.read).length;

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.agriculturalSunrise}
        badge={t('notifications.bannerBadge')}
        title={t('notifications.title')}
        subtitle={t('notifications.subtitle', { count: formatNumber(unreadCount) })}
        action={
          <div className="flex flex-wrap items-center gap-2">
            {notificationTypes.length > 0 && (
              <select
                className="kn-input py-2 w-auto text-sm"
                value={typeFilter}
                onChange={(e) => setTypeFilter(e.target.value)}
                aria-label={t('notifications.filterTypeAria')}
              >
                <option value="ALL">{t('notifications.allTypes')}</option>
                {notificationTypes.map((type) => (
                  <option key={type} value={type}>
                    {formatEnumLabel(type)}
                  </option>
                ))}
              </select>
            )}
            <button
              type="button"
              onClick={() => {
                setLoading(true);
                setUnreadOnly((prev) => !prev);
              }}
              className="kn-btn-secondary"
            >
              {unreadOnly ? t('notifications.showAll') : t('notifications.unreadOnly')}
            </button>
            <button type="button" onClick={handleMarkAllRead} className="kn-btn-primary">
              <CheckCheck className="h-4 w-4" />
              {t('notifications.markAllRead')}
            </button>
          </div>
        }
      />

      <StatusAlert
        type="error"
        message={error}
        onClose={() => setError('')}
        action={
          <button
            type="button"
            onClick={() => {
              setLoading(true);
              loadNotifications(unreadOnly, page);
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
        <LoadingSpinner label={t('notifications.loading')} />
      ) : visibleNotifications.length === 0 ? (
        <EmptyState
          icon={Bell}
          image={AGRI_MEDIA.ricePaddy}
          title={unreadOnly ? t('notifications.emptyUnreadTitle') : t('notifications.emptyAllTitle')}
          description={t('notifications.emptyDesc')}
        />
      ) : (
        <>
          <div className="space-y-3">
            {visibleNotifications.map((item) => (
            <div
              key={item.id}
              className={`kn-card p-5 flex items-start justify-between gap-4 ${
                !item.read ? 'border-l-4 border-l-[#C47752] bg-[#E8DCC4]/45' : ''
              }`}
            >
              <div className="space-y-1">
                <div className="flex flex-wrap items-center gap-2">
                  <h3 className="font-bold text-[#164E4A]">{item.title}</h3>
                  {item.notificationType && (
                    <span className="rounded-full bg-[#D8C39A] px-2.5 py-0.5 text-[11px] font-semibold text-[#373B32]">
                      {formatEnumLabel(item.notificationType)}
                    </span>
                  )}
                  {!item.read && (
                    <span className="rounded-full bg-[#164E4A] px-2 py-0.5 text-[11px] font-semibold text-[#E8DCC4]">
                      {t('notifications.unread')}
                    </span>
                  )}
                </div>
                <p className="text-sm text-[#657C52]">{item.message}</p>
                <p className="text-xs text-[#C47752]">{formatDateTime(item.createdAt)}</p>
              </div>

              <div className="flex items-center gap-1.5 shrink-0">
                {!item.read && (
                  <button
                    type="button"
                    onClick={() => handleMarkRead(item.id)}
                    className="p-2 rounded-lg text-[#164E4A] hover:bg-[#D8C39A]"
                    title={t('notifications.markReadTitle')}
                  >
                    <Check className="h-4 w-4" />
                  </button>
                )}
                <button
                  type="button"
                  onClick={() => setDeleteTarget(item.id)}
                  className="p-2 rounded-lg text-[#C47752] hover:bg-[#C47752]/15"
                  title={t('common.delete')}
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
        </div>
        {!unreadOnly && (
          <PaginationBar
            page={page}
            totalPages={totalPages}
            totalElements={totalElements}
            onPageChange={(nextPage) => {
              setLoading(true);
              loadNotifications(false, nextPage);
            }}
          />
        )}
      </>
      )}

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title={t('notifications.deleteTitle')}
        message={t('notifications.deleteMsg')}
        confirmLabel={t('common.delete')}
        loading={deleting}
        onConfirm={handleDeleteConfirm}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
