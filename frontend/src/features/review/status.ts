import type { BadgeStyle, ReviewStatus } from "./types";

export const REVIEW_BADGE: Record<ReviewStatus, BadgeStyle> = {
  AGUARDANDO_ANALISE: { label: "Aguardando análise", box: "bg-amber-100", text: "text-amber-700" },
  AJUSTES_SOLICITADOS: { label: "Ajustes solicitados", box: "bg-orange-100", text: "text-orange-700" },
  APROVADO: { label: "Aprovado", box: "bg-emerald-100", text: "text-emerald-700" },
  REJEITADO: { label: "Rejeitado", box: "bg-red-100", text: "text-red-700" },
};
