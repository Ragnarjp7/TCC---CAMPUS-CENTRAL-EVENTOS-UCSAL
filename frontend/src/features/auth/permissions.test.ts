/// <reference types="node" />
import { describe, it } from "node:test";
import assert from "node:assert/strict";
import { can, groupsWith, hasPoder } from "./permissions";
import type { AuthUser, GroupMembership } from "./types";

const user = (overrides: Partial<AuthUser> = {}): AuthUser => ({
  id: 1,
  name: "Teste",
  email: "teste@ucsal.edu.br",
  papeis: [],
  groups: [],
  courses: [],
  poderes: [],
  ...overrides,
});

const group = (permissions: GroupMembership["permissions"]): GroupMembership => ({
  groupId: 10,
  groupName: "Liga de Tecnologia",
  groupType: "LIGA_ACADEMICA",
  roleId: 1,
  roleName: "Presidente",
  permissions,
});

describe("análise: vem do poder calculado no backend, não do papel", () => {
  it("quem tem ANALISAR_EVENTOS analisa eventos e publicações", () => {
    const analista = user({ poderes: ["ANALISAR_EVENTOS"] });
    assert.equal(can(analista, "event:review"), true);
    assert.equal(can(analista, "post:review"), true);
  });

  it("o papel CAEX sozinho não basta: o app não reimplementa a hierarquia", () => {
    assert.equal(can(user({ papeis: ["CAEX"] }), "event:review"), false);
  });

  it("coordenação modera publicações do curso, mas não analisa eventos", () => {
    const coordenador = user({
      papeis: ["PROFESSOR", "COORDENADOR"],
      poderes: ["GERIR_ALUNOS", "GERIR_ENTIDADES", "TRANSFERIR_LIDERANCA", "MODERAR_PUBLICACOES"],
    });
    assert.equal(can(coordenador, "event:review"), false);
    assert.equal(hasPoder(coordenador, "MODERAR_PUBLICACOES"), true);
  });

  it("visitante não tem poder nenhum", () => {
    assert.equal(hasPoder(null, "ANALISAR_EVENTOS"), false);
    assert.equal(can(null, "event:review"), false);
  });
});

describe("criação: papel institucional ou cargo na entidade (RF27)", () => {
  it("professor cria evento e publicação sem entidade", () => {
    const professor = user({ papeis: ["PROFESSOR"] });
    assert.equal(can(professor, "event:create"), true);
    assert.equal(can(professor, "post:create"), true);
  });

  it("aluno só cria pelo cargo, e cada permissão do cargo vale para uma coisa", () => {
    const comEvento = user({ papeis: ["ALUNO"], groups: [group(["CRIAR_EVENTO"])] });
    assert.equal(can(comEvento, "event:create"), true);
    assert.equal(can(comEvento, "post:create"), false);
    assert.deepEqual(groupsWith(comEvento, "PUBLICAR"), []);
  });

  it("membro sem cargo não cria nada", () => {
    const membro = user({ papeis: ["ALUNO"], groups: [{ ...group([]), roleId: null, roleName: null }] });
    assert.equal(can(membro, "event:create"), false);
    assert.equal(can(membro, "post:create"), false);
  });
});

describe("perfil do aluno", () => {
  it("só aluno se inscreve e edita o perfil", () => {
    assert.equal(can(user({ papeis: ["ALUNO"] }), "event:enroll"), true);
    assert.equal(can(user({ papeis: ["ALUNO"] }), "profile:edit"), true);
    assert.equal(can(user({ papeis: ["PROFESSOR"] }), "event:enroll"), false);
  });
});
