import { useState } from "react";
import { useAdminMetrics, useAdminUsers, useActivateUser, useSuspendUser } from "@/hooks/useAdmin";
import { useAdminVerifications, useDecideVerification } from "@/hooks/useVerification";
import { useAdminDisputes, useResolveDispute } from "@/hooks/useDisputes";
import { toast } from "@/store/toastStore";
import { extractErrorMessage } from "@/lib/errors";
import FullPageSpinner from "@/components/ui/FullPageSpinner";
import type { VerificationStatus } from "@/types/user";
import type { Dispute, DisputeResolutionAction } from "@/types/dispute";

type Tab = "overview" | "verifications" | "disputes" | "users";

export default function AdminDashboardPage() {
  const [tab, setTab] = useState<Tab>("overview");

  return (
    <div className="mx-auto max-w-6xl px-4 py-8">
      <h1 className="text-2xl font-semibold text-gray-900">Admin Dashboard</h1>

      <div className="mt-6 inline-flex flex-wrap gap-1 rounded-xl border border-gray-200 bg-white p-1">
        {(["overview", "verifications", "disputes", "users"] as Tab[]).map((t) => (
          <button
            key={t}
            onClick={() => setTab(t)}
            className={`rounded-lg px-4 py-2 text-sm font-medium capitalize transition ${
              tab === t ? "bg-brand-600 text-white shadow-sm" : "text-gray-600 hover:text-gray-900"
            }`}
          >
            {t}
          </button>
        ))}
      </div>

      <div className="mt-6">
        {tab === "overview" && <OverviewTab />}
        {tab === "verifications" && <VerificationsTab />}
        {tab === "disputes" && <DisputesTab />}
        {tab === "users" && <UsersTab />}
      </div>
    </div>
  );
}

// --- Overview: KPI cards ---

function OverviewTab() {
  const { data: metrics, isLoading } = useAdminMetrics();

  if (isLoading || !metrics) {
    return <FullPageSpinner />;
  }

  return (
    <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
      <KpiCard label="Total Users" value={metrics.totalUsers.toString()} />
      <KpiCard label="Active Requests" value={metrics.activeRequests.toString()} />
      <KpiCard label="Completed Tasks" value={metrics.completedTasksCount.toString()} />
      <KpiCard label="Completed Volume" value={metrics.completedVolume.toFixed(2)} highlight />
      <KpiCard label="Open Disputes" value={metrics.openDisputes.toString()} warn={metrics.openDisputes > 0} />
      <KpiCard label="Pending Verifications" value={metrics.pendingVerifications.toString()} />
    </div>
  );
}

function KpiCard({
  label,
  value,
  highlight,
  warn,
}: {
  label: string;
  value: string;
  highlight?: boolean;
  warn?: boolean;
}) {
  return (
    <div className="rounded-2xl bg-white p-5 shadow-card">
      <p
        className={`text-2xl font-bold ${
          warn ? "text-danger-600" : highlight ? "text-success-600" : "text-gray-900"
        }`}
      >
        {value}
      </p>
      <p className="mt-1 text-sm text-gray-500">{label}</p>
    </div>
  );
}

// --- Verifications: approval table with ID document preview ---

function VerificationsTab() {
  const { data, isLoading } = useAdminVerifications("PENDING");
  const decideMutation = useDecideVerification();

  const handleDecision = (verificationId: string, decision: VerificationStatus) => {
    const rejectionReason = decision === "REJECTED" ? window.prompt("Rejection reason:") ?? undefined : undefined;
    if (decision === "REJECTED" && !rejectionReason) {
      toast("error", "A rejection reason is required.");
      return;
    }
    decideMutation.mutate(
      { verificationId, decision, rejectionReason },
      {
        onSuccess: () => toast("success", `Verification ${decision.toLowerCase()}.`),
        onError: (error) => toast("error", extractErrorMessage(error)),
      }
    );
  };

  if (isLoading) {
    return <FullPageSpinner />;
  }

  const items = data?.content ?? [];

  return (
    <div className="rounded-2xl bg-white shadow-card">
      {items.length === 0 ? (
        <p className="p-8 text-center text-sm text-gray-500">No pending verifications.</p>
      ) : (
        <div className="divide-y divide-gray-100">
          {items.map((v) => (
            <div key={v.id} className="flex flex-col gap-4 p-5 sm:flex-row sm:items-center sm:justify-between">
              <div className="flex items-center gap-4">
                <a href={v.studentIdDocumentUrl} target="_blank" rel="noreferrer">
                  <img
                    src={v.studentIdDocumentUrl}
                    alt="Student ID"
                    className="h-16 w-24 rounded-lg border border-gray-200 object-cover"
                  />
                </a>
                <div>
                  <p className="text-sm font-medium text-gray-900">{v.campusName}</p>
                  <p className="text-xs text-gray-500">Submitted {formatDate(v.submittedAt)}</p>
                </div>
              </div>
              <div className="flex gap-2">
                <button
                  onClick={() => handleDecision(v.id, "VERIFIED")}
                  disabled={decideMutation.isPending}
                  className="rounded-lg bg-success-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-success-500 disabled:opacity-60"
                >
                  Approve
                </button>
                <button
                  onClick={() => handleDecision(v.id, "REJECTED")}
                  disabled={decideMutation.isPending}
                  className="rounded-lg bg-danger-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-danger-500 disabled:opacity-60"
                >
                  Reject
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

// --- Disputes: resolution desk ---

function DisputesTab() {
  const { data, isLoading } = useAdminDisputes("OPEN");
  const [selected, setSelected] = useState<Dispute | null>(null);

  if (isLoading) {
    return <FullPageSpinner />;
  }

  const disputes = data?.content ?? [];

  if (selected) {
    return <DisputeDetail dispute={selected} onBack={() => setSelected(null)} />;
  }

  return (
    <div className="rounded-2xl bg-white shadow-card">
      {disputes.length === 0 ? (
        <p className="p-8 text-center text-sm text-gray-500">No open disputes. 🎉</p>
      ) : (
        <div className="divide-y divide-gray-100">
          {disputes.map((d) => (
            <button
              key={d.id}
              onClick={() => setSelected(d)}
              className="flex w-full items-center justify-between p-5 text-left hover:bg-gray-50"
            >
              <div>
                <p className="text-sm font-medium text-gray-900">{d.requestTitle}</p>
                <p className="text-xs text-gray-500">
                  {d.reason} · Raised by {d.raisedByName} against {d.againstUserName}
                </p>
              </div>
              <span className="rounded-full bg-warning-500/10 px-2.5 py-1 text-xs font-semibold text-warning-600">
                {d.status}
              </span>
            </button>
          ))}
        </div>
      )}
    </div>
  );
}

function DisputeDetail({ dispute, onBack }: { dispute: Dispute; onBack: () => void }) {
  const resolveMutation = useResolveDispute();
  const [resolution, setResolution] = useState<DisputeResolutionAction>("REFUND_REQUESTER");
  const [notes, setNotes] = useState("");
  const [splitHelper, setSplitHelper] = useState("");
  const [splitRequester, setSplitRequester] = useState("");

  const handleResolve = () => {
    const isSplit = resolution === "SPLIT";
    resolveMutation.mutate(
      {
        disputeId: dispute.id,
        resolution,
        notes: notes || undefined,
        splitHelperAmount: isSplit ? Number(splitHelper) : undefined,
        splitRequesterAmount: isSplit ? Number(splitRequester) : undefined,
      },
      {
        onSuccess: () => {
          toast("success", "Dispute resolved.");
          onBack();
        },
        onError: (error) => toast("error", extractErrorMessage(error)),
      }
    );
  };

  return (
    <div className="rounded-2xl bg-white p-6 shadow-card">
      <button onClick={onBack} className="text-sm text-brand-600 hover:text-brand-700">
        ← Back to disputes
      </button>

      <h2 className="mt-3 text-lg font-semibold text-gray-900">{dispute.requestTitle}</h2>
      <p className="mt-1 text-sm text-gray-600">
        <span className="font-medium">{dispute.raisedByName}</span> raised a dispute against{" "}
        <span className="font-medium">{dispute.againstUserName}</span> — {dispute.reason}
      </p>
      <p className="mt-2 whitespace-pre-wrap text-sm text-gray-800">{dispute.description}</p>
      <p className="mt-2 text-sm font-medium text-gray-900">
        Total held in escrow: {dispute.currency} {dispute.totalAmount.toFixed(2)}
      </p>

      {dispute.receiptImageUrl && (
        <div className="mt-4">
          <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">Purchase Receipt</p>
          <a href={dispute.receiptImageUrl} target="_blank" rel="noreferrer">
            <img
              src={dispute.receiptImageUrl}
              alt="Receipt"
              className="mt-1 h-40 rounded-xl border border-gray-200 object-cover"
            />
          </a>
        </div>
      )}

      {dispute.evidence.length > 0 && (
        <div className="mt-4">
          <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">Evidence</p>
          <div className="mt-1 flex flex-wrap gap-2">
            {dispute.evidence.map((e) => (
              <a key={e.id} href={e.evidenceUrl} target="_blank" rel="noreferrer">
                <img
                  src={e.evidenceUrl}
                  alt={e.description ?? "Evidence"}
                  className="h-24 w-24 rounded-lg border border-gray-200 object-cover"
                />
              </a>
            ))}
          </div>
        </div>
      )}

      <div className="mt-6 rounded-xl border border-gray-200 p-4">
        <h3 className="text-sm font-semibold text-gray-900">Resolve</h3>

        <div className="mt-3 flex flex-wrap gap-2">
          {(["REFUND_REQUESTER", "PAY_HELPER", "SPLIT"] as DisputeResolutionAction[]).map((option) => (
            <button
              key={option}
              onClick={() => setResolution(option)}
              className={`rounded-lg border px-3 py-1.5 text-xs font-medium ${
                resolution === option
                  ? "border-brand-600 bg-brand-50 text-brand-700"
                  : "border-gray-300 text-gray-600 hover:bg-gray-50"
              }`}
            >
              {option.replace("_", " ")}
            </button>
          ))}
        </div>

        {resolution === "SPLIT" && (
          <div className="mt-3 grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-gray-700">Helper amount</label>
              <input
                type="number"
                value={splitHelper}
                onChange={(e) => setSplitHelper(e.target.value)}
                className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-1.5 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-gray-700">Requester refund</label>
              <input
                type="number"
                value={splitRequester}
                onChange={(e) => setSplitRequester(e.target.value)}
                className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-1.5 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
              />
            </div>
            <p className="col-span-2 text-xs text-gray-400">
              Must sum to {dispute.currency} {dispute.totalAmount.toFixed(2)}
            </p>
          </div>
        )}

        <textarea
          value={notes}
          onChange={(e) => setNotes(e.target.value)}
          rows={2}
          placeholder="Resolution notes (optional)"
          className="mt-3 w-full rounded-lg border border-gray-300 px-3 py-2 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
        />

        <button
          onClick={handleResolve}
          disabled={resolveMutation.isPending}
          className="mt-3 rounded-lg bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700 disabled:cursor-not-allowed disabled:opacity-60"
        >
          {resolveMutation.isPending ? "Resolving..." : "Confirm Resolution"}
        </button>
      </div>
    </div>
  );
}

// --- Users: management table ---

function UsersTab() {
  const [page, setPage] = useState(0);
  const { data, isLoading } = useAdminUsers(page);
  const suspendMutation = useSuspendUser();
  const activateMutation = useActivateUser();

  if (isLoading) {
    return <FullPageSpinner />;
  }

  const users = data?.content ?? [];

  return (
    <div className="rounded-2xl bg-white shadow-card">
      <table className="w-full text-left text-sm">
        <thead className="border-b border-gray-100 text-xs uppercase tracking-wide text-gray-500">
          <tr>
            <th className="px-5 py-3">Name</th>
            <th className="px-5 py-3">Roles</th>
            <th className="px-5 py-3">Trust Score</th>
            <th className="px-5 py-3">Wallet</th>
            <th className="px-5 py-3">Status</th>
            <th className="px-5 py-3" />
          </tr>
        </thead>
        <tbody className="divide-y divide-gray-50">
          {users.map((u) => (
            <tr key={u.id}>
              <td className="px-5 py-3">
                <p className="font-medium text-gray-900">{u.fullName}</p>
                <p className="text-xs text-gray-500">{u.email}</p>
              </td>
              <td className="px-5 py-3 text-xs text-gray-600">{u.roles.join(", ")}</td>
              <td className="px-5 py-3">{u.trustScore.toFixed(1)}</td>
              <td className="px-5 py-3">{u.walletBalance.toFixed(2)}</td>
              <td className="px-5 py-3">
                <span
                  className={`rounded-full px-2 py-0.5 text-xs font-semibold ${
                    u.active ? "bg-success-500/10 text-success-600" : "bg-danger-500/10 text-danger-600"
                  }`}
                >
                  {u.active ? "Active" : "Suspended"}
                </span>
              </td>
              <td className="px-5 py-3 text-right">
                {u.active ? (
                  <button
                    onClick={() => suspendMutation.mutate(u.id)}
                    disabled={suspendMutation.isPending}
                    className="rounded-lg border border-danger-500/40 px-3 py-1 text-xs font-medium text-danger-600 hover:bg-danger-500/5"
                  >
                    Suspend
                  </button>
                ) : (
                  <button
                    onClick={() => activateMutation.mutate(u.id)}
                    disabled={activateMutation.isPending}
                    className="rounded-lg border border-success-500/40 px-3 py-1 text-xs font-medium text-success-600 hover:bg-success-500/5"
                  >
                    Activate
                  </button>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>

      {data && (
        <div className="flex items-center justify-center gap-3 border-t border-gray-100 p-4">
          <button
            onClick={() => setPage((p) => Math.max(0, p - 1))}
            disabled={page === 0}
            className="rounded-lg border border-gray-300 px-3 py-1.5 text-sm text-gray-700 hover:bg-gray-50 disabled:opacity-50"
          >
            Previous
          </button>
          <span className="text-sm text-gray-500">
            Page {data.number + 1} of {Math.max(data.totalPages, 1)}
          </span>
          <button
            onClick={() => setPage((p) => p + 1)}
            disabled={page + 1 >= data.totalPages}
            className="rounded-lg border border-gray-300 px-3 py-1.5 text-sm text-gray-700 hover:bg-gray-50 disabled:opacity-50"
          >
            Next
          </button>
        </div>
      )}
    </div>
  );
}

function formatDate(iso: string): string {
  return new Date(iso).toLocaleDateString(undefined, { year: "numeric", month: "short", day: "numeric" });
}
