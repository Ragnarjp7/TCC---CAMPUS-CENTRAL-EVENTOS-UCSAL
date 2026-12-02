package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.dto.DTOCargoRequest;
import br.edu.ucsal.campus.exception.ConflitoException;
import br.edu.ucsal.campus.model.Cargo;
import br.edu.ucsal.campus.model.Liga;
import br.edu.ucsal.campus.model.MembroLiga;
import br.edu.ucsal.campus.model.enums.Papel;
import br.edu.ucsal.campus.model.enums.Permissao;
import br.edu.ucsal.campus.model.enums.StatusMembro;
import br.edu.ucsal.campus.repository.CargoRepository;
import br.edu.ucsal.campus.repository.LigaRepository;
import br.edu.ucsal.campus.repository.MembroLigaRepository;
import br.edu.ucsal.campus.security.AutorizacaoLiga;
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
import static br.edu.ucsal.campus.Fixtures.liga;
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
 * Cenários de escalada de privilégio entre alunos da mesma liga.
 */
@ExtendWith(MockitoExtension.class)
class CargoServiceTest {

    private static final Long LIGA = 1L;

    @Mock CargoRepository cargoRepository;
    @Mock LigaRepository ligaRepository;
    @Mock MembroLigaRepository membroLigaRepository;

    private CargoService service;

    private final Liga liga = liga(LIGA);
    private final Cargo cargoPresidencia = presidencia(1L, liga);
    private final Cargo cargoDiretor = cargo(2L, liga, "Diretor",
            Permissao.GERENCIAR_CARGOS, Permissao.GERENCIAR_MEMBROS, Permissao.PUBLICAR);
    private final Cargo cargoDivulgacao = cargo(3L, liga, "Divulgação", Permissao.PUBLICAR);

    private final MembroLiga presidente = membro(1L, 10L, liga, cargoPresidencia);
    private final MembroLiga diretor = membro(2L, 20L, liga, cargoDiretor);
    private final MembroLiga ligante = membro(3L, 30L, liga, null);

    private final UsuarioAutenticado usuarioPresidente = logado(10L, Papel.ALUNO);
    private final UsuarioAutenticado usuarioDiretor = logado(20L, Papel.ALUNO);
    private final UsuarioAutenticado usuarioLigante = logado(30L, Papel.ALUNO);

    @BeforeEach
    void setUp() {
        service = new CargoService(
                cargoRepository,
                ligaRepository,
                membroLigaRepository,
                new AutorizacaoLiga(membroLigaRepository),
                mock(AuditoriaService.class));

        for (MembroLiga m : new MembroLiga[] { presidente, diretor, ligante }) {
            lenient().when(membroLigaRepository.buscarMembroAtivo(
                    m.getAluno().getUsuario().getId(), LIGA, StatusMembro.ATIVO))
                    .thenReturn(Optional.of(m));
            lenient().when(membroLigaRepository.findById(m.getId())).thenReturn(Optional.of(m));
        }

        for (Cargo c : new Cargo[] { cargoPresidencia, cargoDiretor, cargoDivulgacao }) {
            lenient().when(cargoRepository.findById(c.getId())).thenReturn(Optional.of(c));
        }

        lenient().when(ligaRepository.findById(LIGA)).thenReturn(Optional.of(liga));
        lenient().when(cargoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(membroLigaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private static DTOCargoRequest pedido(String nome, Permissao... permissoes) {
        return new DTOCargoRequest(nome, Set.of(permissoes));
    }

    // ---------- Criação de cargos ----------

    @Test
    void liganteSemCargoNaoGerenciaCargos() {
        assertThatThrownBy(() -> service.criar(LIGA, pedido("Qualquer"), usuarioLigante))
                .isInstanceOf(AccessDeniedException.class);
        verify(cargoRepository, never()).save(any());
    }

    @Test
    void membroNaoCriaCargoComPermissaoQueNaoTem() {
        assertThatThrownBy(() -> service.criar(
                LIGA, pedido("Certificados", Permissao.EMITIR_CERTIFICADO), usuarioDiretor))
                .isInstanceOf(AccessDeniedException.class);
        verify(cargoRepository, never()).save(any());
    }

    @Test
    void ninguemDuplicaAPresidencia() {
        assertThatThrownBy(() -> service.criar(LIGA, pedido(" presidente "), usuarioPresidente))
                .isInstanceOf(ConflitoException.class);
    }

    @Test
    void criarEventoEhExclusivoDaPresidencia() {
        assertThatThrownBy(() -> service.criar(
                LIGA, pedido("Eventos", Permissao.CRIAR_EVENTO), usuarioPresidente))
                .isInstanceOf(ConflitoException.class);
    }

    @Test
    void presidenciaCriaCargoComPermissoesDelegaveis() {
        Cargo criado = service.criar(
                LIGA, pedido("Secretaria", Permissao.EMITIR_CERTIFICADO, Permissao.VER_INSCRITOS),
                usuarioPresidente);

        assertThat(criado.getPermissoes())
                .containsExactlyInAnyOrder(Permissao.EMITIR_CERTIFICADO, Permissao.VER_INSCRITOS);
    }

    // ---------- Edição de cargos ----------

    @Test
    void ninguemEditaAPresidencia() {
        assertThatThrownBy(() -> service.atualizar(
                LIGA, cargoPresidencia.getId(), pedido("Presidente"), usuarioPresidente))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void membroNaoTurbinaUmCargoComPermissoesQueNaoTem() {
        assertThatThrownBy(() -> service.atualizar(
                LIGA, cargoDivulgacao.getId(),
                pedido("Divulgação", Permissao.PUBLICAR, Permissao.EMITIR_CERTIFICADO),
                usuarioDiretor))
                .isInstanceOf(AccessDeniedException.class);
    }

    // ---------- Atribuição de cargos ----------

    @Test
    void membroNaoTrocaOProprioCargo() {
        assertThatThrownBy(() -> service.atribuirCargo(
                LIGA, diretor.getId(), cargoDivulgacao.getId(), usuarioDiretor))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void membroNaoRebaixaAPresidencia() {
        assertThatThrownBy(() -> service.atribuirCargo(
                LIGA, presidente.getId(), cargoDivulgacao.getId(), usuarioDiretor))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void presidenciaNaoEhAtribuivel() {
        assertThatThrownBy(() -> service.atribuirCargo(
                LIGA, ligante.getId(), cargoPresidencia.getId(), usuarioPresidente))
                .isInstanceOf(AccessDeniedException.class);
        verify(membroLigaRepository, never()).save(any());
    }

    @Test
    void membroNaoDaACargoAcimaDoProprio() {
        Cargo cargoCertificados = cargo(4L, liga, "Certificados", Permissao.EMITIR_CERTIFICADO);
        lenient().when(cargoRepository.findById(eq(4L))).thenReturn(Optional.of(cargoCertificados));

        assertThatThrownBy(() -> service.atribuirCargo(
                LIGA, ligante.getId(), cargoCertificados.getId(), usuarioDiretor))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void gestorAtribuiCargoDentroDoQueEleTem() {
        MembroLiga atualizado = service.atribuirCargo(
                LIGA, ligante.getId(), cargoDivulgacao.getId(), usuarioDiretor);

        assertThat(atualizado.getCargo()).isSameAs(cargoDivulgacao);
    }

    @Test
    void naoMexeEmCargoDeOutraLiga() {
        Cargo deOutraLiga = cargo(9L, liga(2L), "Diretor", Permissao.PUBLICAR);
        lenient().when(cargoRepository.findById(anyLong())).thenReturn(Optional.of(deOutraLiga));

        assertThatThrownBy(() -> service.atribuirCargo(LIGA, ligante.getId(), 9L, usuarioPresidente))
                .isInstanceOf(br.edu.ucsal.campus.exception.NaoEncontradoException.class);
    }
}
