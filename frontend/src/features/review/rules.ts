import type { ReviewDecision } from "./types";

/** Mesmo limite de DTOStatusRequest.observacao no backend. */
export const NOTE_MAX = 1000;

/**
 * Na aprovação o feedback é opcional; ajustes e rejeição exigem justificativa, que vai para o responsável.
 * Devolve o problema a mostrar no campo, ou null se a decisão pode seguir.
 */
export function noteProblem(decision: ReviewDecision, note: string): string | null {
  if (decision === "APROVADO" || note.trim() !== "") return null;
  return decision === "AJUSTES_SOLICITADOS"
    ? "Descreva o que falta ajustar. Esse texto vai para o responsável."
    : "Escreva a justificativa da rejeição. Ela será enviada ao responsável.";
}
