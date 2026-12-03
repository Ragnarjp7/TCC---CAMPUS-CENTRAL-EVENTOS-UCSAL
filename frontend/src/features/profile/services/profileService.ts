import { apiRequest } from "@/shared/api/client";
import { isMockApi } from "@/shared/api/config";
import type { Page } from "@/shared/api/types";
import { fetchEventById } from "@/features/events/services/eventsService";
import { POSTS } from "@/features/feed/data/mock";
import type { Post } from "@/features/feed/types";
import { toPost } from "@/features/posts/mappers/publicacaoMapper";
import type { PublicacaoDTO } from "@/features/posts/types";
import { ENROLLMENTS, MEMBERS } from "../data/mock";
import type { Enrollment, GroupMember, InscricaoDTO, MembroEntidadeDTO } from "../types";

const delay = (ms: number) => new Promise<void>((resolve) => setTimeout(resolve, ms));

/** Quantas publicações a aba "Posts" do perfil mostra. */
const PROFILE_POSTS_LIMIT = 50;

/** Dados das abas do perfil (API real ou mock). */
export interface ProfileGateway {
  /** Publicações dos grupos do usuário, mais recentes primeiro. */
  groupPosts(groupIds: number[]): Promise<Post[]>;
  /** Membros ativos de todos os grupos do usuário. */
  groupMembers(groupIds: number[]): Promise<GroupMember[]>;
  /** Eventos em que o usuário se inscreveu ou participou. */
  myEnrollments(): Promise<Enrollment[]>;
}

const toGroupMember = (dto: MembroEntidadeDTO): GroupMember => ({
  id: dto.id,
  name: dto.alunoNome,
  email: dto.alunoEmail,
  groupId: dto.entidadeId,
  groupName: dto.entidadeNome,
  roleName: dto.cargoNome,
});

const fromGroups = (groupIds: number[]) => {
  const ids = new Set(groupIds);
  return (groupId: number | null | undefined) => groupId != null && ids.has(groupId);
};

export class ApiProfileGateway implements ProfileGateway {
  /**
   * GET /publicacoes/minhas traz as publicações do usuário e das entidades em que ele é membro ativo;
   * aqui ficam só as das entidades pedidas.
   */
  async groupPosts(groupIds: number[]): Promise<Post[]> {
    const page = await apiRequest<Page<PublicacaoDTO>>("/publicacoes/minhas", {
      params: { page: 0, size: PROFILE_POSTS_LIMIT, sort: "dataCriacao,desc" },
    });
    const inGroups = fromGroups(groupIds);
    return page.content.filter((p) => inGroups(p.entidadeId)).map(toPost);
  }

  /** GET /entidades/{id}/membros de cada grupo. */
  async groupMembers(groupIds: number[]): Promise<GroupMember[]> {
    const lists = await Promise.all(groupIds.map((id) => apiRequest<MembroEntidadeDTO[]>(`/entidades/${id}/membros`)));
    return lists.flat().filter((m) => m.status === "ATIVO").map(toGroupMember);
  }

  /** GET /alunos/me/inscricoes, com os dados de cada evento. */
  async myEnrollments(): Promise<Enrollment[]> {
    const inscricoes = await apiRequest<InscricaoDTO[]>("/alunos/me/inscricoes");
    return Promise.all(
      inscricoes.map(async (i) => ({
        id: i.id,
        // TODO: o DTO ainda não informa presença; quando informar, mapear PARTICIPOU/AUSENTE aqui.
        status: "INSCRITO" as const,
        enrolledAt: i.dataInscricao,
        event: await fetchEventById(i.eventoId),
      })),
    );
  }
}

export class MockProfileGateway implements ProfileGateway {
  async groupPosts(groupIds: number[]): Promise<Post[]> {
    await delay(400);
    const inGroups = fromGroups(groupIds);
    return POSTS.filter((p) => inGroups(p.groupId))
      .sort((a, b) => b.createdAt.localeCompare(a.createdAt))
      .map((p) => ({ ...p }));
  }

  async groupMembers(groupIds: number[]): Promise<GroupMember[]> {
    await delay(400);
    return MEMBERS.filter((m) => groupIds.includes(m.groupId)).map((m) => ({ ...m }));
  }

  async myEnrollments(): Promise<Enrollment[]> {
    await delay(400);
    return Promise.all(ENROLLMENTS.map(async ({ eventId, ...rest }) => ({ ...rest, event: await fetchEventById(eventId) })));
  }
}

const gateway: ProfileGateway = isMockApi ? new MockProfileGateway() : new ApiProfileGateway();

/** Sem grupos não há o que buscar (evita chamadas à API). */
const forGroups =
  <T>(load: (groupIds: number[]) => Promise<T[]>) =>
  (groupIds: number[]): Promise<T[]> =>
    groupIds.length === 0 ? Promise.resolve([]) : load(groupIds);

export const fetchGroupPosts = forGroups((ids) => gateway.groupPosts(ids));
export const fetchGroupMembers = forGroups((ids) => gateway.groupMembers(ids));
export const fetchMyEnrollments = (): Promise<Enrollment[]> => gateway.myEnrollments();
