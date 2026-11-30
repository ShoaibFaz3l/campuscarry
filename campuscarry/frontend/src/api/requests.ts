import apiClient from "./axiosClient";
import type { CreateRequestPayload, FeedFilters, RequestDetail, RequestSummary } from "@/types/request";

export interface SpringPage<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
}

export async function getFeed(filters: FeedFilters, page = 0, size = 12): Promise<SpringPage<RequestSummary>> {
  const { data } = await apiClient.get<SpringPage<RequestSummary>>("/requests", {
    params: {
      keyword: filters.keyword || undefined,
      categoryId: filters.categoryId,
      minReward: filters.minReward,
      maxTotal: filters.maxTotal,
      urgency: filters.urgency,
      page,
      size,
    },
  });
  return data;
}

export async function createRequest(payload: CreateRequestPayload): Promise<RequestDetail> {
  const { data } = await apiClient.post<RequestDetail>("/requests", payload);
  return data;
}

export async function getRequestById(id: string): Promise<RequestDetail> {
  const { data } = await apiClient.get<RequestDetail>(`/requests/${id}`);
  return data;
}

export async function acceptRequest(id: string): Promise<RequestDetail> {
  const { data } = await apiClient.post<RequestDetail>(`/requests/${id}/accept`);
  return data;
}

export async function cancelRequest(id: string, reason?: string): Promise<RequestDetail> {
  const { data } = await apiClient.post<RequestDetail>(`/requests/${id}/cancel`, { reason });
  return data;
}
