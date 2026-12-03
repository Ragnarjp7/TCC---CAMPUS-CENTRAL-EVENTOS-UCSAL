import { Platform } from "react-native";
import { apiRequest } from "@/shared/api/client";
import { isMockApi } from "@/shared/api/config";
import type { AuthUser } from "@/features/auth/types";
import type { AlunoDTO, PickedPhoto, ProfileUpdate, StudentProfile } from "../types";

const delay = (ms: number) => new Promise<void>((resolve) => setTimeout(resolve, ms));

export const toStudentProfile = (dto: AlunoDTO): StudentProfile => ({
  id: dto.id,
  name: dto.nome,
  email: dto.email,
  registration: dto.matricula,
  courseId: dto.cursoId,
  courseName: dto.cursoNome,
  academicStatus: dto.situacao,
  bio: dto.descricao ?? "",
  photoUrl: dto.fotoUrl,
});

/** Perfil de aluno do usuário logado (RF05). Só existe para quem tem o papel ALUNO. */
export interface StudentProfileGateway {
  me(user: AuthUser): Promise<StudentProfile>;
  update(user: AuthUser, body: ProfileUpdate): Promise<StudentProfile>;
  uploadPhoto(user: AuthUser, photo: PickedPhoto): Promise<StudentProfile>;
}

/** Campo "arquivo" de POST /alunos/me/foto. No web o fetch precisa do Blob; no app, de { uri, name, type }. */
async function photoFormData(photo: PickedPhoto): Promise<FormData> {
  const form = new FormData();
  if (Platform.OS === "web") {
    const blob = await (await fetch(photo.uri)).blob();
    form.append("arquivo", new File([blob], photo.fileName, { type: photo.mimeType }));
  } else {
    // React Native lê o arquivo a partir da uri na hora do envio
    form.append("arquivo", { uri: photo.uri, name: photo.fileName, type: photo.mimeType } as unknown as Blob);
  }
  return form;
}

export class ApiStudentProfileGateway implements StudentProfileGateway {
  /** GET /alunos/me */
  async me(): Promise<StudentProfile> {
    return toStudentProfile(await apiRequest<AlunoDTO>("/alunos/me"));
  }

  /** PATCH /alunos/me/perfil */
  async update(_user: AuthUser, body: ProfileUpdate): Promise<StudentProfile> {
    return toStudentProfile(await apiRequest<AlunoDTO>("/alunos/me/perfil", { method: "PATCH", body }));
  }

  /** POST /alunos/me/foto (multipart, campo "arquivo"); o backend guarda no Cloudinary e devolve a URL. */
  async uploadPhoto(_user: AuthUser, photo: PickedPhoto): Promise<StudentProfile> {
    const body = await photoFormData(photo);
    return toStudentProfile(await apiRequest<AlunoDTO>("/alunos/me/foto", { method: "POST", body }));
  }
}

/** Perfil em memória, criado a partir do usuário do login mock. */
export class MockStudentProfileGateway implements StudentProfileGateway {
  private profiles = new Map<number, StudentProfile>();

  private current(user: AuthUser): StudentProfile {
    const existing = this.profiles.get(user.id);
    if (existing && existing.email === user.email) return existing;
    const created: StudentProfile = {
      id: user.id,
      name: user.name,
      email: user.email,
      registration: "2026001",
      courseId: 1,
      courseName: "Engenharia de Software",
      academicStatus: "EM_ANDAMENTO",
      bio: "",
      photoUrl: null,
    };
    this.profiles.set(user.id, created);
    return created;
  }

  private save(user: AuthUser, changes: Partial<StudentProfile>): StudentProfile {
    const next = { ...this.current(user), ...changes };
    this.profiles.set(user.id, next);
    return { ...next };
  }

  async me(user: AuthUser): Promise<StudentProfile> {
    await delay(300);
    return { ...this.current(user) };
  }

  async update(user: AuthUser, body: ProfileUpdate): Promise<StudentProfile> {
    await delay(500);
    return this.save(user, {
      ...(body.nome !== undefined && { name: body.nome.trim() }),
      ...(body.descricao !== undefined && { bio: body.descricao.trim() }),
    });
  }

  async uploadPhoto(user: AuthUser, photo: PickedPhoto): Promise<StudentProfile> {
    await delay(800);
    return this.save(user, { photoUrl: photo.uri });
  }
}

const gateway: StudentProfileGateway = isMockApi ? new MockStudentProfileGateway() : new ApiStudentProfileGateway();

export const fetchMyStudentProfile = (user: AuthUser) => gateway.me(user);
export const updateMyProfile = (user: AuthUser, body: ProfileUpdate) => gateway.update(user, body);
export const uploadMyPhoto = (user: AuthUser, photo: PickedPhoto) => gateway.uploadPhoto(user, photo);
