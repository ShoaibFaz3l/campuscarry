import apiClient from "./axiosClient";
import type { AppNotification } from "@/types/notification";
import type { SpringPage } from "./requests";

export async function listNotifications(page = 0, size = 20): Promise<SpringPage<AppNotification>> {
  const { data } = await apiClient.get<SpringPage<AppNotification>>("/notifications", {
    params: { page, size },
  });
  return data;
}

export async function getUnreadCount(): Promise<number> {
  const { data } = await apiClient.get<{ count: number }>("/notifications/unread-count");
  return data.count;
}

export async function markAsRead(id: string): Promise<void> {
  await apiClient.post(`/notifications/${id}/read`);
}

export async function markAllAsRead(): Promise<void> {
  await apiClient.post("/notifications/read-all");
}
