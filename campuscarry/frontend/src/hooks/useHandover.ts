import { useMutation, useQueryClient } from "@tanstack/react-query";
import * as handoverApi from "@/api/handover";

export function useGenerateOtp(requestId: string) {
  return useMutation({
    mutationFn: () => handoverApi.generateOtp(requestId),
  });
}

export function useVerifyOtp(requestId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (code: string) => handoverApi.verifyOtp(requestId, code),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["tasks"] });
      queryClient.invalidateQueries({ queryKey: ["requests", "detail", requestId] });
      queryClient.invalidateQueries({ queryKey: ["chat", "messages", requestId] });
      queryClient.invalidateQueries({ queryKey: ["payments"] });
    },
  });
}
