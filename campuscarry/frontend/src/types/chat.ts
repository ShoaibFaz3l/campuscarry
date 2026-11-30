export type MessageType = "TEXT" | "IMAGE" | "SYSTEM" | "RECEIPT_SHARE" | "LOCATION";

export interface ChatMessage {
  id: string;
  senderId: string;
  senderName: string;
  messageType: MessageType;
  content: string | null;
  attachmentUrl: string | null;
  createdAt: string;
}
