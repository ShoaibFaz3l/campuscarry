import { useEffect } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import * as authApi from "@/api/auth";
import { tokenStorage } from "@/api/axiosClient";
import { useAuthStore } from "@/store/authStore";
import type { LoginPayload, RegisterPayload } from "@/types/auth";

/**
 * Call once near the root of the app (see App.tsx). If a persisted access
 * token exists, fetches the current user to hydrate the store; otherwise
 * marks the session unauthenticated immediately. Also listens for the
 * `campuscarry:session-expired` event dispatched by the axios interceptor
 * when a refresh attempt fails.
 */
export function useSessionBootstrap() {
  const setUser = useAuthStore((s) => s.setUser);
  const setStatus = useAuthStore((s) => s.setStatus);
  const hasToken = Boolean(tokenStorage.getAccessToken());

  const query = useQuery({
    queryKey: ["currentUser"],
    queryFn: authApi.fetchCurrentUser,
    enabled: hasToken,
    retry: false,
    staleTime: 60_000,
  });

  useEffect(() => {
    if (!hasToken) {
      setStatus("unauthenticated");
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [hasToken]);

  useEffect(() => {
    if (query.isSuccess) {
      setUser(query.data);
    } else if (query.isError) {
      tokenStorage.clear();
      setUser(null);
    }
  }, [query.isSuccess, query.isError, query.data, setUser]);

  useEffect(() => {
    function handleSessionExpired() {
      tokenStorage.clear();
      setUser(null);
    }
    window.addEventListener("campuscarry:session-expired", handleSessionExpired);
    return () => window.removeEventListener("campuscarry:session-expired", handleSessionExpired);
  }, [setUser]);
}

export function useLogin() {
  const setUser = useAuthStore((s) => s.setUser);
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (payload: LoginPayload) => authApi.login(payload),
    onSuccess: (data) => {
      setUser(data.user);
      queryClient.setQueryData(["currentUser"], data.user);
    },
  });
}

export function useRegister() {
  const setUser = useAuthStore((s) => s.setUser);
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (payload: RegisterPayload) => authApi.register(payload),
    onSuccess: (data) => {
      setUser(data.user);
      queryClient.setQueryData(["currentUser"], data.user);
    },
  });
}

export function useLogout() {
  const clear = useAuthStore((s) => s.clear);
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: () => authApi.logout(),
    onSuccess: () => {
      clear();
      queryClient.clear();
    },
  });
}

export function useCurrentUser() {
  return useAuthStore((s) => s.user);
}

export function useAuthStatus() {
  return useAuthStore((s) => s.status);
}
