import type { AuthUser, GroupMembership, Papel, PermissaoCargo } from "./types";

export type Permission =
  | "post:viewPrivate"
  | "event:enroll"
  | "post:create"
  | "event:create"
  | "event:review"
  | "profile:edit";

const hasPapel = (user: AuthUser, ...papeis: Papel[]) => papeis.some((p) => user.papeis.includes(p));

/** Entidades em que o cargo do usuário concede a permissão (ex.: para escolher a entidade ao criar um evento). */
export function groupsWith(user: AuthUser | null, permission: PermissaoCargo): GroupMembership[] {
  return user?.groups.filter((l) => l.permissions.includes(permission)) ?? [];
}

/** CAEX e ADMIN: eventos que eles cadastram já nascem aprovados (EventoService.criar). */
export const isInstitutionalManager = (user: AuthUser | null) => user !== null && hasPapel(user, "CAEX", "ADMIN");

/** Professores, coordenadores, CAEX e ADMIN podem criar eventos sem vínculo com uma entidade (RF27). */
export const isInstitutional = (user: AuthUser | null) =>
  user !== null && hasPapel(user, "PROFESSOR", "COORDENADOR", "CAEX", "ADMIN");

// Regras espelham o backend: o papel global define o básico e o cargo na entidade libera ações da entidade.
// O backend continua sendo a autoridade; isto só controla o que a interface exibe.
const RULES: Record<Permission, (user: AuthUser) => boolean> = {
  "post:viewPrivate": () => true,
  // SecurityConfig: POST /eventos/*/inscricoes exige ALUNO
  "event:enroll": (user) => hasPapel(user, "ALUNO"),
  // RF27 / EventoService.criar: professor, coordenador, CAEX, ADMIN ou presidência de entidade (cargo com CRIAR_EVENTO)
  "event:create": (user) => isInstitutional(user) || groupsWith(user, "CRIAR_EVENTO").length > 0,
  // RF29 / SecurityConfig: GET /eventos/analise e PUT /eventos/*/status exigem CAEX ou ADMIN
  "event:review": (user) => hasPapel(user, "CAEX", "ADMIN"),
  // RF05 / SecurityConfig: /alunos/me/** exige ALUNO (só estudantes têm perfil editável por enquanto)
  "profile:edit": (user) => hasPapel(user, "ALUNO"),
  "post:create": (user) =>
    hasPapel(user, "ADMIN", "CAEX", "PROFESSOR", "COORDENADOR") || groupsWith(user, "PUBLICAR").length > 0,
};

export function can(user: AuthUser | null, permission: Permission): boolean {
  return user !== null && RULES[permission](user);
}
