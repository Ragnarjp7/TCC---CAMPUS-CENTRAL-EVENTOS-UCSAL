/**
 * Notificações geradas no próprio app (respostas da CAEX sobre publicações e,
 * no modo mock, sobre eventos). Ficam em memória até o backend assumir esse envio.
 */
import type { AuthUser, Papel } from "@/features/auth/types";
import type { AppNotification } from "./types";

interface LocalNotification extends AppNotification {
  /** Só este usuário recebe. */
  destinatarioEmail?: string;
  /** Todos com algum destes papéis recebem (ex.: a CAEX quando chega algo para analisar). */
  destinatarioPapeis?: Papel[];
}

/** Ids altos para não colidir com os do backend. */
const FIRST_LOCAL_ID = 1_000_000;
let nextId = FIRST_LOCAL_ID;
const store: LocalNotification[] = [];

type NewNotification = Omit<LocalNotification, "id" | "dataCriacao" | "lida" | "eventoId"> & { eventoId?: number | null };

export function pushNotification(n: NewNotification): void {
  store.push({ eventoId: null, ...n, id: nextId++, dataCriacao: new Date().toISOString(), lida: false });
}

export const isLocalNotification = (id: number) => id >= FIRST_LOCAL_ID;

const isFor = (n: LocalNotification, user: AuthUser) =>
  (n.destinatarioEmail != null && n.destinatarioEmail.toLowerCase() === user.email.toLowerCase()) ||
  (n.destinatarioPapeis?.some((p) => user.papeis.includes(p)) ?? false);

export function localNotificationsFor(user: AuthUser): AppNotification[] {
  return store
    .filter((n) => isFor(n, user))
    .map(({ destinatarioEmail: _e, destinatarioPapeis: _p, ...n }) => ({ ...n }));
}

export function markLocalAsRead(id: number): void {
  const item = store.find((n) => n.id === id);
  if (item) item.lida = true;
}

/** Quem recebe os avisos de "chegou algo para analisar". */
export const REVIEWERS: Papel[] = ["CAEX", "ADMIN"];
