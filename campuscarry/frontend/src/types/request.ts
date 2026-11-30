export type RequestStatus =
  | "PENDING_PAYMENT"
  | "OPEN"
  | "ACCEPTED"
  | "PURCHASED"
  | "IN_TRANSIT"
  | "READY_FOR_HANDOVER"
  | "COMPLETED"
  | "CANCELLED"
  | "DISPUTED"
  | "EXPIRED";

export type RequestUrgency = "URGENT" | "SOON" | "ANYTIME";

export interface Category {
  id: number;
  name: string;
  slug: string;
  description: string | null;
}

export interface RequestSummary {
  id: string;
  title: string;
  brandModel: string | null;
  category: Category;
  maxItemBudget: number;
  helperReward: number;
  totalAmount: number;
  currency: string;
  campusHandoverLocation: string;
  deadline: string | null;
  status: RequestStatus;
  paymentMethod?: "ONLINE_ESCROW" | "CASH_ON_HANDOVER";
  receiptRequired?: boolean;
  requesterId: string;
  requesterName: string;
  requesterTrustScore: number;
  createdAt: string;
}

export interface RequestDetail {
  id: string;
  title: string;
  description: string;
  brandModel: string | null;
  category: Category;
  maxItemBudget: number;
  helperReward: number;
  totalAmount: number;
  currency: string;
  preferredShop: string | null;
  campusHandoverLocation: string;
  deadline: string | null;
  status: RequestStatus;
  paymentMethod?: "ONLINE_ESCROW" | "CASH_ON_HANDOVER";
  receiptRequired?: boolean;
  requesterId: string;
  requesterName: string;
  requesterTrustScore: number;
  helperId: string | null;
  helperName: string | null;
  cancellationReason: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface CreateRequestPayload {
  categoryId: number;
  title: string;
  description: string;
  brandModel?: string;
  maxItemBudget: number;
  helperReward: number;
  preferredShop?: string;
  campusHandoverLocation: string;
  deadline: string; // ISO-8601 instant
  currency?: string;
  paymentMethod?: "ONLINE_ESCROW" | "CASH_ON_HANDOVER";
  receiptRequired?: boolean;
}

/**
 * The backend's feed filters compare against the request's *total* amount
 * (maxItemBudget + helperReward) rather than either field individually —
 * see RequestSpecifications#totalAmountGte/Lte on the backend. `minReward`
 * and `maxTotal` are its exact query-param names; the filter UI labels them
 * more descriptively but sends these same keys.
 */
export interface FeedFilters {
  keyword?: string;
  categoryId?: number;
  minReward?: number;
  maxTotal?: number;
  urgency?: RequestUrgency;
}
