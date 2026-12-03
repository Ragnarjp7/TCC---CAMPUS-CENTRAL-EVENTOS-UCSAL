/** Certificado de participação em um evento, como as telas usam. */
export interface Certificate {
  id: number;
  /** Nome do certificado (o título do evento). */
  nome: string;
  eventoId: number | null;
  /** Data do evento (ISO 8601); sem ela, a data em que o certificado foi gerado. */
  dataEvento: string;
  /** Carga horária em horas; null quando o backend não informa. */
  cargaHoraria: number | null;
}

/** Formato cru de GET /certificados/meus (DTOCertificadoResponse). */
export interface CertificadoDTO {
  id: number;
  eventoId: number;
  nomeEvento: string;
  /** LocalDate: "2026-11-14". */
  dataEvento: string | null;
  nomeParticipante: string;
  emailDestinatario: string;
  /** LocalDateTime: "2026-11-15T10:00:00". */
  dataGeracao: string;
  emailEnviado: boolean;
}
