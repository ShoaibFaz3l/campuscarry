export type EscrowStatus =
  | "INITIATED"
  | "HELD_IN_ESCROW"
  | "RELEASED_TO_HELPER"
  | "REFUNDED_TO_REQUESTER"
  | "DISPUTED"
  | "FAILED"
  | "SPLIT_SETTLED";

export interface CheckoutOrder {
  transactionId: string;
  requestId: string;
  gatewayOrderId: string;
  razorpayKeyId: string | null;
  itemAmount: number;
  rewardAmount: number;
  totalAmount: number;
  amountInPaise: number;
  currency: string;
  escrowStatus: EscrowStatus;
  isRazorpayEnabled: boolean;
  provider: string;
}

export interface VerifyRazorpayPaymentPayload {
  requestId: string;
  transactionId: string;
  razorpayOrderId: string;
  razorpayPaymentId: string;
  razorpaySignature: string;
}

export interface PaymentTransaction {
  id: string;
  requestId: string;
  requestTitle: string;
  itemAmount: number;
  rewardAmount: number;
  totalAmount: number;
  currency: string;
  escrowStatus: EscrowStatus;
  gatewayOrderId: string;
  gatewayPaymentId: string | null;
  gatewaySignature: string | null;
  provider: string;
  failureReason: string | null;
  heldAt: string | null;
  releasedAt: string | null;
  refundedAt: string | null;
  payoutId?: string | null;
  payoutStatus?: string | null;
  payoutUpiId?: string | null;
  createdAt: string;
}

export interface WalletWithdrawal {
  id: string;
  amount: number;
  currency: string;
  payoutId: string | null;
  payoutMode: string;
  targetUpiId: string;
  status: string;
  failureReason: string | null;
  createdAt: string;
  processedAt: string | null;
}

export interface WithdrawPayload {
  amount: number;
  upiId: string;
}

export interface PaymentSummary {
  pendingPayments: number;
  paymentsMade: number;
  protectedInEscrow: number;
  refunds: number;
  isRazorpayActive: boolean;
  transactions: PaymentTransaction[];
}

export type PaymentSimulationOutcome = "SUCCESS" | "FAILURE";
