import apiClient from "./axiosClient";
import type { PublicProfile, UserProfile } from "@/types/user";

export interface UpdateProfilePayload {
  fullName?: string;
  phone?: string;
  campusId?: string;
  avatarUrl?: string;
  upiId?: string;
  bankAccountNumber?: string;
  bankIfsc?: string;
  accountHolderName?: string;
  autoPayoutEnabled?: boolean;
}

export async function getMyProfile(): Promise<UserProfile> {
  const { data } = await apiClient.get<UserProfile>("/users/me");
  return data;
}

export async function updateMyProfile(payload: UpdateProfilePayload): Promise<UserProfile> {
  const { data } = await apiClient.patch<UserProfile>("/users/me", payload);
  return data;
}

export async function getPublicProfile(userId: string): Promise<PublicProfile> {
  const { data } = await apiClient.get<PublicProfile>(`/users/${userId}`);
  return data;
}
