/// <reference types="node" />
import { describe, it } from "node:test";
import assert from "node:assert/strict";
import { getRoleLabel } from "./roles";
import type { AuthUser, GroupMembership } from "./types";

const user = (overrides: Partial<AuthUser>): AuthUser => ({
  id: 1,
  name: "Teste",
  email: "teste@ucsal.edu.br",
  papeis: ["ALUNO"],
  groups: [],
  courses: [],
  poderes: [],
  ...overrides,
});

const membership = (groupName: string, roleName: string | null): GroupMembership => ({
  groupId: groupName.length,
  groupName,
  groupType: "OUTRA",
  roleId: roleName ? 1 : null,
  roleName,
  permissions: [],
});

describe("getRoleLabel", () => {
  it("papel institucional tem prioridade, do mais amplo ao mais restrito", () => {
    assert.equal(getRoleLabel(user({ papeis: ["PROFESSOR", "COORDENADOR"] })), "Coordenador(a)");
    assert.equal(getRoleLabel(user({ papeis: ["CAEX", "ADMIN"] })), "Administrador(a)");
  });

  it("estudante com cargo mostra o cargo e a entidade, e quantas outras tem", () => {
    const label = getRoleLabel(
      user({ groups: [membership("Atlética de Direito", "Presidente"), membership("Liga de Tecnologia", "Diretor")] }),
    );
    assert.equal(label, "Presidente · Atlética de Direito +1");
  });

  it("estudante sem cargo é membro; sem entidade, estudante", () => {
    assert.equal(getRoleLabel(user({ groups: [membership("Empresa Júnior", null)] })), "Membro · Empresa Júnior");
    assert.equal(getRoleLabel(user({})), "Estudante");
  });
});
