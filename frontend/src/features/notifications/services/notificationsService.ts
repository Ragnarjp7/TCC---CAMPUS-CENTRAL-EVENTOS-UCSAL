import type { AuthUser } from "@/features/auth/types";
import { apiRequest } from "@/shared/api/client";
import { isMockApi } from "@/shared/api/config";
import { NOTIFICATIONS } from "../data/mock";
import { isLocalNotification, localNotificationsFor, markLocalAsRead } from "../localNotifications";
import type { AppNotification } from "../types";

const delay = (ms: number) => new Promise<void>((resolve) => setTimeout(resolve, ms));

/** Notificações do backend (ou do mock) somadas às geradas no app para este usuário. */
export async function fetchNotifications(user: AuthUser): Promise<AppNotification[]> {
  const local = localNotificationsFor(user);
  if (!isMockApi) return [...(await apiRequest<AppNotification[]>("/notificacoes")), ...local];

  await delay(400);
  return [...NOTIFICATIONS.map((n) => ({ ...n })), ...local];
}

export async function markNotificationAsRead(id: number): Promise<void> {
  if (isLocalNotification(id)) return markLocalAsRead(id);

  if (!isMockApi) {
    await apiRequest<void>(`/notificacoes/${id}/lida`, { method: "PATCH" });
    return;
  }

  const item = NOTIFICATIONS.find((n) => n.id === id);
  if (item) item.lida = true;
}
