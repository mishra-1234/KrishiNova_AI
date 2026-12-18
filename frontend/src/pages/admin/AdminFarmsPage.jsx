import { useCallback, useEffect, useMemo, useState } from 'react';
import { Map, Search, Eye, X, RefreshCw } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusAlert from '../../components/StatusAlert';
import EmptyState from '../../components/EmptyState';
import PaginationBar from '../../components/PaginationBar';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { adminService } from '../../services/adminService';
import { extractApiError, formatDateTime, formatEnumLabel, formatNumber } from '../../utils/formatters';

export default function AdminFarmsPage() {
  const { t } = useTranslation();
  const [farms, setFarms] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [search, setSearch] = useState('');
  const [soilFilter, setSoilFilter] = useState('ALL');
  const [selectedFarm, setSelectedFarm] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadFarms = useCallback(async (targetPage = 0) => {
    try {
      const res = await adminService.getAllFarms(targetPage, 20);
      setError('');
      setFarms(res?.data?.content || []);
      setPage(res?.data?.page ?? targetPage);
      setTotalPages(res?.data?.totalPages ?? 0);
      setTotalElements(res?.data?.totalElements ?? 0);
    } catch (err) {
      setError(extractApiError(err, t('admin.farms.errors.load')));
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) loadFarms(0);
    });
    return () => {
      active = false;
    };
  }, [loadFarms]);

  const soilTypes = useMemo(
    () => Array.from(new Set(farms.map((f) => f.soilType).filter(Boolean))),
    [farms],
  );

  const filteredFarms = useMemo(() => {
    const q = search.trim().toLowerCase();
    return farms.filter((f) => {
      const matchesSoil = soilFilter === 'ALL' || f.soilType === soilFilter;
      const matchesQuery =
        !q ||
        f.farmName?.toLowerCase().includes(q) ||
        f.farmerName?.toLowerCase().includes(q) ||
        f.district?.toLowerCase().includes(q) ||
        f.state?.toLowerCase().includes(q);
      return matchesSoil && matchesQuery;
    });
  }, [farms, search, soilFilter]);

  const handleInspect = async (id) => {
    setError('');
    try {
      const res = await adminService.getFarmById(id);
      setSelectedFarm(res?.data || null);
    } catch (err) {
      setError(extractApiError(err, t('admin.farms.errors.detail')));
    }
  };

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.ricePaddy}
        tone="soil"
        badge={t('admin.farms.badge')}
        title={t('admin.farms.title')}
        subtitle={t('admin.farms.subtitle')}
      />

      <div className="kn-card p-4 flex flex-col sm:flex-row gap-3">
        <div className="relative flex-1">
          <Search className="h-4 w-4 text-[#657C52] absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            className="kn-input pl-10"
            placeholder={t('admin.farms.searchPlaceholder')}
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
        <select
          className="kn-input sm:w-48"
          value={soilFilter}
          onChange={(e) => setSoilFilter(e.target.value)}
        >
          <option value="ALL">{t('admin.farms.allSoilTypes')}</option>
          {soilTypes.map((st) => (
            <option key={st} value={st}>
              {formatEnumLabel(st)}
            </option>
          ))}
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
              loadFarms(page);
            }}
            className="inline-flex items-center gap-1 rounded-lg bg-[#C47752] px-2.5 py-1 text-xs font-bold text-[#FAF4E8]"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            {t('common.retry')}
          </button>
        }
      />

      {selectedFarm && (
        <div className="kn-card p-5 border-[#C47752] bg-[#E8DCC4]/45">
          <div className="flex items-start justify-between gap-2 mb-3">
            <div>
              <h2 className="text-base font-bold text-[#164E4A]">{selectedFarm.farmName}</h2>
              <p className="text-xs text-[#657C52]">
                {t('admin.farms.owner', { name: selectedFarm.farmerName, id: formatNumber(selectedFarm.farmerId) })}
              </p>
            </div>
            <button
              type="button"
              onClick={() => setSelectedFarm(null)}
              className="p-1.5 rounded-lg text-[#657C52] hover:bg-[#D8C39A]"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
            <div>
              <span className="text-[#657C52] block">{t('admin.farms.area')}</span>
              <span className="font-bold text-[#164E4A]">
                {formatNumber(selectedFarm.landArea)} {formatEnumLabel(selectedFarm.landUnit)}
              </span>
            </div>
            <div>
              <span className="text-[#657C52] block">{t('admin.farms.soilIrrigation')}</span>
              <span className="font-bold text-[#164E4A]">
                {formatEnumLabel(selectedFarm.soilType)} / {formatEnumLabel(selectedFarm.irrigationType)}
              </span>
            </div>
            <div>
              <span className="text-[#657C52] block">{t('admin.farms.location')}</span>
              <span className="font-bold text-[#164E4A]">
                {selectedFarm.village}, {selectedFarm.district}, {selectedFarm.state}
              </span>
            </div>
            <div>
              <span className="text-[#657C52] block">{t('admin.farms.created')}</span>
              <span className="font-bold text-[#164E4A]">{formatDateTime(selectedFarm.createdAt)}</span>
            </div>
          </div>
        </div>
      )}

      {loading ? (
        <LoadingSpinner label={t('admin.farms.loading')} />
      ) : filteredFarms.length === 0 ? (
        <EmptyState
          icon={Map}
          title={t('admin.farms.emptyTitle')}
          description={t('admin.farms.emptyDesc')}
        />
      ) : (
        <div className="kn-card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="kn-table-head text-xs uppercase">
                <tr>
                  <th className="px-4 py-3">{t('admin.farms.colFarmName')}</th>
                  <th className="px-4 py-3">{t('admin.farms.colOwner')}</th>
                  <th className="px-4 py-3">{t('admin.farms.colArea')}</th>
                  <th className="px-4 py-3">{t('admin.farms.colSoilIrrigation')}</th>
                  <th className="px-4 py-3">{t('admin.farms.colLocation')}</th>
                  <th className="px-4 py-3 text-right">{t('admin.farms.colInspect')}</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#D8C39A]">
                {filteredFarms.map((farm) => (
                  <tr key={farm.id} className="hover:bg-[#E8DCC4]/30">
                    <td className="px-4 py-3 font-bold text-[#164E4A]">{farm.farmName}</td>
                    <td className="px-4 py-3 text-[#657C52]">{farm.farmerName}</td>
                    <td className="px-4 py-3 text-[#373B32] font-semibold">
                      {formatNumber(farm.landArea)} {formatEnumLabel(farm.landUnit)}
                    </td>
                    <td className="px-4 py-3 text-xs text-[#657C52]">
                      {formatEnumLabel(farm.soilType)} · {formatEnumLabel(farm.irrigationType)}
                    </td>
                    <td className="px-4 py-3 text-xs text-[#657C52]">
                      {farm.village}, {farm.district}, {farm.state}
                    </td>
                    <td className="px-4 py-3 text-right">
                      <button
                        type="button"
                        onClick={() => handleInspect(farm.id)}
                        className="p-2 rounded-lg text-[#657C52] hover:bg-[#D8C39A] hover:text-[#164E4A]"
                        title={t('admin.farms.inspectTooltip')}
                      >
                        <Eye className="h-4 w-4" />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="px-4 py-3 border-t border-[#D8C39A]">
            <PaginationBar
              page={page}
              totalPages={totalPages}
              totalElements={totalElements}
              onPageChange={(nextPage) => {
                setLoading(true);
                loadFarms(nextPage);
              }}
            />
          </div>
        </div>
      )}
    </div>
  );
}
