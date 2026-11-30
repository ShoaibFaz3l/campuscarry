import apiClient from "./axiosClient";
import type {
  CheckoutOrder,
  PaymentSimulationOutcome,
  PaymentSummary,
  PaymentTransaction,
  VerifyRazorpayPaymentPayload,
  WalletWithdrawal,
  WithdrawPayload,
} from "@/types/payment";

export async function checkout(requestId: string): Promise<CheckoutOrder> {
  const { data } = await apiClient.post<CheckoutOrder>(`/requests/${requestId}/checkout`);
  return data;
}

export async function verifyRazorpayPayment(
  payload: VerifyRazorpayPaymentPayload
): Promise<PaymentTransaction> {
  const { data } = await apiClient.post<PaymentTransaction>("/payments/verify-razorpay", payload);
  return data;
}

export async function simulatePayment(
  transactionId: string,
  outcome: PaymentSimulationOutcome,
  failureReason?: string
): Promise<PaymentTransaction> {
  const { data } = await apiClient.post<PaymentTransaction>("/payments/sandbox/simulate", {
    transactionId,
    outcome,
    failureReason,
  });
  return data;
}

export async function getPaymentSummary(): Promise<PaymentSummary> {
  const { data } = await apiClient.get<PaymentSummary>("/payments/summary");
  return data;
}

export async function getMyTransactions(role: "requester" | "helper" = "requester"): Promise<PaymentTransaction[]> {
  const { data } = await apiClient.get<PaymentTransaction[]>("/payments/mine", { params: { role } });
  return data;
}

export async function withdrawFunds(payload: WithdrawPayload): Promise<WalletWithdrawal> {
  const { data } = await apiClient.post<WalletWithdrawal>("/payments/withdraw", payload);
  return data;
}

export async function getWithdrawals(): Promise<WalletWithdrawal[]> {
  const { data } = await apiClient.get<WalletWithdrawal[]>("/payments/withdrawals");
  return data;
}
