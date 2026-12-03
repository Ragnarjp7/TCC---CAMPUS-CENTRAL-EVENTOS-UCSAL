package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.model.Categoria;
import br.edu.ucsal.campus.model.Evento;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import static br.edu.ucsal.campus.Fixtures.comId;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Regras do formulário de proposta de evento (cadastro e reenvio ao CAEX). */
class EventoPropostaValidadorTest {

    private final EventoPropostaValidador validador = new EventoPropostaValidador();

    private static Evento propostaValida() {
        Evento e = new Evento();
        e.setProponenteNome("Maria Souza");
        e.setProponenteCpf("529.982.247-25");
        e.setProponenteEmail("maria@ucsal.edu.br");
        e.setProponenteTelefone("(71) 99999-0000");
        e.setProponenteMiniCurriculo("Estudante de Computação.");
        e.setTitulo("Hackathon");
        e.setCaracterizacaoAtividade("Maratona de programação");
        e.setApresentacao("Apresentação");
        e.setObjetivoGeral("Objetivo");
        e.setObjetivosEspecificos("Objetivos");
        e.setPublicoAlvo("Alunos");
        e.setEspecificacaoEspaco("Laboratório 3");
        e.setDiasHorarios("Sábado, 8h às 20h");
        e.setProgramacao("Abertura, desenvolvimento, apresentação");
        e.setTipoLocal(Evento.TipoLocal.CAMPUS_PITUACU);
        e.setEspacoRealizacao(Evento.EspacoRealizacao.LABORATORIO);
        e.setFaixaVagas(Evento.FaixaVagas.ATE_50);
        e.setCategoria(comId(new Categoria(), 1L));
        e.setDataInicio(LocalDate.now().plusDays(10));
        e.setHoraInicio(LocalTime.of(8, 0));
        e.setDataFim(LocalDate.now().plusDays(10));
        e.setHoraFim(LocalTime.of(20, 0));
        e.setTipoInvestimento(Evento.TipoInvestimento.GRATUITO);
        e.setAutorizacaoLgpd(true);
        return e;
    }

    @Test
    void aceitaPropostaCompleta() {
        assertThatCode(() -> validador.validar(propostaValida())).doesNotThrowAnyException();
    }

    @Test
    void exigeDadosDoProponente() {
        Evento e = propostaValida();
        e.setProponenteCpf("  ");

        assertThatThrownBy(() -> validador.validar(e))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("proponente");
    }

    @Test
    void exigeHorariosSemQuebrarComNull() {
        Evento e = propostaValida();
        e.setHoraInicio(null);

        assertThatThrownBy(() -> validador.validar(e))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("horários");
    }

    @Test
    void exigeCategoria() {
        Evento e = propostaValida();
        e.setCategoria(null);

        assertThatThrownBy(() -> validador.validar(e)).hasMessage("A categoria é obrigatória");
    }

    @Test
    void recusaInicioNoPassado() {
        Evento e = propostaValida();
        e.setDataInicio(LocalDate.now().minusDays(1));

        assertThatThrownBy(() -> validador.validar(e)).hasMessageContaining("futura");
    }

    @Test
    void recusaTerminoAntesDoInicio() {
        Evento e = propostaValida();
        e.setHoraFim(LocalTime.of(7, 0));

        assertThatThrownBy(() -> validador.validar(e)).hasMessageContaining("posterior ao início");
    }

    @Test
    void eventoPagoExigeValorPositivo() {
        Evento e = propostaValida();
        e.setTipoInvestimento(Evento.TipoInvestimento.PAGO);
        e.setValor(BigDecimal.ZERO);

        assertThatThrownBy(() -> validador.validar(e)).hasMessageContaining("maior que zero");

        e.setValor(new BigDecimal("25.00"));
        assertThatCode(() -> validador.validar(e)).doesNotThrowAnyException();
    }

    @Test
    void exigeAutorizacaoLgpd() {
        Evento e = propostaValida();
        e.setAutorizacaoLgpd(false);

        assertThatThrownBy(() -> validador.validar(e)).hasMessageContaining("LGPD");
    }
}
