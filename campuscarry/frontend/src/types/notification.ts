export type NotificationType =
  | "PAYMENT_ESCROWED"
  | "RECEIPT_UPLOADED"
  | "OTP_GENERATED"
  | "PAYOUT_RELEASED"
  | "GENERAL";

export interface AppNotification {
  id: string;
  type: NotificationType;
  title: string;
  message: string;
  relatedEntityType: string | null;
  relatedEntityId: string | null;
  read: boolean;
  createdAt: string;
}
