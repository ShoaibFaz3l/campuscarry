import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import * as paymentsApi from "@/api/payments";
import type { PaymentSimulationOutcome, VerifyRazorpayPaymentPayload } from "@/types/payment";

export function useCheckout(requestId: string | undefined) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => paymentsApi.checkout(requestId as string),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["requests", "detail", requestId] });
    },
  });
}

export function useVerifyRazorpayPayment(requestId: string | undefined) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: VerifyRazorpayPaymentPayload) =>
      paymentsApi.verifyRazorpayPayment(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["requests", "detail", requestId] });
      queryClient.invalidateQueries({ queryKey: ["requests", "feed"] });
      queryClient.invalidateQueries({ queryKey: ["tasks"] });
      queryClient.invalidateQueries({ queryKey: ["payments", "summary"] });
    },
  });
}

export function useSimulatePayment(requestId: string | undefined) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      transactionId,
      outcome,
      failureReason,
    }: {
      transactionId: string;
      outcome: PaymentSimulationOutcome;
      failureReason?: string;
    }) => paymentsApi.simulatePayment(transactionId, outcome, failureReason),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["requests", "detail", requestId] });
      queryClient.invalidateQueries({ queryKey: ["requests", "feed"] });
      queryClient.invalidateQueries({ queryKey: ["tasks"] });
      queryClient.invalidateQueries({ queryKey: ["payments", "summary"] });
    },
  });
}

export function usePaymentSummary() {
  return useQuery({
    queryKey: ["payments", "summary"],
    queryFn: () => paymentsApi.getPaymentSummary(),
  });
}

export function useMyTransactions(role: "requester" | "helper") {
  return useQuery({
    queryKey: ["payments", "mine", role],
    queryFn: () => paymentsApi.getMyTransactions(role),
  });
}

export function useWithdrawFunds() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: { amount: number; upiId: string }) => paymentsApi.withdrawFunds(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["profile", "me"] });
      queryClient.invalidateQueries({ queryKey: ["payments", "summary"] });
      queryClient.invalidateQueries({ queryKey: ["payments", "withdrawals"] });
    },
  });
}

export function useWithdrawals() {
  return useQuery({
    queryKey: ["payments", "withdrawals"],
    queryFn: () => paymentsApi.getWithdrawals(),
  });
}
