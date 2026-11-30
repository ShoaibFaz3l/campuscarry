import apiClient from "./axiosClient";
import type { StudentVerification } from "@/types/verification";
import type { VerificationStatus } from "@/types/user";

export async function submitVerification(campusName: string, idPhoto: File): Promise<StudentVerification> {
  const formData = new FormData();
  formData.append("campusName", campusName);
  formData.append("idPhoto", idPhoto);

  const { data } = await apiClient.post<StudentVerification>("/verifications", formData, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return data;
}

export async function getMyVerificationHistory(): Promise<StudentVerification[]> {
  const { data } = await apiClient.get<StudentVerification[]>("/verifications/me");
  return data;
}

export interface AdminVerificationPage {
  content: StudentVerification[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export async function listVerifications(
  status: VerificationStatus = "PENDING",
  page = 0,
  size = 20
): Promise<AdminVerificationPage> {
  const { data } = await apiClient.get<AdminVerificationPage>("/admin/verifications", {
    params: { status, page, size },
  });
  return data;
}

export async function decideVerification(
  verificationId: string,
  decision: VerificationStatus,
  rejectionReason?: string
): Promise<StudentVerification> {
  const { data } = await apiClient.post<StudentVerification>(
    `/admin/verifications/${verificationId}/decision`,
    { decision, rejectionReason }
  );
  return data;
}
