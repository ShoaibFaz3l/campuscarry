import { create } from "zustand";
import type { UserProfile } from "@/types/user";
import { tokenStorage } from "@/api/axiosClient";

export type AuthStatus = "loading" | "authenticated" | "unauthenticated";

interface AuthState {
  user: UserProfile | null;
  status: AuthStatus;
  setUser: (user: UserProfile | null) => void;
  setStatus: (status: AuthStatus) => void;
  clear: () => void;
}

export const useAuthStore = create<AuthState>((set) => ({
  user: null,
  // If a token exists we start in "loading" while useSessionBootstrap fetches
  // /auth/me; otherwise we know immediately there's no session.
  status: tokenStorage.getAccessToken() ? "loading" : "unauthenticated",
  setUser: (user) => set({ user, status: user ? "authenticated" : "unauthenticated" }),
  setStatus: (status) => set({ status }),
  clear: () => {
    tokenStorage.clear();
    set({ user: null, status: "unauthenticated" });
  },
}));
