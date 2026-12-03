/**
 * Converte as respostas do backend de eventos (DTOEventoResponse e DTOEventoAnaliseResponse)
 * nos modelos usados pelas telas. O backend manda data e horário separados
 * (dataInicio "2026-12-10" + horaInicio "19:00:00"); aqui eles viram `startsAt`/`endsAt`.
 */
import { EventSchedule } from "../dates";
import type { CampusEvent, EventMode, EventoAnaliseDTO, EventoDTO, EventSubmission } from "../types";

const toMode = (modalidade: string | null): EventMode =>
  modalidade?.toLowerCase().includes("online") ? "Online" : "Presenciais";

export function toCampusEvent(dto: EventoDTO): CampusEvent {
  const schedule = EventSchedule.fromFields(dto);

  return {
    id: dto.id,
    day: schedule.start?.dayLabel ?? "--",
    month: schedule.start?.monthLabel ?? "JAN",
    title: dto.titulo,
    place: dto.local,
    mode: toMode(dto.modalidade),
    organizer: dto.entidadeNome ?? "UCSAL",
    time: schedule.timeRange,
    description: dto.descricao,
    capacity: dto.capacidade ?? undefined,
    enrolled: dto.inscritos,
    startsAt: schedule.startsAt,
    endsAt: schedule.endsAt,
    categoryId: dto.categoriaId ?? undefined,
    categoryName: dto.categoriaNome ?? undefined,
    isEnrolled: dto.inscrito ?? undefined,
    status: dto.status,
  };
}

export function toSubmission(dto: EventoAnaliseDTO): EventSubmission {
  const schedule = EventSchedule.fromFields(dto);

  return {
    id: dto.id,
    title: dto.titulo,
    description: dto.descricao,
    place: dto.local,
    startsAt: schedule.startsAt,
    endsAt: schedule.endsAt,
    mode: toMode(dto.modalidade),
    status: dto.status,
    capacity: dto.capacidade,
    categoryId: dto.categoriaId,
    categoryName: dto.categoriaNome,
    groupId: dto.entidadeId,
    groupName: dto.entidadeNome,
    responsible: { id: dto.responsavelId, name: dto.responsavelNome ?? "Não informado", email: dto.responsavelEmail },
    caexNote: dto.observacaoCaex,
    proposal: dto.proposta,
    submittedAt: dto.enviadoEm ?? dto.criadoEm,
  };
}
