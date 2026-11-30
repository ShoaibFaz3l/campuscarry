import { Link } from "react-router-dom";
import type { RequestSummary } from "@/types/request";
import StatusBadge from "./StatusBadge";

interface Props {
  request: RequestSummary;
  onAccept: (id: string) => void;
  accepting: boolean;
}

export default function RequestCard({ request, onAccept, accepting }: Props) {
  return (
    <div className="flex flex-col rounded-2xl bg-white p-5 shadow-card transition hover:shadow-lg">
      <div className="flex items-start justify-between gap-2">
        <div className="flex flex-wrap items-center gap-1.5">
          <span className="rounded-full bg-gray-100 px-2.5 py-1 text-xs font-medium text-gray-600">
            {request.category.name}
          </span>
          {request.paymentMethod === "CASH_ON_HANDOVER" ? (
            <span className="rounded-full bg-emerald-50 px-2 py-0.5 text-[10px] font-semibold text-emerald-700 border border-emerald-200">
              🤝 Cash
            </span>
          ) : (
            <span className="rounded-full bg-indigo-50 px-2 py-0.5 text-[10px] font-semibold text-indigo-700 border border-indigo-200">
              🔒 Escrow
            </span>
          )}
          {request.receiptRequired === false && (
            <span className="rounded-full bg-amber-50 px-2 py-0.5 text-[10px] font-semibold text-amber-700 border border-amber-200">
              ⚡ No Bill
            </span>
          )}
        </div>
        <StatusBadge status={request.status} />
      </div>

      <h3 className="mt-3 text-base font-semibold text-gray-900">{request.title}</h3>
      {request.brandModel && <p className="text-sm text-gray-500">{request.brandModel}</p>}

      <div className="mt-4 grid grid-cols-2 gap-3 text-sm">
        <div>
          <p className="text-xs uppercase tracking-wide text-gray-400">Budget</p>
          <p className="font-semibold text-gray-900">
            {request.currency} {request.maxItemBudget.toFixed(2)}
          </p>
        </div>
        <div>
          <p className="text-xs uppercase tracking-wide text-gray-400">Reward</p>
          <p className="font-semibold text-success-600">
            {request.currency} {request.helperReward.toFixed(2)}
          </p>
        </div>
      </div>

      <div className="mt-4 flex items-center gap-1.5 text-sm text-gray-500">
        <span aria-hidden>📍</span>
        <span className="truncate">{request.campusHandoverLocation}</span>
      </div>

      {request.deadline && (
        <div className="mt-1 text-sm text-gray-500">Due {formatDeadline(request.deadline)}</div>
      )}

      <div className="mt-4 flex items-center justify-between border-t border-gray-100 pt-3">
        <div className="text-xs text-gray-500">
          <span className="font-medium text-gray-700">{request.requesterName}</span>
          <span className="ml-1 text-brand-600">★ {request.requesterTrustScore.toFixed(1)}</span>
        </div>
        <Link to={`/requests/${request.id}`} className="text-xs font-medium text-brand-600 hover:text-brand-700">
          Details
        </Link>
      </div>

      <button
        onClick={() => onAccept(request.id)}
        disabled={accepting || request.status !== "OPEN"}
        className="mt-4 w-full rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white shadow-sm transition hover:bg-brand-700 disabled:cursor-not-allowed disabled:opacity-60"
      >
        {accepting ? "Accepting..." : "Accept Request"}
      </button>
    </div>
  );
}

function formatDeadline(iso: string): string {
  return new Date(iso).toLocaleString(undefined, {
    month: "short",
    day: "numeric",
    hour: "numeric",
    minute: "2-digit",
  });
}
