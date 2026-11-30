export interface PurchaseReceipt {
  id: string;
  requestId: string;
  receiptImageUrl: string;
  productPhotoUrl: string | null;
  actualAmount: number;
  maxItemBudget: number;
  shopName: string | null;
  purchasedAt: string;
  uploadedAt: string;
}
