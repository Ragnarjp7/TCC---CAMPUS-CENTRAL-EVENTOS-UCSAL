import type { CampusEvent } from "@/features/events/types";

/** Pessoa que tem a mesma "tag" (entidade, empresa júnior, atlética...) que o usuário. */
export interface GroupMember {
  /** Id do vínculo (MembroEntidade). */
  id: number;
  name: string;
  email: string;
  groupId: number;
  groupName: string;
  /** Cargo no grupo; null = membro sem cargo. */
  roleName: string | null;
}

/**
 * INSCRITO: evento ainda vai acontecer.
 * PARTICIPOU: presença registrada.
 * AUSENTE: o evento passou e não houve presença.
 */
export type EnrollmentStatus = "INSCRITO" | "PARTICIPOU" | "AUSENTE";

export interface Enrollment {
  id: number;
  status: EnrollmentStatus;
  /** ISO 8601. */
  enrolledAt: string;
  event: CampusEvent;
}

/** Formato cru de GET /entidades/{entidadeId}/membros (DTOMembroEntidadeResponse). */
export interface MembroEntidadeDTO {
  id: number;
  alunoId: number;
  alunoNome: string;
  alunoEmail: string;
  matricula: string;
  entidadeId: number;
  entidadeNome: string;
  status: "SOLICITADO" | "ATIVO" | "RECUSADO" | "INATIVO";
  cargoId: number | null;
  cargoNome: string | null;
}

/** Situação acadêmica (espelha backend: model/enums/SituacaoAcademica.java). */
export type SituacaoAcademica = "EM_ANDAMENTO" | "CONCLUIDO" | "TRANCADO";

/** Formato cru de GET /alunos/me, PATCH /alunos/me/perfil e POST /alunos/me/foto (DTOAlunoResponse). */
export interface AlunoDTO {
  id: number;
  nome: string;
  email: string;
  matricula: string;
  cursoId: number;
  cursoNome: string;
  situacao: SituacaoAcademica;
  descricao: string | null;
  fotoUrl: string | null;
}

/** Perfil do estudante logado (dados de aluno além do que vem em /auth/me). */
export interface StudentProfile {
  id: number;
  name: string;
  email: string;
  registration: string;
  courseId: number;
  courseName: string;
  academicStatus: SituacaoAcademica;
  /** "Sobre você"; "" = sem descrição. */
  bio: string;
  photoUrl: string | null;
}

/** Corpo de PATCH /alunos/me/perfil (DTOAlunoPerfilRequest): só os campos enviados são alterados. */
export interface ProfileUpdate {
  nome?: string;
  descricao?: string;
}

/** Imagem escolhida na galeria, pronta para enviar. */
export interface PickedPhoto {
  uri: string;
  /** Ex.: image/jpeg. */
  mimeType: string;
  fileName: string;
  /** Bytes; null quando o aparelho não informa. */
  fileSize: number | null;
}

/** Formato cru de GET /alunos/me/inscricoes (DTOInscricaoResponse). */
export interface InscricaoDTO {
  id: number;
  alunoId: number;
  alunoNome: string;
  eventoId: number;
  eventoTitulo: string;
  dataInscricao: string;
}
