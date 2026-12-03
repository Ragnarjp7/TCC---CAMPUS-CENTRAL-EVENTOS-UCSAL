import type { PostCategory, PostVisibility } from "@/features/feed/types";

/**
 * Situação da publicação na análise da CAEX.
 * Mesmos valores do evento (EventStatus), para reaproveitar selos e a decisão da CAEX.
 */
export type PostStatus = "AGUARDANDO_ANALISE" | "AJUSTES_SOLICITADOS" | "APROVADO" | "REJEITADO";

/** O que o autor preenche no formulário "Publicação". */
export interface PostDraft {
  titulo: string;
  conteudo: string;
  categoria: PostCategory | null;
  /** "public": todos, inclusive visitantes; "private": só quem está logado. */
  visibilidade: PostVisibility;
  /** Imagem de capa (URI local até o backend aceitar upload). */
  imagem: string | null;
  /** Entidade em nome da qual o estudante publica (obrigatória para estudantes). */
  entidadeId: number | null;
  entidadeNome: string | null;
}

export type PostDraftErrors = Partial<Record<keyof PostDraft, string>>;

/** Publicação enviada, com a situação na análise da CAEX. */
export interface PostSubmission {
  id: number;
  title: string;
  body: string;
  category: PostCategory;
  visibility: PostVisibility;
  imageUrl: string | null;
  groupId: number | null;
  groupName: string | null;
  author: { name: string; email: string };
  status: PostStatus;
  /** Feedback da CAEX (o que falta, motivo da rejeição ou observação da aprovação). */
  caexNote: string | null;
  submittedAt: string;
  /** Quando foi aprovada e entrou no feed. */
  publishedAt: string | null;
}

/** Espelham backend: model.enums.TipoAutorPublicacao e PublicoPublicacao. */
export type TipoAutorPublicacaoDTO = "PROFESSOR" | "ENTIDADE" | "CAEX" | "COORDENADOR";
export type PublicoPublicacaoDTO = "GERAL" | "CURSO_ESPECIFICO";

/** Formato cru de GET /publicacoes/* (DTOPublicacaoResponse). */
export interface PublicacaoDTO {
  id: number;
  titulo: string;
  conteudo: string;
  tipoAutor: TipoAutorPublicacaoDTO;
  publico: PublicoPublicacaoDTO;
  autorId: number;
  autorNome: string;
  entidadeId: number | null;
  entidadeNome: string | null;
  cursoDestinoId: number | null;
  cursoDestinoNome: string | null;
  /** LocalDateTime: "2026-11-28T14:05:00". */
  dataCriacao: string;
  dataAtualizacao: string | null;
}

/** Formato do arquivo data/posts.json (como um futuro DTO do backend). */
export interface PostSeedJSON {
  id: number;
  titulo: string;
  conteudo: string;
  categoria: PostCategory;
  visibilidade: PostVisibility;
  entidadeId: number | null;
  entidadeNome: string | null;
  autorNome: string;
  autorEmail: string;
  status: PostStatus;
  observacaoCaex: string | null;
  /** Há quantas horas foi enviada (o arquivo não guarda datas fixas para os exemplos parecerem recentes). */
  enviadaHaHoras: number;
}
