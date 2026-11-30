import apiClient from "./axiosClient";
import type { Dispute, DisputeReason, DisputeResolutionAction } from "@/types/dispute";
import type { SpringPage } from "./requests";

export async function raiseDispute(
  requestId: string,
  reason: DisputeReason,
  description: string
): Promise<Dispute> {
  const { data } = await apiClient.post<Dispute>(`/tasks/${requestId}/disputes`, { reason, description });
  return data;
}

export async function getDispute(disputeId: string): Promise<Dispute> {
  const { data } = await apiClient.get<Dispute>(`/disputes/${disputeId}`);
  return data;
}

export async function uploadEvidence(disputeId: string, file: File, description?: string): Promise<void> {
  const formData = new FormData();
  formData.append("file", file);
  if (description) formData.append("description", description);
  await apiClient.post(`/disputes/${disputeId}/evidence`, formData, {
    headers: { "Content-Type": "multipart/form-data" },
  });
}

export async function listAdminDisputes(
  status: string = "OPEN",
  page = 0,
  size = 20
): Promise<SpringPage<Dispute>> {
  const { data } = await apiClient.get<SpringPage<Dispute>>("/admin/disputes", {
    params: { status, page, size },
  });
  return data;
}

export async function resolveDispute(
  disputeId: string,
  resolution: DisputeResolutionAction,
  notes?: string,
  splitHelperAmount?: number,
  splitRequesterAmount?: number
): Promise<Dispute> {
  const { data } = await apiClient.post<Dispute>(`/admin/disputes/${disputeId}/resolve`, {
    resolution,
    notes,
    splitHelperAmount,
    splitRequesterAmount,
  });
  return data;
}
