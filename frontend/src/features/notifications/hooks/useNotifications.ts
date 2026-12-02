import { useCallback } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useAuth } from "@/features/auth/context/AuthContext";
import { getErrorMessage } from "@/shared/api/errors";
import { resolveViewState } from "@/shared/state/viewState";
import { fetchNotifications, markNotificationAsRead } from "../services/notificationsService";
import type { AppNotification } from "../types";

/** Tudo sob ["notifications"]: quem gera uma notificação invalida esse prefixo. */
export const notificationKeys = {
  all: ["notifications"] as const,
  forUser: (email: string | null) => ["notifications", email] as const,
};

/** Mais recentes primeiro (ordem inversa de chegada). */
const newestFirst = (items: AppNotification[]) =>
  [...items].sort((a, b) => new Date(b.dataCriacao).getTime() - new Date(a.dataCriacao).getTime());

export function useNotifications(enabled: boolean) {
  const queryClient = useQueryClient();
  const { user } = useAuth();
  const queryKey = notificationKeys.forUser(user?.email ?? null);
  const query = useQuery({
    queryKey,
    queryFn: () => fetchNotifications(user!),
    select: newestFirst,
    enabled: enabled && user !== null,
  });

  const markAsRead = useMutation({
    mutationFn: markNotificationAsRead,
    onMutate: (id) => {
      queryClient.setQueryData<AppNotification[]>(queryKey, (old) =>
        old?.map((n) => (n.id === id ? { ...n, lida: true } : n)),
      );
    },
    onError: () => queryClient.invalidateQueries({ queryKey }),
  });

  const notifications = query.data ?? [];
  const { refetch } = query;

  const retry = useCallback(() => {
    void refetch();
  }, [refetch]);

  return {
    notifications,
    viewState: resolveViewState(query, notifications.length === 0),
    errorMessage: query.isError ? getErrorMessage(query.error) : undefined,
    retry,
    isRefetching: query.isRefetching,
    markAsRead: markAsRead.mutate,
  };
}
