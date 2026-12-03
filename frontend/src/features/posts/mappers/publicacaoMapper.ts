/**
 * Converte DTOPublicacaoResponse no Post exibido pelo PostCard.
 * O backend não tem categoria nem "só para logados": ambas são derivadas por tabela.
 */
import type { Post, PostCategory, PostVisibility } from "@/features/feed/types";
import type { PublicacaoDTO, PublicoPublicacaoDTO, TipoAutorPublicacaoDTO } from "../types";

/** Categoria do feed de acordo com quem publicou. */
const CATEGORY_BY_AUTHOR: Record<TipoAutorPublicacaoDTO, PostCategory> = {
  ENTIDADE: "Entidades",
  CAEX: "Extensão",
  PROFESSOR: "Acadêmico",
  COORDENADOR: "Acadêmico",
};

/** Publicação de curso específico não é para visitantes. */
const VISIBILITY_BY_AUDIENCE: Record<PublicoPublicacaoDTO, PostVisibility> = {
  GERAL: "public",
  CURSO_ESPECIFICO: "private",
};

export const toPost = (dto: PublicacaoDTO): Post => ({
  id: dto.id,
  author: dto.entidadeNome ?? dto.autorNome,
  category: CATEGORY_BY_AUTHOR[dto.tipoAutor],
  // sem frações de segundo, no mesmo formato das demais datas do app
  createdAt: dto.dataCriacao.slice(0, 19),
  title: dto.titulo,
  body: dto.conteudo,
  imageUrl: null,
  visibility: VISIBILITY_BY_AUDIENCE[dto.publico],
  groupId: dto.entidadeId,
});
