import type { AuthUser } from "@/features/auth/types";
import type { EventoRequestDTO, EventStatus, EventSubmission } from "../../types";
import type { ReviewDecision } from "@/features/review/types";

/**
 * RF27/RF29 - Envio de eventos para a CAEX e análise pela CAEX.
 *
 * Fluxo: criar (AGUARDANDO_ANALISE) → CAEX aprova, pede ajustes ou rejeita →
 * com ajustes, o responsável edita e reenvia (volta para AGUARDANDO_ANALISE) → aprovado aparece no feed.
 *
 * Contrato comum à API real e ao modo mock; quem usa não sabe qual das duas está ativa.
 */
export interface SubmissionsGateway {
  /** Eventos pelos quais o usuário logado responde. */
  listMine(user: AuthUser): Promise<EventSubmission[]>;
  /** Fila da CAEX. */
  listQueue(status: EventStatus): Promise<EventSubmission[]>;
  /** Evento com a proposta completa. */
  get(id: number): Promise<EventSubmission>;
  /** Cadastra o evento; CAEX/ADMIN cadastram já aprovado. */
  create(body: EventoRequestDTO, author: AuthUser): Promise<EventSubmission>;
  /** Reenvia após ajustes; volta para a fila da CAEX. */
  resubmit(id: number, body: EventoRequestDTO): Promise<EventSubmission>;
  /** Decisão da CAEX, com justificativa. */
  decide(id: number, decision: ReviewDecision, note: string): Promise<void>;
}
