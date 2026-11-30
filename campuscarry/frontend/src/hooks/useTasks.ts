import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import * as tasksApi from "@/api/tasks";

export function useMyTasksAsRequester() {
  return useQuery({
    queryKey: ["tasks", "mine", "requester"],
    queryFn: tasksApi.getMyTasksAsRequester,
    refetchInterval: 20_000,
  });
}

export function useMyTasksAsHelper() {
  return useQuery({
    queryKey: ["tasks", "mine", "helper"],
    queryFn: tasksApi.getMyTasksAsHelper,
    refetchInterval: 20_000,
  });
}

export function useTaskProgress(requestId: string | undefined) {
  return useQuery({
    queryKey: ["tasks", "progress", requestId],
    queryFn: () => tasksApi.getTaskProgress(requestId as string),
    enabled: Boolean(requestId),
    refetchInterval: 15_000,
  });
}

function useTaskTransition(mutationFn: (requestId: string) => Promise<unknown>) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn,
    onSuccess: (_data, requestId) => {
      queryClient.invalidateQueries({ queryKey: ["tasks"] });
      queryClient.invalidateQueries({ queryKey: ["requests", "detail", requestId] });
      queryClient.invalidateQueries({ queryKey: ["requests", "feed"] });
    },
  });
}

export function useMarkPurchased() {
  return useTaskTransition(tasksApi.markPurchased);
}

export function useMarkInTransit() {
  return useTaskTransition(tasksApi.markInTransit);
}

export function useMarkReadyForHandover() {
  return useTaskTransition(tasksApi.markReadyForHandover);
}
