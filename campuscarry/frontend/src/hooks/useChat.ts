import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import * as chatApi from "@/api/chat";

const POLL_INTERVAL_MS = 4000;

export function useChatMessages(requestId: string | undefined) {
  return useQuery({
    queryKey: ["chat", "messages", requestId],
    queryFn: () => chatApi.getMessages(requestId as string),
    enabled: Boolean(requestId),
    refetchInterval: POLL_INTERVAL_MS,
  });
}

export function useSendMessage(requestId: string | undefined) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ content, attachmentUrl }: { content?: string; attachmentUrl?: string }) =>
      chatApi.sendMessage(requestId as string, content, attachmentUrl),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["chat", "messages", requestId] });
    },
  });
}
