import type { EventFilters, EventStatus } from "./types";

/**
 * Chaves de cache dos eventos, num lugar só: quem invalida usa as mesmas que quem consulta.
 * Tudo fica sob ["events"], então invalidar `eventKeys.all` atualiza feed, detalhe, fila e "Meus envios".
 * O usuário entra nas chaves cuja resposta muda com o login (ex.: campo "inscrito").
 */
export const eventKeys = {
  all: ["events"] as const,
  feeds: ["events", "feed"] as const,
  feed: (filters: EventFilters, userId: number | null) => ["events", "feed", filters, userId] as const,
  detail: (id: number | null, userId: number | null) => ["events", "detail", id, userId] as const,
  categories: ["events", "categories"] as const,
  mine: (userId: number | null) => ["events", "mine", userId] as const,
  review: (status: EventStatus) => ["events", "review", status] as const,
  submission: (id: number) => ["events", "submission", id] as const,
};
