package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.model.Evento;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Regras do formulário de proposta de evento (CAEX), usadas no cadastro e no reenvio.
 * Cada regra é declarada uma vez na lista {@link #REGRAS}; o validador só as percorre.
 */
@Component
public class EventoPropostaValidador {

    // Limite do JSON da proposta completa enviado pelo app
    static final int TAMANHO_MAXIMO_PROPOSTA = 50_000;

    /** Uma regra: condição que o evento precisa atender e a mensagem se não atender. */
    private record Regra(Predicate<Evento> atendida, String mensagem) {

        void verificar(Evento evento) {
            if (!atendida.test(evento)) {
                throw new IllegalArgumentException(mensagem);
            }
        }

        static Regra obrigatorios(String mensagem, List<Function<Evento, ?>> campos) {
            return new Regra(
                    evento -> campos.stream().map(campo -> campo.apply(evento)).allMatch(Regra::preenchido),
                    mensagem);
        }

        static Regra tamanhoMaximo(Function<Evento, String> campo, int maximo, String nome) {
            return new Regra(
                    evento -> Objects.requireNonNullElse(campo.apply(evento), "").length() <= maximo,
                    nome + " deve ter no máximo " + maximo + " caracteres");
        }

        private static boolean preenchido(Object valor) {
            return valor instanceof String texto ? !texto.isBlank() : valor != null;
        }
    }

    private static final List<Regra> REGRAS = List.of(
            Regra.obrigatorios(
                    "Nome, CPF, e-mail, telefone e mini currículo do proponente são obrigatórios",
                    List.of(Evento::getProponenteNome, Evento::getProponenteCpf, Evento::getProponenteEmail,
                            Evento::getProponenteTelefone, Evento::getProponenteMiniCurriculo)),
            Regra.obrigatorios(
                    "Título, caracterização, apresentação, objetivos, público-alvo, "
                            + "especificação do espaço, dias e horários e programação são obrigatórios",
                    List.of(Evento::getTitulo, Evento::getCaracterizacaoAtividade, Evento::getApresentacao,
                            Evento::getObjetivoGeral, Evento::getObjetivosEspecificos, Evento::getPublicoAlvo,
                            Evento::getEspecificacaoEspaco, Evento::getDiasHorarios, Evento::getProgramacao)),
            Regra.obrigatorios(
                    "Local, espaço para realização e vagas são obrigatórios",
                    List.of(Evento::getTipoLocal, Evento::getEspacoRealizacao, Evento::getFaixaVagas)),
            Regra.obrigatorios(
                    "Datas e horários de início e término são obrigatórios",
                    List.of(Evento::getDataInicio, Evento::getHoraInicio, Evento::getDataFim, Evento::getHoraFim)),

            // Limites das colunas da tabela "eventos"
            Regra.tamanhoMaximo(Evento::getTitulo, 150, "O título"),
            Regra.tamanhoMaximo(Evento::getDescricao, 2000, "A descrição"),
            Regra.tamanhoMaximo(Evento::getLocal, 150, "O local"),
            Regra.tamanhoMaximo(Evento::getModalidade, 30, "A modalidade"),
            Regra.tamanhoMaximo(Evento::getProposta, TAMANHO_MAXIMO_PROPOSTA, "A proposta"),

            Regra.obrigatorios(
                    "A categoria é obrigatória",
                    List.of(Evento::getCategoria, evento -> evento.getCategoria().getId())),

            new Regra(
                    evento -> inicio(evento).isAfter(LocalDateTime.now()),
                    "A data de início do evento deve ser futura"),
            new Regra(
                    evento -> fim(evento).isAfter(inicio(evento)),
                    "O término do evento deve ser posterior ao início"),

            Regra.obrigatorios(
                    "Informe se o evento é gratuito ou pago",
                    List.of(Evento::getTipoInvestimento)),
            new Regra(
                    EventoPropostaValidador::valorCompativelComInvestimento,
                    "O valor deve ser maior que zero para eventos pagos"),

            new Regra(
                    Evento::isAutorizacaoLgpd,
                    "É necessário autorizar o tratamento dos dados (LGPD)")
    );

    /** Valida o evento já preenchido; lança IllegalArgumentException na primeira regra violada. */
    public void validar(Evento evento) {
        REGRAS.forEach(regra -> regra.verificar(evento));
    }

    private static LocalDateTime inicio(Evento evento) {
        return evento.getDataInicio().atTime(evento.getHoraInicio());
    }

    private static LocalDateTime fim(Evento evento) {
        return evento.getDataFim().atTime(evento.getHoraFim());
    }

    // Evento gratuito não tem valor (o service o descarta); pago exige valor positivo
    private static boolean valorCompativelComInvestimento(Evento evento) {
        return evento.getTipoInvestimento() != Evento.TipoInvestimento.PAGO
                || (evento.getValor() != null && evento.getValor().compareTo(BigDecimal.ZERO) > 0);
    }
}
