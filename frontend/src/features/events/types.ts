export type EventMode = "Presenciais" | "Online";

export type EventMonth = "JAN" | "FEV" | "MAR" | "ABR" | "MAI" | "JUN" | "JUL" | "AGO" | "SET" | "OUT" | "NOV" | "DEZ";

export interface EventCategory {
  id: number;
  name: string;
}

/** Filtros da consulta de eventos disponíveis (RF31). Todos opcionais. */
export interface EventFilters {
  mode: EventMode | null;
  categoryId: number | null;
  search: string;
}

export type EventKind = "Palestra" | "Workshop" | "Oficina" | "Minicurso" | "Seminário" | "Encontro" | "Semana acadêmica";

export interface EventSpeaker {
  name: string;
  /** Cargo, formação ou empresa. */
  role?: string;
}

export interface CampusEvent {
  id: number;
  day: string;
  month: EventMonth;
  title: string;
  place: string;
  mode: EventMode;
  organizer: string;
  time: string;
  /** Texto da seção "Sobre o evento". */
  description?: string;
  /** Total de vagas; ausente = sem limite. */
  capacity?: number;
  /** Quantidade de inscritos até o momento. */
  enrolled?: number;
  /** Tipo de atividade (palestra, workshop...). */
  kind?: EventKind;
  /** Horas complementares concedidas a quem participar. */
  complementaryHours?: number;
  /** Se emite certificado de participação. */
  certificate?: boolean;
  /** Valor da inscrição em reais; 0 ou ausente = gratuito. */
  price?: number;
  /** Público-alvo (ex.: "Todos os cursos", "Alunos de Computação"). */
  audience?: string;
  /** Pré-requisitos ou o que levar. */
  requirements?: string;
  speakers?: EventSpeaker[];
  /** Início/fim em ISO 8601 (horário local, sem fuso), quando vier da API. */
  startsAt?: string;
  endsAt?: string;
  categoryId?: number;
  categoryName?: string;
  /** Se o aluno logado está inscrito; ausente = não se aplica (visitante ou não aluno). */
  isEnrolled?: boolean;
  /** Situação na análise do CAEX; ausente no modo mock (= aprovado). */
  status?: EventStatus;
}

/** Situação do evento (espelha backend: Evento.StatusEvento). */
export type EventStatus = "AGUARDANDO_ANALISE" | "APROVADO" | "AJUSTES_SOLICITADOS" | "REJEITADO" | "CANCELADO" | "ENCERRADO";

/** Formato cru de GET /eventos/publicos e GET /eventos/{id} (DTOEventoResponse). */
export interface EventoDTO {
  id: number;
  titulo: string;
  descricao: string;
  local: string;
  /** LocalDate: "2026-12-10". */
  dataInicio: string;
  dataFim: string;
  /** LocalTime: "19:00:00"; null em eventos antigos. */
  horaInicio: string | null;
  horaFim: string | null;
  modalidade: string;
  status: EventStatus;
  capacidade: number | null;
  inscritos: number;
  categoriaId: number | null;
  categoriaNome: string | null;
  entidadeId: number | null;
  entidadeNome: string | null;
  inscrito: boolean | null;
}

/**
 * Formato cru de GET /eventos/meus, GET /eventos/analise e GET /eventos/{id}/analise (DTOEventoAnaliseResponse).
 * Só chega ao CAEX/ADMIN e a quem responde pelo evento.
 */
export interface EventoAnaliseDTO {
  id: number;
  titulo: string;
  descricao: string;
  local: string;
  dataInicio: string;
  dataFim: string;
  horaInicio: string | null;
  horaFim: string | null;
  modalidade: string;
  status: EventStatus;
  capacidade: number | null;
  categoriaId: number | null;
  categoriaNome: string | null;
  entidadeId: number | null;
  entidadeNome: string | null;
  responsavelId: number | null;
  responsavelNome: string | null;
  responsavelEmail: string | null;
  observacaoCaex: string | null;
  /** JSON da proposta completa (ver proposal.ts). */
  proposta: string | null;
  criadoEm: string | null;
  enviadoEm: string | null;
}

// ---------- Enums do formulário CAEX (espelham backend: Evento.*) ----------

export type AreaTematicaDTO =
  | "COMUNICACAO_CULTURA"
  | "EDUCACAO"
  | "DIREITOS_HUMANOS_JUSTICA"
  | "MEIO_AMBIENTE"
  | "SAUDE"
  | "TECNOLOGIA_PRODUCAO";
export type AbrangenciaDTO = "LOCAL" | "REGIONAL" | "NACIONAL" | "INTERNACIONAL";
export type TipoExtensaoDTO = "INICIACAO" | "ATUALIZACAO" | "FORMACAO_TREINAMENTO_QUALIFICACAO" | "APERFEICOAMENTO";
export type TipoLocalDTO = "CAMPUS_PITUACU" | "ONLINE" | "OUTRO";
export type EspacoRealizacaoDTO = "SALA_AULA" | "LABORATORIO" | "AUDITORIO" | "OUTRO";
export type FaixaVagasDTO = "ATE_15" | "ATE_30" | "ATE_50" | "ATE_80" | "ATE_160" | "ACIMA_DE_180";
export type RecursoAudiovisualDTO = "PROJETOR" | "COMPUTADOR" | "CAIXA_DE_SOM" | "MICROFONE" | "OUTRO";
export type TipoInvestimentoDTO = "GRATUITO" | "PAGO";

/**
 * Corpo de POST /eventos e PUT /eventos/{id} (DTOEventoRequest).
 * Os campos do formulário CAEX vão como colunas próprias; `proposta` guarda o formulário
 * inteiro em JSON só para reabri-lo quando o CAEX pede ajustes.
 */
export interface EventoRequestDTO {
  entidadeId: number | null;
  categoriaId: number;
  proposta: string;

  // Dados básicos
  titulo: string;
  descricao: string;
  local: string;
  /** LocalDate: "2026-12-10". */
  dataInicio: string;
  dataFim: string;
  /** LocalTime: "19:00:00". */
  horaInicio: string;
  horaFim: string;
  modalidade: string;
  capacidade: number | null;

  // Proponente
  proponenteNome: string;
  proponenteCpf: string;
  proponenteEmail: string;
  proponenteTelefone: string;
  proponenteLattes: string | null;
  proponenteMiniCurriculo: string;

  // Formulário CAEX
  caracterizacaoAtividade: string;
  areaTematica: AreaTematicaDTO | null;
  abrangencia: AbrangenciaDTO | null;
  tipoExtensao: TipoExtensaoDTO | null;
  apresentacao: string;
  publicarNoCampus: boolean;
  objetivoGeral: string;
  objetivosEspecificos: string;
  publicoAlvo: string;
  tipoLocal: TipoLocalDTO | null;
  localDetalhe: string | null;
  espacoRealizacao: EspacoRealizacaoDTO | null;
  especificacaoEspaco: string;
  faixaVagas: FaixaVagasDTO | null;
  recursos: RecursoAudiovisualDTO[];
  recursosOutro: string | null;
  diasHorarios: string;
  programacao: string;
  emiteCertificado: boolean;
  tipoInvestimento: TipoInvestimentoDTO | null;
  /** Em reais; null para eventos gratuitos. */
  valor: number | null;
  linkPecasPublicitarias: string | null;
  observacoes: string | null;
  autorizacaoLgpd: boolean;
}

/** Evento submetido ao CAEX, como as telas de acompanhamento e análise usam (RF27/RF29). */
export interface EventSubmission {
  id: number;
  title: string;
  description: string;
  place: string;
  /** ISO 8601 em horário local, sem fuso. */
  startsAt: string;
  endsAt: string;
  mode: EventMode;
  status: EventStatus;
  capacity: number | null;
  categoryId: number | null;
  categoryName: string | null;
  groupId: number | null;
  groupName: string | null;
  responsible: { id: number | null; name: string; email: string | null };
  /** Justificativa da última decisão do CAEX. */
  caexNote: string | null;
  /** JSON cru da proposta completa; ver `parseStoredProposal`. */
  proposal: string | null;
  submittedAt: string | null;
}

/** Decisões que o CAEX registra na análise (PUT /eventos/{id}/status). */
export type ReviewDecision = "APROVADO" | "AJUSTES_SOLICITADOS" | "REJEITADO";

/** Formato cru de GET /categorias. */
export interface CategoriaDTO {
  id: number;
  nome: string;
  descricao: string | null;
}
