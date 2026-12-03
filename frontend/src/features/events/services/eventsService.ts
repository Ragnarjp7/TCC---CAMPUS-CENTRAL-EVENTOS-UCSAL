import { apiRequest } from "@/shared/api/client";
import { isMockApi, PAGE_SIZE } from "@/shared/api/config";
import { ApiError } from "@/shared/api/errors";
import { delay } from "@/shared/api/mock";
import { paginate } from "@/shared/api/types";
import type { Page } from "@/shared/api/types";
import { EVENT_CATEGORIES, EVENTS } from "../data/mock";
import { toCampusEvent } from "../mappers/eventoMapper";
import type { CampusEvent, CategoriaDTO, EventCategory, EventFilters, EventMode, EventoDTO } from "../types";

export interface EventsQuery extends EventFilters {
  page: number;
}

/** Eventos públicos e inscrição. Contrato comum à API e ao mock; quem usa não sabe qual está ativo. */
export interface EventsGateway {
  /** RF31/RF33: eventos disponíveis (aprovados e não encerrados), abertos a visitantes. */
  list(query: EventsQuery): Promise<Page<CampusEvent>>;
  get(id: number): Promise<CampusEvent>;
  /** Categorias usadas como filtro na lista de eventos (rota pública). */
  categories(): Promise<EventCategory[]>;
  enroll(eventId: number): Promise<void>;
  cancelEnrollment(eventId: number): Promise<void>;
}

/** Valor enviado em `modalidade`; o backend compara sem diferenciar maiúsculas. */
const MODE_PARAM: Record<EventMode, string> = { Presenciais: "presencial", Online: "online" };

export class ApiEventsGateway implements EventsGateway {
  /** GET /eventos/publicos */
  async list({ page, mode, categoryId, search }: EventsQuery): Promise<Page<CampusEvent>> {
    const res = await apiRequest<Page<EventoDTO>>("/eventos/publicos", {
      params: {
        page,
        size: PAGE_SIZE,
        modalidade: mode ? MODE_PARAM[mode] : null,
        categoriaId: categoryId,
        busca: search.trim() || null,
      },
    });
    return { ...res, content: res.content.map(toCampusEvent) };
  }

  /** GET /eventos/{id} */
  async get(id: number): Promise<CampusEvent> {
    return toCampusEvent(await apiRequest<EventoDTO>(`/eventos/${id}`));
  }

  /** GET /categorias */
  async categories(): Promise<EventCategory[]> {
    return (await apiRequest<CategoriaDTO[]>("/categorias")).map((c) => ({ id: c.id, name: c.nome }));
  }

  /** POST /eventos/{id}/inscricoes */
  async enroll(eventId: number): Promise<void> {
    await apiRequest(`/eventos/${eventId}/inscricoes`, { method: "POST" });
  }

  /** DELETE /eventos/{id}/inscricoes */
  async cancelEnrollment(eventId: number): Promise<void> {
    await apiRequest(`/eventos/${eventId}/inscricoes`, { method: "DELETE" });
  }
}

/** Modo mock: inscrições ficam só em memória. */
export class MockEventsGateway implements EventsGateway {
  private readonly enrolled = new Set<number>();

  async list({ page, mode, categoryId, search }: EventsQuery): Promise<Page<CampusEvent>> {
    await delay(400);
    const category = EVENT_CATEGORIES.find((c) => c.id === categoryId);
    const term = search.trim().toLowerCase();
    const filtered = EVENTS.filter(
      (e) =>
        (!mode || e.mode === mode) &&
        (!category || e.kind === category.name) &&
        (!term || [e.title, e.place, e.organizer, e.description ?? ""].some((v) => v.toLowerCase().includes(term))),
    );
    return paginate(filtered.map((e) => this.withEnrollment(e)), page, PAGE_SIZE);
  }

  async get(id: number): Promise<CampusEvent> {
    await delay(250);
    return this.withEnrollment(this.find(id));
  }

  async categories(): Promise<EventCategory[]> {
    await delay(150);
    return EVENT_CATEGORIES.map((c) => ({ ...c }));
  }

  async enroll(eventId: number): Promise<void> {
    await delay(400);
    const event = this.find(eventId);
    if (this.enrolled.has(eventId)) throw new ApiError("client", 409, "O aluno já está inscrito neste evento");
    if (event.capacity != null && (event.enrolled ?? 0) >= event.capacity) {
      throw new ApiError("client", 409, "O evento atingiu a capacidade máxima");
    }
    this.enrolled.add(eventId);
  }

  async cancelEnrollment(eventId: number): Promise<void> {
    await delay(400);
    if (!this.enrolled.delete(eventId)) throw new ApiError("notFound", 404, "Inscrição não encontrada");
  }

  private find(id: number): CampusEvent {
    const event = EVENTS.find((e) => e.id === id);
    if (!event) throw new ApiError("notFound", 404, "Evento não encontrado.");
    return event;
  }

  private withEnrollment(e: CampusEvent): CampusEvent {
    const mine = this.enrolled.has(e.id);
    return { ...e, isEnrolled: mine, enrolled: (e.enrolled ?? 0) + (mine ? 1 : 0) };
  }
}

const gateway: EventsGateway = isMockApi ? new MockEventsGateway() : new ApiEventsGateway();

export const fetchEvents = (query: EventsQuery) => gateway.list(query);
export const fetchEventById = (id: number) => gateway.get(id);
export const fetchEventCategories = () => gateway.categories();
export const enrollInEvent = (eventId: number) => gateway.enroll(eventId);
export const cancelEnrollment = (eventId: number) => gateway.cancelEnrollment(eventId);
