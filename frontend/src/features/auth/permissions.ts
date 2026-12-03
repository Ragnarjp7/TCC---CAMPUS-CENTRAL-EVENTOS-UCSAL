import type { AuthUser, GroupMembership, Papel, PermissaoCargo, Poder } from "./types";

export type Permission =
  | "post:viewPrivate"
  | "event:enroll"
  | "post:create"
  | "event:create"
  | "event:review"
  | "post:review"
  | "profile:edit";

const hasPapel = (user: AuthUser, ...papeis: Papel[]) => papeis.some((p) => user.papeis.includes(p));

/**
 * Poder de moderação em algum alcance, como o backend calculou (GET /auth/me → poderes).
 * O app não sabe quem é CAEX, ADMIN ou coordenação: só pergunta o poder, como o backend.
 */
export const hasPoder = (user: AuthUser | null, poder: Poder) => user?.poderes.includes(poder) ?? false;

/** Entidades em que o cargo do usuário concede a permissão (ex.: para escolher a entidade ao criar um evento). */
export function groupsWith(user: AuthUser | null, permission: PermissaoCargo): GroupMembership[] {
  return user?.groups.filter((l) => l.permissions.includes(permission)) ?? [];
}

/** Professores, coordenadores, CAEX e ADMIN podem criar eventos sem vínculo com uma entidade (RF27). */
export const isInstitutional = (user: AuthUser | null) =>
  user !== null && hasPapel(user, "PROFESSOR", "COORDENADOR", "CAEX", "ADMIN");

// Três fontes, cada uma com o seu dono no backend:
// - papel global (o que é do perfil: aluno se inscreve, professor cria sem entidade);
// - poder de moderação (security/moderacao, vem pronto no /auth/me);
// - cargo na entidade (permissões do cargo, vêm prontas no /auth/me).
// O backend continua sendo a autoridade; isto só controla o que a interface exibe.
const RULES: Record<Permission, (user: AuthUser) => boolean> = {
  "post:viewPrivate": () => true,
  // SecurityConfig: POST /eventos/*/inscricoes exige ALUNO
  "event:enroll": (user) => hasPapel(user, "ALUNO"),
  // RF27 / EventoService.criar: institucionais ou cargo com CRIAR_EVENTO
  "event:create": (user) => isInstitutional(user) || groupsWith(user, "CRIAR_EVENTO").length > 0,
  // RF29: quem analisa eventos também cadastra já aprovado
  "event:review": (user) => hasPoder(user, "ANALISAR_EVENTOS"),
  // A análise de publicações ainda só existe no app; até o backend ter o fluxo, analisa quem analisa eventos.
  // Quando existir um poder próprio, só esta linha muda.
  "post:review": (user) => hasPoder(user, "ANALISAR_EVENTOS"),
  // RF05 / SecurityConfig: /alunos/me/** exige ALUNO (só estudantes têm perfil editável por enquanto)
  "profile:edit": (user) => hasPapel(user, "ALUNO"),
  "post:create": (user) => isInstitutional(user) || groupsWith(user, "PUBLICAR").length > 0,
};

export function can(user: AuthUser | null, permission: Permission): boolean {
  return user !== null && RULES[permission](user);
}
