import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import * as requestsApi from "@/api/requests";
import type { CreateRequestPayload, FeedFilters } from "@/types/request";

export function useRequestFeed(filters: FeedFilters, page: number) {
  return useQuery({
    queryKey: ["requests", "feed", filters, page],
    queryFn: () => requestsApi.getFeed(filters, page),
    placeholderData: (previousData) => previousData,
  });
}

export function useRequestDetail(id: string | undefined) {
  return useQuery({
    queryKey: ["requests", "detail", id],
    queryFn: () => requestsApi.getRequestById(id as string),
    enabled: Boolean(id),
    // No websocket channel yet for status pushes — poll instead so the
    // status badge / accept button stay accurate while someone's viewing.
    refetchInterval: 15_000,
  });
}

export function useCreateRequest() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: CreateRequestPayload) => requestsApi.createRequest(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["requests", "feed"] });
    },
  });
}

export function useAcceptRequest() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => requestsApi.acceptRequest(id),
    onSuccess: (data) => {
      queryClient.invalidateQueries({ queryKey: ["requests", "feed"] });
      queryClient.setQueryData(["requests", "detail", data.id], data);
    },
  });
}

export function useCancelRequest() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, reason }: { id: string; reason?: string }) => requestsApi.cancelRequest(id, reason),
    onSuccess: (data) => {
      queryClient.invalidateQueries({ queryKey: ["requests", "feed"] });
      queryClient.setQueryData(["requests", "detail", data.id], data);
    },
  });
}
