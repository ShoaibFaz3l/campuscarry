import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import * as usersApi from "@/api/users";
import { useAuthStore } from "@/store/authStore";
import type { UpdateProfilePayload } from "@/api/users";

export function useMyProfile() {
  return useQuery({
    queryKey: ["users", "me"],
    queryFn: usersApi.getMyProfile,
  });
}

export function useUpdateMyProfile() {
  const queryClient = useQueryClient();
  const setUser = useAuthStore((s) => s.setUser);

  return useMutation({
    mutationFn: (payload: UpdateProfilePayload) => usersApi.updateMyProfile(payload),
    onSuccess: (data) => {
      queryClient.setQueryData(["users", "me"], data);
      queryClient.setQueryData(["currentUser"], data);
      setUser(data);
    },
  });
}

export function usePublicProfile(userId: string | undefined) {
  return useQuery({
    queryKey: ["users", "public", userId],
    queryFn: () => usersApi.getPublicProfile(userId as string),
    enabled: Boolean(userId),
  });
}
