import { useCallback, useEffect, useState } from 'react';
import { CloudSun, Search, Wind, Droplets, AlertTriangle, Calendar, RefreshCw } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusAlert from '../../components/StatusAlert';
import ServiceUnavailableCard from '../../components/ServiceUnavailableCard';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { useAuth } from '../../hooks/useAuth';
import { operationsService } from '../../services/operationsService';
import {
  extractApiError,
  formatDate,
  formatDateTime,
  formatNumber,
  isServiceUnavailableError,
} from '../../utils/formatters';

export default function WeatherPage() {
  const { t } = useTranslation();
  const { user } = useAuth();
  const [location, setLocation] = useState(user?.district || 'Bhubaneswar');
  const [queryLocation, setQueryLocation] = useState(user?.district || 'Bhubaneswar');
  const [current, setCurrent] = useState(null);
  const [forecast, setForecast] = useState(null);
  const [alerts, setAlerts] = useState([]);
  const [unavailableMsg, setUnavailableMsg] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadWeather = useCallback(async (loc) => {
    try {
      const [curRes, foreRes, alertRes] = await Promise.all([
        operationsService.getCurrentWeather(loc),
        operationsService.getWeatherForecast(loc, 5),
        operationsService.getWeatherAlerts(loc),
      ]);
      setError('');
      setUnavailableMsg('');
      setCurrent(curRes?.data || null);
      setForecast(foreRes?.data || null);
      setAlerts(alertRes?.data?.alerts || []);
    } catch (err) {
      setCurrent(null);
      setForecast(null);
      setAlerts([]);
      if (isServiceUnavailableError(err)) {
        setError('');
        setUnavailableMsg(extractApiError(err));
      } else {
        setUnavailableMsg('');
        setError(extractApiError(err, t('weather.errors.load')));
      }
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) loadWeather(queryLocation);
    });
    return () => {
      active = false;
    };
  }, [loadWeather, queryLocation]);

  const handleSearch = (e) => {
    e.preventDefault();
    if (!location.trim()) return;
    setLoading(true);
    setQueryLocation(location.trim());
  };

  const handleRetry = () => {
    setLoading(true);
    loadWeather(queryLocation);
  };

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.unsplashWheatSky}
        fallbackImage={AGRI_MEDIA.agriculturalSunrise}
        badge={t('weather.badge')}
        title={t('weather.title')}
        subtitle={t('weather.subtitle')}
      />

      <form onSubmit={handleSearch} className="kn-card p-4 flex flex-col sm:flex-row gap-3">
        <div className="relative flex-1">
          <Search className="h-4 w-4 text-[#657C52] absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            className="kn-input pl-10"
            placeholder={t('weather.searchPlaceholder')}
            value={location}
            onChange={(e) => setLocation(e.target.value)}
          />
        </div>
        <button type="submit" className="kn-btn-primary shrink-0">
          <CloudSun className="h-4 w-4" />
          {t('weather.checkWeather')}
        </button>
      </form>

      {error && (
        <div className="space-y-2">
          <StatusAlert type="error" message={error} onClose={() => setError('')} />
          <button type="button" onClick={handleRetry} className="kn-btn-secondary text-xs py-1.5">
            <RefreshCw className="h-3.5 w-3.5" />
            {t('weather.retryRequest')}
          </button>
        </div>
      )}

      {loading ? (
        <LoadingSpinner label={t('weather.loading', { location: queryLocation })} />
      ) : unavailableMsg ? (
        <div className="space-y-3">
          <ServiceUnavailableCard
            title={t('weather.unavailableTitle')}
            message={unavailableMsg}
            hint={t('weather.unavailableHint')}
          />
          <button type="button" onClick={handleRetry} className="kn-btn-secondary text-xs py-1.5">
            <RefreshCw className="h-3.5 w-3.5" />
            {t('weather.retryConnection')}
          </button>
        </div>
      ) : (
        <div className="space-y-6">
          {current && (
            <div className="kn-card p-6 grid grid-cols-1 md:grid-cols-4 gap-4 items-center">
              <div className="md:col-span-2">
                <span className="text-xs font-bold uppercase tracking-wide text-[#C47752]">
                  {current.provider || t('weather.providerDefault')}
                </span>
                <h2 className="text-2xl font-extrabold text-[#164E4A] mt-1">{current.location}</h2>
                <p className="text-sm text-[#657C52] mt-0.5">
                  {t('weather.observedAt', {
                    condition: current.condition,
                    date: formatDateTime(current.observedAt),
                  })}
                </p>
              </div>
              <div className="rounded-xl bg-[#164E4A] p-4 text-center">
                <p className="text-xs text-[#E8DCC4]">{t('weather.temperature')}</p>
                <p className="text-3xl font-extrabold text-[#C47752] mt-1">
                  {formatNumber(current.temperatureCelsius)}°C
                </p>
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div className="rounded-xl bg-[#E1D2B1] border border-[#D8C39A] p-3">
                  <p className="text-xs text-[#657C52] flex items-center gap-1">
                    <Droplets className="h-3.5 w-3.5 text-[#164E4A]" />
                    {t('weather.humidity')}
                  </p>
                  <p className="text-base font-bold text-[#164E4A] mt-1">{formatNumber(current.humidityPercent)}%</p>
                </div>
                <div className="rounded-xl bg-[#E1D2B1] border border-[#D8C39A] p-3">
                  <p className="text-xs text-[#657C52] flex items-center gap-1">
                    <Wind className="h-3.5 w-3.5 text-[#164E4A]" />
                    {t('weather.wind')}
                  </p>
                  <p className="text-base font-bold text-[#164E4A] mt-1">{formatNumber(current.windSpeedMps)} m/s</p>
                </div>
              </div>
            </div>
          )}

          {alerts.length > 0 && (
            <div className="space-y-2.5">
              {alerts.map((alert, idx) => (
                <div key={idx} className="rounded-xl border border-[#C47752]/50 bg-[#C47752]/15 p-4 flex items-start gap-3">
                  <AlertTriangle className="h-5 w-5 text-[#C47752] shrink-0 mt-0.5" />
                  <div>
                    <div className="flex items-center gap-2">
                      <h3 className="text-sm font-bold text-[#164E4A]">{alert.title}</h3>
                      {alert.severity && (
                        <span className="rounded-full bg-[#C47752] px-2 py-0.5 text-[11px] font-bold text-[#FAF4E8]">
                          {alert.severity}
                        </span>
                      )}
                    </div>
                    <p className="text-xs text-[#373B32] mt-1">{alert.description}</p>
                  </div>
                </div>
              ))}
            </div>
          )}

          {forecast?.days?.length > 0 && (
            <div className="kn-card p-6">
              <h3 className="text-base font-bold text-[#164E4A] mb-4 flex items-center gap-2">
                <Calendar className="h-4 w-4 text-[#C47752]" />
                {t('weather.forecastTitle')}
              </h3>
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
                {forecast.days.map((day, idx) => (
                  <div key={idx} className="rounded-xl border border-[#D8C39A] bg-[#FAF4E8] p-4 space-y-1.5">
                    <p className="text-xs font-bold text-[#C47752]">{formatDate(day.date)}</p>
                    <p className="text-sm font-extrabold text-[#164E4A]">
                      {formatNumber(day.minTempCelsius)}° – {formatNumber(day.maxTempCelsius)}°C
                    </p>
                    <p className="text-xs font-medium text-[#373B32]">{day.condition}</p>
                    <p className="text-[11px] text-[#657C52]">
                      {t('weather.rainAndRh', {
                        rain: formatNumber(day.rainfallMm ?? 0),
                        rh: day.humidityPercent != null ? formatNumber(day.humidityPercent) : '-',
                      })}
                    </p>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
