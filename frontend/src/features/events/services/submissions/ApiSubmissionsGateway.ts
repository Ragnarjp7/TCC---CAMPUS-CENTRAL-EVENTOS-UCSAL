import { apiRequest } from "@/shared/api/client";
import { toSubmission } from "../../mappers/eventoMapper";
import type { EventoAnaliseDTO, EventoRequestDTO, EventStatus, EventSubmission } from "../../types";
import type { ReviewDecision } from "@/features/review/types";
import type { SubmissionsGateway } from "./SubmissionsGateway";

/** Implementação HTTP. Com a API, quem avisa os envolvidos é o backend (NotificacaoService). */
export class ApiSubmissionsGateway implements SubmissionsGateway {
  /** GET /eventos/meus */
  async listMine(): Promise<EventSubmission[]> {
    return (await apiRequest<EventoAnaliseDTO[]>("/eventos/meus")).map(toSubmission);
  }

  /** GET /eventos/analise?status=... */
  async listQueue(status: EventStatus): Promise<EventSubmission[]> {
    return (await apiRequest<EventoAnaliseDTO[]>("/eventos/analise", { params: { status } })).map(toSubmission);
  }

  /** GET /eventos/{id}/analise */
  async get(id: number): Promise<EventSubmission> {
    return toSubmission(await apiRequest<EventoAnaliseDTO>(`/eventos/${id}/analise`));
  }

  /** POST /eventos */
  async create(body: EventoRequestDTO): Promise<EventSubmission> {
    return toSubmission(await apiRequest<EventoAnaliseDTO>("/eventos", { method: "POST", body }));
  }

  /** PUT /eventos/{id} */
  async resubmit(id: number, body: EventoRequestDTO): Promise<EventSubmission> {
    return toSubmission(await apiRequest<EventoAnaliseDTO>(`/eventos/${id}`, { method: "PUT", body }));
  }

  /** PUT /eventos/{id}/status */
  async decide(id: number, decision: ReviewDecision, note: string): Promise<void> {
    await apiRequest(`/eventos/${id}/status`, { method: "PUT", body: { status: decision, observacao: note.trim() } });
  }
}
