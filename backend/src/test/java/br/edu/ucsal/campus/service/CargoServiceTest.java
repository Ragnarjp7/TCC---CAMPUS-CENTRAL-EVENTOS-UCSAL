package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.dto.DTOCargoRequest;
import br.edu.ucsal.campus.exception.ConflitoException;
import br.edu.ucsal.campus.model.Cargo;
import br.edu.ucsal.campus.model.EntidadeEstudantil;
import br.edu.ucsal.campus.model.MembroEntidade;
import br.edu.ucsal.campus.model.enums.Papel;
import br.edu.ucsal.campus.model.enums.Permissao;
import br.edu.ucsal.campus.model.enums.StatusMembro;
import br.edu.ucsal.campus.repository.CargoRepository;
import br.edu.ucsal.campus.repository.EntidadeEstudantilRepository;
import br.edu.ucsal.campus.repository.MembroEntidadeRepository;
import br.edu.ucsal.campus.security.AutorizacaoEntidade;
import br.edu.ucsal.campus.security.UsuarioAutenticado;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;
import java.util.Set;

import static br.edu.ucsal.campus.Fixtures.cargo;
import static br.edu.ucsal.campus.Fixtures.entidade;
import static br.edu.ucsal.campus.Fixtures.logado;
import static br.edu.ucsal.campus.Fixtures.membro;
import static br.edu.ucsal.campus.Fixtures.presidencia;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Cenários de escalada de privilégio entre alunos da mesma entidade.
 */
@ExtendWith(MockitoExtension.class)
class CargoServiceTest {

    private static final Long ENTIDADE = 1L;

    @Mock CargoRepository cargoRepository;
    @Mock EntidadeEstudantilRepository entidadeEstudantilRepository;
    @Mock MembroEntidadeRepository membroEntidadeRepository;

    private CargoService service;

    private final EntidadeEstudantil entidade = entidade(ENTIDADE);
    private final Cargo cargoPresidencia = presidencia(1L, entidade);
    private final Cargo cargoDiretor = cargo(2L, entidade, "Diretor",
            Permissao.GERENCIAR_CARGOS, Permissao.GERENCIAR_MEMBROS, Permissao.PUBLICAR);
    private final Cargo cargoDivulgacao = cargo(3L, entidade, "Divulgação", Permissao.PUBLICAR);

    private final MembroEntidade presidente = membro(1L, 10L, entidade, cargoPresidencia);
    private final MembroEntidade diretor = membro(2L, 20L, entidade, cargoDiretor);
    private final MembroEntidade membroSemCargo = membro(3L, 30L, entidade, null);

    private final UsuarioAutenticado usuarioPresidente = logado(10L, Papel.ALUNO);
    private final UsuarioAutenticado usuarioDiretor = logado(20L, Papel.ALUNO);
    private final UsuarioAutenticado usuarioMembroSemCargo = logado(30L, Papel.ALUNO);

    @BeforeEach
    void setUp() {
        service = new CargoService(
                cargoRepository,
                entidadeEstudantilRepository,
                membroEntidadeRepository,
                new AutorizacaoEntidade(membroEntidadeRepository),
                mock(AuditoriaService.class));

        for (MembroEntidade m : new MembroEntidade[] { presidente, diretor, membroSemCargo }) {
            lenient().when(membroEntidadeRepository.buscarMembroAtivo(
                    m.getAluno().getUsuario().getId(), ENTIDADE, StatusMembro.ATIVO))
                    .thenReturn(Optional.of(m));
            lenient().when(membroEntidadeRepository.findById(m.getId())).thenReturn(Optional.of(m));
        }

        for (Cargo c : new Cargo[] { cargoPresidencia, cargoDiretor, cargoDivulgacao }) {
            lenient().when(cargoRepository.findById(c.getId())).thenReturn(Optional.of(c));
        }

        lenient().when(entidadeEstudantilRepository.findById(ENTIDADE)).thenReturn(Optional.of(entidade));
        lenient().when(cargoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(membroEntidadeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private static DTOCargoRequest pedido(String nome, Permissao... permissoes) {
        return new DTOCargoRequest(nome, Set.of(permissoes));
    }

    // ---------- Criação de cargos ----------

    @Test
    void membroSemCargoNaoGerenciaCargos() {
        assertThatThrownBy(() -> service.criar(ENTIDADE, pedido("Qualquer"), usuarioMembroSemCargo))
                .isInstanceOf(AccessDeniedException.class);
        verify(cargoRepository, never()).save(any());
    }

    @Test
    void membroNaoCriaCargoComPermissaoQueNaoTem() {
        assertThatThrownBy(() -> service.criar(
                ENTIDADE, pedido("Certificados", Permissao.EMITIR_CERTIFICADO), usuarioDiretor))
                .isInstanceOf(AccessDeniedException.class);
        verify(cargoRepository, never()).save(any());
    }

    @Test
    void ninguemDuplicaAPresidencia() {
        assertThatThrownBy(() -> service.criar(ENTIDADE, pedido(" presidente "), usuarioPresidente))
                .isInstanceOf(ConflitoException.class);
    }

    @Test
    void criarEventoEhExclusivoDaPresidencia() {
        assertThatThrownBy(() -> service.criar(
                ENTIDADE, pedido("Eventos", Permissao.CRIAR_EVENTO), usuarioPresidente))
                .isInstanceOf(ConflitoException.class);
    }

    @Test
    void presidenciaCriaCargoComPermissoesDelegaveis() {
        Cargo criado = service.criar(
                ENTIDADE, pedido("Secretaria", Permissao.EMITIR_CERTIFICADO, Permissao.VER_INSCRITOS),
                usuarioPresidente);

        assertThat(criado.getPermissoes())
                .containsExactlyInAnyOrder(Permissao.EMITIR_CERTIFICADO, Permissao.VER_INSCRITOS);
    }

    // ---------- Edição de cargos ----------

    @Test
    void ninguemEditaAPresidencia() {
        assertThatThrownBy(() -> service.atualizar(
                ENTIDADE, cargoPresidencia.getId(), pedido("Presidente"), usuarioPresidente))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void membroNaoTurbinaUmCargoComPermissoesQueNaoTem() {
        assertThatThrownBy(() -> service.atualizar(
                ENTIDADE, cargoDivulgacao.getId(),
                pedido("Divulgação", Permissao.PUBLICAR, Permissao.EMITIR_CERTIFICADO),
                usuarioDiretor))
                .isInstanceOf(AccessDeniedException.class);
    }

    // ---------- Atribuição de cargos ----------

    @Test
    void membroNaoTrocaOProprioCargo() {
        assertThatThrownBy(() -> service.atribuirCargo(
                ENTIDADE, diretor.getId(), cargoDivulgacao.getId(), usuarioDiretor))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void membroNaoRebaixaAPresidencia() {
        assertThatThrownBy(() -> service.atribuirCargo(
                ENTIDADE, presidente.getId(), cargoDivulgacao.getId(), usuarioDiretor))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void presidenciaNaoEhAtribuivel() {
        assertThatThrownBy(() -> service.atribuirCargo(
                ENTIDADE, membroSemCargo.getId(), cargoPresidencia.getId(), usuarioPresidente))
                .isInstanceOf(AccessDeniedException.class);
        verify(membroEntidadeRepository, never()).save(any());
    }

    @Test
    void membroNaoDaACargoAcimaDoProprio() {
        Cargo cargoCertificados = cargo(4L, entidade, "Certificados", Permissao.EMITIR_CERTIFICADO);
        lenient().when(cargoRepository.findById(eq(4L))).thenReturn(Optional.of(cargoCertificados));

        assertThatThrownBy(() -> service.atribuirCargo(
                ENTIDADE, membroSemCargo.getId(), cargoCertificados.getId(), usuarioDiretor))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void gestorAtribuiCargoDentroDoQueEleTem() {
        MembroEntidade atualizado = service.atribuirCargo(
                ENTIDADE, membroSemCargo.getId(), cargoDivulgacao.getId(), usuarioDiretor);

        assertThat(atualizado.getCargo()).isSameAs(cargoDivulgacao);
    }

    @Test
    void naoMexeEmCargoDeOutraEntidade() {
        Cargo deOutraEntidade = cargo(9L, entidade(2L), "Diretor", Permissao.PUBLICAR);
        lenient().when(cargoRepository.findById(anyLong())).thenReturn(Optional.of(deOutraEntidade));

        assertThatThrownBy(() -> service.atribuirCargo(ENTIDADE, membroSemCargo.getId(), 9L, usuarioPresidente))
                .isInstanceOf(br.edu.ucsal.campus.exception.NaoEncontradoException.class);
    }
}
