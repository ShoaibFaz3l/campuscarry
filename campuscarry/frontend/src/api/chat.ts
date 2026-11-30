import apiClient from "./axiosClient";
import type { ChatMessage } from "@/types/chat";

export async function getMessages(requestId: string): Promise<ChatMessage[]> {
  const { data } = await apiClient.get<ChatMessage[]>(`/tasks/${requestId}/chat/messages`);
  return data;
}

export async function sendMessage(
  requestId: string,
  content?: string,
  attachmentUrl?: string
): Promise<ChatMessage> {
  const { data } = await apiClient.post<ChatMessage>(`/tasks/${requestId}/chat/messages`, {
    content,
    attachmentUrl,
  });
  return data;
}
