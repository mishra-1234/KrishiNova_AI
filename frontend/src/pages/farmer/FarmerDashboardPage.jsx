import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Bell,
  CalendarCheck,
  CloudSun,
  FlaskConical,
  Layers,
  MapPin,
  Plus,
  RefreshCw,
  Sparkles,
  Sprout,
  Store,
  TrendingUp,
} from 'lucide-react';
import { useTranslation } from 'react-i18next';
import EmptyState from '../../components/EmptyState';
import FarmerAvatar from '../../components/FarmerAvatar';
import LoadingSpinner from '../../components/LoadingSpinner';
import SafeAgriImage from '../../components/SafeAgriImage';
import ServiceUnavailableCard from '../../components/ServiceUnavailableCard';
import StatCard from '../../components/StatCard';
import StatusAlert from '../../components/StatusAlert';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { AnimatedProgressBar, StaggerGrid, StaggerItem } from '../../components/MotionPrimitives';
import { useAuth } from '../../hooks/useAuth';
import { advisoryService } from '../../services/advisoryService';
import { cropService } from '../../services/cropService';
import { farmService } from '../../services/farmService';
import { operationsService } from '../../services/operationsService';
import {
  extractApiError,
  formatDate,
  formatDateTime,
  formatEnumLabel,
  formatNumber,
  isServiceUnavailableError,
} from '../../utils/formatters';
import { AGRI_MEDIA } from '../../utils/agriMedia';

const VISUAL_MODULES = [
  {
    to: '/farmer/crops',
    titleKey: 'dashboard.modules.cropsTitle',
    subtitleKey: 'dashboard.modules.cropsSub',
    image: AGRI_MEDIA.wheatHarvest,
  },
  {
    to: '/farmer/soil',
    titleKey: 'dashboard.modules.soilTitle',
    subtitleKey: 'dashboard.modules.soilSub',
    image: AGRI_MEDIA.soilSeedlings,
  },
  {
    to: '/farmer/mandi',
    titleKey: 'dashboard.modules.mandiTitle',
    subtitleKey: 'dashboard.modules.mandiSub',
    image: AGRI_MEDIA.farmerGrains,
  },
];

export default function FarmerDashboardPage() {
  const { t } = useTranslation();
  const { user, profilePhotoSrc } = useAuth();
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [farms, setFarms] = useState([]);
  const [farmReport, setFarmReport] = useState(null);
  const [cycles, setCycles] = useState([]);
  const [activities, setActivities] = useState([]);
  const [recommendations, setRecommendations] = useState([]);
  const [yieldHistory, setYieldHistory] = useState([]);
  const [yieldReport, setYieldReport] = useState(null);
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [weather, setWeather] = useState(null);
  const [weatherUnavailable, setWeatherUnavailable] = useState('');

  const loadDashboard = useCallback(async () => {
    try {
      const results = await Promise.allSettled([
        farmService.getAll(),
        operationsService.getFarmReport(),
        cropService.getCropCycles(0, 20),
        operationsService.getActivities(0, 5),
        advisoryService.getRecommendations(0, 5),
        advisoryService.getYieldHistory(0, 5),
        operationsService.getYieldReport(),
        operationsService.getNotifications(0, 5),
        operationsService.getUnreadNotifications(),
      ]);

      const [
        farmsResult,
        farmReportResult,
        cyclesResult,
        activitiesResult,
        recommendationsResult,
        yieldHistoryResult,
        yieldReportResult,
        notificationsResult,
        unreadResult,
      ] = results;

      const failedMessages = [];

      const farmList = farmsResult.status === 'fulfilled' ? farmsResult.value?.data || [] : [];
      if (farmsResult.status === 'fulfilled') {
        setFarms(farmList);
      } else {
        failedMessages.push(extractApiError(farmsResult.reason, t('farms.errors.load')));
      }

      if (farmReportResult.status === 'fulfilled') {
        setFarmReport(farmReportResult.value?.data || null);
      }

      if (cyclesResult.status === 'fulfilled') {
        setCycles(cyclesResult.value?.data?.content || []);
      } else {
        failedMessages.push(extractApiError(cyclesResult.reason, t('crops.errors.load')));
      }

      if (activitiesResult.status === 'fulfilled') {
        setActivities(activitiesResult.value?.data?.content || []);
      } else {
        failedMessages.push(extractApiError(activitiesResult.reason, t('planner.errors.load')));
      }

      if (recommendationsResult.status === 'fulfilled') {
        setRecommendations(recommendationsResult.value?.data?.content || []);
      } else {
        failedMessages.push(extractApiError(recommendationsResult.reason, t('recommendations.errors.load')));
      }

      if (yieldHistoryResult.status === 'fulfilled') {
        setYieldHistory(yieldHistoryResult.value?.data?.content || []);
      } else {
        failedMessages.push(extractApiError(yieldHistoryResult.reason, t('yield.errors.load')));
      }

      if (yieldReportResult.status === 'fulfilled') {
        setYieldReport(yieldReportResult.value?.data || null);
      }

      if (notificationsResult.status === 'fulfilled') {
        setNotifications(notificationsResult.value?.data?.content || []);
      } else {
        failedMessages.push(extractApiError(notificationsResult.reason, t('notifications.errors.load')));
      }

      if (unreadResult.status === 'fulfilled') {
        setUnreadCount((unreadResult.value?.data || []).length);
      }

      setError(failedMessages.length > 0 ? failedMessages[0] : '');

      const location = farmList[0]?.district || user?.district;
      if (location) {
        try {
          const wRes = await operationsService.getCurrentWeather(location);
          setWeather(wRes?.data || null);
          setWeatherUnavailable('');
        } catch (wErr) {
          setWeather(null);
          if (isServiceUnavailableError(wErr)) {
            setWeatherUnavailable(extractApiError(wErr));
          } else {
            setWeatherUnavailable(extractApiError(wErr, t('dashboard.weatherUnavailableFallback')));
          }
        }
      } else {
        setWeather(null);
        setWeatherUnavailable(t('dashboard.weatherNoLocation'));
      }
    } finally {
      setLoading(false);
    }
  }, [t, user?.district]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) loadDashboard();
    });
    return () => {
      active = false;
    };
  }, [loadDashboard]);

  const handleRetry = () => {
    setError('');
    setLoading(true);
    loadDashboard();
  };

  const landSummary = useMemo(() => {
    const map = farmReport?.totalLandAreaByUnit;
    if (map && Object.keys(map).length > 0) {
      const entries = Object.entries(map).filter(([, val]) => Number(val) > 0);
      if (entries.length > 0) {
        return entries
          .map(([unit, val]) => `${formatNumber(Number(Number(val).toFixed(2)))} ${formatEnumLabel(unit)}`)
          .join(' · ');
      }
    }
    if (farms.length === 0) return t('dashboard.zeroAcres');
    const totalByUnit = farms.reduce((acc, f) => {
      const unit = f.landUnit || 'ACRE';
      acc[unit] = (acc[unit] || 0) + Number(f.landArea || 0);
      return acc;
    }, {});
    return Object.entries(totalByUnit)
      .map(([unit, val]) => `${formatNumber(Number(val.toFixed(2)))} ${formatEnumLabel(unit)}`)
      .join(' · ');
  }, [farmReport, farms, t]);

  const totalFarmsCount = farmReport?.totalFarms ?? farms.length;
  const activeCrops = cycles.filter((c) => c.status === 'SOWN' || c.status === 'GROWING').length;
  const harvestedCrops = cycles.filter((c) => c.status === 'HARVESTED').length;
  const cropCompletionPct = cycles.length > 0 ? Math.round((harvestedCrops / cycles.length) * 100) : 0;
  const latestRec = recommendations[0] || null;

  if (loading) {
    return <LoadingSpinner label={t('dashboard.loading')} />;
  }

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.ricePaddy}
        badge={t('dashboard.badge')}
        title={t('dashboard.welcome', { name: user?.fullName || t('enums.FARMER') })}
        subtitle={t('dashboard.subtitle')}
        leading={<FarmerAvatar src={profilePhotoSrc} name={user?.fullName || t('enums.FARMER')} size="lg" tone="light" />}
        action={
          <div className="flex flex-wrap gap-2">
            <button type="button" onClick={handleRetry} className="kn-btn-secondary">
              <RefreshCw className="h-4 w-4" />
              {t('common.refresh')}
            </button>
            <Link to="/farmer/farms" className="kn-btn-primary">
              <Plus className="h-4 w-4" />
              {t('dashboard.addNewFarm')}
            </Link>
          </div>
        }
      />

      {error && (
        <div className="space-y-2">
          <StatusAlert type="error" message={error} onClose={() => setError('')} />
          <button type="button" onClick={handleRetry} className="kn-btn-secondary text-xs py-1.5">
            <RefreshCw className="h-3.5 w-3.5" />
            {t('dashboard.retryLoading')}
          </button>
        </div>
      )}

      {/* Animated Real KPI Row */}
      <StaggerGrid className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StaggerItem>
          <StatCard
            title={t('dashboard.totalFarmsTitle')}
            value={totalFarmsCount}
            subtitle={landSummary}
            icon={MapPin}
            tone="teal"
          />
        </StaggerItem>
        <StaggerItem>
          <StatCard
            title={t('dashboard.activeCyclesTitle')}
            value={activeCrops}
            subtitle={t('dashboard.cyclesRecorded', { count: formatNumber(cycles.length) })}
            icon={Sprout}
            tone="herb"
          />
        </StaggerItem>
        <StaggerItem>
          <StatCard
            title={t('dashboard.yieldPredictionsTitle')}
            value={yieldReport?.totalPredictionsCount ?? yieldHistory.length}
            subtitle={
              yieldReport?.averagePredictedYield
                ? t('dashboard.avgEst', { avg: formatNumber(yieldReport.averagePredictedYield) })
                : t('dashboard.noYieldYet')
            }
            icon={TrendingUp}
            tone="terracotta"
          />
        </StaggerItem>
        <StaggerItem>
          <StatCard
            title={t('dashboard.unreadAlertsTitle')}
            value={unreadCount}
            subtitle={t('dashboard.recentNotesCount', { count: formatNumber(notifications.length) })}
            icon={Bell}
            tone={unreadCount > 0 ? 'terracotta' : 'teal'}
          />
        </StaggerItem>
      </StaggerGrid>

      {/* Agricultural Photography Shortcuts */}
      <StaggerGrid className="grid gap-4 md:grid-cols-3">
        {VISUAL_MODULES.map((card) => (
          <StaggerItem key={card.to}>
            <Link to={card.to} className="block kn-card overflow-hidden group">
              <div className="relative h-36 overflow-hidden bg-[#164E4A]">
                <SafeAgriImage
                  src={card.image}
                  fallbackSrc={AGRI_MEDIA.farmerHero}
                  alt={t(card.titleKey)}
                  loading="lazy"
                  className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-105"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-[#164E4A]/90 via-[#164E4A]/35 to-transparent" />
                <div className="absolute bottom-3 left-4 right-4 text-[#FAF4E8]">
                  <p className="text-sm font-bold">{t(card.titleKey)}</p>
                  <p className="text-xs text-[#E8DCC4]/90">{t(card.subtitleKey)}</p>
                </div>
              </div>
            </Link>
          </StaggerItem>
        ))}
      </StaggerGrid>

      {/* Quick Actions Panel */}
      <div className="kn-card-olive p-5">
        <h2 className="text-base font-bold text-[#164E4A] mb-3">{t('dashboard.quickActionsTitle')}</h2>
        <div className="flex flex-wrap gap-3">
          <Link to="/farmer/soil" className="kn-btn-secondary">
            <Layers className="h-4 w-4" />
            {t('dashboard.actionSoil')}
          </Link>
          <Link to="/farmer/recommendations" className="kn-btn-secondary">
            <Sparkles className="h-4 w-4" />
            {t('dashboard.actionRec')}
          </Link>
          <Link to="/farmer/yield" className="kn-btn-secondary">
            <TrendingUp className="h-4 w-4" />
            {t('dashboard.actionYield')}
          </Link>
          <Link to="/farmer/fertilizer" className="kn-btn-secondary">
            <FlaskConical className="h-4 w-4" />
            {t('dashboard.actionFert')}
          </Link>
          <Link to="/farmer/mandi" className="kn-btn-secondary">
            <Store className="h-4 w-4" />
            {t('dashboard.actionMandi')}
          </Link>
          <Link to="/farmer/planner" className="kn-btn-forest">
            <CalendarCheck className="h-4 w-4" />
            {t('dashboard.actionPlanner')}
          </Link>
        </div>
      </div>

      {/* Row 1: Planner Activities + Weather */}
      <div className="grid gap-6 lg:grid-cols-2">
        <div className="kn-card p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-bold text-[#164E4A]">{t('dashboard.recentActivitiesTitle')}</h2>
            <Link to="/farmer/planner" className="text-xs font-bold text-[#C47752] hover:underline">
              {t('common.viewAll')}
            </Link>
          </div>

          {cycles.length > 0 && (
            <div className="rounded-xl bg-[#E1D2B1] p-3.5 border border-[#D8C39A]">
              <div className="flex items-center justify-between text-xs font-semibold text-[#164E4A] mb-1.5">
                <span>{t('dashboard.cycleProgress')}</span>
                <span>
                  {t('dashboard.cyclesFraction', {
                    harvested: formatNumber(harvestedCrops),
                    total: formatNumber(cycles.length),
                  })}
                </span>
              </div>
              <AnimatedProgressBar percent={cropCompletionPct} />
            </div>
          )}

          {activities.length === 0 ? (
            <EmptyState
              icon={CalendarCheck}
              image={AGRI_MEDIA.tractorFarmland}
              title={t('dashboard.noActivitiesTitle')}
              description={t('dashboard.noActivitiesDesc')}
              action={
                <Link to="/farmer/planner" className="kn-btn-primary">
                  {t('dashboard.addActivity')}
                </Link>
              }
            />
          ) : (
            <ul className="divide-y divide-[#D8C39A]">
              {activities.map((act) => (
                <li key={act.id} className="py-3 flex items-center justify-between gap-3">
                  <div>
                    <p className="text-sm font-bold text-[#164E4A]">{act.title}</p>
                    <p className="text-xs text-[#657C52]">
                      {act.farmName} · {formatEnumLabel(act.activityType)} · {formatDate(act.scheduledDate)}
                    </p>
                  </div>
                  <span className="rounded-full bg-[#164E4A] px-2.5 py-0.5 text-xs font-semibold text-[#E8DCC4]">
                    {formatEnumLabel(act.status)}
                  </span>
                </li>
              ))}
            </ul>
          )}
        </div>

        <div className="kn-card p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-bold text-[#164E4A]">{t('dashboard.weatherTitle')}</h2>
            <Link to="/farmer/weather" className="text-xs font-bold text-[#C47752] hover:underline">
              {t('dashboard.openWeather')}
            </Link>
          </div>
          {weather ? (
            <div className="flex items-center justify-between rounded-2xl bg-[#164E4A] text-[#FAF4E8] p-5 border border-[#657C52]">
              <div>
                <p className="text-xs font-bold uppercase text-[#C47752]">{weather.location}</p>
                <p className="mt-1 text-3xl font-extrabold text-[#FAF4E8]">
                  {formatNumber(weather.temperatureCelsius)}°C
                </p>
                <p className="mt-1 text-sm text-[#E8DCC4] capitalize">{weather.condition}</p>
              </div>
              <div className="text-right text-xs text-[#E8DCC4] space-y-1">
                <CloudSun className="h-8 w-8 ml-auto text-[#C47752]" />
                <p>{t('dashboard.humidity', { value: formatNumber(weather.humidityPercent) })}</p>
                <p>{t('dashboard.wind', { value: formatNumber(weather.windSpeedMps) })}</p>
              </div>
            </div>
          ) : (
            <ServiceUnavailableCard
              title={t('dashboard.weatherUnavailableTitle')}
              message={weatherUnavailable || t('dashboard.weatherUnavailableFallback')}
              hint={t('dashboard.weatherHint')}
            />
          )}
        </div>
      </div>

      {/* Row 2: Crop Recommendation Summary + Yield Prediction History + Notifications */}
      <div className="grid gap-6 lg:grid-cols-3">
        {/* Crop Recommendation Summary */}
        <div className="kn-card p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-bold text-[#164E4A]">{t('dashboard.recSummaryTitle')}</h2>
            <Link to="/farmer/recommendations" className="text-xs font-bold text-[#C47752] hover:underline">
              {t('dashboard.analyze')}
            </Link>
          </div>
          {!latestRec ? (
            <EmptyState
              icon={Sparkles}
              image={AGRI_MEDIA.mustardField}
              title={t('dashboard.noRecTitle')}
              description={t('dashboard.noRecDesc')}
              action={
                <Link to="/farmer/recommendations" className="kn-btn-secondary text-xs">
                  {t('dashboard.runAnalysis')}
                </Link>
              }
            />
          ) : (
            <div className="space-y-3">
              <div className="flex items-center justify-between text-xs text-[#657C52]">
                <span>{t('common.source')}: {latestRec.source || t('dashboard.ruleBasedEngine')}</span>
                <span>{formatDateTime(latestRec.createdAt)}</span>
              </div>
              {(latestRec.recommendedCrops || []).slice(0, 3).map((crop, idx) => (
                <div key={`${crop.cropName}-${idx}`} className="rounded-xl bg-[#E1D2B1] border border-[#D8C39A] p-3 space-y-1.5">
                  <div className="flex items-center justify-between text-sm">
                    <span className="font-bold text-[#164E4A]">{crop.cropName}</span>
                    <span className="font-bold text-[#C47752]">
                      {t('dashboard.matchPct', { score: formatNumber(crop.suitabilityScore) })}
                    </span>
                  </div>
                  <AnimatedProgressBar percent={crop.suitabilityScore} />
                  <p className="text-[11px] text-[#373B32]/85">
                    {formatEnumLabel(crop.suitableSeason)} · {t('common.daysCount', { count: formatNumber(crop.expectedGrowingDurationDays) })} · {t('dashboard.waterRequired', { water: formatEnumLabel(crop.requiredWater) || crop.requiredWater })}
                  </p>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Yield Prediction History */}
        <div className="kn-card p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-bold text-[#164E4A]">{t('dashboard.yieldHistoryTitle')}</h2>
            <Link to="/farmer/yield" className="text-xs font-bold text-[#C47752] hover:underline">
              {t('dashboard.predict')}
            </Link>
          </div>
          {yieldHistory.length === 0 ? (
            <EmptyState
              icon={TrendingUp}
              image={AGRI_MEDIA.wheatHarvest}
              title={t('dashboard.noYieldTitle')}
              description={t('dashboard.noYieldDesc')}
              action={
                <Link to="/farmer/yield" className="kn-btn-secondary text-xs">
                  {t('dashboard.predictYield')}
                </Link>
              }
            />
          ) : (
            <ul className="divide-y divide-[#D8C39A]">
              {yieldHistory.map((item) => (
                <li key={item.id} className="py-2.5 flex items-center justify-between gap-2">
                  <div className="min-w-0">
                    <p className="text-sm font-bold text-[#164E4A] truncate">{item.cropName}</p>
                    <p className="text-xs text-[#657C52] truncate">
                      {item.source || t('dashboard.baselineEstimator')} · {formatDate(item.createdAt)}
                    </p>
                  </div>
                  <div className="text-right shrink-0">
                    <p className="text-sm font-extrabold text-[#C47752]">
                      {formatNumber(item.estimatedYield)} {item.yieldUnit}
                    </p>
                    <p className="text-[11px] text-[#373B32]/75">
                      {t('dashboard.areaValue', { area: formatNumber(item.cultivatedArea) })}
                    </p>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </div>

        {/* Notifications */}
        <div className="kn-card p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-bold text-[#164E4A]">{t('dashboard.recentNotesTitle')}</h2>
            <Link to="/farmer/notifications" className="text-xs font-bold text-[#C47752] hover:underline">
              {t('common.viewAll')}
            </Link>
          </div>
          {notifications.length === 0 ? (
            <EmptyState
              icon={Bell}
              image={AGRI_MEDIA.agriculturalSunrise}
              title={t('dashboard.noNotesTitle')}
              description={t('dashboard.noNotesDesc')}
            />
          ) : (
            <ul className="divide-y divide-[#D8C39A]">
              {notifications.map((note) => (
                <li key={note.id} className="py-2.5 space-y-1">
                  <div className="flex items-center justify-between gap-2">
                    <p className="text-sm font-bold text-[#164E4A] truncate">{note.title}</p>
                    {!note.read && (
                      <span className="rounded-full bg-[#C47752] px-2 py-0.5 text-[10px] font-bold text-[#FAF4E8] shrink-0">
                        {t('dashboard.newBadge')}
                      </span>
                    )}
                  </div>
                  <p className="text-xs text-[#373B32]/85 line-clamp-2">{note.message}</p>
                  <p className="text-[11px] text-[#657C52]">{formatDateTime(note.createdAt)}</p>
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>
    </div>
  );
}
