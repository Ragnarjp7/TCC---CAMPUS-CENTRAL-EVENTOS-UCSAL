import type { ProposalField } from "./proposal";

/** Seções do formulário de proposta, na ordem da tela (usadas para rolar até o primeiro erro). */
export type SectionId = "proponente" | "evento" | "certificacao" | "investimento" | "pecas" | "observacoes" | "lgpd";

export const SECTION_ORDER: SectionId[] = ["proponente", "evento", "certificacao", "investimento", "pecas", "observacoes", "lgpd"];

const FIELD_SECTION: Partial<Record<ProposalField, SectionId>> = {
  certificado: "certificacao",
  cienteCertificado: "certificacao",
  outrosPapeis: "certificacao",
  investimento: "investimento",
  valor: "investimento",
  linkInscricao: "investimento",
  imagem: "pecas",
  linkPecas: "pecas",
  observacoes: "observacoes",
  lgpd: "lgpd",
};

const PROPONENTE_FIELDS: ProposalField[] = [
  "nome", "cpf", "email", "telefone", "lattes", "miniCurriculo", "isEntidade", "entidadeId", "entidade",
  "presidenteNome", "presidenteEmail", "presidenteTelefone", "presidenteCpf",
];

export const sectionOf = (field: ProposalField): SectionId =>
  FIELD_SECTION[field] ?? (PROPONENTE_FIELDS.includes(field) ? "proponente" : "evento");

/** Primeira seção, na ordem da tela, que tem algum dos campos com erro. */
export const firstSectionWithError = (fields: ProposalField[]): SectionId | undefined =>
  SECTION_ORDER.find((section) => fields.some((f) => sectionOf(f) === section));
