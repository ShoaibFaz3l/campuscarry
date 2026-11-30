import apiClient from "./axiosClient";
import type { Category } from "@/types/request";

export async function listCategories(): Promise<Category[]> {
  const { data } = await apiClient.get<Category[]>("/categories");
  return data;
}
