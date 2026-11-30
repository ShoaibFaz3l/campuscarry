import { useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { useAcceptRequest, useCancelRequest, useRequestDetail } from "@/hooks/useRequests";
import { useCurrentUser } from "@/hooks/useAuth";
import {
  useMarkInTransit,
  useMarkPurchased,
  useMarkReadyForHandover,
  useTaskProgress,
} from "@/hooks/useTasks";
import { useReceipt, useUploadReceipt } from "@/hooks/usePurchase";
import { useGenerateOtp, useVerifyOtp } from "@/hooks/useHandover";
import { toast } from "@/store/toastStore";
import { extractErrorMessage } from "@/lib/errors";
import StatusBadge from "@/components/request/StatusBadge";
import FullPageSpinner from "@/components/ui/FullPageSpinner";
import CheckoutModal from "@/components/payment/CheckoutModal";
import TaskChatBox from "@/components/chat/TaskChatBox";
import RatingModal from "@/components/rating/RatingModal";
import RaiseDisputeModal from "@/components/dispute/RaiseDisputeModal";
import { useRatingStatus } from "@/hooks/useRatings";
import type { RequestStatus } from "@/types/request";
import type { PurchaseReceipt } from "@/types/purchase";

const CANCELLABLE_STATUSES: RequestStatus[] = [
  "PENDING_PAYMENT",
  "OPEN",
  "ACCEPTED",
  "PURCHASED",
  "IN_TRANSIT",
];

const PROGRESS_STEPS: { status: RequestStatus; label: string }[] = [
  { status: "OPEN", label: "Open" },
  { status: "ACCEPTED", label: "Accepted" },
  { status: "PURCHASED", label: "Purchased" },
  { status: "IN_TRANSIT", label: "In Transit" },
  { status: "READY_FOR_HANDOVER", label: "Ready" },
  { status: "COMPLETED", label: "Completed" },
];

export default function RequestDetailsPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const currentUser = useCurrentUser();
  const { data: request, isLoading, isError } = useRequestDetail(id);
  const { data: progress } = useTaskProgress(id);
  const acceptMutation = useAcceptRequest();
  const cancelMutation = useCancelRequest();
  const markInTransitMutation = useMarkInTransit();
  const markReadyMutation = useMarkReadyForHandover();
  const { data: receipt } = useReceipt(id);
  const [cancelReason, setCancelReason] = useState("");
  const [showCancelForm, setShowCancelForm] = useState(false);
  const [checkoutOpen, setCheckoutOpen] = useState(false);
  const [ratingOpen, setRatingOpen] = useState(false);
  const [disputeOpen, setDisputeOpen] = useState(false);
  const { data: ratingStatus } = useRatingStatus(id);

  if (isLoading) {
    return <FullPageSpinner />;
  }

  if (isError || !request || !id) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-16 text-center">
        <h1 className="text-xl font-semibold text-gray-900">Request not found</h1>
        <p className="mt-2 text-sm text-gray-500">It may have been removed, or the link is incorrect.</p>
        <button
          onClick={() => navigate("/")}
          className="mt-4 rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700"
        >
          Back to feed
        </button>
      </div>
    );
  }

  const isOwnRequest = currentUser?.id === request.requesterId;
  const isAssignedHelper = currentUser?.id === request.helperId;
  const canAccept = request.status === "OPEN" && !isOwnRequest;
  const canRequesterDirectCancel = isOwnRequest && ["PENDING_PAYMENT", "OPEN", "ACCEPTED"].includes(request.status);
  const canHelperOrAdminCancel =
    (isAssignedHelper || currentUser?.roles.includes("ADMIN")) && CANCELLABLE_STATUSES.includes(request.status);
  const canCancel = canRequesterDirectCancel || canHelperOrAdminCancel;
  const needsPayment = isOwnRequest && request.status === "PENDING_PAYMENT";

  const handleAccept = () => {
    acceptMutation.mutate(request.id, {
      onSuccess: () => toast("success", "You've accepted this request. Time to head out!"),
      onError: (error) => {
        // Covers the "someone else just accepted it" 409 from the atomic
        // UPDATE ... WHERE status = 'OPEN' race, and the "not verified" 403.
        toast("error", extractErrorMessage(error));
      },
    });
  };

  const handleCancel = () => {
    cancelMutation.mutate(
      { id: request.id, reason: cancelReason || undefined },
      {
        onSuccess: () => {
          toast(
            "success",
            `Request cancelled. ₹${request.totalAmount ?? 0} refunded instantly to your CampusCarry Wallet!`
          );
          setShowCancelForm(false);
        },
        onError: (error) => toast("error", extractErrorMessage(error)),
      }
    );
  };

  const runTransition = (
    mutation: { mutate: (id: string, opts: { onSuccess: () => void; onError: (e: unknown) => void }) => void },
    successMessage: string
  ) => {
    mutation.mutate(request.id, {
      onSuccess: () => toast("success", successMessage),
      onError: (error) => toast("error", extractErrorMessage(error)),
    });
  };

  return (
    <div className="mx-auto max-w-3xl px-4 py-10">
      <div className="flex items-start justify-between gap-4">
        <div>
          <div className="flex flex-wrap items-center gap-2">
            <span className="rounded-full bg-gray-100 px-2.5 py-1 text-xs font-medium text-gray-600">
              {request.category.name}
            </span>
            {request.paymentMethod === "CASH_ON_HANDOVER" ? (
              <span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 px-2.5 py-1 text-xs font-semibold text-emerald-700 border border-emerald-200">
                🤝 Pay on Handover (Cash/Direct UPI)
              </span>
            ) : (
              <span className="inline-flex items-center gap-1 rounded-full bg-indigo-50 px-2.5 py-1 text-xs font-semibold text-indigo-700 border border-indigo-200">
                🔒 Online Escrow Protected
              </span>
            )}
            {request.receiptRequired === false ? (
              <span className="inline-flex items-center gap-1 rounded-full bg-amber-50 px-2.5 py-1 text-xs font-semibold text-amber-700 border border-amber-200">
                ⚡ Receipt Optional
              </span>
            ) : (
              <span className="inline-flex items-center gap-1 rounded-full bg-gray-100 px-2.5 py-1 text-xs font-medium text-gray-600">
                🧾 Bill Mandatory
              </span>
            )}
          </div>
          <h1 className="mt-3 text-2xl font-semibold text-gray-900">{request.title}</h1>
          {request.brandModel && <p className="mt-1 text-sm text-gray-500">{request.brandModel}</p>}
        </div>
        <StatusBadge status={request.status} />
      </div>

      {request.paymentMethod === "CASH_ON_HANDOVER" ? (
        <div className="mt-4 rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-900 shadow-sm">
          {isOwnRequest ? (
            <>
              🤝 <strong>Pay in Person:</strong> You agreed to pay <strong>{request.currency} {request.totalAmount.toFixed(2)}</strong> in cash or direct UPI to your helper upon inspecting your item.
            </>
          ) : (
            <>
              🤝 <strong>Pay on Handover:</strong> Collect <strong>{request.currency} {request.totalAmount.toFixed(2)}</strong> in cash or direct UPI from {request.requesterName} when you handover the item at {request.campusHandoverLocation}.
            </>
          )}
        </div>
      ) : (
        <>
          {isOwnRequest && request.status !== "PENDING_PAYMENT" && (
            <EscrowBanner role="REQUESTER" totalAmount={request.totalAmount} currency={request.currency} />
          )}
          {isAssignedHelper && (
            <EscrowBanner role="HELPER" totalAmount={request.totalAmount} currency={request.currency} />
          )}
        </>
      )}

      {needsPayment && (
        <div className="mt-4 flex items-center justify-between rounded-xl border border-warning-500/30 bg-warning-500/5 px-4 py-3">
          <p className="text-sm text-warning-700">
            Payment is required before this request goes live on the marketplace.
          </p>
          <button
            onClick={() => setCheckoutOpen(true)}
            className="rounded-lg bg-brand-600 px-3 py-1.5 text-sm font-semibold text-white hover:bg-brand-700"
          >
            Pay now
          </button>
        </div>
      )}

      {request.status !== "PENDING_PAYMENT" &&
        request.status !== "CANCELLED" &&
        request.status !== "DISPUTED" &&
        request.status !== "EXPIRED" && <ProgressTracker current={request.status} />}

      <div className="mt-6 grid grid-cols-1 gap-4 sm:grid-cols-3">
        <InfoCard label="Max item budget" value={`${request.currency} ${request.maxItemBudget.toFixed(2)}`} />
        <InfoCard label="Helper reward" value={`${request.currency} ${request.helperReward.toFixed(2)}`} highlight />
        <InfoCard label="Total" value={`${request.currency} ${request.totalAmount.toFixed(2)}`} />
      </div>

      <section className="mt-6 rounded-2xl bg-white p-6 shadow-card">
        <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">Instructions</h2>
        <p className="mt-2 whitespace-pre-wrap text-sm text-gray-800">{request.description}</p>
        {request.preferredShop && (
          <p className="mt-3 text-sm text-gray-600">
            <span className="font-medium text-gray-800">Preferred shop:</span> {request.preferredShop}
          </p>
        )}
      </section>

      <section className="mt-4 rounded-2xl bg-white p-6 shadow-card">
        <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">Handover</h2>
        <div className="mt-3 flex items-start gap-3 rounded-xl border border-gray-100 bg-gray-50 p-4">
          <span className="text-xl" aria-hidden>
            📍
          </span>
          <div>
            <p className="font-medium text-gray-900">{request.campusHandoverLocation}</p>
            <p className="text-sm text-gray-500">Campus pickup point — confirm exact spot with the requester.</p>
          </div>
        </div>
        {request.deadline && (
          <p className="mt-3 text-sm text-gray-600">
            <span className="font-medium text-gray-800">Deadline:</span> {formatDeadline(request.deadline)}
          </p>
        )}
      </section>

      <section className="mt-4 rounded-2xl bg-white p-6 shadow-card">
        <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">People</h2>
        <div className="mt-3 flex flex-col gap-3 sm:flex-row sm:justify-between">
          <div>
            <p className="text-xs text-gray-500">Requester</p>
            <p className="font-medium text-gray-900">
              {request.requesterName} <span className="text-brand-600">★ {request.requesterTrustScore.toFixed(1)}</span>
            </p>
          </div>
          {request.helperName && (
            <div>
              <p className="text-xs text-gray-500">Helper</p>
              <p className="font-medium text-gray-900">
                {request.helperName}
                {isAssignedHelper && <span className="ml-2 text-xs text-brand-600">(You)</span>}
              </p>
            </div>
          )}
        </div>
      </section>

      {request.helperName && <TaskChatBox requestId={id} />}

      {progress && progress.history.length > 0 && (
        <section className="mt-4 rounded-2xl bg-white p-6 shadow-card">
          <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">Activity</h2>
          <ul className="mt-3 space-y-2">
            {progress.history.map((entry, index) => (
              <li key={index} className="flex justify-between text-sm">
                <span className="text-gray-700">
                  {entry.fromStatus ? `${entry.fromStatus} → ${entry.toStatus}` : entry.toStatus}
                  {entry.note && <span className="text-gray-400"> — {entry.note}</span>}
                </span>
                <span className="shrink-0 text-xs text-gray-400">{formatDeadline(entry.createdAt)}</span>
              </li>
            ))}
          </ul>
        </section>
      )}

      {request.cancellationReason && (
        <div className="mt-4 rounded-xl bg-gray-100 px-4 py-3 text-sm text-gray-600">
          <span className="font-medium text-gray-800">Cancellation reason:</span> {request.cancellationReason}
        </div>
      )}

      {/* --- Helper: upload city purchase bill (uploading also marks the task PURCHASED) --- */}
      {isAssignedHelper && (request.status === "ACCEPTED" || request.status === "PURCHASED") && !receipt && (
        <ReceiptUploadPanel
          requestId={id}
          maxItemBudget={request.maxItemBudget}
          currency={request.currency}
          receiptRequired={request.receiptRequired}
        />
      )}

      {/* --- Requester: view uploaded bill once it exists --- */}
      {isOwnRequest && receipt && <ReceiptViewPanel receipt={receipt} />}

      {isAssignedHelper && request.status === "PURCHASED" && (
        <ActionBar
          label="Let the requester know you're heading to campus."
          buttonLabel="Mark In Transit"
          pending={markInTransitMutation.isPending}
          onClick={() => runTransition(markInTransitMutation, "Marked as in transit.")}
        />
      )}
      {isAssignedHelper && request.status === "IN_TRANSIT" && (
        <ActionBar
          label="Let the requester know you've arrived at the handover point."
          buttonLabel="Mark Ready for Handover"
          pending={markReadyMutation.isPending}
          onClick={() => runTransition(markReadyMutation, "Marked as ready for handover.")}
        />
      )}

      {/* --- Handover OTP: requester reveals, helper verifies --- */}
      {isOwnRequest && request.status === "READY_FOR_HANDOVER" && <RevealOtpPanel requestId={id} />}
      {isAssignedHelper && request.status === "READY_FOR_HANDOVER" && (
        <VerifyOtpPanel
          requestId={id}
          totalAmount={request.totalAmount}
          currency={request.currency}
          paymentMethod={request.paymentMethod}
        />
      )}

      {request.status === "COMPLETED" && (isOwnRequest || isAssignedHelper) && (
        <div className="mt-4 flex items-center justify-between rounded-xl bg-success-500/10 px-4 py-3 text-sm text-success-700">
          <span>🎉 This task is complete and funds have settled.</span>
          {ratingStatus?.eligible && !ratingStatus.myRatingSubmitted && (
            <button
              onClick={() => setRatingOpen(true)}
              className="rounded-lg bg-success-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-success-500"
            >
              Rate now
            </button>
          )}
          {ratingStatus?.myRatingSubmitted && <span className="text-xs text-success-600">You've rated this task ✓</span>}
        </div>
      )}

      {/* --- Raise a dispute (available while the task is active, before completion) --- */}
      {(isOwnRequest || isAssignedHelper) &&
        ["ACCEPTED", "PURCHASED", "IN_TRANSIT", "READY_FOR_HANDOVER"].includes(request.status) && (
          <div className="mt-4 flex justify-end">
            <button
              onClick={() => setDisputeOpen(true)}
              className="text-xs font-medium text-danger-600 hover:text-danger-700"
            >
              Something wrong? Raise a dispute
            </button>
          </div>
        )}

      <div className="mt-6 flex flex-col gap-3 sm:flex-row">
        {canAccept && (
          <button
            onClick={handleAccept}
            disabled={acceptMutation.isPending}
            className="flex-1 rounded-xl bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-brand-700 disabled:cursor-not-allowed disabled:opacity-60"
          >
            {acceptMutation.isPending ? "Accepting..." : "Accept Request"}
          </button>
        )}

        {isOwnRequest && request.status === "OPEN" && (
          <p className="flex-1 self-center text-sm text-gray-500">
            This is your own request — you can&apos;t accept it yourself.
          </p>
        )}

        {isOwnRequest && (request.status === "PURCHASED" || request.status === "IN_TRANSIT") && (
          <p className="flex-1 self-center rounded-xl border border-amber-200 bg-amber-50 p-2.5 text-xs text-amber-800">
            💡 Helper has already purchased this item from the store. If you need to report an issue or cancel, please use <strong className="font-semibold">Raise Dispute</strong> below.
          </p>
        )}

        {canCancel && !showCancelForm && (
          <button
            onClick={() => setShowCancelForm(true)}
            className="rounded-xl border border-danger-500/40 px-4 py-2.5 text-sm font-medium text-danger-600 hover:bg-danger-500/5"
          >
            Cancel request
          </button>
        )}
      </div>

      {showCancelForm && (
        <div className="mt-4 rounded-2xl border border-danger-500/30 bg-danger-500/5 p-5">
          <label htmlFor="cancelReason" className="block text-sm font-medium text-gray-700">
            Reason (optional)
          </label>
          <textarea
            id="cancelReason"
            rows={3}
            value={cancelReason}
            onChange={(e) => setCancelReason(e.target.value)}
            className="mt-1 block w-full rounded-xl border border-gray-300 px-3 py-2 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-danger-500"
          />
          <div className="mt-3 flex gap-3">
            <button
              onClick={handleCancel}
              disabled={cancelMutation.isPending}
              className="rounded-xl bg-danger-600 px-4 py-2 text-sm font-semibold text-white hover:bg-danger-700 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {cancelMutation.isPending ? "Cancelling..." : "Confirm cancellation"}
            </button>
            <button
              onClick={() => setShowCancelForm(false)}
              className="rounded-xl border border-gray-300 px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50"
            >
              Never mind
            </button>
          </div>
        </div>
      )}

      <CheckoutModal
        open={checkoutOpen}
        requestId={id}
        onClose={() => setCheckoutOpen(false)}
        onPaid={() => setCheckoutOpen(false)}
      />

      <RatingModal
        open={ratingOpen}
        requestId={id}
        counterpartName={isOwnRequest ? request.helperName ?? "your helper" : request.requesterName}
        onClose={() => setRatingOpen(false)}
        onSubmitted={() => setRatingOpen(false)}
      />

      <RaiseDisputeModal
        open={disputeOpen}
        requestId={id}
        onClose={() => setDisputeOpen(false)}
        onRaised={() => setDisputeOpen(false)}
      />
    </div>
  );
}

function EscrowBanner({
  role,
  totalAmount,
  currency,
}: {
  role: "REQUESTER" | "HELPER";
  totalAmount: number;
  currency: string;
}) {
  const amount = `${currency} ${totalAmount.toFixed(2)}`;
  return (
    <div className="mt-4 rounded-xl bg-brand-50 px-4 py-3 text-sm text-brand-800">
      {role === "REQUESTER" ? (
        <>🔒 {amount} Protected in Escrow — released only once you confirm delivery.</>
      ) : (
        <>
          💰 Guaranteed Payout on Handover Confirmation: {amount} (item cost reimbursement + reward), released the
          moment handover is confirmed.
        </>
      )}
    </div>
  );
}

function ActionBar({
  label,
  buttonLabel,
  pending,
  onClick,
}: {
  label: string;
  buttonLabel: string;
  pending: boolean;
  onClick: () => void;
}) {
  return (
    <div className="mt-4 flex flex-col items-start justify-between gap-3 rounded-xl border border-brand-200 bg-brand-50/50 px-4 py-3 sm:flex-row sm:items-center">
      <p className="text-sm text-gray-700">{label}</p>
      <button
        onClick={onClick}
        disabled={pending}
        className="shrink-0 rounded-lg bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700 disabled:cursor-not-allowed disabled:opacity-60"
      >
        {pending ? "Updating..." : buttonLabel}
      </button>
    </div>
  );
}

function ProgressTracker({ current }: { current: RequestStatus }) {
  const currentIndex = PROGRESS_STEPS.findIndex((s) => s.status === current);
  return (
    <div className="mt-6 flex items-center">
      {PROGRESS_STEPS.map((step, index) => (
        <div key={step.status} className="flex flex-1 items-center last:flex-none">
          <div className="flex flex-col items-center">
            <div
              className={`flex h-6 w-6 items-center justify-center rounded-full text-[10px] font-bold ${
                index <= currentIndex ? "bg-brand-600 text-white" : "bg-gray-200 text-gray-400"
              }`}
            >
              {index + 1}
            </div>
            <span className="mt-1 hidden text-[10px] text-gray-500 sm:block">{step.label}</span>
          </div>
          {index < PROGRESS_STEPS.length - 1 && (
            <div className={`mx-1 h-px flex-1 ${index < currentIndex ? "bg-brand-600" : "bg-gray-200"}`} />
          )}
        </div>
      ))}
    </div>
  );
}

function InfoCard({ label, value, highlight }: { label: string; value: string; highlight?: boolean }) {
  return (
    <div className="rounded-2xl bg-white p-4 text-center shadow-card">
      <p className={`text-lg font-bold ${highlight ? "text-success-600" : "text-gray-900"}`}>{value}</p>
      <p className="mt-1 text-xs uppercase tracking-wide text-gray-400">{label}</p>
    </div>
  );
}

function formatDeadline(iso: string): string {
  return new Date(iso).toLocaleString(undefined, {
    weekday: "short",
    month: "short",
    day: "numeric",
    hour: "numeric",
    minute: "2-digit",
  });
}

function ReceiptUploadPanel({
  requestId,
  maxItemBudget,
  currency,
  receiptRequired,
}: {
  requestId: string;
  maxItemBudget: number;
  currency: string;
  receiptRequired?: boolean;
}) {
  const uploadMutation = useUploadReceipt(requestId);
  const markPurchasedMutation = useMarkPurchased();
  const [actualAmount, setActualAmount] = useState("");
  const [shopName, setShopName] = useState("");
  const [receiptFile, setReceiptFile] = useState<File | null>(null);
  const [productFile, setProductFile] = useState<File | null>(null);

  const handleSkipReceipt = () => {
    markPurchasedMutation.mutate(requestId, {
      onSuccess: () => toast("success", "Marked as purchased (Receipt skipped as requested)."),
      onError: (err) => toast("error", extractErrorMessage(err)),
    });
  };

  const handleSubmit = () => {
    const amount = Number(actualAmount);
    if (!amount || amount <= 0) {
      toast("error", "Enter the actual amount from your receipt.");
      return;
    }
    if (!receiptFile) {
      toast("error", "Please attach a photo of the bill/receipt.");
      return;
    }
    uploadMutation.mutate(
      { actualAmount: amount, shopName: shopName || undefined, receiptImage: receiptFile, productPhoto: productFile ?? undefined },
      {
        onSuccess: () => toast("success", "Receipt uploaded — the requester has been notified."),
        onError: (error) => toast("error", extractErrorMessage(error)),
      }
    );
  };

  return (
    <div className="mt-4 rounded-2xl border border-brand-200 bg-brand-50/50 p-5">
      {receiptRequired === false && (
        <div className="mb-4 rounded-xl border border-amber-200 bg-amber-50 p-3.5 text-amber-900">
          <div className="flex items-center gap-1.5 font-semibold text-xs text-amber-950">
            <span>⚡ Receipt is Optional for this task!</span>
          </div>
          <p className="mt-1 text-[11px] leading-relaxed text-amber-800">
            The requester marked bill upload as optional (ideal for canteen, street food, snacks, or pens). You can directly advance to purchased without uploading a receipt:
          </p>
          <button
            type="button"
            onClick={handleSkipReceipt}
            disabled={markPurchasedMutation.isPending}
            className="mt-2.5 rounded-lg bg-amber-600 px-3.5 py-1.5 text-xs font-semibold text-white shadow-sm hover:bg-amber-700 disabled:opacity-60"
          >
            {markPurchasedMutation.isPending ? "Updating..." : "Mark as Purchased (Skip Receipt) →"}
          </button>
        </div>
      )}

      <h3 className="text-sm font-semibold text-gray-900">Upload City Purchase Bill</h3>
      <p className="mt-1 text-xs text-gray-500">
        Max item budget: {currency} {maxItemBudget.toFixed(2)}. The bill amount can't exceed this.
      </p>

      <div className="mt-3 grid grid-cols-2 gap-3">
        <div>
          <label className="block text-xs font-medium text-gray-700">Actual amount paid</label>
          <input
            type="number"
            min={0}
            step="0.01"
            value={actualAmount}
            onChange={(e) => setActualAmount(e.target.value)}
            className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-1.5 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
          />
        </div>
        <div>
          <label className="block text-xs font-medium text-gray-700">Shop name (optional)</label>
          <input
            type="text"
            value={shopName}
            onChange={(e) => setShopName(e.target.value)}
            className="mt-1 w-full rounded-lg border border-gray-300 px-3 py-1.5 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
          />
        </div>
      </div>

      <div className="mt-3 grid grid-cols-2 gap-3">
        <div>
          <label className="block text-xs font-medium text-gray-700">Bill / receipt photo</label>
          <input
            type="file"
            accept="image/*"
            onChange={(e) => setReceiptFile(e.target.files?.[0] ?? null)}
            className="mt-1 w-full text-xs"
          />
        </div>
        <div>
          <label className="block text-xs font-medium text-gray-700">Item photo (optional)</label>
          <input
            type="file"
            accept="image/*"
            onChange={(e) => setProductFile(e.target.files?.[0] ?? null)}
            className="mt-1 w-full text-xs"
          />
        </div>
      </div>

      <button
        onClick={handleSubmit}
        disabled={uploadMutation.isPending}
        className="mt-4 rounded-lg bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700 disabled:cursor-not-allowed disabled:opacity-60"
      >
        {uploadMutation.isPending ? "Uploading..." : "Upload Receipt"}
      </button>
    </div>
  );
}

function ReceiptViewPanel({ receipt }: { receipt: PurchaseReceipt }) {
  return (
    <section className="mt-4 rounded-2xl bg-white p-6 shadow-card">
      <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">Purchase Receipt</h2>
      <div className="mt-3 grid grid-cols-2 gap-3">
        <a href={receipt.receiptImageUrl} target="_blank" rel="noreferrer">
          <img
            src={receipt.receiptImageUrl}
            alt="Receipt"
            className="h-40 w-full rounded-xl border border-gray-200 object-cover"
          />
        </a>
        {receipt.productPhotoUrl && (
          <a href={receipt.productPhotoUrl} target="_blank" rel="noreferrer">
            <img
              src={receipt.productPhotoUrl}
              alt="Item"
              className="h-40 w-full rounded-xl border border-gray-200 object-cover"
            />
          </a>
        )}
      </div>
      <div className="mt-3 flex justify-between text-sm text-gray-600">
        <span>Amount: {receipt.actualAmount.toFixed(2)}</span>
        {receipt.shopName && <span>Shop: {receipt.shopName}</span>}
      </div>
    </section>
  );
}

function RevealOtpPanel({ requestId }: { requestId: string }) {
  const generateMutation = useGenerateOtp(requestId);
  const [revealed, setRevealed] = useState<{ code: string; expiresAt: string } | null>(null);

  const handleReveal = () => {
    generateMutation.mutate(undefined, {
      onSuccess: (data) => {
        setRevealed({ code: data.otpCode, expiresAt: data.expiresAt });
        toast("success", "OTP generated. Only share it after inspecting the item.");
      },
      onError: (error) => toast("error", extractErrorMessage(error)),
    });
  };

  return (
    <div className="mt-4 rounded-2xl border border-warning-500/30 bg-warning-500/5 p-5">
      <h3 className="text-sm font-semibold text-gray-900">Handover OTP</h3>
      <p className="mt-1 text-xs text-gray-600">
        Inspect the item first. Only reveal this code to your helper once you're satisfied.
      </p>

      {revealed ? (
        <div className="mt-3 rounded-xl bg-white px-4 py-3 text-center">
          <p className="text-3xl font-bold tracking-[0.3em] text-gray-900">{revealed.code}</p>
          <p className="mt-1 text-xs text-gray-500">Expires {new Date(revealed.expiresAt).toLocaleTimeString()}</p>
        </div>
      ) : (
        <button
          onClick={handleReveal}
          disabled={generateMutation.isPending}
          className="mt-3 rounded-lg bg-warning-600 px-4 py-2 text-sm font-semibold text-white hover:bg-warning-500 disabled:cursor-not-allowed disabled:opacity-60"
        >
          {generateMutation.isPending ? "Generating..." : "Reveal Handover OTP"}
        </button>
      )}
    </div>
  );
}

function VerifyOtpPanel({
  requestId,
  totalAmount,
  currency,
  paymentMethod,
}: {
  requestId: string;
  totalAmount: number;
  currency: string;
  paymentMethod?: string;
}) {
  const verifyMutation = useVerifyOtp(requestId);
  const [code, setCode] = useState("");

  const isCash = paymentMethod === "CASH_ON_HANDOVER";

  const handleVerify = () => {
    if (!/^\d{6}$/.test(code)) {
      toast("error", "Enter the 6-digit OTP the requester shared with you.");
      return;
    }
    verifyMutation.mutate(code, {
      onSuccess: () => {
        if (isCash) {
          toast("success", "Handover confirmed! Cash/UPI in-person settlement completed.");
        } else {
          toast("success", "Handover confirmed! Funds have been released to your wallet / UPI.");
        }
      },
      onError: (error) => toast("error", extractErrorMessage(error)),
    });
  };

  return (
    <div className={`mt-4 rounded-2xl border p-5 ${isCash ? "border-emerald-300 bg-emerald-50/60" : "border-brand-200 bg-brand-50/50"}`}>
      <h3 className="text-sm font-semibold text-gray-900">Enter Handover OTP</h3>
      {isCash ? (
        <div className="mt-1.5 rounded-lg border border-emerald-200 bg-emerald-100/60 p-2.5 text-xs text-emerald-900">
          💵 <strong>Collect {currency} {totalAmount.toFixed(2)}</strong> in Cash or Direct UPI from the requester now before submitting OTP!
        </div>
      ) : (
        <p className="mt-1 text-xs text-gray-600">
          Payout on confirmation: {currency} {totalAmount.toFixed(2)} (Released from Escrow)
        </p>
      )}

      <div className="mt-3 flex gap-3">
        <input
          type="text"
          inputMode="numeric"
          maxLength={6}
          value={code}
          onChange={(e) => setCode(e.target.value.replace(/\D/g, ""))}
          placeholder="123456"
          className="flex-1 rounded-lg border border-gray-300 px-3 py-2 text-center text-lg tracking-[0.3em] shadow-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
        />
        <button
          onClick={handleVerify}
          disabled={verifyMutation.isPending}
          className={`rounded-lg px-4 py-2 text-sm font-semibold text-white shadow-sm transition disabled:cursor-not-allowed disabled:opacity-60 ${
            isCash ? "bg-emerald-600 hover:bg-emerald-700" : "bg-brand-600 hover:bg-brand-700"
          }`}
        >
          {verifyMutation.isPending ? "Verifying..." : "Verify & Complete"}
        </button>
      </div>
    </div>
  );
}
