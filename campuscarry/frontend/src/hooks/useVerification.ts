import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import * as verificationsApi from "@/api/verifications";
import type { VerificationStatus } from "@/types/user";

export function useMyVerificationHistory() {
  return useQuery({
    queryKey: ["verifications", "me"],
    queryFn: verificationsApi.getMyVerificationHistory,
  });
}

export function useSubmitVerification() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: ({ campusName, idPhoto }: { campusName: string; idPhoto: File }) =>
      verificationsApi.submitVerification(campusName, idPhoto),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["verifications", "me"] });
    },
  });
}

export function useAdminVerifications(status: VerificationStatus) {
  return useQuery({
    queryKey: ["admin", "verifications", status],
    queryFn: () => verificationsApi.listVerifications(status),
  });
}

export function useDecideVerification() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      verificationId,
      decision,
      rejectionReason,
    }: {
      verificationId: string;
      decision: VerificationStatus;
      rejectionReason?: string;
    }) => verificationsApi.decideVerification(verificationId, decision, rejectionReason),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["admin", "verifications"] });
      queryClient.invalidateQueries({ queryKey: ["admin", "metrics"] });
    },
  });
}
