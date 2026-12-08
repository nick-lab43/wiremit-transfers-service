import { useCallback, useEffect, useMemo, useState } from 'react';
import { transfersApi, type Transfer, type TransferStatus } from './api/transfersApi';

const STATUS_FILTERS: Array<TransferStatus | 'ALL'> = [
  'ALL',
  'PENDING',
  'PAID',
  'FAILED',
  'CANCELLED',
];

const STATUS_BADGE_STYLES: Record<TransferStatus, string> = {
  PENDING: 'bg-amber-100 text-amber-800 border-amber-200',
  PAID: 'bg-emerald-100 text-emerald-800 border-emerald-200',
  FAILED: 'bg-rose-100 text-rose-800 border-rose-200',
  CANCELLED: 'bg-slate-200 text-slate-700 border-slate-300',
};

function calculatePreviewFee(amount: number): number {
  if (Number.isNaN(amount) || amount <= 0) return 0;
  const threePercent = Math.round(amount * 0.03 * 100) / 100;
  return Math.max(2.0, threePercent);
}

export function App() {
  const [apiHealthy, setApiHealthy] = useState<boolean | null>(null);
  const [customerId, setCustomerId] = useState<number>(1);
  const [statusFilter, setStatusFilter] = useState<TransferStatus | 'ALL'>('ALL');

  const [transfers, setTransfers] = useState<Transfer[]>([]);
  const [loadingList, setLoadingList] = useState<boolean>(true);
  const [listError, setListError] = useState<string | null>(null);

  // Create form state
  const [recipientId, setRecipientId] = useState<string>('1');
  const [amountInput, setAmountInput] = useState<string>('100.00');
  const [submitting, setSubmitting] = useState<boolean>(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [formSuccess, setFormSuccess] = useState<string | null>(null);
  const [cancellingId, setCancellingId] = useState<number | null>(null);

  const parsedAmount = parseFloat(amountInput);
  const previewFee = useMemo(() => calculatePreviewFee(parsedAmount), [parsedAmount]);
  const previewTotal = useMemo(
    () => (Number.isNaN(parsedAmount) ? 0 : parsedAmount + previewFee),
    [parsedAmount, previewFee]
  );

  const loadData = useCallback(async () => {
    setLoadingList(true);
    setListError(null);
    const healthy = await transfersApi.checkHealth();
    setApiHealthy(healthy);

    try {
      const data = await transfersApi.getCustomerTransfers(customerId, statusFilter);
      setTransfers(data);
    } catch (err) {
      setListError(err instanceof Error ? err.message : 'Failed to load transfers');
      setTransfers([]);
    } finally {
      setLoadingList(false);
    }
  }, [customerId, statusFilter]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  async function handleCreateTransfer(e: React.FormEvent) {
    e.preventDefault();
    setFormError(null);
    setFormSuccess(null);

    if (Number.isNaN(parsedAmount) || parsedAmount < 10 || parsedAmount > 1000) {
      setFormError('Transfer amount must be between $10.00 and $1,000.00.');
      return;
    }

    setSubmitting(true);
    try {
      const created = await transfersApi.createTransfer({
        customerId,
        recipientId: Number(recipientId),
        amount: Number(parsedAmount.toFixed(2)),
      });
      setFormSuccess(
        `Transfer #${created.id} created ($${created.amount.toFixed(2)} + $${created.fee.toFixed(2)} fee).`
      );
      await loadData();
    } catch (err) {
      setFormError(err instanceof Error ? err.message : 'Unable to create transfer');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleCancelTransfer(id: number) {
    setCancellingId(id);
    setListError(null);
    try {
      await transfersApi.cancelTransfer(id);
      await loadData();
    } catch (err) {
      setListError(err instanceof Error ? err.message : 'Unable to cancel transfer');
    } finally {
      setCancellingId(null);
    }
  }

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      {/* Top Bar */}
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-4 px-6 py-4">
          <div>
            <h1 className="text-xl font-bold tracking-tight text-slate-900">
              Wiremit Transfers Console
            </h1>
            <p className="text-xs text-slate-500">
              Cross-border remittance &amp; ledger operations
            </p>
          </div>

          <div className="flex items-center gap-4">
            <label className="flex items-center gap-2 text-sm font-medium text-slate-700">
              <span>Active Customer:</span>
              <select
                value={customerId}
                onChange={(e) => setCustomerId(Number(e.target.value))}
                className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm font-semibold text-slate-800 shadow-sm focus:border-indigo-500 focus:outline-none"
              >
                <option value={1}>Customer #1</option>
                <option value={2}>Customer #2</option>
              </select>
            </label>

            <span
              className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs font-semibold ${
                apiHealthy
                  ? 'border-emerald-200 bg-emerald-50 text-emerald-700'
                  : 'border-rose-200 bg-rose-50 text-rose-700'
              }`}
            >
              <span
                className={`h-2 w-2 rounded-full ${
                  apiHealthy ? 'bg-emerald-500' : 'bg-rose-500'
                }`}
              />
              {apiHealthy === null ? 'Checking API...' : apiHealthy ? 'API Online' : 'API Offline'}
            </span>
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="mx-auto grid max-w-6xl grid-cols-1 gap-8 px-6 py-8 lg:grid-cols-12">
        {/* Left Column: New Transfer Form */}
        <section className="lg:col-span-4">
          <div className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
            <h2 className="text-base font-semibold text-slate-900">New Money Transfer</h2>
            <p className="mt-1 text-xs text-slate-500">
              Limits: $10.00 – $1,000.00 USD • Fee: 3% (min $2.00)
            </p>

            <form onSubmit={handleCreateTransfer} className="mt-5 space-y-4">
              <div>
                <label className="block text-xs font-semibold uppercase tracking-wide text-slate-600">
                  Recipient ID
                </label>
                <input
                  type="number"
                  min={1}
                  required
                  value={recipientId}
                  onChange={(e) => setRecipientId(e.target.value)}
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                />
                <p className="mt-1 text-[11px] text-slate-400">
                  Try an ID belonging to another customer to test 400 validation.
                </p>
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wide text-slate-600">
                  Send Amount (USD)
                </label>
                <input
                  type="number"
                  step="0.01"
                  value={amountInput}
                  onChange={(e) => setAmountInput(e.target.value)}
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-medium focus:border-indigo-500 focus:outline-none"
                />
              </div>

              {/* Live Fee Breakdown Card */}
              <div className="rounded-lg border border-slate-200 bg-slate-50 p-3.5 text-sm">
                <div className="flex justify-between text-slate-600">
                  <span>Transfer Amount</span>
                  <span className="font-mono">
                    ${Number.isNaN(parsedAmount) ? '0.00' : parsedAmount.toFixed(2)}
                  </span>
                </div>
                <div className="mt-1.5 flex justify-between text-slate-600">
                  <span>Service Fee (3%, min $2)</span>
                  <span className="font-mono">${previewFee.toFixed(2)}</span>
                </div>
                <div className="mt-2 flex justify-between border-t border-slate-200 pt-2 font-semibold text-slate-900">
                  <span>Total Debit</span>
                  <span className="font-mono">${previewTotal.toFixed(2)}</span>
                </div>
              </div>

              {formError && (
                <div className="rounded-lg border border-rose-200 bg-rose-50 p-3 text-xs font-medium text-rose-700">
                  {formError}
                </div>
              )}

              {formSuccess && (
                <div className="rounded-lg border border-emerald-200 bg-emerald-50 p-3 text-xs font-medium text-emerald-700">
                  {formSuccess}
                </div>
              )}

              <button
                type="submit"
                disabled={submitting}
                className="w-full rounded-lg bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-50"
              >
                {submitting ? 'Submitting Transfer...' : 'Create Transfer'}
              </button>
            </form>
          </div>
        </section>

        {/* Right Column: Customer Transfers Ledger */}
        <section className="lg:col-span-8">
          <div className="rounded-xl border border-slate-200 bg-white shadow-sm">
            <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 px-6 py-4">
              <h2 className="text-base font-semibold text-slate-900">
                Customer #{customerId} Transfers
              </h2>

              <div className="flex flex-wrap gap-1.5">
                {STATUS_FILTERS.map((status) => (
                  <button
                    key={status}
                    onClick={() => setStatusFilter(status)}
                    className={`rounded-lg px-2.5 py-1 text-xs font-semibold transition ${
                      statusFilter === status
                        ? 'bg-slate-900 text-white'
                        : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                    }`}
                  >
                    {status}
                  </button>
                ))}
              </div>
            </div>

            {listError && (
              <div className="m-4 rounded-lg border border-rose-200 bg-rose-50 p-3 text-xs font-medium text-rose-700">
                {listError}
              </div>
            )}

            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
                  <tr>
                    <th className="px-6 py-3">ID</th>
                    <th className="px-6 py-3">Recipient</th>
                    <th className="px-6 py-3 text-right">Amount</th>
                    <th className="px-6 py-3 text-right">Fee</th>
                    <th className="px-6 py-3 text-right">Total</th>
                    <th className="px-6 py-3">Status</th>
                    <th className="px-6 py-3 text-right">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {loadingList ? (
                    <tr>
                      <td colSpan={7} className="px-6 py-8 text-center text-slate-400">
                        Loading transfers...
                      </td>
                    </tr>
                  ) : transfers.length === 0 ? (
                    <tr>
                      <td colSpan={7} className="px-6 py-8 text-center text-slate-400">
                        No transfers found for this filter.
                      </td>
                    </tr>
                  ) : (
                    transfers.map((t) => (
                      <tr key={t.id} className="hover:bg-slate-50/70">
                        <td className="px-6 py-3.5 font-mono text-xs font-semibold text-slate-700">
                          #{t.id}
                        </td>
                        <td className="px-6 py-3.5 text-slate-700">
                          Recipient #{t.recipientId}
                        </td>
                        <td className="px-6 py-3.5 text-right font-mono">
                          ${t.amount.toFixed(2)}
                        </td>
                        <td className="px-6 py-3.5 text-right font-mono text-slate-500">
                          ${t.fee.toFixed(2)}
                        </td>
                        <td className="px-6 py-3.5 text-right font-mono font-semibold">
                          ${t.total.toFixed(2)}
                        </td>
                        <td className="px-6 py-3.5">
                          <span
                            className={`inline-block rounded-full border px-2.5 py-0.5 text-[11px] font-semibold ${
                              STATUS_BADGE_STYLES[t.status]
                            }`}
                          >
                            {t.status}
                          </span>
                        </td>
                        <td className="px-6 py-3.5 text-right">
                          {t.status === 'PENDING' ? (
                            <button
                              onClick={() => handleCancelTransfer(t.id)}
                              disabled={cancellingId === t.id}
                              className="rounded-md border border-rose-200 bg-rose-50 px-2.5 py-1 text-xs font-semibold text-rose-700 transition hover:bg-rose-100 disabled:opacity-50"
                            >
                              {cancellingId === t.id ? 'Cancelling...' : 'Cancel'}
                            </button>
                          ) : (
                            <span className="text-xs text-slate-300">—</span>
                          )}
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </section>
      </main>
    </div>
  );
}

export default App;