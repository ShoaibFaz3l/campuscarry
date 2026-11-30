import apiClient from "./axiosClient";
import type { PurchaseReceipt } from "@/types/purchase";

export async function uploadReceipt(
  requestId: string,
  actualAmount: number,
  shopName: string | undefined,
  receiptImage: File,
  productPhoto: File | undefined
): Promise<PurchaseReceipt> {
  const formData = new FormData();
  formData.append("actualAmount", String(actualAmount));
  if (shopName) formData.append("shopName", shopName);
  formData.append("purchasedAt", new Date().toISOString());
  formData.append("receiptImage", receiptImage);
  if (productPhoto) formData.append("productPhoto", productPhoto);

  const { data } = await apiClient.post<PurchaseReceipt>(`/tasks/${requestId}/receipt`, formData, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return data;
}

export async function getReceipt(requestId: string): Promise<PurchaseReceipt | null> {
  try {
    const { data } = await apiClient.get<PurchaseReceipt>(`/tasks/${requestId}/receipt`);
    return data;
  } catch {
    return null;
  }
}
