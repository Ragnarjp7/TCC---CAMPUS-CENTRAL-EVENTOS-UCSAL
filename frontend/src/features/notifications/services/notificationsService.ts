import type { AuthUser } from "@/features/auth/types";
import { apiRequest } from "@/shared/api/client";
import { isMockApi } from "@/shared/api/config";
import { delay } from "@/shared/api/mock";
import { NOTIFICATIONS } from "../data/mock";
import { isLocalNotification, localNotificationsFor, markLocalAsRead } from "../localNotifications";
import type { AppNotification } from "../types";

/** Notificações vindas de fora do app (API ou mock). As geradas no próprio app ficam em localNotifications. */
export interface NotificationsGateway {
  list(): Promise<AppNotification[]>;
  markAsRead(id: number): Promise<void>;
}

export class ApiNotificationsGateway implements NotificationsGateway {
  /** GET /notificacoes */
  list(): Promise<AppNotification[]> {
    return apiRequest<AppNotification[]>("/notificacoes");
  }

  /** PATCH /notificacoes/{id}/lida */
  async markAsRead(id: number): Promise<void> {
    await apiRequest<void>(`/notificacoes/${id}/lida`, { method: "PATCH" });
  }
}

export class MockNotificationsGateway implements NotificationsGateway {
  async list(): Promise<AppNotification[]> {
    await delay(400);
    return NOTIFICATIONS.map((n) => ({ ...n }));
  }

  async markAsRead(id: number): Promise<void> {
    const item = NOTIFICATIONS.find((n) => n.id === id);
    if (item) item.lida = true;
  }
}

const gateway: NotificationsGateway = isMockApi ? new MockNotificationsGateway() : new ApiNotificationsGateway();

/** Notificações de fora somadas às geradas no app para este usuário. */
export async function fetchNotifications(user: AuthUser): Promise<AppNotification[]> {
  return [...(await gateway.list()), ...localNotificationsFor(user)];
}

export async function markNotificationAsRead(id: number): Promise<void> {
  if (isLocalNotification(id)) return markLocalAsRead(id);
  return gateway.markAsRead(id);
}
