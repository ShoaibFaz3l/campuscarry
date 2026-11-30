import apiClient from "./axiosClient";
import type { GenerateOtpResult } from "@/types/handover";
import type { TaskProgress } from "@/types/task";

export async function generateOtp(requestId: string): Promise<GenerateOtpResult> {
  const { data } = await apiClient.post<GenerateOtpResult>(`/tasks/${requestId}/handover/generate-otp`);
  return data;
}

export async function verifyOtp(requestId: string, code: string): Promise<TaskProgress> {
  const { data } = await apiClient.post<TaskProgress>(`/tasks/${requestId}/handover/verify-otp`, { code });
  return data;
}
