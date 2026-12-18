import { useCallback, useEffect, useMemo, useState } from 'react';
import { Users, Sprout, Map, UserCheck, RefreshCw } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusAlert from '../../components/StatusAlert';
import StatCard from '../../components/StatCard';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { AnimatedProgressBar } from '../../components/MotionPrimitives';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { adminService } from '../../services/adminService';
import { extractApiError, formatEnumLabel, formatNumber } from '../../utils/formatters';

function CountBreakdownCard({ title, map }) {
  const { t } = useTranslation();
  const rows = Object.entries(map).sort((a, b) => b[1] - a[1]);
  const maxVal = rows.reduce((acc, [, v]) => Math.max(acc, Number(v) || 0), 0);
  return (
    <div className="kn-card p-6">
      <h3 className="text-base font-bold text-[#164E4A] mb-4">{title}</h3>
      {rows.length === 0 ? (
        <p className="text-sm text-[#657C52]">{t('admin.analytics.noData')}</p>
      ) : (
        <div className="space-y-3">
          {rows.map(([label, count]) => {
            const pct = maxVal > 0 ? Math.round(((Number(count) || 0) / maxVal) * 100) : 0;
            return (
              <div key={label} className="space-y-1">
                <div className="flex items-center justify-between text-xs">
                  <span className="font-semibold text-[#657C52]">{label}</span>
                  <span className="rounded-full bg-[#164E4A] px-2.5 py-0.5 text-xs font-bold text-[#E8DCC4]">
                    {formatNumber(count)}
                  </span>
                </div>
                <AnimatedProgressBar percent={pct} />
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}

export default function AdminAnalyticsPage() {
  const { t, i18n } = useTranslation();
  const [dashboard, setDashboard] = useState(null);
  const [users, setUsers] = useState([]);
  const [farms, setFarms] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadAnalytics = useCallback(async () => {
    try {
      const [dashRes, usersRes, farmsRes] = await Promise.all([
        adminService.getDashboard(),
        adminService.getAllUsers(),
        adminService.getAllFarms(0, 200),
      ]);
      setDashboard(dashRes?.data || null);
      setUsers(usersRes?.data || []);
      setFarms(farmsRes?.data?.content || []);
    } catch (err) {
      setError(extractApiError(err, t('admin.analytics.errors.load')));
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) loadAnalytics();
    });
    return () => {
      active = false;
    };
  }, [loadAnalytics]);

  const aggregations = useMemo(() => {
    void i18n.language;
    const byState = {};
    const bySoil = {};
    const byIrrigation = {};
    const landByUnit = {};

    users
      .filter((u) => u.role === 'FARMER')
      .forEach((u) => {
        const key = u.state || t('admin.analytics.unspecified');
        byState[key] = (byState[key] || 0) + 1;
      });

    farms.forEach((f) => {
      const soil = formatEnumLabel(f.soilType);
      const irr = formatEnumLabel(f.irrigationType);
      const unit = formatEnumLabel(f.landUnit);
      bySoil[soil] = (bySoil[soil] || 0) + 1;
      byIrrigation[irr] = (byIrrigation[irr] || 0) + 1;
      landByUnit[unit] = Number(((landByUnit[unit] || 0) + Number(f.landArea || 0)).toFixed(2));
    });

    return { byState, bySoil, byIrrigation, landByUnit };
  }, [users, farms, t, i18n.language]);

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.mandiGrains}
        tone="soil"
        badge={t('admin.analytics.badge')}
        title={t('admin.analytics.title')}
        subtitle={t('admin.analytics.subtitle')}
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
              loadAnalytics();
            }}
            className="inline-flex items-center gap-1 rounded-lg bg-[#C47752] px-2.5 py-1 text-xs font-bold text-[#FAF4E8]"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            {t('common.retry')}
          </button>
        }
      />

      {loading ? (
        <LoadingSpinner label={t('admin.analytics.loading')} />
      ) : (
        <div className="space-y-6">
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <StatCard title={t('admin.analytics.totalUsers')} value={dashboard?.totalUsers ?? 0} icon={Users} />
            <StatCard title={t('admin.analytics.registeredFarmers')} value={dashboard?.totalFarmers ?? 0} icon={Sprout} tone="blue" />
            <StatCard title={t('admin.analytics.registeredFarms')} value={dashboard?.totalFarms ?? 0} icon={Map} tone="amber" />
            <StatCard title={t('admin.analytics.activeAccounts')} value={dashboard?.activeUsers ?? 0} icon={UserCheck} />
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            <CountBreakdownCard title={t('admin.analytics.farmersByState')} map={aggregations.byState} />
            <CountBreakdownCard title={t('admin.analytics.landByUnit')} map={aggregations.landByUnit} />
            <CountBreakdownCard title={t('admin.analytics.farmsBySoil')} map={aggregations.bySoil} />
            <CountBreakdownCard title={t('admin.analytics.farmsByIrrigation')} map={aggregations.byIrrigation} />
          </div>
        </div>
      )}
    </div>
  );
}
