import type { RequestStatus } from "@/types/request";

const styles: Record<RequestStatus, string> = {
  PENDING_PAYMENT: "bg-gray-100 text-gray-500",
  OPEN: "bg-brand-50 text-brand-700",
  ACCEPTED: "bg-warning-500/10 text-warning-600",
  PURCHASED: "bg-warning-500/10 text-warning-600",
  IN_TRANSIT: "bg-warning-500/10 text-warning-600",
  READY_FOR_HANDOVER: "bg-warning-500/10 text-warning-600",
  COMPLETED: "bg-success-500/10 text-success-600",
  CANCELLED: "bg-gray-200 text-gray-600",
  DISPUTED: "bg-danger-500/10 text-danger-600",
  EXPIRED: "bg-gray-200 text-gray-500",
};

const labels: Record<RequestStatus, string> = {
  PENDING_PAYMENT: "Awaiting Payment",
  OPEN: "Open",
  ACCEPTED: "Accepted",
  PURCHASED: "Purchased",
  IN_TRANSIT: "In Transit",
  READY_FOR_HANDOVER: "Ready for Handover",
  COMPLETED: "Completed",
  CANCELLED: "Cancelled",
  DISPUTED: "Disputed",
  EXPIRED: "Expired",
};

export default function StatusBadge({ status }: { status: RequestStatus }) {
  return (
    <span className={`inline-flex items-center rounded-full px-2.5 py-1 text-xs font-semibold ${styles[status]}`}>
      {labels[status]}
    </span>
  );
}
