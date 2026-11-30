export type DisputeReason = "ITEM_NOT_RECEIVED" | "WRONG_ITEM" | "DAMAGED" | "PRICE_MISMATCH";

export type DisputeStatus = "OPEN" | "UNDER_REVIEW" | "RESOLVED" | "CLOSED";

export type DisputeResolutionAction = "REFUND_REQUESTER" | "PAY_HELPER" | "SPLIT";

export interface DisputeEvidence {
  id: string;
  uploadedById: string;
  uploadedByName: string;
  evidenceUrl: string;
  description: string | null;
  createdAt: string;
}

export interface Dispute {
  id: string;
  requestId: string;
  requestTitle: string;
  raisedById: string;
  raisedByName: string;
  againstUserId: string;
  againstUserName: string;
  reason: DisputeReason;
  description: string;
  status: DisputeStatus;
  resolution: DisputeResolutionAction | null;
  resolutionNotes: string | null;
  splitHelperAmount: number | null;
  splitRequesterAmount: number | null;
  totalAmount: number;
  currency: string;
  receiptImageUrl: string | null;
  evidence: DisputeEvidence[];
  resolvedAt: string | null;
  createdAt: string;
}
