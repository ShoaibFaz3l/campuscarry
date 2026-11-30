import apiClient from "./axiosClient";
import type { AdminMetrics, AdminUserSummary } from "@/types/admin";
import type { SpringPage } from "./requests";

export async function getMetrics(): Promise<AdminMetrics> {
  const { data } = await apiClient.get<AdminMetrics>("/admin/metrics");
  return data;
}

export async function listUsers(page = 0, size = 20): Promise<SpringPage<AdminUserSummary>> {
  const { data } = await apiClient.get<SpringPage<AdminUserSummary>>("/admin/users", { params: { page, size } });
  return data;
}

export async function suspendUser(userId: string): Promise<AdminUserSummary> {
  const { data } = await apiClient.post<AdminUserSummary>(`/admin/users/${userId}/suspend`);
  return data;
}

export async function activateUser(userId: string): Promise<AdminUserSummary> {
  const { data } = await apiClient.post<AdminUserSummary>(`/admin/users/${userId}/activate`);
  return data;
}
