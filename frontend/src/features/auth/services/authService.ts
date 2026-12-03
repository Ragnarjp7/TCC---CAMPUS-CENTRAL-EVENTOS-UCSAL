import { apiRequest } from "@/shared/api/client";
import { isMockApi } from "@/shared/api/config";
import { ApiError } from "@/shared/api/errors";
import { tokenStorage } from "@/shared/storage/tokenStorage";
import { delay } from "@/shared/api/mock";
import type { AuthUser, GroupMembership, LoginResponse, LoginResponseDTO, MeResponseDTO, Poder } from "../types";

export function toAuthUser(dto: MeResponseDTO): AuthUser {
  return {
    id: dto.id,
    name: dto.nome,
    email: dto.email,
    papeis: dto.papeis ?? [],
    groups: (dto.entidades ?? []).map((l) => ({
      groupId: l.entidadeId,
      groupName: l.entidadeNome,
      groupType: l.entidadeTipo ?? "OUTRA",
      roleId: l.cargoId,
      roleName: l.cargoNome,
      permissions: l.permissoes ?? [],
    })),
    courses: (dto.cursos ?? []).map((c) => ({ courseId: c.cursoId, courseName: c.cursoNome, link: c.vinculo })),
    poderes: dto.poderes ?? [],
  };
}

// --- Modo mock: o usuário digitado escolhe o perfil (espelha a carga inicial do backend) ---

const MOCK_TOKEN_PREFIX = "mock-jwt.";
const MOCK_GROUP = { groupId: 1, groupName: "Liga Acadêmica de Tecnologia", groupType: "LIGA_ACADEMICA" as const };
const ALL_PERMISSIONS: GroupMembership["permissions"] = [
  "CRIAR_EVENTO",
  "EDITAR_EVENTO",
  "VER_INSCRITOS",
  "REGISTRAR_PRESENCA",
  "EMITIR_CERTIFICADO",
  "PUBLICAR",
  "GERENCIAR_MEMBROS",
  "GERENCIAR_CARGOS",
];

const MOCK_COURSE = { courseId: 1, courseName: "Engenharia de Software" };
const AS_STUDENT = [{ ...MOCK_COURSE, link: "ALUNO" as const }];

// Poderes como o backend calcula para cada perfil (filhas de Moderacao): o app só os lê
const INSTITUTIONAL: Poder[] = [
  "GERIR_ALUNOS",
  "GERIR_ENTIDADES",
  "TRANSFERIR_LIDERANCA",
  "MODERAR_PUBLICACOES",
  "ANALISAR_EVENTOS",
  "SOLICITAR_AJUSTES_ENTIDADE",
  "GERIR_CATEGORIAS",
];
const COORDINATION: Poder[] = ["GERIR_ALUNOS", "GERIR_ENTIDADES", "TRANSFERIR_LIDERANCA", "MODERAR_PUBLICACOES"];

type MockProfile = Pick<AuthUser, "papeis" | "groups" | "courses" | "poderes">;

const MOCK_PROFILES: Record<string, MockProfile> = {
  admin: { papeis: ["ADMIN"], groups: [], courses: [], poderes: INSTITUTIONAL },
  caex: { papeis: ["CAEX"], groups: [], courses: [], poderes: INSTITUTIONAL },
  estagio: { papeis: ["CEPRO"], groups: [], courses: [], poderes: [] },
  professor: { papeis: ["PROFESSOR"], groups: [], courses: [], poderes: [] },
  coordenador: {
    papeis: ["PROFESSOR", "COORDENADOR"],
    groups: [],
    courses: [{ ...MOCK_COURSE, link: "COORDENADOR" }],
    poderes: COORDINATION,
  },
  presidente: {
    papeis: ["ALUNO"],
    groups: [{ ...MOCK_GROUP, roleId: 1, roleName: "Presidente", permissions: ALL_PERMISSIONS }],
    courses: AS_STUDENT,
    poderes: ["TRANSFERIR_LIDERANCA"],
  },
  membro: {
    papeis: ["ALUNO"],
    groups: [{ ...MOCK_GROUP, roleId: null, roleName: null, permissions: [] }],
    courses: AS_STUDENT,
    poderes: [],
  },
};

const DEFAULT_MOCK_PROFILE: MockProfile = { papeis: ["ALUNO"], groups: [], courses: AS_STUDENT, poderes: [] };

const mockUser = (username: string): AuthUser => ({
  id: 1,
  name: username,
  email: `${username.toLowerCase()}@ucsal.edu.br`,
  ...(MOCK_PROFILES[username.toLowerCase()] ?? DEFAULT_MOCK_PROFILE),
});

export async function login(email: string, password: string): Promise<LoginResponse> {
  if (isMockApi) {
    await delay(600);
    if (!email.trim() || !password) throw new ApiError("client", 400, "Informe usuário e senha.");
    const name = email.trim();
    return { token: `${MOCK_TOKEN_PREFIX}${name}`, user: mockUser(name) };
  }

  try {
    const res = await apiRequest<LoginResponseDTO>("/auth/login", {
      method: "POST",
      body: { email: email.trim(), senha: password },
      skipUnauthorizedHandler: true,
    });
    return { token: res.token, user: toAuthUser(res.usuario) };
  } catch (error) {
    if (error instanceof ApiError && error.kind === "unauthorized") {
      throw new ApiError("unauthorized", 401, "E-mail ou senha inválidos.");
    }
    throw error;
  }
}

export async function fetchCurrentUser(): Promise<AuthUser> {
  if (isMockApi) {
    await delay(200);
    const token = await tokenStorage.get();
    if (!token?.startsWith(MOCK_TOKEN_PREFIX)) throw new ApiError("unauthorized", 401);
    return mockUser(token.slice(MOCK_TOKEN_PREFIX.length));
  }
  return toAuthUser(await apiRequest<MeResponseDTO>("/auth/me"));
}

/** PATCH /auth/senha. Senha atual errada volta 400 com a mensagem do backend (não encerra a sessão). */
export async function changePassword(current: string, next: string): Promise<void> {
  if (isMockApi) {
    await delay(600);
    if (current === next) throw new ApiError("client", 400, "A nova senha precisa ser diferente da atual");
    return;
  }
  await apiRequest<void>("/auth/senha", { method: "PATCH", body: { senhaAtual: current, novaSenha: next } });
}
