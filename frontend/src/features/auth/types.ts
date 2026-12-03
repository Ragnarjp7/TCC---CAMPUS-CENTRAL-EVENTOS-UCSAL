/** Papéis globais do usuário (espelha backend: model/enums/Papel.java). */
export type Papel = "ALUNO" | "PROFESSOR" | "COORDENADOR" | "ADMIN" | "CAEX" | "CEPRO";

/** Permissões de cargo dentro de uma entidade (espelha backend: model/enums/Permissao.java). */
export type PermissaoCargo =
  | "CRIAR_EVENTO"
  | "EDITAR_EVENTO"
  | "VER_INSCRITOS"
  | "REGISTRAR_PRESENCA"
  | "EMITIR_CERTIFICADO"
  | "PUBLICAR"
  | "GERENCIAR_MEMBROS"
  | "GERENCIAR_CARGOS";

/** Vínculo ativo do usuário com uma entidade. Sem cargo = membro padrão. */
export interface GroupMembership {
  groupId: number;
  groupName: string;
  roleId: number | null;
  roleName: string | null;
  permissions: PermissaoCargo[];
}

/** Como o usuário se relaciona com o curso (espelha backend: DTOCursoTag.Vinculo). */
export type CourseLink = "ALUNO" | "COORDENADOR";

/** Tag de curso do usuário: onde estuda ou o que coordena. */
export interface CourseTag {
  courseId: number;
  courseName: string;
  link: CourseLink;
}

export interface AuthUser {
  id: number;
  name: string;
  email: string;
  papeis: Papel[];
  /** Entidades estudantis (ligas, atléticas, EJs...) em que é membro ativo. */
  groups: GroupMembership[];
  courses: CourseTag[];
}

export interface LoginResponse {
  token: string;
  user: AuthUser;
}

/** Formato cru de GET /auth/me (DTOMeResponse). */
export interface MeResponseDTO {
  id: number;
  nome: string;
  email: string;
  papeis: Papel[];
  entidades?: {
    entidadeId: number;
    entidadeNome: string;
    cargoId: number | null;
    cargoNome: string | null;
    permissoes: PermissaoCargo[];
  }[];
  cursos?: { cursoId: number; cursoNome: string; vinculo: CourseLink }[];
}

/** Formato cru de POST /auth/login (DTOLoginResponse). */
export interface LoginResponseDTO {
  token: string;
  tipo: string;
  expiraEmMinutos: number;
  usuario: MeResponseDTO;
}
