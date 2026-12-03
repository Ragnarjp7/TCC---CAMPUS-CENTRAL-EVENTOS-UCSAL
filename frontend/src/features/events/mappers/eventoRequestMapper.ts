/**
 * RF27 - Converte o formulário "Proposta de evento" (EventProposal) no corpo de
 * POST /eventos e PUT /eventos/{id} (DTOEventoRequest).
 *
 * Cada seção do formulário tem seu próprio método; regras que dependem de uma opção
 * (local, espaço, investimento) ficam em tabelas indexadas pelo enum, em vez de if/else.
 */
import { LocalDateTime } from "../dates";
import type { EventProposal } from "../proposal";
import type { EspacoRealizacaoDTO, EventoRequestDTO, TipoInvestimentoDTO, TipoLocalDTO } from "../types";
import {
  ABRANGENCIA,
  AREA_TEMATICA,
  CAPACIDADE,
  ESPACO_REALIZACAO,
  FAIXA_VAGAS,
  MODALIDADE,
  RECURSO_AUDIOVISUAL,
  TIPO_EXTENSAO,
  TIPO_INVESTIMENTO,
  TIPO_LOCAL,
} from "./caexEnums";

/** Versão do JSON salvo em `proposta`, para conseguir migrar o formato no futuro. */
export const PROPOSAL_VERSION = 1;

/** Limite da coluna `local` do evento no backend. */
const LOCAL_MAX = 150;

type Fields<K extends keyof EventoRequestDTO> = Pick<EventoRequestDTO, K>;

const trimmed = (v: string) => v.trim();
/** "" vira null (campos opcionais do backend). */
const optional = (v: string) => v.trim() || null;
const stripParenthetical = (v: string) => v.replace(/\s*\(.*\)\s*$/, "");
const truncate = (v: string, max: number) => (v.length > max ? `${v.slice(0, max - 1)}…` : v);
/** "R$ 1.234,56" → 1234.56 */
const centsToReais = (masked: string) => Number(masked.replace(/\D/g, "") || "0") / 100;

/** Espaço em que o evento acontece: o detalhe digitado, quando a opção pede, ou o nome da opção. */
const SPACE_DESCRIPTION: Record<EspacoRealizacaoDTO, (p: EventProposal) => string> = {
  SALA_AULA: (p) => stripParenthetical(p.espaco ?? ""),
  AUDITORIO: (p) => stripParenthetical(p.espaco ?? ""),
  LABORATORIO: (p) => p.espacoDetalhe.trim(),
  OUTRO: (p) => p.espacoDetalhe.trim(),
};

/** Endereço-base do local escolhido; online não tem espaço físico. */
const PLACE: Record<TipoLocalDTO, (p: EventProposal, space: string) => string> = {
  ONLINE: () => "Online",
  CAMPUS_PITUACU: (p, space) => [p.local ?? "", space].filter(Boolean).join(" · "),
  OUTRO: (p, space) => [p.localOutro.trim(), space].filter(Boolean).join(" · "),
};

/** Detalhe do local que o backend guarda à parte (só quando é "Outro"). */
const PLACE_DETAIL: Record<TipoLocalDTO, (p: EventProposal) => string | null> = {
  ONLINE: () => null,
  CAMPUS_PITUACU: () => null,
  OUTRO: (p) => optional(p.localOutro),
};

/** Evento gratuito não tem valor. */
const PRICE: Record<TipoInvestimentoDTO, (p: EventProposal) => number | null> = {
  GRATUITO: () => null,
  PAGO: (p) => centsToReais(p.valor),
};

export class EventoRequestMapper {
  /** Supõe uma proposta já validada (validateProposal). */
  map(p: EventProposal): EventoRequestDTO {
    return {
      entidadeId: p.entidadeId,
      categoriaId: p.categoriaId as number,
      proposta: JSON.stringify({ versao: PROPOSAL_VERSION, ...p }),
      ...this.activity(p),
      ...this.proponent(p),
      ...this.venue(p),
      ...this.schedule(p),
      ...this.certification(p),
      ...this.investment(p),
      ...this.disclosure(p),
    };
  }

  /** Local exibido no evento (ex.: "Campus da UCSAL - Pituaçu · Auditório"). */
  place(p: EventProposal): string {
    const tipoLocal = TIPO_LOCAL.of(p.local);
    return tipoLocal ? truncate(PLACE[tipoLocal](p, this.space(p)), LOCAL_MAX) : "";
  }

  private space(p: EventProposal): string {
    const espaco = ESPACO_REALIZACAO.of(p.espaco);
    return espaco ? SPACE_DESCRIPTION[espaco](p) : "";
  }

  private proponent(p: EventProposal): Fields<
    | "proponenteNome"
    | "proponenteCpf"
    | "proponenteEmail"
    | "proponenteTelefone"
    | "proponenteLattes"
    | "proponenteMiniCurriculo"
  > {
    return {
      proponenteNome: trimmed(p.nome),
      proponenteCpf: p.cpf,
      proponenteEmail: trimmed(p.email),
      proponenteTelefone: p.telefone,
      proponenteLattes: optional(p.lattes),
      proponenteMiniCurriculo: trimmed(p.miniCurriculo),
    };
  }

  private activity(p: EventProposal): Fields<
    | "titulo"
    | "descricao"
    | "caracterizacaoAtividade"
    | "areaTematica"
    | "abrangencia"
    | "tipoExtensao"
    | "apresentacao"
    | "publicarNoCampus"
    | "objetivoGeral"
    | "objetivosEspecificos"
    | "publicoAlvo"
  > {
    return {
      titulo: trimmed(p.titulo),
      descricao: trimmed(p.apresentacao),
      caracterizacaoAtividade: trimmed(p.caracterizacao),
      areaTematica: AREA_TEMATICA.of(p.area),
      abrangencia: ABRANGENCIA.of(p.abrangencia),
      tipoExtensao: TIPO_EXTENSAO.of(p.tipoExtensao),
      apresentacao: trimmed(p.apresentacao),
      publicarNoCampus: p.publicarSite === "sim",
      objetivoGeral: trimmed(p.objetivoGeral),
      objetivosEspecificos: trimmed(p.objetivosEspecificos),
      publicoAlvo: trimmed(p.publicoAlvo),
    };
  }

  private venue(p: EventProposal): Fields<
    | "local"
    | "modalidade"
    | "tipoLocal"
    | "localDetalhe"
    | "espacoRealizacao"
    | "especificacaoEspaco"
    | "faixaVagas"
    | "capacidade"
    | "recursos"
    | "recursosOutro"
  > {
    const tipoLocal = TIPO_LOCAL.of(p.local);
    const faixaVagas = FAIXA_VAGAS.of(p.vagas);
    const quantity = p.quantidadeEspacos.trim();
    return {
      local: this.place(p),
      modalidade: tipoLocal ? MODALIDADE[tipoLocal] : MODALIDADE.CAMPUS_PITUACU,
      tipoLocal,
      localDetalhe: tipoLocal ? PLACE_DETAIL[tipoLocal](p) : null,
      espacoRealizacao: ESPACO_REALIZACAO.of(p.espaco),
      especificacaoEspaco: [this.space(p), quantity && `${quantity} espaço(s)`].filter(Boolean).join(" · "),
      faixaVagas,
      capacidade: faixaVagas ? CAPACIDADE[faixaVagas] : null,
      recursos: RECURSO_AUDIOVISUAL.allOf(p.recursos),
      recursosOutro: p.recursos.includes("Outro") ? optional(p.recursosOutro) : null,
    };
  }

  /** O backend recebe data (LocalDate) e horário (LocalTime) separados. */
  private schedule(p: EventProposal): Fields<"dataInicio" | "horaInicio" | "dataFim" | "horaFim" | "diasHorarios" | "programacao"> {
    const start = LocalDateTime.fromForm(p.inicio, p.horaInicio);
    const end = LocalDateTime.fromForm(p.termino, p.horaTermino);
    return {
      dataInicio: start?.isoDate ?? "",
      horaInicio: start?.time?.toIso() ?? "",
      dataFim: end?.isoDate ?? "",
      horaFim: end?.time?.toIso() ?? "",
      diasHorarios: trimmed(p.diasHorarios),
      programacao: trimmed(p.programacao),
    };
  }

  private certification(p: EventProposal): Fields<"emiteCertificado"> {
    return { emiteCertificado: p.certificado === "sim" };
  }

  private investment(p: EventProposal): Fields<"tipoInvestimento" | "valor"> {
    const tipoInvestimento = TIPO_INVESTIMENTO.of(p.investimento);
    return { tipoInvestimento, valor: tipoInvestimento ? PRICE[tipoInvestimento](p) : null };
  }

  private disclosure(p: EventProposal): Fields<"linkPecasPublicitarias" | "observacoes" | "autorizacaoLgpd"> {
    return {
      linkPecasPublicitarias: optional(p.linkPecas),
      observacoes: optional(p.observacoes),
      autorizacaoLgpd: p.lgpd,
    };
  }
}

export const eventoRequestMapper = new EventoRequestMapper();

/** Corpo de POST /eventos e PUT /eventos/{id}. Supõe uma proposta já validada. */
export const toEventoRequest = (p: EventProposal): EventoRequestDTO => eventoRequestMapper.map(p);
