import apiClient, { tokenStorage } from "./axiosClient";
import type { AuthResponse, LoginPayload, RegisterPayload } from "@/types/auth";
import type { UserProfile } from "@/types/user";

export async function login(payload: LoginPayload): Promise<AuthResponse> {
  const { data } = await apiClient.post<AuthResponse>("/auth/login", payload);
  tokenStorage.setTokens(data.accessToken, data.refreshToken);
  return data;
}

export async function register(payload: RegisterPayload): Promise<AuthResponse> {
  const { data } = await apiClient.post<AuthResponse>("/auth/register", payload);
  tokenStorage.setTokens(data.accessToken, data.refreshToken);
  return data;
}

export async function logout(): Promise<void> {
  const refreshToken = tokenStorage.getRefreshToken();
  if (refreshToken) {
    try {
      await apiClient.post("/auth/logout", { refreshToken });
    } catch {
      // Best-effort server-side revocation; local session is cleared regardless.
    }
  }
  tokenStorage.clear();
}

export async function fetchCurrentUser(): Promise<UserProfile> {
  const { data } = await apiClient.get<UserProfile>("/auth/me");
  return data;
}
