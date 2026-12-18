import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Activity, MapPin, Shield, Sprout, Users, RefreshCw } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatCard from '../../components/StatCard';
import StatusAlert from '../../components/StatusAlert';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { StaggerGrid, StaggerItem } from '../../components/MotionPrimitives';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { adminService } from '../../services/adminService';
import { extractApiError, formatDate, formatEnumLabel, formatNumber } from '../../utils/formatters';

export default function AdminDashboardPage() {
  const { t } = useTranslation();
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [stats, setStats] = useState(null);
  const [recentUsers, setRecentUsers] = useState([]);
  const [recentFarms, setRecentFarms] = useState([]);

  const loadDashboard = useCallback(async () => {
    try {
      const [dashRes, usersRes, farmsRes] = await Promise.allSettled([
        adminService.getDashboard(),
        adminService.getAllUsers(),
        adminService.getAllFarms(0, 5),
      ]);
      const errors = [];
      if (dashRes.status === 'fulfilled') {
        setStats(dashRes.value?.data || null);
      } else {
        errors.push(extractApiError(dashRes.reason, t('admin.dashboard.errors.dashboard')));
      }
      if (usersRes.status === 'fulfilled') {
        setRecentUsers((usersRes.value?.data || []).slice(0, 5));
      } else {
        errors.push(extractApiError(usersRes.reason, t('admin.dashboard.errors.users')));
      }
      if (farmsRes.status === 'fulfilled') {
        setRecentFarms(farmsRes.value?.data?.content || []);
      } else {
        errors.push(extractApiError(farmsRes.reason, t('admin.dashboard.errors.farms')));
      }
      setError(errors[0] || '');
    } catch (err) {
      setError(extractApiError(err, t('admin.dashboard.errors.dashboard')));
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) loadDashboard();
    });
    return () => {
      active = false;
    };
  }, [loadDashboard]);

  if (loading) {
    return <LoadingSpinner label={t('admin.dashboard.loading')} />;
  }

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.unsplashSoilLines}
        fallbackImage={AGRI_MEDIA.agriculturalSunrise}
        tone="soil"
        badge={t('admin.dashboard.badge')}
        title={t('admin.dashboard.title')}
        subtitle={t('admin.dashboard.subtitle')}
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
              setError('');
              loadDashboard();
            }}
            className="inline-flex items-center gap-1 rounded-lg bg-[#C47752] px-2.5 py-1 text-xs font-bold text-[#FAF4E8]"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            {t('common.retry')}
          </button>
        }
      />

      {stats && (
        <StaggerGrid className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
          <StaggerItem><StatCard title={t('admin.dashboard.totalUsers')} value={stats.totalUsers} icon={Users} tone="forest" /></StaggerItem>
          <StaggerItem><StatCard title={t('admin.dashboard.totalFarmers')} value={stats.totalFarmers} icon={Sprout} tone="olive" /></StaggerItem>
          <StaggerItem><StatCard title={t('admin.dashboard.totalAdmins')} value={stats.totalAdmins} icon={Shield} tone="gold" /></StaggerItem>
          <StaggerItem><StatCard title={t('admin.dashboard.totalFarms')} value={stats.totalFarms} icon={MapPin} tone="forest" /></StaggerItem>
          <StaggerItem><StatCard title={t('admin.dashboard.activeUsers')} value={stats.activeUsers} icon={Activity} tone="olive" /></StaggerItem>
        </StaggerGrid>
      )}

      <StaggerGrid className="grid gap-5 md:grid-cols-3">
        <StaggerItem>
          <Link to="/admin/users" className="block kn-card p-6 hover:border-[#C47752] transition-colors h-full">
            <h3 className="text-base font-bold text-[#164E4A]">{t('admin.dashboard.userMgmtTitle')}</h3>
            <p className="mt-1.5 text-sm text-[#657C52]">
              {t('admin.dashboard.userMgmtDesc')}
            </p>
          </Link>
        </StaggerItem>
        <StaggerItem>
          <Link to="/admin/farmers" className="block kn-card p-6 hover:border-[#C47752] transition-colors h-full">
            <h3 className="text-base font-bold text-[#164E4A]">{t('admin.dashboard.farmerDirTitle')}</h3>
            <p className="mt-1.5 text-sm text-[#657C52]">
              {t('admin.dashboard.farmerDirDesc')}
            </p>
          </Link>
        </StaggerItem>
        <StaggerItem>
          <Link to="/admin/farms" className="block kn-card p-6 hover:border-[#C47752] transition-colors h-full">
            <h3 className="text-base font-bold text-[#164E4A]">{t('admin.dashboard.farmRegistryTitle')}</h3>
            <p className="mt-1.5 text-sm text-[#657C52]">
              {t('admin.dashboard.farmRegistryDesc')}
            </p>
          </Link>
        </StaggerItem>
      </StaggerGrid>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="kn-card p-5 space-y-3">
          <div className="flex items-center justify-between">
            <h3 className="text-base font-bold text-[#164E4A]">{t('admin.dashboard.recentAccounts')}</h3>
            <Link to="/admin/users" className="text-xs font-bold text-[#C47752] hover:underline">
              {t('common.viewAll')}
            </Link>
          </div>
          {recentUsers.length === 0 ? (
            <p className="text-xs text-[#657C52]">{t('admin.dashboard.noUsers')}</p>
          ) : (
            <div className="divide-y divide-[#D8C39A]">
              {recentUsers.map((u) => (
                <div key={u.id} className="py-2.5 flex items-center justify-between gap-2 text-xs">
                  <div>
                    <p className="font-bold text-[#164E4A]">{u.fullName}</p>
                    <p className="text-[#657C52]">{u.email}</p>
                  </div>
                  <div className="text-right">
                    <span className="inline-block rounded-full bg-[#D8C39A] px-2 py-0.5 text-[10px] font-bold text-[#164E4A]">
                      {formatEnumLabel(u.role)}
                    </span>
                    <p className="mt-0.5 text-[10px] text-[#657C52]">{formatDate(u.createdAt)}</p>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="kn-card p-5 space-y-3">
          <div className="flex items-center justify-between">
            <h3 className="text-base font-bold text-[#164E4A]">{t('admin.dashboard.latestFarms')}</h3>
            <Link to="/admin/farms" className="text-xs font-bold text-[#C47752] hover:underline">
              {t('common.viewAll')}
            </Link>
          </div>
          {recentFarms.length === 0 ? (
            <p className="text-xs text-[#657C52]">{t('admin.dashboard.noFarms')}</p>
          ) : (
            <div className="divide-y divide-[#D8C39A]">
              {recentFarms.map((f) => (
                <div key={f.id} className="py-2.5 flex items-center justify-between gap-2 text-xs">
                  <div>
                    <p className="font-bold text-[#164E4A]">{f.farmName}</p>
                    <p className="text-[#657C52]">
                      {f.farmerName} · {f.district}, {f.state}
                    </p>
                  </div>
                  <div className="text-right">
                    <p className="font-bold text-[#373B32]">
                      {formatNumber(f.landArea)} {formatEnumLabel(f.landUnit)}
                    </p>
                    <p className="text-[10px] text-[#657C52]">{formatEnumLabel(f.soilType)}</p>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
