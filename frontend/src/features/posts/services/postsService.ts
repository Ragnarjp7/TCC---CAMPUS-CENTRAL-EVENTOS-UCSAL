/**
 * RF05/RF06 - Publicações com análise da CAEX.
 *
 * Fluxo: autor envia (AGUARDANDO_ANALISE) → CAEX aprova, pede ajustes ou rejeita, sempre com feedback →
 * com ajustes, o autor edita e reenvia → aprovada entra no feed. Cada decisão gera uma notificação ao autor.
 *
 * O backend ainda não tem análise de publicações (POST /publicacoes publica direto), então os dados
 * ficam em memória, carregados de data/posts.json, nos dois modos (mock e API).
 * Quando o backend ganhar o status da publicação, basta trocar o corpo destas funções por apiRequest.
 */
import type { AuthUser } from "@/features/auth/types";
import type { Post, PostCategory } from "@/features/feed/types";
import { pushNotification, REVIEWERS } from "@/features/notifications/localNotifications";
import type { ReviewDecision } from "@/features/events/types";
import { ApiError } from "@/shared/api/errors";
import seed from "../data/posts.json";
import type { PostDraft, PostSeedJSON, PostStatus, PostSubmission } from "../types";

const delay = (ms: number) => new Promise<void>((resolve) => setTimeout(resolve, ms));

const pad = (n: number) => String(n).padStart(2, "0");

/** Data local sem fuso ("2026-11-28T14:05:00"), no mesmo formato das datas de evento. */
const toLocalIso = (d: Date) =>
  `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;

const hoursAgo = (h: number) => toLocalIso(new Date(Date.now() - h * 3_600_000));
const nowIso = () => toLocalIso(new Date());

const fromSeed = (p: PostSeedJSON): PostSubmission => ({
  id: p.id,
  title: p.titulo,
  body: p.conteudo,
  category: p.categoria,
  visibility: p.visibilidade,
  imageUrl: null,
  groupId: p.entidadeId,
  groupName: p.entidadeNome,
  author: { name: p.autorNome, email: p.autorEmail },
  status: p.status,
  caexNote: p.observacaoCaex,
  submittedAt: hoursAgo(p.enviadaHaHoras),
  publishedAt: p.status === "APROVADO" ? hoursAgo(p.enviadaHaHoras) : null,
});

const store = {
  list: (seed as PostSeedJSON[]).map(fromSeed),
  get nextId() {
    return Math.max(0, ...this.list.map((p) => p.id)) + 1;
  },
};

const clone = (p: PostSubmission): PostSubmission => ({ ...p, author: { ...p.author } });

function find(id: number): PostSubmission {
  const found = store.list.find((p) => p.id === id);
  if (!found) throw new ApiError("notFound", 404, "Publicação não encontrada");
  return found;
}

/** Como a publicação aparece no feed (PostCard). */
export const toFeedPost = (p: PostSubmission): Post => ({
  id: p.id,
  author: p.groupName ?? p.author.name,
  category: p.category,
  createdAt: p.publishedAt ?? p.submittedAt,
  title: p.title,
  body: p.body,
  imageUrl: p.imageUrl,
  visibility: p.visibility,
  groupId: p.groupId,
});

/** Prévia de um rascunho no mesmo formato do feed. */
export const draftToFeedPost = (d: PostDraft, user: AuthUser | null): Post => ({
  id: 0,
  author: d.entidadeNome ?? user?.name ?? "Você",
  category: d.categoria ?? "Acadêmico",
  createdAt: nowIso(),
  title: d.titulo.trim(),
  body: d.conteudo.trim(),
  imageUrl: d.imagem,
  visibility: d.visibilidade,
  groupId: d.entidadeId,
});

// ---------- Consultas ----------

export interface FeedPostFilters {
  search: string;
  category: PostCategory | null;
  /** Visitantes não veem as publicações restritas à comunidade. */
  includePrivate: boolean;
}

/** Feed: só as aprovadas, mais recentes primeiro. */
export async function fetchFeedPosts({ search, category, includePrivate }: FeedPostFilters): Promise<Post[]> {
  await delay(250);
  const term = search.toLowerCase();
  return store.list
    .filter((p) => p.status === "APROVADO")
    .filter((p) => includePrivate || p.visibility === "public")
    .filter((p) => category === null || p.category === category)
    .filter((p) => term === "" || `${p.title} ${p.body} ${p.groupName ?? p.author.name}`.toLowerCase().includes(term))
    .sort((a, b) => (b.publishedAt ?? "").localeCompare(a.publishedAt ?? ""))
    .map(toFeedPost);
}

export async function fetchMyPosts(user: AuthUser): Promise<PostSubmission[]> {
  await delay(250);
  return store.list
    .filter((p) => p.author.email.toLowerCase() === user.email.toLowerCase())
    .sort((a, b) => b.submittedAt.localeCompare(a.submittedAt))
    .map(clone);
}

/** Fila da CAEX: os enviados há mais tempo primeiro. */
export async function fetchPostQueue(status: PostStatus): Promise<PostSubmission[]> {
  await delay(250);
  return store.list
    .filter((p) => p.status === status)
    .sort((a, b) => a.submittedAt.localeCompare(b.submittedAt))
    .map(clone);
}

export async function fetchPost(id: number): Promise<PostSubmission> {
  await delay(150);
  return clone(find(id));
}

// ---------- Envio e análise ----------

export interface SubmitPostOptions {
  /** CAEX e administração publicam direto, sem passar pela própria análise. */
  autoApprove: boolean;
}

export async function createPost(draft: PostDraft, author: AuthUser, { autoApprove }: SubmitPostOptions): Promise<PostSubmission> {
  await delay(500);
  const now = nowIso();
  const created: PostSubmission = {
    id: store.nextId,
    title: draft.titulo.trim(),
    body: draft.conteudo.trim(),
    category: draft.categoria as PostCategory,
    visibility: draft.visibilidade,
    imageUrl: draft.imagem,
    groupId: draft.entidadeId,
    groupName: draft.entidadeNome,
    author: { name: author.name, email: author.email },
    status: autoApprove ? "APROVADO" : "AGUARDANDO_ANALISE",
    caexNote: null,
    submittedAt: now,
    publishedAt: autoApprove ? now : null,
  };
  store.list.push(created);
  if (!autoApprove) notifyReviewers(created, false);
  return clone(created);
}

/** Reenvio após a CAEX pedir ajustes: volta para a fila. */
export async function resubmitPost(id: number, draft: PostDraft): Promise<PostSubmission> {
  await delay(500);
  const current = find(id);
  if (current.status !== "AJUSTES_SOLICITADOS") {
    throw new ApiError("client", 409, "Somente publicações com ajustes solicitados pela CAEX podem ser editadas");
  }
  Object.assign(current, {
    title: draft.titulo.trim(),
    body: draft.conteudo.trim(),
    category: draft.categoria as PostCategory,
    visibility: draft.visibilidade,
    imageUrl: draft.imagem,
    status: "AGUARDANDO_ANALISE",
    submittedAt: nowIso(),
  } satisfies Partial<PostSubmission>);
  notifyReviewers(current, true);
  return clone(current);
}

/** Decisão da CAEX, com feedback obrigatório. Aprovada entra no feed; nos outros casos o autor é avisado do que falta. */
export async function decidePost(id: number, decision: ReviewDecision, note: string): Promise<void> {
  await delay(400);
  const current = find(id);
  if (current.status !== "AGUARDANDO_ANALISE") {
    throw new ApiError("client", 409, "Esta publicação já foi analisada");
  }
  const feedback = note.trim();
  if (!feedback) throw new ApiError("client", 400, "O feedback é obrigatório para registrar a decisão da CAEX");

  current.status = decision;
  current.caexNote = feedback;
  if (decision === "APROVADO") current.publishedAt = nowIso();

  const message: Record<ReviewDecision, string> = {
    APROVADO: `Sua publicação "${current.title}" foi aprovada pela CAEX e já está no feed.`,
    AJUSTES_SOLICITADOS: `A CAEX pediu ajustes na publicação "${current.title}".`,
    REJEITADO: `Sua publicação "${current.title}" não foi aprovada pela CAEX.`,
  };
  pushNotification({
    destinatarioEmail: current.author.email,
    tipo: "PUBLICACAO",
    publicacaoId: current.id,
    mensagem: message[decision],
    descricao: `Feedback da CAEX: ${feedback}`,
  });
}

function notifyReviewers(p: PostSubmission, resubmitted: boolean) {
  pushNotification({
    destinatarioPapeis: REVIEWERS,
    tipo: "PUBLICACAO",
    publicacaoId: p.id,
    mensagem: resubmitted
      ? `Publicação reenviada com ajustes: "${p.title}".`
      : `Nova publicação aguardando análise: "${p.title}".`,
    descricao: `Enviada por ${p.groupName ?? p.author.name}.`,
  });
}
