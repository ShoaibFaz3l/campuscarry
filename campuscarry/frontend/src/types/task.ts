import type { RequestStatus } from "./request";
import type { EscrowStatus } from "./payment";

export type TaskViewerRole = "REQUESTER" | "HELPER";

export interface TaskStatusHistoryEntry {
  fromStatus: RequestStatus | null;
  toStatus: RequestStatus;
  changedByName: string | null;
  note: string | null;
  createdAt: string;
}

export interface TaskProgress {
  requestId: string;
  title: string;
  campusHandoverLocation: string;
  deadline: string | null;
  status: RequestStatus;
  viewerRole: TaskViewerRole;
  itemAmount: number;
  rewardAmount: number;
  totalAmount: number;
  currency: string;
  escrowStatus: EscrowStatus | null;
  requesterId: string;
  requesterName: string;
  helperId: string | null;
  helperName: string | null;
  cancellationReason: string | null;
  history: TaskStatusHistoryEntry[];
  createdAt: string;
  updatedAt: string;
}
