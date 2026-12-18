import { useCallback, useEffect, useState } from 'react';
import { BarChart3, Map, Sprout, Wallet, TrendingUp, Printer, Download, RefreshCw } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusAlert from '../../components/StatusAlert';
import StatCard from '../../components/StatCard';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { AnimatedProgressBar } from '../../components/MotionPrimitives';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { operationsService } from '../../services/operationsService';
import { extractApiError, formatCurrency, formatEnumLabel, formatNumber } from '../../utils/formatters';

function BreakdownList({ title, data, formatter = (v) => formatNumber(v) }) {
  const { t } = useTranslation();
  const entries = Object.entries(data || {});
  const maxVal = entries.reduce((acc, [, v]) => Math.max(acc, Number(v) || 0), 0);
  return (
    <div className="kn-card p-5">
      <h3 className="text-sm font-bold text-[#164E4A] mb-3">{title}</h3>
      {entries.length === 0 ? (
        <p className="text-xs text-[#657C52]">{t('reports.noBreakdown')}</p>
      ) : (
        <div className="space-y-3">
          {entries.map(([key, val]) => {
            const pct = maxVal > 0 ? Math.round(((Number(val) || 0) / maxVal) * 100) : 0;
            return (
              <div key={key} className="space-y-1">
                <div className="flex items-center justify-between text-xs">
                  <span className="font-semibold text-[#657C52]">{formatEnumLabel(key)}</span>
                  <span className="font-bold text-[#164E4A]">{formatter(val)}</span>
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

export default function ReportsPage() {
  const { t } = useTranslation();
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [farmReport, setFarmReport] = useState(null);
  const [cropReport, setCropReport] = useState(null);
  const [financeReport, setFinanceReport] = useState(null);
  const [yieldReport, setYieldReport] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadReports = useCallback(async (start = '', end = '') => {
    try {
      const [farmRes, cropRes, finRes, yieldRes] = await Promise.all([
        operationsService.getFarmReport(),
        operationsService.getCropReport(start || undefined, end || undefined),
        operationsService.getFinancialReport(start || undefined, end || undefined),
        operationsService.getYieldReport(start || undefined, end || undefined),
      ]);
      setError('');
      setFarmReport(farmRes?.data || null);
      setCropReport(cropRes?.data || null);
      setFinanceReport(finRes?.data || null);
      setYieldReport(yieldRes?.data || null);
    } catch (err) {
      setError(extractApiError(err, t('reports.errors.load')));
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) loadReports();
    });
    return () => {
      active = false;
    };
  }, [loadReports]);

  const handleApplyFilter = (e) => {
    e.preventDefault();
    setLoading(true);
    loadReports(startDate, endDate);
  };

  const handleExportCsv = () => {
    const rows = [
      [t('reports.csvHeaders.section'), t('reports.csvHeaders.metric'), t('reports.csvHeaders.value')],
      [t('reports.registeredFarms'), t('reports.registeredFarms'), farmReport?.totalFarms ?? 0],
      [t('reports.cropCycles'), t('reports.cropCycles'), cropReport?.totalCropCycles ?? 0],
      [t('reports.cropCycles'), t('reports.cultivatedAreaSub', { area: cropReport?.totalCultivatedArea ?? 0 }), cropReport?.totalCultivatedArea ?? 0],
      [t('reports.expensesByCategory'), t('finance.totalExpenses'), financeReport?.totalExpense ?? 0],
      [t('reports.incomeByCategory'), t('finance.totalIncome'), financeReport?.totalIncome ?? 0],
      [t('reports.netProfitLoss'), t('reports.netProfitLoss'), financeReport?.netProfitOrLoss ?? 0],
      [t('reports.netProfitLoss'), t('common.status'), financeReport?.status ? formatEnumLabel(financeReport.status) : '-'],
      [t('reports.avgPredictedYield'), t('reports.predictionsCount', { count: yieldReport?.totalPredictionsCount ?? 0 }), yieldReport?.totalPredictionsCount ?? 0],
      [t('reports.avgPredictedYield'), t('reports.avgPredictedYield'), yieldReport?.averagePredictedYield ?? 0],
    ];
    const appendMap = (section, obj) => {
      Object.entries(obj || {}).forEach(([k, v]) => rows.push([section, formatEnumLabel(k), v]));
    };
    appendMap(t('reports.landByUnit'), farmReport?.totalLandAreaByUnit);
    appendMap(t('reports.farmsBySoil'), farmReport?.farmsBySoilType);
    appendMap(t('reports.farmsByIrrigation'), farmReport?.farmsByIrrigationType);
    appendMap(t('reports.cyclesByStatus'), cropReport?.cyclesByStatus);
    appendMap(t('reports.cyclesByCrop'), cropReport?.cyclesByCrop);
    appendMap(t('reports.expensesByCategory'), financeReport?.expenseBreakdown);
    appendMap(t('reports.incomeByCategory'), financeReport?.incomeBreakdown);

    const csv = rows
      .map((r) => r.map((cell) => `"${String(cell ?? '').replaceAll('"', '""')}"`).join(','))
      .join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `krishinova-farm-report${startDate ? `-${startDate}` : ''}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.wheatHarvest}
        badge={t('reports.badge')}
        title={t('reports.title')}
        subtitle={t('reports.subtitle')}
        action={
          <div className="flex flex-wrap gap-2 print:hidden">
            <button
              type="button"
              onClick={handleExportCsv}
              disabled={loading}
              className="kn-btn-secondary"
            >
              <Download className="h-4 w-4" />
              {t('reports.exportCsv')}
            </button>
            <button
              type="button"
              onClick={() => window.print()}
              disabled={loading}
              className="kn-btn-primary"
            >
              <Printer className="h-4 w-4" />
              {t('reports.printReport')}
            </button>
          </div>
        }
      />

      <form onSubmit={handleApplyFilter} className="kn-card p-4 flex flex-wrap items-end gap-3 print:hidden">
        <div>
          <label className="block text-xs font-medium text-[#657C52] mb-1">{t('reports.fromDate')}</label>
          <input
            type="date"
            className="kn-input"
            value={startDate}
            onChange={(e) => setStartDate(e.target.value)}
          />
        </div>
        <div>
          <label className="block text-xs font-medium text-[#657C52] mb-1">{t('reports.toDate')}</label>
          <input
            type="date"
            className="kn-input"
            value={endDate}
            onChange={(e) => setEndDate(e.target.value)}
          />
        </div>
        <button type="submit" className="kn-btn-primary">
          <BarChart3 className="h-4 w-4" />
          {t('reports.applyFilter')}
        </button>
        {(startDate || endDate) && (
          <button
            type="button"
            onClick={() => {
              setLoading(true);
              setStartDate('');
              setEndDate('');
              loadReports('', '');
            }}
            className="kn-btn-secondary"
          >
            {t('common.clear')}
          </button>
        )}
      </form>

      <StatusAlert
        type="error"
        message={error}
        onClose={() => setError('')}
        action={
          <button
            type="button"
            onClick={() => {
              setLoading(true);
              loadReports(startDate, endDate);
            }}
            className="inline-flex items-center gap-1 rounded-lg bg-[#C47752] px-2.5 py-1 text-xs font-bold text-[#FAF4E8]"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            {t('common.retry')}
          </button>
        }
      />

      {loading ? (
        <LoadingSpinner label={t('reports.loading')} />
      ) : (
        <div className="space-y-6">
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <StatCard
              title={t('reports.registeredFarms')}
              value={farmReport?.totalFarms ?? 0}
              subtitle={t('reports.registeredFarmsSub')}
              icon={Map}
            />
            <StatCard
              title={t('reports.cropCycles')}
              value={cropReport?.totalCropCycles ?? 0}
              subtitle={t('reports.cultivatedAreaSub', { area: formatNumber(cropReport?.totalCultivatedArea ?? 0) })}
              icon={Sprout}
              tone="blue"
            />
            <StatCard
              title={t('reports.netProfitLoss')}
              value={formatCurrency(financeReport?.netProfitOrLoss)}
              subtitle={t('reports.statusLabel', {
                status: financeReport?.status ? formatEnumLabel(financeReport.status) : '-',
              })}
              icon={Wallet}
              tone={Number(financeReport?.netProfitOrLoss || 0) >= 0 ? 'emerald' : 'red'}
            />
            <StatCard
              title={t('reports.avgPredictedYield')}
              value={yieldReport?.averagePredictedYield ?? 0}
              subtitle={t('reports.predictionsCount', { count: formatNumber(yieldReport?.totalPredictionsCount ?? 0) })}
              icon={TrendingUp}
              tone="amber"
            />
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
            <BreakdownList title={t('reports.landByUnit')} data={farmReport?.totalLandAreaByUnit} />
            <BreakdownList title={t('reports.farmsBySoil')} data={farmReport?.farmsBySoilType} />
            <BreakdownList title={t('reports.farmsByIrrigation')} data={farmReport?.farmsByIrrigationType} />
            <BreakdownList title={t('reports.cyclesByStatus')} data={cropReport?.cyclesByStatus} />
            <BreakdownList title={t('reports.cyclesByCrop')} data={cropReport?.cyclesByCrop} />
            <BreakdownList
              title={t('reports.expensesByCategory')}
              data={financeReport?.expenseBreakdown}
              formatter={(v) => formatCurrency(v)}
            />
            {financeReport?.incomeBreakdown && (
              <BreakdownList
                title={t('reports.incomeByCategory')}
                data={financeReport.incomeBreakdown}
                formatter={(v) => formatCurrency(v)}
              />
            )}
          </div>
        </div>
      )}
    </div>
  );
}
