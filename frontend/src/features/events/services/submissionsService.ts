/**
 * RF27/RF29 - Fachada usada pelos hooks. A implementação (API real ou mock em memória)
 * é escolhida uma única vez aqui; o restante do app não depende de qual está ativa.
 */
import type { AuthUser } from "@/features/auth/types";
import { isMockApi } from "@/shared/api/config";
import type { EventoRequestDTO, EventStatus, EventSubmission } from "../types";
import type { ReviewDecision } from "@/features/review/types";
import { ApiSubmissionsGateway } from "./submissions/ApiSubmissionsGateway";
import { MockSubmissionsGateway } from "./submissions/MockSubmissionsGateway";
import type { SubmissionsGateway } from "./submissions/SubmissionsGateway";

const gateway: SubmissionsGateway = isMockApi ? new MockSubmissionsGateway() : new ApiSubmissionsGateway();

/** Eventos pelos quais o usuário logado responde (GET /eventos/meus). */
export const fetchMyEvents = (user: AuthUser): Promise<EventSubmission[]> => gateway.listMine(user);

/** Fila da CAEX (GET /eventos/analise?status=...). */
export const fetchReviewQueue = (status: EventStatus): Promise<EventSubmission[]> => gateway.listQueue(status);

/** Evento com a proposta completa (GET /eventos/{id}/analise). */
export const fetchSubmission = (id: number): Promise<EventSubmission> => gateway.get(id);

/**
 * RF27 - Cadastra o evento (POST /eventos). Ele entra na fila da CAEX,
 * exceto quando quem cadastra é a própria CAEX ou o ADMIN: aí já nasce aprovado.
 */
export const createEvent = (body: EventoRequestDTO, author: AuthUser): Promise<EventSubmission> =>
  gateway.create(body, author);

/** Reenvia o evento após ajustes; volta para a fila da CAEX (PUT /eventos/{id}). */
export const resubmitEvent = (id: number, body: EventoRequestDTO): Promise<EventSubmission> => gateway.resubmit(id, body);

/** RF29 - Decisão da CAEX, com justificativa obrigatória (PUT /eventos/{id}/status). */
export const decideEvent = (id: number, decision: ReviewDecision, note: string): Promise<void> =>
  gateway.decide(id, decision, note);
