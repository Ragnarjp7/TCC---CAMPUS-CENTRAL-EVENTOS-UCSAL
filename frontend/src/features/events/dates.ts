import type { EventMonth } from "./types";

/** Na ordem do calendário: o índice + 1 é o número do mês. */
export const EVENT_MONTHS: readonly EventMonth[] = ["JAN", "FEV", "MAR", "ABR", "MAI", "JUN", "JUL", "AGO", "SET", "OUT", "NOV", "DEZ"];

/** "NOV" -> "11" */
export const monthNumber = (month: EventMonth) => String(EVENT_MONTHS.indexOf(month) + 1).padStart(2, "0");

/** 19, 0 → "19h"; 19, 30 → "19h30" */
export const formatHour = (hour: number, minute: number) => `${hour}h${minute ? String(minute).padStart(2, "0") : ""}`;

const pad = (n: number) => String(n).padStart(2, "0");

const DATE_RE = /^(\d{4})-(\d{2})-(\d{2})/;
const TIME_RE = /^(\d{2}):(\d{2})/;

/** Horário do dia (LocalTime do backend), sem segundos. */
export class ClockTime {
  private constructor(
    readonly hour: number,
    readonly minute: number,
  ) {}

  /** "19:00", "19:00:00" ou "19:00:00.000"; null se vazio ou inválido. */
  static parse(value: string | null | undefined): ClockTime | null {
    const m = TIME_RE.exec(value ?? "");
    return m ? new ClockTime(Number(m[1]), Number(m[2])) : null;
  }

  /** "19h", "19h30" */
  get label(): string {
    return formatHour(this.hour, this.minute);
  }

  /** "19:00" (como no formulário) */
  get clock(): string {
    return `${pad(this.hour)}:${pad(this.minute)}`;
  }

  /** "19:00:00" (LocalTime do backend) */
  toIso(): string {
    return `${this.clock}:00`;
  }
}

/**
 * Data local do evento, com horário opcional, sem passar por fuso horário.
 * O backend manda a data ("2026-12-10", LocalDate) e o horário ("19:00:00", LocalTime) em campos separados;
 * no app eles circulam juntos como "2026-12-10T19:00:00" (ou só a data, se não houver horário).
 */
export class LocalDateTime {
  private constructor(
    readonly year: number,
    readonly month: number,
    readonly day: number,
    readonly time: ClockTime | null,
  ) {}

  /** "2026-12-10" ou "2026-12-10T19:00[:00]"; null se não for uma data. */
  static parse(iso: string | null | undefined): LocalDateTime | null {
    const value = iso ?? "";
    const m = DATE_RE.exec(value);
    return m ? new LocalDateTime(Number(m[1]), Number(m[2]), Number(m[3]), ClockTime.parse(value.split("T")[1])) : null;
  }

  /** Data e horário em campos separados (DTOs do backend). */
  static of(date: string | null | undefined, time: string | null | undefined): LocalDateTime | null {
    const base = LocalDateTime.parse(date);
    return base && new LocalDateTime(base.year, base.month, base.day, ClockTime.parse(time));
  }

  /** "dd/mm/aaaa" + "hh:mm" do formulário; null se a data for inválida. */
  static fromForm(date: string, time: string): LocalDateTime | null {
    const [dd, mm, yyyy] = date.split("/");
    return LocalDateTime.of(`${yyyy}-${mm}-${dd}`, time);
  }

  /** "05" */
  get dayLabel(): string {
    return pad(this.day);
  }

  /** "DEZ" */
  get monthLabel(): EventMonth {
    return EVENT_MONTHS[this.month - 1];
  }

  /** "10/12/2026" */
  get dateLabel(): string {
    return `${pad(this.day)}/${pad(this.month)}/${this.year}`;
  }

  /** "19h"; "" se não houver horário. */
  get hourLabel(): string {
    return this.time?.label ?? "";
  }

  /** "2026-12-10" (LocalDate do backend) */
  get isoDate(): string {
    return `${this.year}-${pad(this.month)}-${pad(this.day)}`;
  }

  /** "2026-12-10T19:00:00", ou "2026-12-10" sem horário. */
  toIso(): string {
    return [this.isoDate, this.time?.toIso()].filter(Boolean).join("T");
  }

  /** Date local; sem horário, considera o início do dia. */
  toDate(): Date {
    return new Date(this.year, this.month - 1, this.day, this.time?.hour ?? 0, this.time?.minute ?? 0);
  }

  /** Fim do período: o próprio horário ou, sem horário, o fim do dia (mesma regra do backend). */
  toEndDate(): Date {
    return this.time ? this.toDate() : new Date(this.year, this.month - 1, this.day + 1);
  }
}

/** Campos de data/hora como o backend manda e recebe (DTOEventoResponse, DTOEventoAnaliseResponse, DTOEventoRequest). */
export interface ScheduleFields {
  dataInicio: string | null;
  horaInicio?: string | null;
  dataFim: string | null;
  horaFim?: string | null;
}

/** Início e término de um evento, com as formatações usadas nas telas. */
export class EventSchedule {
  constructor(
    readonly start: LocalDateTime | null,
    readonly end: LocalDateTime | null,
  ) {}

  static fromIso(startsAt: string | null | undefined, endsAt: string | null | undefined): EventSchedule {
    return new EventSchedule(LocalDateTime.parse(startsAt), LocalDateTime.parse(endsAt));
  }

  static fromFields(f: ScheduleFields): EventSchedule {
    return new EventSchedule(LocalDateTime.of(f.dataInicio, f.horaInicio), LocalDateTime.of(f.dataFim, f.horaFim));
  }

  get startsAt(): string {
    return this.start?.toIso() ?? "";
  }

  get endsAt(): string {
    return this.end?.toIso() ?? "";
  }

  /** "19h às 22h"; só o que houver de horário. */
  get timeRange(): string {
    return [this.start?.hourLabel, this.end?.hourLabel].filter(Boolean).join(" às ");
  }

  private get sameDay(): boolean {
    return this.start?.dateLabel === this.end?.dateLabel;
  }

  /**
   * Data e horário para leitura rápida (análise do CAEX, "Meus eventos", confirmação).
   * Mesmo dia: "22/11/2026 · 19h às 22h". Vários dias: "22/11/2026 a 24/11/2026 · Início 19h · término 22h".
   */
  describe(): { date: string; time: string } {
    if (!this.start || !this.end) return { date: "", time: "" };
    return this.sameDay
      ? { date: this.start.dateLabel, time: this.timeRange }
      : {
          date: `${this.start.dateLabel} a ${this.end.dateLabel}`,
          time: [this.start.hourLabel && `Início ${this.start.hourLabel}`, this.end.hourLabel && `término ${this.end.hourLabel}`]
            .filter(Boolean)
            .join(" · "),
        };
  }

  hasEnded(now: Date = new Date()): boolean {
    return this.end ? this.end.toEndDate().getTime() < now.getTime() : false;
  }
}

/** Atalho para as telas que já têm `startsAt`/`endsAt` em ISO. */
export const formatEventSchedule = (startsAt: string, endsAt: string) => EventSchedule.fromIso(startsAt, endsAt).describe();

/** "2026-11-20T10:15:00" → "20/11/2026 às 10h15" */
export function formatDateTime(iso: string | null): string {
  const d = LocalDateTime.parse(iso);
  return d ? [d.dateLabel, d.hourLabel].filter(Boolean).join(" às ") : "";
}
