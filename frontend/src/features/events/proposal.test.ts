/// <reference types="node" />
import { describe, it } from "node:test";
import assert from "node:assert/strict";
import { emptyProposal, maskCpf, maskDate, maskPhone, maskTime, validateProposal } from "./proposal";
import type { EventProposal } from "./proposal";
import { firstSectionWithError, sectionOf } from "./proposalSections";

const NOW = new Date(2026, 11, 3, 12, 0);

/** Proposta completa e válida; cada teste muda só o que interessa. */
const valid = (changes: Partial<EventProposal> = {}): EventProposal =>
  emptyProposal({
    nome: "Maria Souza",
    cpf: "529.982.247-25",
    email: "maria@ucsal.edu.br",
    telefone: "(71) 99999-0000",
    lattes: "http://lattes.cnpq.br/123",
    miniCurriculo: "Professora de Engenharia de Software",
    isEntidade: "nao",
    titulo: "Semana de Tecnologia",
    categoriaId: 1,
    caracterizacao: "Evento de extensão",
    area: "Tecnologia e Produção",
    abrangencia: "Local",
    tipoExtensao: "Iniciação",
    apresentacao: "Palestras e oficinas",
    publicarSite: "sim",
    objetivoGeral: "Aproximar alunos do mercado",
    objetivosEspecificos: "Oficinas práticas",
    publicoAlvo: "Estudantes",
    local: "Online",
    espaco: "Sala de Aula",
    vagas: "Até 50 participantes",
    recursos: ["Projetor"],
    inicio: "10/12/2027",
    horaInicio: "19:00",
    termino: "10/12/2027",
    horaTermino: "22:00",
    diasHorarios: "10/12 das 19h às 22h",
    programacao: "Abertura e palestras",
    certificado: "sim",
    cienteCertificado: true,
    investimento: "Gratuito",
    linkInscricao: "https://forms.gle/abc",
    lgpd: true,
    ...changes,
  });

describe("máscaras do formulário", () => {
  it("formatam enquanto o usuário digita, ignorando o que não é dígito", () => {
    assert.equal(maskCpf("52998224725"), "529.982.247-25");
    assert.equal(maskCpf("529.98"), "529.98");
    assert.equal(maskPhone("71999990000"), "(71) 99999-0000");
    assert.equal(maskPhone("7133330000"), "(71) 3333-0000");
    assert.equal(maskDate("10122027"), "10/12/2027");
    assert.equal(maskTime("1930"), "19:30");
  });
});

describe("validateProposal (RF27)", () => {
  it("proposta completa não tem erros", () => {
    assert.deepEqual(validateProposal(valid(), { requiresGroup: false, now: NOW }), {});
  });

  it("estudante precisa escolher a entidade; professor não", () => {
    const semEntidade = valid({ isEntidade: "sim", entidade: "Liga", entidadeId: null });
    assert.ok(validateProposal(semEntidade, { requiresGroup: true, now: NOW }).entidadeId);
    assert.equal(validateProposal(semEntidade, { requiresGroup: false, now: NOW }).entidadeId, undefined);
  });

  it("recusa CPF com dígito verificador errado", () => {
    assert.equal(validateProposal(valid({ cpf: "529.982.247-24" }), { requiresGroup: false, now: NOW }).cpf, "CPF inválido");
  });

  it("início no passado e término antes do início", () => {
    const passado = validateProposal(valid({ inicio: "01/12/2026", termino: "01/12/2026" }), { requiresGroup: false, now: NOW });
    assert.equal(passado.inicio, "O início precisa ser uma data futura");
    const invertido = validateProposal(valid({ horaTermino: "18:00" }), { requiresGroup: false, now: NOW });
    assert.equal(invertido.horaTermino, "O término precisa ser depois do início");
  });

  it("evento pago exige valor", () => {
    assert.ok(validateProposal(valid({ investimento: "Pago", valor: "" }), { requiresGroup: false, now: NOW }).valor);
  });
});

describe("rolagem até o primeiro erro", () => {
  it("cada campo pertence à sua seção", () => {
    assert.equal(sectionOf("cpf"), "proponente");
    assert.equal(sectionOf("titulo"), "evento");
    assert.equal(sectionOf("valor"), "investimento");
    assert.equal(sectionOf("lgpd"), "lgpd");
  });

  it("vai para a seção que aparece primeiro na tela, não para o primeiro campo da lista", () => {
    assert.equal(firstSectionWithError(["lgpd", "titulo", "valor"]), "evento");
    assert.equal(firstSectionWithError([]), undefined);
  });
});
