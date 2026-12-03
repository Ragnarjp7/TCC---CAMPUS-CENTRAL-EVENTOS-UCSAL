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

/**
 * Poderes de moderação (espelha backend: security/moderacao/Poder.java).
 * Quem tem cada um, e até onde, é decidido só no backend (filhas de Moderacao).
 */
export type Poder =
  | "GERIR_ALUNOS"
  | "GERIR_ENTIDADES"
  | "TRANSFERIR_LIDERANCA"
  | "MODERAR_PUBLICACOES"
  | "ANALISAR_EVENTOS"
  | "SOLICITAR_AJUSTES_ENTIDADE"
  | "GERIR_CATEGORIAS";

/** Tipos de entidade estudantil (espelha backend: model/enums/TipoEntidade.java). */
export type GroupType = "LIGA_ACADEMICA" | "ATLETICA" | "EMPRESA_JUNIOR" | "CENTRO_ACADEMICO" | "OUTRA";

/** Vínculo ativo do usuário com uma entidade. Sem cargo = membro padrão. */
export interface GroupMembership {
  groupId: number;
  groupName: string;
  groupType: GroupType;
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
  /** Poderes de moderação que exerce em algum alcance. */
  poderes: Poder[];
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
    entidadeTipo: GroupType;
    cargoId: number | null;
    cargoNome: string | null;
    permissoes: PermissaoCargo[];
  }[];
  cursos?: { cursoId: number; cursoNome: string; vinculo: CourseLink }[];
  poderes?: Poder[];
}

/** Formato cru de POST /auth/login (DTOLoginResponse). */
export interface LoginResponseDTO {
  token: string;
  tipo: string;
  expiraEmMinutos: number;
  usuario: MeResponseDTO;
}
