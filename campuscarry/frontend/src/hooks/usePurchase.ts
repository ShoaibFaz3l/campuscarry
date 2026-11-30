import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import * as purchaseApi from "@/api/purchase";

export function useReceipt(requestId: string | undefined) {
  return useQuery({
    queryKey: ["purchase", "receipt", requestId],
    queryFn: () => purchaseApi.getReceipt(requestId as string),
    enabled: Boolean(requestId),
  });
}

export function useUploadReceipt(requestId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      actualAmount,
      shopName,
      receiptImage,
      productPhoto,
    }: {
      actualAmount: number;
      shopName?: string;
      receiptImage: File;
      productPhoto?: File;
    }) => purchaseApi.uploadReceipt(requestId, actualAmount, shopName, receiptImage, productPhoto),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["purchase", "receipt", requestId] });
      queryClient.invalidateQueries({ queryKey: ["tasks"] });
      queryClient.invalidateQueries({ queryKey: ["requests", "detail", requestId] });
      queryClient.invalidateQueries({ queryKey: ["chat", "messages", requestId] });
    },
  });
}
