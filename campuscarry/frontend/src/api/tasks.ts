import apiClient from "./axiosClient";
import type { TaskProgress } from "@/types/task";

export async function getMyTasksAsRequester(): Promise<TaskProgress[]> {
  const { data } = await apiClient.get<TaskProgress[]>("/tasks/mine/requester");
  return data;
}

export async function getMyTasksAsHelper(): Promise<TaskProgress[]> {
  const { data } = await apiClient.get<TaskProgress[]>("/tasks/mine/helper");
  return data;
}

export async function getTaskProgress(requestId: string): Promise<TaskProgress> {
  const { data } = await apiClient.get<TaskProgress>(`/tasks/${requestId}`);
  return data;
}

export async function markPurchased(requestId: string): Promise<TaskProgress> {
  const { data } = await apiClient.post<TaskProgress>(`/tasks/${requestId}/mark-purchased`);
  return data;
}

export async function markInTransit(requestId: string): Promise<TaskProgress> {
  const { data } = await apiClient.post<TaskProgress>(`/tasks/${requestId}/mark-in-transit`);
  return data;
}

export async function markReadyForHandover(requestId: string): Promise<TaskProgress> {
  const { data } = await apiClient.post<TaskProgress>(`/tasks/${requestId}/mark-ready-for-handover`);
  return data;
}
