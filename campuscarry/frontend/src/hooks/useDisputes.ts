import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import * as disputesApi from "@/api/disputes";
import type { DisputeReason, DisputeResolutionAction } from "@/types/dispute";

export function useRaiseDispute(requestId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ reason, description }: { reason: DisputeReason; description: string }) =>
      disputesApi.raiseDispute(requestId, reason, description),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["requests", "detail", requestId] });
      queryClient.invalidateQueries({ queryKey: ["tasks"] });
    },
  });
}

export function useDispute(disputeId: string | undefined) {
  return useQuery({
    queryKey: ["disputes", disputeId],
    queryFn: () => disputesApi.getDispute(disputeId as string),
    enabled: Boolean(disputeId),
  });
}

export function useUploadEvidence(disputeId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ file, description }: { file: File; description?: string }) =>
      disputesApi.uploadEvidence(disputeId, file, description),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["disputes", disputeId] });
    },
  });
}

export function useAdminDisputes(status: string) {
  return useQuery({
    queryKey: ["admin", "disputes", status],
    queryFn: () => disputesApi.listAdminDisputes(status),
  });
}

export function useResolveDispute() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      disputeId,
      resolution,
      notes,
      splitHelperAmount,
      splitRequesterAmount,
    }: {
      disputeId: string;
      resolution: DisputeResolutionAction;
      notes?: string;
      splitHelperAmount?: number;
      splitRequesterAmount?: number;
    }) => disputesApi.resolveDispute(disputeId, resolution, notes, splitHelperAmount, splitRequesterAmount),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["admin", "disputes"] });
      queryClient.invalidateQueries({ queryKey: ["admin", "metrics"] });
    },
  });
}
