import { usePaymentSummary } from "@/hooks/usePayments";
import { Link } from "react-router-dom";
import type { PaymentTransaction } from "@/types/payment";

export default function PaymentsPage() {
  const { data: summary, isLoading, error, refetch } = usePaymentSummary();

  return (
    <div className="mx-auto max-w-5xl px-4 py-8">
      <div className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">CampusCarry Payments & Transactions</h1>
          <p className="text-sm text-gray-500">
            Real-time payment tracking, Razorpay test mode verification, and escrow audit records.
          </p>
        </div>
        <button
          onClick={() => refetch()}
          className="self-start rounded-lg border border-gray-300 bg-white px-3 py-1.5 text-xs font-medium text-gray-700 hover:bg-gray-50"
        >
          🔄 Refresh
        </button>
      </div>

      {/* Info Callout regarding Real Razorpay vs Test Mode Escrow */}
      <div className="mt-6 rounded-xl border border-blue-100 bg-blue-50/70 p-4 text-sm text-blue-900 shadow-sm">
        <div className="flex items-start gap-3">
          <span className="text-xl">💳</span>
          <div>
            <h4 className="font-semibold">Razorpay Test Mode Active</h4>
            <p className="mt-1 text-xs leading-relaxed text-blue-800">
              Payments are executed via official Razorpay Test Checkout and verified on the server using HMAC-SHA256 signatures. 
              Funds are held in simulated CampusCarry Marketplace Escrow state until delivery is verified via OTP.
            </p>
          </div>
        </div>
      </div>

      {isLoading ? (
        <div className="mt-10 flex justify-center py-12">
          <div className="h-8 w-8 animate-spin rounded-full border-2 border-brand-200 border-t-brand-600" />
        </div>
      ) : error ? (
        <div className="mt-8 rounded-xl bg-danger-50 p-4 text-sm text-danger-700">
          Failed to load payments data. Please check backend connection.
        </div>
      ) : summary ? (
        <>
          {/* Summary Cards */}
          <div className="mt-6 grid grid-cols-2 gap-4 sm:grid-cols-4">
            <StatCard
              title="Pending Payments"
              amount={summary.pendingPayments}
              icon="⏳"
              color="border-yellow-200 bg-yellow-50/50 text-yellow-900"
            />
            <StatCard
              title="Payments Made"
              amount={summary.paymentsMade}
              icon="✅"
              color="border-green-200 bg-green-50/50 text-green-900"
            />
            <StatCard
              title="Protected in Escrow"
              amount={summary.protectedInEscrow}
              icon="🔒"
              color="border-indigo-200 bg-indigo-50/50 text-indigo-900"
            />
            <StatCard
              title="Refunds Processed"
              amount={summary.refunds}
              icon="↩️"
              color="border-gray-200 bg-gray-50/50 text-gray-900"
            />
          </div>

          {/* Transaction History Section */}
          <div className="mt-8 rounded-2xl border border-gray-200 bg-white p-6 shadow-sm">
            <h2 className="text-lg font-semibold text-gray-900">Transaction History</h2>
            <p className="mt-0.5 text-xs text-gray-500">
              Complete backend payment transaction log for your requests.
            </p>

            {summary.transactions.length === 0 ? (
              <div className="py-12 text-center text-sm text-gray-500">
                No payment transactions recorded yet. Create a request to initiate payment.
              </div>
            ) : (
              <div className="mt-4 overflow-x-auto">
                <table className="w-full text-left text-sm">
                  <thead>
                    <tr className="border-b border-gray-200 bg-gray-50 text-xs font-semibold uppercase tracking-wider text-gray-500">
                      <th className="px-4 py-3">Request</th>
                      <th className="px-4 py-3">Amount</th>
                      <th className="px-4 py-3">Escrow Status</th>
                      <th className="px-4 py-3">Payout Status</th>
                      <th className="px-4 py-3">Provider</th>
                      <th className="px-4 py-3">Razorpay Order ID</th>
                      <th className="px-4 py-3">Razorpay Payment ID</th>
                      <th className="px-4 py-3">Date</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100">
                    {summary.transactions.map((txn) => (
                      <TransactionRow key={txn.id} txn={txn} />
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      ) : null}
    </div>
  );
}

function StatCard({ title, amount, icon, color }: { title: string; amount: number; icon: string; color: string }) {
  return (
    <div className={`rounded-xl border p-4 shadow-sm ${color}`}>
      <div className="flex items-center justify-between">
        <span className="text-xs font-medium text-gray-600">{title}</span>
        <span className="text-lg">{icon}</span>
      </div>
      <div className="mt-2 text-xl font-bold text-gray-900">₹{amount.toFixed(2)}</div>
    </div>
  );
}

function TransactionRow({ txn }: { txn: PaymentTransaction }) {
  return (
    <tr className="hover:bg-gray-50/80 transition">
      <td className="px-4 py-3">
        <Link
          to={`/requests/${txn.requestId}`}
          className="font-medium text-brand-700 hover:underline line-clamp-1"
        >
          {txn.requestTitle}
        </Link>
      </td>
      <td className="px-4 py-3 font-semibold text-gray-900">
        ₹{txn.totalAmount.toFixed(2)}
      </td>
      <td className="px-4 py-3">
        <EscrowBadge status={txn.escrowStatus} />
      </td>
      <td className="px-4 py-3 text-xs">
        {txn.payoutStatus && txn.payoutStatus !== "NONE" ? (
          <div>
            <span className="inline-flex items-center rounded-full bg-blue-100 px-2 py-0.5 text-[11px] font-semibold text-blue-800">
              ⚡ {txn.payoutStatus}
            </span>
            {txn.payoutUpiId && (
              <p className="mt-0.5 font-mono text-[10px] text-gray-500">to {txn.payoutUpiId}</p>
            )}
          </div>
        ) : txn.escrowStatus === "RELEASED_TO_HELPER" ? (
          <span className="text-[11px] text-emerald-600 font-medium">Credited to Wallet</span>
        ) : (
          <span className="text-gray-400">—</span>
        )}
      </td>
      <td className="px-4 py-3">
        <span className="inline-flex items-center rounded-md bg-purple-50 px-2 py-0.5 text-xs font-semibold text-purple-700 border border-purple-200">
          {txn.provider || "RAZORPAY"}
        </span>
      </td>
      <td className="px-4 py-3 font-mono text-xs text-gray-600">
        {txn.gatewayOrderId}
      </td>
      <td className="px-4 py-3 font-mono text-xs text-gray-600">
        {txn.gatewayPaymentId ? (
          <span className="text-indigo-600 font-medium">{txn.gatewayPaymentId}</span>
        ) : (
          <span className="text-gray-400">—</span>
        )}
      </td>
      <td className="px-4 py-3 text-xs text-gray-500 whitespace-nowrap">
        {new Date(txn.createdAt).toLocaleDateString()} {new Date(txn.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
      </td>
    </tr>
  );
}

function EscrowBadge({ status }: { status: string }) {
  switch (status) {
    case "HELD_IN_ESCROW":
      return (
        <span className="inline-flex items-center rounded-full bg-indigo-100 px-2.5 py-0.5 text-xs font-semibold text-indigo-800">
          🔒 Held in Escrow
        </span>
      );
    case "RELEASED_TO_HELPER":
      return (
        <span className="inline-flex items-center rounded-full bg-emerald-100 px-2.5 py-0.5 text-xs font-semibold text-emerald-800">
          ✅ Released to Helper
        </span>
      );
    case "REFUNDED_TO_REQUESTER":
      return (
        <span className="inline-flex items-center rounded-full bg-gray-100 px-2.5 py-0.5 text-xs font-semibold text-gray-700">
          ↩️ Refunded
        </span>
      );
    case "INITIATED":
      return (
        <span className="inline-flex items-center rounded-full bg-amber-100 px-2.5 py-0.5 text-xs font-semibold text-amber-800">
          ⏳ Pending Payment
        </span>
      );
    case "FAILED":
      return (
        <span className="inline-flex items-center rounded-full bg-red-100 px-2.5 py-0.5 text-xs font-semibold text-red-800">
          ❌ Failed
        </span>
      );
    default:
      return (
        <span className="inline-flex items-center rounded-full bg-gray-100 px-2.5 py-0.5 text-xs font-medium text-gray-600">
          {status}
        </span>
      );
  }
}
