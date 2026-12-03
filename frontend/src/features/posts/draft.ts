import type { PostDraft, PostDraftErrors, PostSubmission } from "./types";

export const POST_TITULO_MAX = 120;
export const POST_CONTEUDO_MIN = 20;
export const POST_CONTEUDO_MAX = 2000;

export const emptyPostDraft = (prefill: Partial<PostDraft> = {}): PostDraft => ({
  titulo: "",
  conteudo: "",
  categoria: null,
  visibilidade: "public",
  imagem: null,
  entidadeId: null,
  entidadeNome: null,
  ...prefill,
});

export const draftFromPost = (p: PostSubmission): PostDraft => ({
  titulo: p.title,
  conteudo: p.body,
  categoria: p.category,
  visibilidade: p.visibility,
  imagem: p.imageUrl,
  entidadeId: p.groupId,
  entidadeNome: p.groupName,
});

export function validatePostDraft(d: PostDraft, { requiresGroup }: { requiresGroup: boolean }): PostDraftErrors {
  const errors: PostDraftErrors = {};
  if (!d.titulo.trim()) errors.titulo = "Informe o título.";
  const body = d.conteudo.trim();
  if (!body) errors.conteudo = "Escreva o texto da publicação.";
  else if (body.length < POST_CONTEUDO_MIN) errors.conteudo = `Escreva pelo menos ${POST_CONTEUDO_MIN} caracteres.`;
  if (!d.categoria) errors.categoria = "Escolha uma categoria.";
  if (requiresGroup && d.entidadeId == null) errors.entidadeId = "Escolha a entidade que está publicando.";
  return errors;
}

export const VISIBILIDADE_LABEL = {
  public: "Todos, inclusive visitantes",
  private: "Só a comunidade logada",
} as const;
