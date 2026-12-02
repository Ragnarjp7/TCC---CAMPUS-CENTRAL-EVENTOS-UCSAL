package br.edu.ucsal.campus.security;

import br.edu.ucsal.campus.model.Evento;
import br.edu.ucsal.campus.model.Liga;
import br.edu.ucsal.campus.model.enums.Papel;
import br.edu.ucsal.campus.model.enums.Permissao;
import br.edu.ucsal.campus.model.enums.StatusMembro;
import br.edu.ucsal.campus.repository.MembroLigaRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static br.edu.ucsal.campus.Fixtures.cargo;
import static br.edu.ucsal.campus.Fixtures.liga;
import static br.edu.ucsal.campus.Fixtures.logado;
import static br.edu.ucsal.campus.Fixtures.membro;
import static br.edu.ucsal.campus.Fixtures.presidencia;
import static br.edu.ucsal.campus.Fixtures.professor;
import static br.edu.ucsal.campus.Fixtures.usuario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AutorizacaoEventoTest {

    private static final Long LIGA = 1L;

    private final MembroLigaRepository membroLigaRepository = mock(MembroLigaRepository.class);
    private final AutorizacaoEvento autorizacao =
            new AutorizacaoEvento(new AutorizacaoLiga(membroLigaRepository));

    private final Liga liga = liga(LIGA);

    @BeforeEach
    void setUp() {
        liga.setOrientador(professor(50L));

        when(membroLigaRepository.buscarMembroAtivo(anyLong(), any(), any())).thenReturn(Optional.empty());
        when(membroLigaRepository.buscarMembroAtivo(10L, LIGA, StatusMembro.ATIVO))
                .thenReturn(Optional.of(membro(1L, 10L, liga, presidencia(1L, liga))));
        when(membroLigaRepository.buscarMembroAtivo(20L, LIGA, StatusMembro.ATIVO))
                .thenReturn(Optional.of(membro(2L, 20L, liga,
                        cargo(2L, liga, "Inscrições", Permissao.VER_INSCRITOS))));
        when(membroLigaRepository.buscarMembroAtivo(30L, LIGA, StatusMembro.ATIVO))
                .thenReturn(Optional.of(membro(3L, 30L, liga, null)));
    }

    // ---------- RF27: quem cadastra evento pela liga ----------

    @Test
    void caexEAdminCriamEventoPorQualquerLiga() {
        assertThat(autorizacao.podeCriarPelaLiga(liga, logado(1L, Papel.CAEX))).isTrue();
        assertThat(autorizacao.podeCriarPelaLiga(liga, logado(2L, Papel.ADMIN))).isTrue();
    }

    @Test
    void presidenciaEOrientadorCriamEventoPelaLiga() {
        assertThat(autorizacao.podeCriarPelaLiga(liga, logado(10L, Papel.ALUNO))).isTrue();
        assertThat(autorizacao.podeCriarPelaLiga(liga, logado(50L, Papel.PROFESSOR))).isTrue();
    }

    @Test
    void demaisMembrosEProfessoresDeForaNaoCriam() {
        assertThat(autorizacao.podeCriarPelaLiga(liga, logado(20L, Papel.ALUNO))).isFalse();
        assertThat(autorizacao.podeCriarPelaLiga(liga, logado(30L, Papel.ALUNO))).isFalse();
        assertThat(autorizacao.podeCriarPelaLiga(liga, logado(60L, Papel.PROFESSOR))).isFalse();
    }

    // ---------- Operações do evento (VER_INSCRITOS, REGISTRAR_PRESENCA, ...) ----------

    @Test
    void operacaoExigeAPermissaoCertaNoCargo() {
        Evento evento = eventoDaLiga();

        assertThat(autorizacao.podeOperar(evento, logado(20L, Papel.ALUNO), Permissao.VER_INSCRITOS)).isTrue();
        assertThat(autorizacao.podeOperar(evento, logado(20L, Papel.ALUNO), Permissao.EMITIR_CERTIFICADO)).isFalse();
        assertThat(autorizacao.podeOperar(evento, logado(30L, Papel.ALUNO), Permissao.VER_INSCRITOS)).isFalse();
    }

    @Test
    void gestaoCriadorEOrientadorOperamOEvento() {
        Evento evento = eventoDaLiga();
        evento.setCriadoPor(usuario(70L));

        assertThat(autorizacao.podeOperar(evento, logado(1L, Papel.CAEX), Permissao.EMITIR_CERTIFICADO)).isTrue();
        assertThat(autorizacao.podeOperar(evento, logado(70L, Papel.PROFESSOR), Permissao.EMITIR_CERTIFICADO)).isTrue();
        assertThat(autorizacao.podeOperar(evento, logado(50L, Papel.PROFESSOR), Permissao.EMITIR_CERTIFICADO)).isTrue();
    }

    // ---------- Visibilidade ----------

    @Test
    void eventoNaoAprovadoSoEhVistoPorQuemTemRelacaoComEle() {
        Evento evento = eventoDaLiga();
        evento.setStatus(Evento.StatusEvento.AGUARDANDO_ANALISE);

        assertThat(autorizacao.podeVisualizar(evento, null)).isFalse();
        assertThat(autorizacao.podeVisualizar(evento, logado(99L, Papel.ALUNO))).isFalse();
        assertThat(autorizacao.podeVisualizar(evento, logado(30L, Papel.ALUNO))).isTrue();
        assertThat(autorizacao.podeVisualizar(evento, logado(1L, Papel.CAEX))).isTrue();

        evento.setStatus(Evento.StatusEvento.APROVADO);
        assertThat(autorizacao.podeVisualizar(evento, null)).isTrue();
    }

    private Evento eventoDaLiga() {
        Evento evento = new Evento();
        evento.setLiga(liga);
        return evento;
    }
}
