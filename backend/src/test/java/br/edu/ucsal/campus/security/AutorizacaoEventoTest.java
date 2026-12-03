package br.edu.ucsal.campus.security;

import br.edu.ucsal.campus.model.Evento;
import br.edu.ucsal.campus.model.EntidadeEstudantil;
import br.edu.ucsal.campus.model.enums.Papel;
import br.edu.ucsal.campus.model.enums.Permissao;
import br.edu.ucsal.campus.model.enums.StatusMembro;
import br.edu.ucsal.campus.repository.MembroEntidadeRepository;
import br.edu.ucsal.campus.security.moderacao.FonteInstitucional;
import br.edu.ucsal.campus.security.moderacao.Moderacoes;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static br.edu.ucsal.campus.Fixtures.cargo;
import static br.edu.ucsal.campus.Fixtures.entidade;
import static br.edu.ucsal.campus.Fixtures.logado;
import static br.edu.ucsal.campus.Fixtures.membro;
import static br.edu.ucsal.campus.Fixtures.presidencia;
import static br.edu.ucsal.campus.Fixtures.professor;
import static br.edu.ucsal.campus.Fixtures.usuario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AutorizacaoEventoTest {

    private static final Long ENTIDADE = 1L;

    private final MembroEntidadeRepository membroEntidadeRepository = mock(MembroEntidadeRepository.class);
    private final AutorizacaoEvento autorizacao =
            new AutorizacaoEvento(
                    new AutorizacaoEntidade(membroEntidadeRepository),
                    new Moderacoes(List.of(new FonteInstitucional())));

    private final EntidadeEstudantil entidade = entidade(ENTIDADE);

    @BeforeEach
    void setUp() {
        entidade.setOrientador(professor(50L));

        when(membroEntidadeRepository.buscarMembroAtivo(anyLong(), any(), any())).thenReturn(Optional.empty());
        when(membroEntidadeRepository.buscarMembroAtivo(10L, ENTIDADE, StatusMembro.ATIVO))
                .thenReturn(Optional.of(membro(1L, 10L, entidade, presidencia(1L, entidade))));
        when(membroEntidadeRepository.buscarMembroAtivo(20L, ENTIDADE, StatusMembro.ATIVO))
                .thenReturn(Optional.of(membro(2L, 20L, entidade,
                        cargo(2L, entidade, "Inscrições", Permissao.VER_INSCRITOS))));
        when(membroEntidadeRepository.buscarMembroAtivo(30L, ENTIDADE, StatusMembro.ATIVO))
                .thenReturn(Optional.of(membro(3L, 30L, entidade, null)));
    }

    // ---------- RF27: quem cadastra evento pela entidade ----------

    @Test
    void caexEAdminCriamEventoPorQualquerEntidade() {
        assertThat(autorizacao.podeCriarPelaEntidade(entidade, logado(1L, Papel.CAEX))).isTrue();
        assertThat(autorizacao.podeCriarPelaEntidade(entidade, logado(2L, Papel.ADMIN))).isTrue();
    }

    @Test
    void presidenciaEOrientadorCriamEventoPelaEntidade() {
        assertThat(autorizacao.podeCriarPelaEntidade(entidade, logado(10L, Papel.ALUNO))).isTrue();
        assertThat(autorizacao.podeCriarPelaEntidade(entidade, logado(50L, Papel.PROFESSOR))).isTrue();
    }

    @Test
    void demaisMembrosEProfessoresDeForaNaoCriam() {
        assertThat(autorizacao.podeCriarPelaEntidade(entidade, logado(20L, Papel.ALUNO))).isFalse();
        assertThat(autorizacao.podeCriarPelaEntidade(entidade, logado(30L, Papel.ALUNO))).isFalse();
        assertThat(autorizacao.podeCriarPelaEntidade(entidade, logado(60L, Papel.PROFESSOR))).isFalse();
    }

    // ---------- Operações do evento (VER_INSCRITOS, REGISTRAR_PRESENCA, ...) ----------

    @Test
    void operacaoExigeAPermissaoCertaNoCargo() {
        Evento evento = eventoDaEntidade();

        assertThat(autorizacao.podeOperar(evento, logado(20L, Papel.ALUNO), Permissao.VER_INSCRITOS)).isTrue();
        assertThat(autorizacao.podeOperar(evento, logado(20L, Papel.ALUNO), Permissao.EMITIR_CERTIFICADO)).isFalse();
        assertThat(autorizacao.podeOperar(evento, logado(30L, Papel.ALUNO), Permissao.VER_INSCRITOS)).isFalse();
    }

    @Test
    void gestaoCriadorEOrientadorOperamOEvento() {
        Evento evento = eventoDaEntidade();
        evento.setCriadoPor(usuario(70L));

        assertThat(autorizacao.podeOperar(evento, logado(1L, Papel.CAEX), Permissao.EMITIR_CERTIFICADO)).isTrue();
        assertThat(autorizacao.podeOperar(evento, logado(70L, Papel.PROFESSOR), Permissao.EMITIR_CERTIFICADO)).isTrue();
        assertThat(autorizacao.podeOperar(evento, logado(50L, Papel.PROFESSOR), Permissao.EMITIR_CERTIFICADO)).isTrue();
    }

    // ---------- Visibilidade ----------

    @Test
    void eventoNaoAprovadoSoEhVistoPorQuemTemRelacaoComEle() {
        Evento evento = eventoDaEntidade();
        evento.setStatus(Evento.StatusEvento.AGUARDANDO_ANALISE);

        assertThat(autorizacao.podeVisualizar(evento, null)).isFalse();
        assertThat(autorizacao.podeVisualizar(evento, logado(99L, Papel.ALUNO))).isFalse();
        assertThat(autorizacao.podeVisualizar(evento, logado(30L, Papel.ALUNO))).isTrue();
        assertThat(autorizacao.podeVisualizar(evento, logado(1L, Papel.CAEX))).isTrue();

        evento.setStatus(Evento.StatusEvento.APROVADO);
        assertThat(autorizacao.podeVisualizar(evento, null)).isTrue();
    }

    // ---------- RF29: análise pela moderação institucional ----------

    @Test
    void soQuemTemOPoderDeAnaliseDecideSobreEventos() {
        assertThat(autorizacao.analisaEventos(logado(1L, Papel.CAEX))).isTrue();
        assertThat(autorizacao.analisaEventos(logado(2L, Papel.ADMIN))).isTrue();
        assertThat(autorizacao.analisaEventos(logado(3L, Papel.PROFESSOR, Papel.COORDENADOR))).isFalse();
        assertThat(autorizacao.analisaEventos(null)).isFalse();

        assertThatThrownBy(() -> autorizacao.exigirAnalise(logado(10L, Papel.ALUNO)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void propostaEhVistaPorQuemAnalisaOuRespondePeloEvento() {
        Evento evento = eventoDaEntidade();
        evento.setCriadoPor(usuario(70L));

        assertThat(autorizacao.podeVerProposta(evento, logado(1L, Papel.CAEX))).isTrue();
        assertThat(autorizacao.podeVerProposta(evento, logado(70L, Papel.PROFESSOR))).isTrue();
        assertThat(autorizacao.podeVerProposta(evento, logado(30L, Papel.ALUNO))).isFalse();
    }

    private Evento eventoDaEntidade() {
        Evento evento = new Evento();
        evento.setEntidade(entidade);
        return evento;
    }
}
