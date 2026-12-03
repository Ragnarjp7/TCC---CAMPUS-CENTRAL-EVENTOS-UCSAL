import { can } from "@/features/auth/permissions";
import type { AuthUser } from "@/features/auth/types";
import { pushNotification } from "@/features/notifications/localNotifications";
import { ApiError } from "@/shared/api/errors";
import { EVENT_CATEGORIES, EVENTS } from "../../data/mock";
import { EventSchedule } from "../../dates";
import type { CampusEvent, EventoRequestDTO, EventStatus, EventSubmission } from "../../types";
import type { ReviewDecision } from "@/features/review/types";
import type { SubmissionsGateway } from "./SubmissionsGateway";
import { delay } from "@/shared/api/mock";

const clone = (s: EventSubmission): EventSubmission => ({ ...s, responsible: { ...s.responsible } });

const pad = (n: number) => String(n).padStart(2, "0");

const toLocalIso = (d: Date) =>
  `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}:00`;

const localNowIso = () => toLocalIso(new Date());

/** Data daqui a `days` dias, no horário indicado (para os exemplos estarem sempre no futuro). */
const inDays = (days: number, hour: number) => {
  const d = new Date();
  d.setDate(d.getDate() + days);
  d.setHours(hour, 0, 0, 0);
  return toLocalIso(d);
};

const mockCategoryId = (name: string) => EVENT_CATEGORIES.find((c) => c.name === name)?.id ?? null;

/** Mensagem ao responsável por decisão da CAEX. */
const DECISION_MESSAGE: Record<ReviewDecision, (title: string) => string> = {
  APROVADO: (t) => `Seu evento "${t}" foi aprovado pela CAEX e já está no feed.`,
  AJUSTES_SOLICITADOS: (t) => `A CAEX pediu ajustes no evento "${t}".`,
  REJEITADO: (t) => `Seu evento "${t}" não foi aprovado pela CAEX.`,
};

/** Aprovado vira evento público (tela do evento); nos outros casos o responsável vê a proposta e o feedback. */
const DECISION_NOTIFICATION_TYPE: Record<ReviewDecision, "EVENTO" | "ANALISE_EVENTO"> = {
  APROVADO: "EVENTO",
  AJUSTES_SOLICITADOS: "ANALISE_EVENTO",
  REJEITADO: "ANALISE_EVENTO",
};

/** Modo mock: tudo em memória, imitando as regras do EventoService. */
export class MockSubmissionsGateway implements SubmissionsGateway {
  private nextId = 1001;

  private readonly list: EventSubmission[] = [
    {
      id: 901,
      title: "Hackathon de Soluções para o Campus",
      description:
        "Maratona de 12 horas para criar soluções digitais para problemas reais do campus, com mentoria de professores e premiação para as três melhores equipes.",
      place: "Campus da UCSAL - Pituaçu · Laboratório de Redes",
      startsAt: inDays(12, 8),
      endsAt: inDays(12, 20),
      mode: "Presenciais",
      status: "AGUARDANDO_ANALISE",
      capacity: 80,
      categoryId: mockCategoryId("Workshop"),
      categoryName: "Workshop",
      groupId: 1,
      groupName: "Liga Acadêmica de Tecnologia",
      responsible: { id: 2, name: "Maria Souza", email: "maria@ucsal.edu.br" },
      caexNote: null,
      proposal: null,
      submittedAt: inDays(-2, 10),
    },
    {
      id: 902,
      title: "Ciclo de Debates: Ética e Inteligência Artificial",
      description: "Encontro com convidados para discutir os impactos éticos e jurídicos do uso de IA na sociedade.",
      place: "Online",
      startsAt: inDays(20, 19),
      endsAt: inDays(20, 21),
      mode: "Online",
      status: "AGUARDANDO_ANALISE",
      capacity: null,
      categoryId: mockCategoryId("Palestra"),
      categoryName: "Palestra",
      groupId: null,
      groupName: null,
      responsible: { id: 3, name: "Prof. Carlos Lima", email: "carlos@ucsal.edu.br" },
      caexNote: null,
      proposal: null,
      submittedAt: inDays(-1, 15),
    },
  ];

  async listMine(user: AuthUser): Promise<EventSubmission[]> {
    await delay(300);
    return this.list.filter((s) => s.responsible.email === user.email).map(clone);
  }

  async listQueue(status: EventStatus): Promise<EventSubmission[]> {
    await delay(300);
    return this.list
      .filter((s) => s.status === status)
      .sort((a, b) => (a.submittedAt ?? "").localeCompare(b.submittedAt ?? ""))
      .map(clone);
  }

  async get(id: number): Promise<EventSubmission> {
    await delay(200);
    return clone(this.find(id));
  }

  async create(body: EventoRequestDTO, author: AuthUser): Promise<EventSubmission> {
    await delay(500);
    // quem analisa eventos cadastra já aprovado (EventoService.criar)
    const direct = can(author, "event:review");
    const created: EventSubmission = {
      ...this.fromRequest(body, this.nextId++),
      status: direct ? "APROVADO" : "AGUARDANDO_ANALISE",
      responsible: { id: author.id, name: author.name, email: author.email },
      caexNote: direct ? "Evento cadastrado diretamente pelo CAEX." : null,
      submittedAt: localNowIso(),
    };
    this.list.push(created);
    if (!direct) this.notifyReviewers(created, false);
    return clone(created);
  }

  async resubmit(id: number, body: EventoRequestDTO): Promise<EventSubmission> {
    await delay(500);
    const current = this.find(id);
    if (current.status !== "AJUSTES_SOLICITADOS") {
      throw new ApiError("client", 409, "Somente eventos com ajustes solicitados pelo CAEX podem ser editados");
    }
    Object.assign(current, this.fromRequest(body, id), {
      groupId: current.groupId,
      groupName: current.groupName,
      status: "AGUARDANDO_ANALISE",
      submittedAt: localNowIso(),
    });
    this.notifyReviewers(current, true);
    return clone(current);
  }

  async decide(id: number, decision: ReviewDecision, note: string): Promise<void> {
    await delay(400);
    const current = this.find(id);
    if (current.status !== "AGUARDANDO_ANALISE") {
      throw new ApiError("client", 409, `Não é possível mudar o status de ${current.status} para ${decision}`);
    }
    if (decision !== "APROVADO" && !note.trim()) {
      throw new ApiError("client", 400, "A observação é obrigatória para solicitar ajustes ou rejeitar o evento");
    }

    current.status = decision;
    current.caexNote = note.trim() || null;
    // no mock, o evento aprovado passa a aparecer no feed público
    if (decision === "APROVADO" && !EVENTS.some((e) => e.id === id)) EVENTS.push(this.toCampusEvent(current));

    pushNotification({
      destinatarioEmail: current.responsible.email ?? undefined,
      tipo: DECISION_NOTIFICATION_TYPE[decision],
      eventoId: current.id,
      mensagem: DECISION_MESSAGE[decision](current.title),
      descricao: `Feedback da CAEX: ${current.caexNote}`,
    });
  }

  private find(id: number): EventSubmission {
    const found = this.list.find((s) => s.id === id);
    if (!found) throw new ApiError("notFound", 404, "Evento não encontrado");
    return found;
  }

  private notifyReviewers(s: EventSubmission, resubmitted: boolean) {
    pushNotification({
      destinatarioPoder: "ANALISAR_EVENTOS",
      tipo: "ANALISE_EVENTO",
      eventoId: s.id,
      mensagem: resubmitted
        ? `Proposta reenviada com ajustes: "${s.title}".`
        : `Nova proposta de evento aguardando análise: "${s.title}".`,
      descricao: `Enviada por ${s.groupName ?? s.responsible.name}.`,
    });
  }

  private fromRequest(
    body: EventoRequestDTO,
    id: number,
  ): Omit<EventSubmission, "status" | "responsible" | "caexNote" | "submittedAt"> {
    const schedule = EventSchedule.fromFields(body);
    return {
      id,
      title: body.titulo,
      description: body.descricao,
      place: body.local,
      startsAt: schedule.startsAt,
      endsAt: schedule.endsAt,
      mode: body.modalidade === "online" ? "Online" : "Presenciais",
      capacity: body.capacidade,
      categoryId: body.categoriaId,
      categoryName: EVENT_CATEGORIES.find((c) => c.id === body.categoriaId)?.name ?? null,
      groupId: body.entidadeId,
      groupName: body.entidadeId != null ? "Liga Acadêmica de Tecnologia" : null,
      proposal: body.proposta,
    };
  }

  private toCampusEvent(s: EventSubmission): CampusEvent {
    const schedule = EventSchedule.fromIso(s.startsAt, s.endsAt);
    return {
      id: s.id,
      day: schedule.start?.dayLabel ?? "--",
      month: schedule.start?.monthLabel ?? "JAN",
      title: s.title,
      place: s.place,
      mode: s.mode,
      organizer: s.groupName ?? s.responsible.name,
      time: schedule.timeRange,
      description: s.description,
      capacity: s.capacity ?? undefined,
      enrolled: 0,
      startsAt: s.startsAt,
      endsAt: s.endsAt,
      categoryId: s.categoryId ?? undefined,
      categoryName: s.categoryName ?? undefined,
      status: "APROVADO",
    };
  }
}
