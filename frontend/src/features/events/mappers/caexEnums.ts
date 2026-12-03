/**
 * Correspondência entre as opções do formulário CAEX (rótulos exibidos no app)
 * e os enums do backend (Evento.*), mais o que cada enum implica no evento.
 *
 * Cada tabela é um `Record` completo: o TypeScript acusa se uma opção ou enum ficar sem par,
 * e o código que consome não precisa de cadeias de if/switch (basta consultar a tabela).
 */
import type {
  ABRANGENCIAS,
  AREAS_TEMATICAS,
  ESPACOS,
  INVESTIMENTOS,
  LOCAIS,
  RECURSOS,
  TIPOS_EXTENSAO,
  VAGAS,
} from "../proposal";
import type {
  AbrangenciaDTO,
  AreaTematicaDTO,
  EspacoRealizacaoDTO,
  FaixaVagasDTO,
  RecursoAudiovisualDTO,
  TipoExtensaoDTO,
  TipoInvestimentoDTO,
  TipoLocalDTO,
} from "../types";

type Label<T extends readonly string[]> = T[number];

/** Tabela "rótulo do formulário → enum do backend". */
export class EnumTable<L extends string, E extends string> {
  constructor(private readonly entries: Record<L, E>) {}

  /** Enum correspondente ao rótulo; null se nada foi escolhido ou o rótulo não é conhecido. */
  of(label: string | null): E | null {
    return (this.entries as Partial<Record<string, E>>)[label ?? ""] ?? null;
  }

  /** Converte vários rótulos, descartando os desconhecidos. */
  allOf(labels: readonly string[]): E[] {
    return labels.map((l) => this.of(l)).filter((e): e is E => e !== null);
  }
}

export const AREA_TEMATICA = new EnumTable<Label<typeof AREAS_TEMATICAS>, AreaTematicaDTO>({
  "Comunicação, Cultura": "COMUNICACAO_CULTURA",
  Educação: "EDUCACAO",
  "Direitos Humanos e Justiça": "DIREITOS_HUMANOS_JUSTICA",
  "Meio Ambiente": "MEIO_AMBIENTE",
  Saúde: "SAUDE",
  "Tecnologia e Produção": "TECNOLOGIA_PRODUCAO",
});

export const ABRANGENCIA = new EnumTable<Label<typeof ABRANGENCIAS>, AbrangenciaDTO>({
  Local: "LOCAL",
  Regional: "REGIONAL",
  Nacional: "NACIONAL",
  Internacional: "INTERNACIONAL",
});

export const TIPO_EXTENSAO = new EnumTable<Label<typeof TIPOS_EXTENSAO>, TipoExtensaoDTO>({
  Iniciação: "INICIACAO",
  Atualização: "ATUALIZACAO",
  "Formação, treinamento e qualificação profissional": "FORMACAO_TREINAMENTO_QUALIFICACAO",
  "Aperfeiçoamento (mín. 180h, para graduados)": "APERFEICOAMENTO",
});

export const TIPO_LOCAL = new EnumTable<Label<typeof LOCAIS>, TipoLocalDTO>({
  "Campus da UCSAL - Pituaçu": "CAMPUS_PITUACU",
  Online: "ONLINE",
  Outro: "OUTRO",
});

export const ESPACO_REALIZACAO = new EnumTable<Label<typeof ESPACOS>, EspacoRealizacaoDTO>({
  "Sala de Aula": "SALA_AULA",
  "Laboratório (especificar)": "LABORATORIO",
  "Auditório (mín. 80 pessoas)": "AUDITORIO",
  Outro: "OUTRO",
});

export const FAIXA_VAGAS = new EnumTable<Label<typeof VAGAS>, FaixaVagasDTO>({
  "Até 15 participantes": "ATE_15",
  "Até 30 participantes": "ATE_30",
  "Até 50 participantes": "ATE_50",
  "Até 80 participantes": "ATE_80",
  "Até 160 participantes": "ATE_160",
  "Acima de 180 participantes": "ACIMA_DE_180",
});

export const RECURSO_AUDIOVISUAL = new EnumTable<Label<typeof RECURSOS>, RecursoAudiovisualDTO>({
  Projetor: "PROJETOR",
  Computador: "COMPUTADOR",
  "Caixa de Som": "CAIXA_DE_SOM",
  Microfone: "MICROFONE",
  Outro: "OUTRO",
});

export const TIPO_INVESTIMENTO = new EnumTable<Label<typeof INVESTIMENTOS>, TipoInvestimentoDTO>({
  Gratuito: "GRATUITO",
  Pago: "PAGO",
});

// ---------- O que cada enum implica no evento ----------

/** Valor de `modalidade` (o backend compara sem diferenciar maiúsculas). */
export const MODALIDADE: Record<TipoLocalDTO, string> = {
  CAMPUS_PITUACU: "presencial",
  OUTRO: "presencial",
  ONLINE: "online",
};

/** Limite de inscrições de cada faixa (espelha Evento.FaixaVagas.getLimite); null = sem limite. */
export const CAPACIDADE: Record<FaixaVagasDTO, number | null> = {
  ATE_15: 15,
  ATE_30: 30,
  ATE_50: 50,
  ATE_80: 80,
  ATE_160: 160,
  ACIMA_DE_180: null,
};
