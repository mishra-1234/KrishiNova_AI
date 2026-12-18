import { useCallback, useEffect, useState } from 'react';
import { Wallet, TrendingUp, TrendingDown, Plus, Pencil, Trash2, RefreshCw, X } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import ConfirmDialog from '../../components/ConfirmDialog';
import LoadingSpinner from '../../components/LoadingSpinner';
import PaginationBar from '../../components/PaginationBar';
import StatusAlert from '../../components/StatusAlert';
import StatCard from '../../components/StatCard';
import { AgriModuleBanner } from '../../components/AgriDecorations';
import { AnimatedProgressBar } from '../../components/MotionPrimitives';
import { AGRI_MEDIA } from '../../utils/agriMedia';
import { farmService } from '../../services/farmService';
import { cropService } from '../../services/cropService';
import { operationsService } from '../../services/operationsService';
import { EXPENSE_CATEGORIES } from '../../utils/constants';
import {
  extractApiError,
  formatCurrency,
  formatDate,
  formatEnumLabel,
  formatNumber,
} from '../../utils/formatters';

function LedgerBreakdown({ title, map }) {
  const { t } = useTranslation();
  const entries = Object.entries(map || {});
  const maxVal = entries.reduce((m, [, v]) => Math.max(m, Number(v) || 0), 0);
  return (
    <div className="kn-card p-5 space-y-3">
      <h3 className="text-sm font-bold text-[#164E4A]">{title}</h3>
      {entries.length === 0 ? (
        <p className="text-xs text-[#657C52]">{t('finance.noBreakdown')}</p>
      ) : (
        <div className="space-y-2.5">
          {entries.map(([label, amount]) => {
            const pct = maxVal > 0 ? Math.round(((Number(amount) || 0) / maxVal) * 100) : 0;
            return (
              <div key={label} className="space-y-1">
                <div className="flex justify-between text-xs">
                  <span className="font-semibold text-[#657C52]">{formatEnumLabel(label)}</span>
                  <span className="font-bold text-[#164E4A]">{formatCurrency(amount)}</span>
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

export default function FinancePage() {
  const { t } = useTranslation();
  const [farms, setFarms] = useState([]);
  const [cycles, setCycles] = useState([]);
  const [expenses, setExpenses] = useState([]);
  const [expPage, setExpPage] = useState({ page: 0, totalPages: 0, totalElements: 0 });
  const [income, setIncome] = useState([]);
  const [incPage, setIncPage] = useState({ page: 0, totalPages: 0, totalElements: 0 });
  const [summary, setSummary] = useState(null);
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [tab, setTab] = useState('expenses');
  const [editingExpenseId, setEditingExpenseId] = useState(null);
  const [expenseForm, setExpenseForm] = useState({
    farmId: '',
    cropCycleId: '',
    category: 'SEEDS',
    amount: '',
    expenseDate: new Date().toISOString().slice(0, 10),
    description: '',
  });
  const [incomeForm, setIncomeForm] = useState({
    farmId: '',
    cropCycleId: '',
    amount: '',
    quantity: '',
    saleDate: new Date().toISOString().slice(0, 10),
    description: '',
  });
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadData = useCallback(async (sDate = startDate, eDate = endDate, ePage = 0, iPage = 0) => {
    try {
      const [farmsRes, cyclesRes, expRes, incRes, sumRes] = await Promise.all([
        farmService.getAll(),
        cropService.getCropCycles(0, 50),
        operationsService.getExpenses(ePage, 10),
        operationsService.getIncome(iPage, 10),
        operationsService.getFinanceSummary(sDate || undefined, eDate || undefined),
      ]);
      const farmList = farmsRes?.data || [];
      const ePageData = expRes?.data;
      const iPageData = incRes?.data;
      setFarms(farmList);
      setCycles(cyclesRes?.data?.content || []);
      setExpenses(ePageData?.content || []);
      setExpPage({
        page: ePageData?.page ?? 0,
        totalPages: ePageData?.totalPages ?? 0,
        totalElements: ePageData?.totalElements ?? 0,
      });
      setIncome(iPageData?.content || []);
      setIncPage({
        page: iPageData?.page ?? 0,
        totalPages: iPageData?.totalPages ?? 0,
        totalElements: iPageData?.totalElements ?? 0,
      });
      setSummary(sumRes?.data || null);
      setError('');
      if (farmList[0]) {
        const defaultFarmId = String(farmList[0].id);
        setExpenseForm((prev) => ({ ...prev, farmId: prev.farmId || defaultFarmId }));
        setIncomeForm((prev) => ({ ...prev, farmId: prev.farmId || defaultFarmId }));
      }
    } catch (err) {
      setError(extractApiError(err, t('finance.errors.load')));
    } finally {
      setLoading(false);
    }
  }, [startDate, endDate, t]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) loadData('', '', 0, 0);
    });
    return () => {
      active = false;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleSaveExpense = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    setSuccess('');
    try {
      const payload = {
        farmId: Number(expenseForm.farmId),
        cropCycleId: expenseForm.cropCycleId ? Number(expenseForm.cropCycleId) : null,
        category: expenseForm.category,
        amount: Number(expenseForm.amount),
        expenseDate: expenseForm.expenseDate,
        description: expenseForm.description.trim() || null,
      };
      if (editingExpenseId) {
        await operationsService.updateExpense(editingExpenseId, payload);
        setSuccess(t('finance.messages.expenseUpdated'));
        setEditingExpenseId(null);
      } else {
        await operationsService.createExpense(payload);
        setSuccess(t('finance.messages.expenseCreated'));
      }
      setExpenseForm((prev) => ({ ...prev, amount: '', description: '' }));
      await loadData(startDate, endDate, 0, incPage.page);
    } catch (err) {
      setError(extractApiError(err, t('finance.errors.saveExpense')));
    } finally {
      setSubmitting(false);
    }
  };

  const startEditExpense = (item) => {
    setEditingExpenseId(item.id);
    setExpenseForm({
      farmId: String(item.farmId),
      cropCycleId: item.cropCycleId ? String(item.cropCycleId) : '',
      category: item.category,
      amount: String(item.amount),
      expenseDate: item.expenseDate,
      description: item.description || '',
    });
    setTab('expenses');
  };

  const confirmDeleteExpense = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    setError('');
    try {
      await operationsService.deleteExpense(deleteTarget.id);
      setSuccess(t('finance.messages.expenseDeleted'));
      setDeleteTarget(null);
      await loadData(startDate, endDate, expPage.page, incPage.page);
    } catch (err) {
      setError(extractApiError(err, t('finance.errors.deleteExpense')));
      setDeleteTarget(null);
    } finally {
      setDeleting(false);
    }
  };

  const handleAddIncome = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    setSuccess('');
    try {
      await operationsService.createIncome({
        farmId: Number(incomeForm.farmId),
        cropCycleId: incomeForm.cropCycleId ? Number(incomeForm.cropCycleId) : null,
        amount: Number(incomeForm.amount),
        quantity: incomeForm.quantity ? Number(incomeForm.quantity) : null,
        saleDate: incomeForm.saleDate,
        description: incomeForm.description.trim() || null,
      });
      setIncomeForm((prev) => ({ ...prev, amount: '', quantity: '', description: '' }));
      setSuccess(t('finance.messages.incomeCreated'));
      await loadData(startDate, endDate, expPage.page, 0);
    } catch (err) {
      setError(extractApiError(err, t('finance.errors.saveIncome')));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      <AgriModuleBanner
        image={AGRI_MEDIA.farmerGrains}
        badge={t('finance.badge')}
        title={t('finance.title')}
        subtitle={t('finance.subtitle')}
      />

      {error && (
        <div className="space-y-2">
          <StatusAlert type="error" message={error} onClose={() => setError('')} />
          <button
            type="button"
            onClick={() => {
              setLoading(true);
              loadData(startDate, endDate, expPage.page, incPage.page);
            }}
            className="kn-btn-secondary text-xs py-1.5"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            {t('common.retry')}
          </button>
        </div>
      )}
      <StatusAlert type="success" message={success} onClose={() => setSuccess('')} />

      {/* Date Range Filter for Summary */}
      <form
        onSubmit={(e) => {
          e.preventDefault();
          setLoading(true);
          loadData(startDate, endDate, expPage.page, incPage.page);
        }}
        className="kn-card p-4 flex flex-wrap items-end gap-3"
      >
        <div>
          <label className="block text-xs font-medium text-[#657C52] mb-1">{t('finance.summaryFrom')}</label>
          <input type="date" className="kn-input" value={startDate} onChange={(e) => setStartDate(e.target.value)} />
        </div>
        <div>
          <label className="block text-xs font-medium text-[#657C52] mb-1">{t('finance.summaryTo')}</label>
          <input type="date" className="kn-input" value={endDate} onChange={(e) => setEndDate(e.target.value)} />
        </div>
        <button type="submit" className="kn-btn-secondary">{t('finance.filterSummary')}</button>
        {(startDate || endDate) && (
          <button
            type="button"
            onClick={() => {
              setStartDate('');
              setEndDate('');
              setLoading(true);
              loadData('', '', expPage.page, incPage.page);
            }}
            className="kn-btn-secondary"
          >
            {t('finance.clearDates')}
          </button>
        )}
      </form>

      {loading ? (
        <LoadingSpinner label={t('finance.loading')} />
      ) : (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <StatCard
              title={t('finance.totalIncome')}
              value={formatCurrency(summary?.totalIncome)}
              subtitle={t('finance.totalIncomeSub')}
              icon={TrendingUp}
              tone="teal"
            />
            <StatCard
              title={t('finance.totalExpenses')}
              value={formatCurrency(summary?.totalExpenses)}
              subtitle={t('finance.totalExpensesSub')}
              icon={TrendingDown}
              tone="terracotta"
            />
            <StatCard
              title={t('finance.netProfitLoss')}
              value={formatCurrency(summary?.netProfitOrLoss)}
              subtitle={t('reports.statusLabel', {
                status: summary?.status ? formatEnumLabel(summary.status) : t('finance.calculated'),
              })}
              icon={Wallet}
              tone={Number(summary?.netProfitOrLoss || 0) >= 0 ? 'herb' : 'terracotta'}
            />
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <LedgerBreakdown title={t('finance.expenseBreakdown')} map={summary?.expenseBreakdown} />
            <LedgerBreakdown title={t('finance.incomeBreakdown')} map={summary?.incomeBreakdown} />
          </div>

          <div className="flex gap-2 border-b border-[#D8C39A]">
            <button
              type="button"
              onClick={() => setTab('expenses')}
              className={`px-4 py-2.5 text-sm font-bold border-b-2 transition-colors ${
                tab === 'expenses'
                  ? 'border-[#164E4A] text-[#164E4A]'
                  : 'border-transparent text-[#657C52] hover:text-[#164E4A]'
              }`}
            >
              {t('finance.expensesTab', { count: formatNumber(expPage.totalElements || expenses.length) })}
            </button>
            <button
              type="button"
              onClick={() => setTab('income')}
              className={`px-4 py-2.5 text-sm font-bold border-b-2 transition-colors ${
                tab === 'income'
                  ? 'border-[#164E4A] text-[#164E4A]'
                  : 'border-transparent text-[#657C52] hover:text-[#164E4A]'
              }`}
            >
              {t('finance.incomeTab', { count: formatNumber(incPage.totalElements || income.length) })}
            </button>
          </div>

          {tab === 'expenses' ? (
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
              <form onSubmit={handleSaveExpense} className="lg:col-span-4 kn-card p-6 space-y-4 self-start">
                <div className="flex items-center justify-between">
                  <h2 className="text-base font-bold text-[#164E4A]">
                    {editingExpenseId ? t('finance.editExpense') : t('finance.recordExpense')}
                  </h2>
                  {editingExpenseId && (
                    <button
                      type="button"
                      onClick={() => {
                        setEditingExpenseId(null);
                        setExpenseForm((p) => ({ ...p, amount: '', description: '' }));
                      }}
                      className="text-xs font-semibold text-[#C47752] hover:underline flex items-center gap-1"
                    >
                      <X className="h-3.5 w-3.5" /> {t('common.cancel')}
                    </button>
                  )}
                </div>
                <div>
                  <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('finance.farm')}</label>
                  <select
                    required
                    className="kn-input"
                    value={expenseForm.farmId}
                    onChange={(e) => setExpenseForm({ ...expenseForm, farmId: e.target.value })}
                  >
                    <option value="">{t('finance.selectFarm')}</option>
                    {farms.map((f) => (
                      <option key={f.id} value={f.id}>{f.farmName}</option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('finance.category')}</label>
                  <select
                    className="kn-input"
                    value={expenseForm.category}
                    onChange={(e) => setExpenseForm({ ...expenseForm, category: e.target.value })}
                  >
                    {EXPENSE_CATEGORIES.map((c) => (
                      <option key={c} value={c}>{formatEnumLabel(c)}</option>
                    ))}
                  </select>
                </div>
                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('finance.amountInr')}</label>
                    <input
                      type="number" step="0.01" min="0.01" required
                      className="kn-input"
                      value={expenseForm.amount}
                      onChange={(e) => setExpenseForm({ ...expenseForm, amount: e.target.value })}
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('finance.date')}</label>
                    <input
                      type="date" required
                      className="kn-input"
                      value={expenseForm.expenseDate}
                      onChange={(e) => setExpenseForm({ ...expenseForm, expenseDate: e.target.value })}
                    />
                  </div>
                </div>
                <div>
                  <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('finance.cropCycleOptional')}</label>
                  <select
                    className="kn-input"
                    value={expenseForm.cropCycleId}
                    onChange={(e) => setExpenseForm({ ...expenseForm, cropCycleId: e.target.value })}
                  >
                    <option value="">{t('finance.generalExpense')}</option>
                    {cycles.map((c) => (
                      <option key={c.id} value={c.id}>{c.cropName} ({c.farmName})</option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('finance.notes')}</label>
                  <input
                    type="text"
                    className="kn-input"
                    placeholder={t('finance.expensePlaceholder')}
                    value={expenseForm.description}
                    onChange={(e) => setExpenseForm({ ...expenseForm, description: e.target.value })}
                  />
                </div>
                <button type="submit" disabled={submitting || farms.length === 0} className="kn-btn-primary w-full">
                  <Plus className="h-4 w-4" />
                  {editingExpenseId ? t('finance.updateExpense') : t('finance.addExpense')}
                </button>
              </form>

              <div className="lg:col-span-8 space-y-4">
                <div className="kn-card overflow-hidden">
                  {expenses.length === 0 ? (
                    <p className="p-6 text-sm text-[#657C52]">{t('finance.noExpenses')}</p>
                  ) : (
                    <div className="overflow-x-auto">
                      <table className="w-full text-left text-sm">
                        <thead className="kn-table-head text-xs uppercase">
                          <tr>
                            <th className="px-4 py-3">{t('finance.colDate')}</th>
                            <th className="px-4 py-3">{t('finance.colCategory')}</th>
                            <th className="px-4 py-3">{t('finance.colFarmNotes')}</th>
                            <th className="px-4 py-3">{t('finance.colAmount')}</th>
                            <th className="px-4 py-3 text-right">{t('common.actions')}</th>
                          </tr>
                        </thead>
                        <tbody className="divide-y divide-[#D8C39A]">
                          {expenses.map((item) => (
                            <tr key={item.id} className="hover:bg-[#E8DCC4]/40">
                              <td className="px-4 py-3 text-xs text-[#657C52]">{formatDate(item.expenseDate)}</td>
                              <td className="px-4 py-3 font-bold text-[#164E4A]">
                                {formatEnumLabel(item.category)}
                              </td>
                              <td className="px-4 py-3">
                                <div className="text-[#373B32] font-medium">{item.farmName}</div>
                                {item.description && <div className="text-xs text-[#657C52]">{item.description}</div>}
                              </td>
                              <td className="px-4 py-3 font-bold text-[#C47752]">
                                {formatCurrency(item.amount)}
                              </td>
                              <td className="px-4 py-3 text-right space-x-1">
                                <button
                                  type="button"
                                  onClick={() => startEditExpense(item)}
                                  className="p-1.5 rounded-lg text-[#164E4A] hover:bg-[#D8C39A]"
                                  title={t('common.edit')}
                                >
                                  <Pencil className="h-4 w-4" />
                                </button>
                                <button
                                  type="button"
                                  onClick={() => setDeleteTarget(item)}
                                  className="p-1.5 rounded-lg text-[#C47752] hover:bg-[#C47752]/15"
                                  title={t('common.delete')}
                                >
                                  <Trash2 className="h-4 w-4" />
                                </button>
                              </td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  )}
                </div>

                <PaginationBar
                  page={expPage.page}
                  totalPages={expPage.totalPages}
                  totalElements={expPage.totalElements}
                  onPageChange={(nextPage) => {
                    setLoading(true);
                    loadData(startDate, endDate, nextPage, incPage.page);
                  }}
                />
              </div>
            </div>
          ) : (
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
              <form onSubmit={handleAddIncome} className="lg:col-span-4 kn-card p-6 space-y-4 self-start">
                <h2 className="text-base font-bold text-[#164E4A]">{t('finance.recordIncome')}</h2>
                <div>
                  <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('finance.farm')}</label>
                  <select
                    required
                    className="kn-input"
                    value={incomeForm.farmId}
                    onChange={(e) => setIncomeForm({ ...incomeForm, farmId: e.target.value })}
                  >
                    <option value="">{t('finance.selectFarm')}</option>
                    {farms.map((f) => (
                      <option key={f.id} value={f.id}>{f.farmName}</option>
                    ))}
                  </select>
                </div>
                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('finance.amountInr')}</label>
                    <input
                      type="number" step="0.01" min="0.01" required
                      className="kn-input"
                      value={incomeForm.amount}
                      onChange={(e) => setIncomeForm({ ...incomeForm, amount: e.target.value })}
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('finance.quantityQtl')}</label>
                    <input
                      type="number" step="0.01" min="0"
                      className="kn-input"
                      value={incomeForm.quantity}
                      onChange={(e) => setIncomeForm({ ...incomeForm, quantity: e.target.value })}
                    />
                  </div>
                </div>
                <div>
                  <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('finance.saleDate')}</label>
                  <input
                    type="date" required
                    className="kn-input"
                    value={incomeForm.saleDate}
                    onChange={(e) => setIncomeForm({ ...incomeForm, saleDate: e.target.value })}
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-[#164E4A] mb-1">{t('finance.notes')}</label>
                  <input
                    type="text"
                    className="kn-input"
                    placeholder={t('finance.incomePlaceholder')}
                    value={incomeForm.description}
                    onChange={(e) => setIncomeForm({ ...incomeForm, description: e.target.value })}
                  />
                </div>
                <button type="submit" disabled={submitting || farms.length === 0} className="kn-btn-primary w-full">
                  <Plus className="h-4 w-4" />
                  {t('finance.addIncome')}
                </button>
              </form>

              <div className="lg:col-span-8 space-y-4">
                <div className="kn-card overflow-hidden">
                  {income.length === 0 ? (
                    <p className="p-6 text-sm text-[#657C52]">{t('finance.noIncome')}</p>
                  ) : (
                    <div className="overflow-x-auto">
                      <table className="w-full text-left text-sm">
                        <thead className="kn-table-head text-xs uppercase">
                          <tr>
                            <th className="px-4 py-3">{t('finance.colSaleDate')}</th>
                            <th className="px-4 py-3">{t('finance.colFarmDesc')}</th>
                            <th className="px-4 py-3">{t('finance.colQuantity')}</th>
                            <th className="px-4 py-3">{t('finance.colAmount')}</th>
                          </tr>
                        </thead>
                        <tbody className="divide-y divide-[#D8C39A]">
                          {income.map((item) => (
                            <tr key={item.id} className="hover:bg-[#E8DCC4]/40">
                              <td className="px-4 py-3 text-xs text-[#657C52]">{formatDate(item.saleDate)}</td>
                              <td className="px-4 py-3">
                                <div className="font-bold text-[#164E4A]">{item.farmName}</div>
                                {item.description && <div className="text-xs text-[#657C52]">{item.description}</div>}
                              </td>
                              <td className="px-4 py-3 text-[#657C52]">
                                {item.quantity != null ? t('finance.qtlValue', { qty: formatNumber(item.quantity) }) : '-'}
                              </td>
                              <td className="px-4 py-3 font-bold text-[#164E4A]">
                                {formatCurrency(item.amount)}
                              </td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  )}
                </div>

                <PaginationBar
                  page={incPage.page}
                  totalPages={incPage.totalPages}
                  totalElements={incPage.totalElements}
                  onPageChange={(nextPage) => {
                    setLoading(true);
                    loadData(startDate, endDate, expPage.page, nextPage);
                  }}
                />
              </div>
            </div>
          )}
        </>
      )}

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title={t('finance.deleteTitle')}
        message={
          deleteTarget
            ? t('finance.deleteMsg', {
                category: formatEnumLabel(deleteTarget.category),
                amount: formatCurrency(deleteTarget.amount),
              })
            : ''
        }
        confirmLabel={t('common.confirmDelete')}
        loading={deleting}
        onCancel={() => !deleting && setDeleteTarget(null)}
        onConfirm={confirmDeleteExpense}
      />
    </div>
  );
}
