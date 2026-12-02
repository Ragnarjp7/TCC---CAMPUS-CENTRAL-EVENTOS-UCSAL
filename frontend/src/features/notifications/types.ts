/**
 * Categoria da notificação — define o texto de apoio e para onde o cartão leva.
 * - EVENTO: algo sobre um evento (novo, alterado, lembrete) → tela do evento.
 * - CERTIFICADO: certificado emitido/disponível → tela de certificados.
 * - ANALISE_EVENTO: decisão ou pendência da CAEX sobre uma proposta de evento → tela da proposta.
 * - PUBLICACAO: decisão ou pendência da CAEX sobre uma publicação → tela da publicação.
 * - GERAL: aviso sem destino.
 */
export type NotificationType = "EVENTO" | "CERTIFICADO" | "ANALISE_EVENTO" | "PUBLICACAO" | "GERAL";

/** Espelha o DTONotificacaoResponse do backend (GET /notificacoes). */
export interface AppNotification {
  id: number;
  mensagem: string;
  dataCriacao: string;
  lida: boolean;
  eventoId: number | null;
  /** Ainda não existe no backend; quando ausente é inferido por `getNotificationType`. */
  tipo?: NotificationType;
  /** Texto complementar exibido com o cartão aberto. Ainda não existe no backend. */
  descricao?: string | null;
  /** Publicação relacionada (notificações do tipo PUBLICACAO). */
  publicacaoId?: number | null;
}

export const getNotificationType = (n: AppNotification): NotificationType =>
  n.tipo ?? (n.eventoId != null ? "EVENTO" : "GERAL");
