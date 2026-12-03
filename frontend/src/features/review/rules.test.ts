/// <reference types="node" />
import { describe, it } from "node:test";
import assert from "node:assert/strict";
import { noteProblem } from "./rules";

describe("feedback da decisão", () => {
  it("aprovar não exige feedback", () => {
    assert.equal(noteProblem("APROVADO", ""), null);
  });

  it("ajustes e rejeição exigem justificativa (espaços não contam)", () => {
    assert.match(noteProblem("AJUSTES_SOLICITADOS", "   ") ?? "", /o que falta ajustar/);
    assert.match(noteProblem("REJEITADO", "") ?? "", /justificativa da rejeição/);
  });

  it("com justificativa, qualquer decisão segue", () => {
    assert.equal(noteProblem("REJEITADO", "Fora do calendário acadêmico"), null);
    assert.equal(noteProblem("AJUSTES_SOLICITADOS", "Falta o link de inscrição"), null);
  });
});
