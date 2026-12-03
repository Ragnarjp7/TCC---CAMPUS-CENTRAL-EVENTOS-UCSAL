/**
 * Núcleo do fluxo de análise, comum a eventos e publicações:
 * enviado (AGUARDANDO_ANALISE) → aprovado, ajustes solicitados ou rejeitado → com ajustes, reenviado.
 * Este módulo não conhece eventos nem publicações; são eles que dependem dele.
 */
export type ReviewStatus = "AGUARDANDO_ANALISE" | "AJUSTES_SOLICITADOS" | "APROVADO" | "REJEITADO";

/** Decisões de quem analisa (PUT /eventos/{id}/status). */
export type ReviewDecision = Exclude<ReviewStatus, "AGUARDANDO_ANALISE">;

/** Textos de cada decisão: alerta de confirmação e aviso depois de registrada. */
export interface DecisionCopy {
  title: string;
  action: string;
  confirm: string;
  done: string;
}

/** Selo da situação. */
export interface BadgeStyle {
  label: string;
  /** Classes do fundo e do texto do selo. */
  box: string;
  text: string;
}
