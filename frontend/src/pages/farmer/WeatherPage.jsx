import { useCallback, useEffect, useState } from 'react';
import {
  Cloud,
  CloudDrizzle,
  CloudFog,
  CloudLightning,
  CloudRain,
  CloudSnow,
  CloudSun,
  Compass,
  Droplets,
  LocateFixed,
  MapPin,
  RefreshCw,
  Search,
  Sprout,
  Sun,
  Thermometer,
  Wind,
  Calendar,
  Clock,
} from 'lucide-react';
import { useTranslation } from 'react-i18next';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusAlert from '../../components/StatusAlert';
import ServiceUnavailableCard from '../../components/ServiceUnavailableCard';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { weatherService } from '../../services/weatherService';
import {
  extractApiError,
  formatDate,
  formatDateTime,
  formatNumber,
  isServiceUnavailableError,
} from '../../utils/formatters';

const PRESET_LOCATIONS = [
  { key: 'bhubaneswar', name: 'Bhubaneswar, Odisha', latitude: 20.2961, longitude: 85.8245 },
  { key: 'cuttack', name: 'Cuttack, Odisha', latitude: 20.4625, longitude: 85.883 },
  { key: 'sambalpur', name: 'Sambalpur, Odisha', latitude: 21.4669, longitude: 83.9812 },
  { key: 'berhampur', name: 'Berhampur, Odisha', latitude: 19.315, longitude: 84.7941 },
  { key: 'nashik', name: 'Nashik, Maharashtra', latitude: 19.9975, longitude: 73.7898 },
  { key: 'ludhiana', name: 'Ludhiana, Punjab', latitude: 30.901, longitude: 75.8573 },
];

function WeatherConditionIcon({ code, className }) {
  if (code === 0 || code === 1) return <Sun className={className} />;
  if (code === 2) return <CloudSun className={className} />;
  if (code === 3) return <Cloud className={className} />;
  if (code === 45 || code === 48) return <CloudFog className={className} />;
  if ([51, 53, 55, 56, 57].includes(code)) return <CloudDrizzle className={className} />;
  if ([61, 63, 65, 66, 67, 80, 81, 82].includes(code)) return <CloudRain className={className} />;
  if ([71, 73, 75, 77, 85, 86].includes(code)) return <CloudSnow className={className} />;
  if ([95, 96, 99].includes(code)) return <CloudLightning className={className} />;
  return <CloudSun className={className} />;
}

function buildAdvisories(weather, t) {
  if (!weather?.current) return [];
  const items = [];
  const current = weather.current;
  const daily = weather.dailyForecast || [];
  const hourly = weather.hourlyForecast || [];

  const maxRainProb = Math.max(
    0,
    ...hourly.slice(0, 12).map((h) => Number(h.rainProbability ?? 0)),
    ...daily.slice(0, 2).map((d) => Number(d.rainProbability ?? 0))
  );
  const maxDailyRain = Math.max(0, ...daily.slice(0, 2).map((d) => Number(d.rainfall ?? 0)));
  const maxTemp = Math.max(
    Number(current.temperature ?? 0),
    ...daily.slice(0, 2).map((d) => Number(d.maxTemperature ?? 0))
  );
  const maxWind = Math.max(
    Number(current.windSpeed ?? 0),
    ...hourly.slice(0, 12).map((h) => Number(h.windSpeed ?? 0))
  );

  if (current.rainfall >= 10 || maxDailyRain >= 15) {
    items.push({ key: 'heavyRain', tone: 'warning', text: t('weather.advisories.heavyRain') });
  } else if (maxRainProb >= 55 || current.rainfall >= 1) {
    items.push({ key: 'rainExpected', tone: 'info', text: t('weather.advisories.rainExpected') });
  }

  if (maxTemp >= 35) {
    items.push({ key: 'highTemp', tone: 'warning', text: t('weather.advisories.highTemp') });
  }

  if (maxWind >= 20) {
    items.push({ key: 'highWind', tone: 'warning', text: t('weather.advisories.highWind') });
  }

  if (items.length === 0) {
    items.push({ key: 'favorable', tone: 'success', text: t('weather.advisories.favorable') });
  }

  return items;
}

function formatWindDirection(degrees, t) {
  if (degrees === null || degrees === undefined || Number.isNaN(Number(degrees))) {
    return '-';
  }
  const normalized = ((Number(degrees) % 360) + 360) % 360;
  const directions = ['N', 'NE', 'E', 'SE', 'S', 'SW', 'W', 'NW'];
  const idx = Math.round(normalized / 45) % 8;
  const code = directions[idx];
  return `${t(`weather.compass.${code}`)} (${formatNumber(Math.round(normalized))}°)`;
}

function formatHourlyTime(isoTime) {
  if (!isoTime) return '-';
  const parts = String(isoTime).split('T');
  return parts[1] ? parts[1].slice(0, 5) : isoTime;
}

function translateCondition(code, fallbackCondition, t) {
  if (code === null || code === undefined) return fallbackCondition || '-';
  const key = `weather.conditions.${code}`;
  const translated = t(key, { defaultValue: '' });
  return translated || fallbackCondition || '-';
}

export default function WeatherPage() {
  const { t } = useTranslation();

  const [selectedLocation, setSelectedLocation] = useState(null);
  const [latInput, setLatInput] = useState('20.2961');
  const [lonInput, setLonInput] = useState('85.8245');
  const [searchQuery, setSearchQuery] = useState('');
  const [locationMatches, setLocationMatches] = useState([]);
  const [searchingLocations, setSearchingLocations] = useState(false);

  const [weather, setWeather] = useState(null);
  const [detectingLocation, setDetectingLocation] = useState(true);
  const [loading, setLoading] = useState(false);
  const [geoNotice, setGeoNotice] = useState('');
  const [error, setError] = useState('');
  const [unavailableMsg, setUnavailableMsg] = useState('');

  const fetchWeather = useCallback(async (lat, lon, label) => {
    setLoading(true);
    setError('');
    setUnavailableMsg('');
    try {
      const res = await weatherService.getWeatherByCoordinates(lat, lon);
      const data = res?.data;
      if (!data || !data.current) {
        setWeather(null);
        setError(t('weather.errors.incomplete'));
        return;
      }
      setSelectedLocation({ label, latitude: lat, longitude: lon });
      setLatInput(String(Number(lat.toFixed(4))));
      setLonInput(String(Number(lon.toFixed(4))));
      setWeather(data);
    } catch (err) {
      setWeather(null);
      if (isServiceUnavailableError(err)) {
        setUnavailableMsg(extractApiError(err));
      } else if (err?.code === 'ECONNABORTED') {
        setError(t('weather.errors.timeout'));
      } else {
        setError(extractApiError(err, t('weather.errors.load')));
      }
    } finally {
      setLoading(false);
    }
  }, [t]);

  const requestBrowserLocation = useCallback((isInitial = false) => {
    setError('');
    setUnavailableMsg('');
    if (typeof navigator === 'undefined' || !navigator.geolocation) {
      setDetectingLocation(false);
      setGeoNotice(t('weather.location.unsupported'));
      return;
    }

    if (!isInitial) {
      setDetectingLocation(true);
    }
    setGeoNotice('');

    navigator.geolocation.getCurrentPosition(
      (position) => {
        setDetectingLocation(false);
        const lat = Number(position.coords.latitude.toFixed(4));
        const lon = Number(position.coords.longitude.toFixed(4));
        fetchWeather(lat, lon, t('weather.location.browserLabel'));
      },
      (geoErr) => {
        setDetectingLocation(false);
        if (geoErr?.code === 1) {
          setGeoNotice(t('weather.location.permissionDenied'));
        } else {
          setGeoNotice(t('weather.location.unavailable'));
        }
      },
      {
        enableHighAccuracy: false,
        timeout: 7000,
        maximumAge: 300000,
      }
    );
  }, [fetchWeather, t]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) requestBrowserLocation(true);
    });
    return () => {
      active = false;
    };
  }, [requestBrowserLocation]);

  const handleCoordinateSubmit = (e) => {
    e.preventDefault();
    setError('');
    setGeoNotice('');
    const parsedLat = Number(latInput);
    const parsedLon = Number(lonInput);

    if (!Number.isFinite(parsedLat) || parsedLat < -90 || parsedLat > 90) {
      setError(t('weather.errors.invalidLatitude'));
      return;
    }
    if (!Number.isFinite(parsedLon) || parsedLon < -180 || parsedLon > 180) {
      setError(t('weather.errors.invalidLongitude'));
      return;
    }

    const coordLabel = t('weather.location.customLabel', {
      lat: parsedLat.toFixed(2),
      lon: parsedLon.toFixed(2),
    });
    fetchWeather(parsedLat, parsedLon, coordLabel);
  };

  const handleLocationSearch = async (e) => {
    e.preventDefault();
    const trimmed = searchQuery.trim();
    if (trimmed.length < 2) {
      setError(t('weather.errors.searchTooShort'));
      return;
    }
    setSearchingLocations(true);
    setError('');
    try {
      const res = await weatherService.searchLocations(trimmed);
      const matches = res?.data || [];
      setLocationMatches(matches);
      if (matches.length === 0) {
        setError(t('weather.errors.noLocationMatches'));
      }
    } catch (err) {
      setLocationMatches([]);
      setError(extractApiError(err, t('weather.errors.locationSearchFailed')));
    } finally {
      setSearchingLocations(false);
    }
  };

  const handleSelectSuggestion = (match) => {
    const parts = [match.name, match.admin1, match.country].filter(Boolean);
    const label = parts.join(', ');
    setLocationMatches([]);
    setGeoNotice('');
    fetchWeather(match.latitude, match.longitude, label);
  };

  const handleSelectPreset = (preset) => {
    setGeoNotice('');
    setLocationMatches([]);
    fetchWeather(preset.latitude, preset.longitude, preset.name);
  };

  const handleRefresh = () => {
    if (selectedLocation) {
      fetchWeather(selectedLocation.latitude, selectedLocation.longitude, selectedLocation.label);
      return;
    }
    const lat = Number(latInput);
    const lon = Number(lonInput);
    if (Number.isFinite(lat) && Number.isFinite(lon)) {
      fetchWeather(
        lat,
        lon,
        t('weather.location.customLabel', { lat: lat.toFixed(2), lon: lon.toFixed(2) })
      );
    }
  };

  const advisories = buildAdvisories(weather, t);

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.unsplashWheatSky}
        fallbackImage={AGRI_MEDIA.agriculturalSunrise}
        badge={t('weather.badge')}
        title={t('weather.title')}
        subtitle={t('weather.subtitle')}
      />

      <div className="kn-card p-5 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2 text-sm font-bold text-[#164E4A]">
            <MapPin className="h-4 w-4 text-[#C47752]" />
            <span>{t('weather.location.selectorTitle')}</span>
          </div>
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => requestBrowserLocation(false)}
              disabled={detectingLocation || loading}
              className="kn-btn-secondary text-xs py-2"
            >
              <LocateFixed className="h-3.5 w-3.5" />
              {detectingLocation ? t('weather.location.detecting') : t('weather.location.useCurrent')}
            </button>
            <button
              type="button"
              onClick={handleRefresh}
              disabled={loading || detectingLocation}
              className="kn-btn-primary text-xs py-2"
            >
              <RefreshCw className={`h-3.5 w-3.5 ${loading ? 'animate-spin' : ''}`} />
              {t('weather.refresh')}
            </button>
          </div>
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-12 gap-3">
          <form onSubmit={handleLocationSearch} className="lg:col-span-6 flex gap-2">
            <div className="relative flex-1">
              <Search className="h-4 w-4 text-[#657C52] absolute left-3.5 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                className="kn-input pl-10"
                placeholder={t('weather.searchPlaceholder')}
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
              />
            </div>
            <button type="submit" disabled={searchingLocations} className="kn-btn-secondary shrink-0">
              {searchingLocations ? t('common.loading') : t('weather.location.findButton')}
            </button>
          </form>

          <form onSubmit={handleCoordinateSubmit} className="lg:col-span-6 grid grid-cols-1 sm:grid-cols-3 gap-2">
            <input
              type="number"
              step="any"
              min="-90"
              max="90"
              className="kn-input"
              aria-label={t('weather.location.latitudeLabel')}
              placeholder={t('weather.location.latitudePlaceholder')}
              value={latInput}
              onChange={(e) => setLatInput(e.target.value)}
            />
            <input
              type="number"
              step="any"
              min="-180"
              max="180"
              className="kn-input"
              aria-label={t('weather.location.longitudeLabel')}
              placeholder={t('weather.location.longitudePlaceholder')}
              value={lonInput}
              onChange={(e) => setLonInput(e.target.value)}
            />
            <button type="submit" disabled={loading} className="kn-btn-primary">
              <CloudSun className="h-4 w-4" />
              {t('weather.checkWeather')}
            </button>
          </form>
        </div>

        {locationMatches.length > 0 && (
          <div className="flex flex-wrap items-center gap-2 pt-1">
            <span className="text-xs font-semibold text-[#657C52]">{t('weather.location.matchesLabel')}</span>
            {locationMatches.map((match, idx) => (
              <button
                key={`${match.name}-${match.latitude}-${idx}`}
                type="button"
                onClick={() => handleSelectSuggestion(match)}
                className="rounded-full border border-[#164E4A]/30 bg-[#FAF4E8] hover:bg-[#D8C39A]/60 px-3 py-1 text-xs font-semibold text-[#164E4A] cursor-pointer transition-colors"
              >
                {[match.name, match.admin1, match.country].filter(Boolean).join(', ')}
              </button>
            ))}
          </div>
        )}

        <div className="flex flex-wrap items-center gap-2 pt-1 border-t border-[#D8C39A]/70">
          <span className="text-xs font-semibold text-[#657C52]">{t('weather.location.quickSelect')}</span>
          {PRESET_LOCATIONS.map((preset) => {
            const active =
              selectedLocation &&
              Math.abs(selectedLocation.latitude - preset.latitude) < 0.01 &&
              Math.abs(selectedLocation.longitude - preset.longitude) < 0.01;
            return (
              <button
                key={preset.key}
                type="button"
                onClick={() => handleSelectPreset(preset)}
                className={`rounded-full px-3 py-1 text-xs font-semibold transition-colors cursor-pointer ${
                  active
                    ? 'bg-[#164E4A] text-[#FAF4E8]'
                    : 'bg-[#E1D2B1] text-[#164E4A] hover:bg-[#D8C39A]'
                }`}
              >
                {preset.name}
              </button>
            );
          })}
        </div>
      </div>

      {geoNotice && (
        <StatusAlert type="info" message={geoNotice} onClose={() => setGeoNotice('')} />
      )}

      {error && (
        <div className="space-y-2">
          <StatusAlert type="error" message={error} onClose={() => setError('')} />
          <button type="button" onClick={handleRefresh} className="kn-btn-secondary text-xs py-1.5">
            <RefreshCw className="h-3.5 w-3.5" />
            {t('weather.retryRequest')}
          </button>
        </div>
      )}

      {detectingLocation || loading ? (
        <LoadingSpinner
          label={
            detectingLocation
              ? t('weather.location.detecting')
              : t('weather.loading', {
                  location: selectedLocation?.label || `${latInput}, ${lonInput}`,
                })
          }
        />
      ) : unavailableMsg ? (
        <div className="space-y-3">
          <ServiceUnavailableCard
            title={t('weather.unavailableTitle')}
            message={unavailableMsg}
            hint={t('weather.unavailableHint')}
          />
          <button type="button" onClick={handleRefresh} className="kn-btn-secondary text-xs py-1.5">
            <RefreshCw className="h-3.5 w-3.5" />
            {t('weather.retryConnection')}
          </button>
        </div>
      ) : weather?.current ? (
        <div className="space-y-6">
          {/* Current Weather Card */}
          <div className="kn-card p-6 space-y-5">
            <div className="flex flex-wrap items-start justify-between gap-4 border-b border-[#D8C39A] pb-4">
              <div>
                <div className="flex flex-wrap items-center gap-2">
                  <span className="text-xs font-bold uppercase tracking-wide text-[#C47752]">
                    {weather.provider || t('weather.providerDefault')}
                  </span>
                  {weather.timezone && (
                    <span className="rounded-full bg-[#D8C39A]/50 px-2.5 py-0.5 text-[11px] font-semibold text-[#164E4A]">
                      {weather.timezone}
                    </span>
                  )}
                </div>
                <h2 className="text-2xl font-extrabold text-[#164E4A] mt-1">
                  {selectedLocation?.label ||
                    t('weather.location.customLabel', {
                      lat: weather.latitude.toFixed(2),
                      lon: weather.longitude.toFixed(2),
                    })}
                </h2>
                <p className="text-xs text-[#657C52] mt-1">
                  {t('weather.location.coordsLabel', {
                    lat: weather.latitude.toFixed(4),
                    lon: weather.longitude.toFixed(4),
                  })}
                  {' · '}
                  {t('weather.lastUpdated', { date: formatDateTime(weather.fetchedAt) })}
                </p>
              </div>

              <div className="rounded-2xl bg-[#164E4A] px-5 py-4 text-[#FAF4E8] flex items-center gap-4">
                <WeatherConditionIcon code={weather.current.weatherCode} className="h-10 w-10 text-[#D8C39A] shrink-0" />
                <div>
                  <p className="text-3xl font-extrabold text-[#C47752]">
                    {formatNumber(weather.current.temperature)}°C
                  </p>
                  <p className="text-xs font-semibold text-[#FAF4E8]">
                    {translateCondition(weather.current.weatherCode, weather.current.weatherCondition, t)}
                  </p>
                  {weather.current.apparentTemperature != null && (
                    <p className="text-[11px] text-[#E8DCC4]/85 mt-0.5">
                      {t('weather.feelsLike', {
                        value: formatNumber(weather.current.apparentTemperature),
                      })}
                    </p>
                  )}
                </div>
              </div>
            </div>

            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
              <div className="rounded-xl bg-[#FAF4E8] border border-[#D8C39A] p-3.5">
                <p className="text-xs text-[#657C52] flex items-center gap-1.5">
                  <Droplets className="h-3.5 w-3.5 text-[#164E4A]" />
                  {t('weather.humidity')}
                </p>
                <p className="text-lg font-bold text-[#164E4A] mt-1">
                  {formatNumber(weather.current.relativeHumidity)}%
                </p>
              </div>

              <div className="rounded-xl bg-[#FAF4E8] border border-[#D8C39A] p-3.5">
                <p className="text-xs text-[#657C52] flex items-center gap-1.5">
                  <Wind className="h-3.5 w-3.5 text-[#164E4A]" />
                  {t('weather.wind')}
                </p>
                <p className="text-lg font-bold text-[#164E4A] mt-1">
                  {formatNumber(weather.current.windSpeed)} km/h
                </p>
              </div>

              <div className="rounded-xl bg-[#FAF4E8] border border-[#D8C39A] p-3.5">
                <p className="text-xs text-[#657C52] flex items-center gap-1.5">
                  <Compass className="h-3.5 w-3.5 text-[#164E4A]" />
                  {t('weather.windDirection')}
                </p>
                <p className="text-sm font-bold text-[#164E4A] mt-1.5">
                  {formatWindDirection(weather.current.windDirection, t)}
                </p>
              </div>

              <div className="rounded-xl bg-[#FAF4E8] border border-[#D8C39A] p-3.5">
                <p className="text-xs text-[#657C52] flex items-center gap-1.5">
                  <CloudRain className="h-3.5 w-3.5 text-[#164E4A]" />
                  {t('weather.rainfall')}
                </p>
                <p className="text-lg font-bold text-[#164E4A] mt-1">
                  {formatNumber(weather.current.rainfall)} mm
                </p>
              </div>
            </div>
          </div>

          {/* Farmer Weather Advisory */}
          {advisories.length > 0 && (
            <div className="kn-card p-6 space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h3 className="text-base font-bold text-[#164E4A] flex items-center gap-2">
                  <Sprout className="h-4 w-4 text-[#C47752]" />
                  {t('weather.advisories.title')}
                </h3>
                <span className="text-[11px] font-medium text-[#657C52]">
                  {t('weather.advisories.disclaimer')}
                </span>
              </div>
              <div className="space-y-2">
                {advisories.map((item) => (
                  <StatusAlert key={item.key} type={item.tone} message={item.text} />
                ))}
              </div>
            </div>
          )}

          {/* Hourly Forecast */}
          {weather.hourlyForecast?.length > 0 && (
            <div className="kn-card p-6 space-y-4">
              <h3 className="text-base font-bold text-[#164E4A] flex items-center gap-2">
                <Clock className="h-4 w-4 text-[#C47752]" />
                {t('weather.hourlyTitle')}
              </h3>
              <div className="flex gap-3 overflow-x-auto pb-2">
                {weather.hourlyForecast.map((hour, idx) => (
                    <div
                      key={`${hour.time}-${idx}`}
                      className="min-w-[138px] rounded-xl border border-[#D8C39A] bg-[#FAF4E8] p-3.5 space-y-1.5 shrink-0"
                    >
                      <p className="text-xs font-bold text-[#C47752]">{formatHourlyTime(hour.time)}</p>
                      <div className="flex items-center gap-2">
                        <WeatherConditionIcon code={hour.weatherCode} className="h-5 w-5 text-[#164E4A] shrink-0" />
                        <p className="text-base font-extrabold text-[#164E4A]">
                          {formatNumber(hour.temperature)}°C
                        </p>
                      </div>
                      <p className="text-xs font-medium text-[#373B32] line-clamp-1">
                        {translateCondition(hour.weatherCode, hour.weatherCondition, t)}
                      </p>
                      <p className="text-[11px] text-[#657C52]">
                        {t('weather.hourlyMeta', {
                          prob: hour.rainProbability != null ? formatNumber(hour.rainProbability) : '0',
                          rain: formatNumber(hour.rainfall ?? 0),
                        })}
                      </p>
                      <p className="text-[11px] text-[#657C52]">
                        {t('weather.windShort', { wind: formatNumber(hour.windSpeed ?? 0) })}
                      </p>
                    </div>
                  ))}
              </div>
            </div>
          )}

          {/* 7-Day Forecast */}
          {weather.dailyForecast?.length > 0 && (
            <div className="kn-card p-6 space-y-4">
              <h3 className="text-base font-bold text-[#164E4A] flex items-center gap-2">
                <Calendar className="h-4 w-4 text-[#C47752]" />
                {t('weather.forecastTitle')}
              </h3>
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 xl:grid-cols-7 gap-3">
                {weather.dailyForecast.map((day, idx) => (
                    <div
                      key={`${day.date}-${idx}`}
                      className="rounded-xl border border-[#D8C39A] bg-[#FAF4E8] p-4 space-y-2"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <p className="text-xs font-bold text-[#C47752]">{formatDate(day.date)}</p>
                        <WeatherConditionIcon code={day.weatherCode} className="h-5 w-5 text-[#164E4A] shrink-0" />
                      </div>
                      <p className="text-sm font-extrabold text-[#164E4A] flex items-center gap-1">
                        <Thermometer className="h-3.5 w-3.5 text-[#C47752] shrink-0" />
                        {formatNumber(day.minTemperature)}° – {formatNumber(day.maxTemperature)}°C
                      </p>
                      <p className="text-xs font-medium text-[#373B32]">
                        {translateCondition(day.weatherCode, day.weatherCondition, t)}
                      </p>
                      <div className="text-[11px] text-[#657C52] space-y-0.5 pt-1 border-t border-[#D8C39A]/60">
                        <p>
                          {t('weather.dailyRainMeta', {
                            prob: day.rainProbability != null ? formatNumber(day.rainProbability) : '0',
                            rain: formatNumber(day.rainfall ?? 0),
                          })}
                        </p>
                        <p>{t('weather.windShort', { wind: formatNumber(day.windSpeed ?? 0) })}</p>
                      </div>
                    </div>
                  ))}
              </div>
            </div>
          )}
        </div>
      ) : (
        <div className="kn-card p-6 text-center space-y-3">
          <CloudSun className="h-10 w-10 text-[#C47752] mx-auto" />
          <h3 className="text-base font-bold text-[#164E4A]">{t('weather.emptyTitle')}</h3>
          <p className="text-sm text-[#657C52] max-w-lg mx-auto">{t('weather.emptyDesc')}</p>
        </div>
      )}
    </div>
  );
}
