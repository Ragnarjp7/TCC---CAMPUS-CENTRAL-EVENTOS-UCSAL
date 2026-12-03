import { REVIEW_BADGE } from "@/features/review/status";
import type { BadgeStyle } from "@/features/review/types";
import type { EventStatus } from "./types";

interface EventStatusStyle extends BadgeStyle {
  /** Frase curta para quem acompanha o próprio evento. */
  hint: string;
}

const CLOSED = { box: "bg-slate-200", text: "text-slate-500" };

/** Selos da análise (comuns a publicações) + as situações que só o evento tem. */
export const EVENT_STATUS: Record<EventStatus, EventStatusStyle> = {
  AGUARDANDO_ANALISE: { ...REVIEW_BADGE.AGUARDANDO_ANALISE, hint: "A CAEX ainda vai avaliar este evento." },
  AJUSTES_SOLICITADOS: {
    ...REVIEW_BADGE.AJUSTES_SOLICITADOS,
    hint: "A CAEX pediu ajustes. Edite a proposta e reenvie.",
  },
  APROVADO: { ...REVIEW_BADGE.APROVADO, hint: "Evento publicado para a comunidade." },
  REJEITADO: { ...REVIEW_BADGE.REJEITADO, hint: "A CAEX não aprovou este evento." },
  CANCELADO: { ...CLOSED, label: "Cancelado", hint: "Evento cancelado." },
  ENCERRADO: { ...CLOSED, label: "Encerrado", hint: "Evento encerrado." },
};
