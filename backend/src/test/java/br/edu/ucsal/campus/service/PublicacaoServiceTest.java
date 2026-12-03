package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.dto.DTOPublicacaoFiltro;
import br.edu.ucsal.campus.model.Publicacao;
import br.edu.ucsal.campus.model.enums.Papel;
import br.edu.ucsal.campus.model.enums.PublicoPublicacao;
import br.edu.ucsal.campus.model.enums.TipoAutorPublicacao;
import br.edu.ucsal.campus.repository.AlunoRepository;
import br.edu.ucsal.campus.repository.CursoRepository;
import br.edu.ucsal.campus.repository.EntidadeEstudantilRepository;
import br.edu.ucsal.campus.repository.ProfessorRepository;
import br.edu.ucsal.campus.repository.PublicacaoRepository;
import br.edu.ucsal.campus.repository.UsuarioRepository;
import br.edu.ucsal.campus.security.AutorizacaoEntidade;
import br.edu.ucsal.campus.security.UsuarioAutenticado;
import br.edu.ucsal.campus.security.moderacao.Coordenador;
import br.edu.ucsal.campus.security.moderacao.FonteInstitucional;
import br.edu.ucsal.campus.security.moderacao.FonteModeracao;
import br.edu.ucsal.campus.security.moderacao.Moderacoes;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static br.edu.ucsal.campus.Fixtures.comId;
import static br.edu.ucsal.campus.Fixtures.curso;
import static br.edu.ucsal.campus.Fixtures.logado;
import static br.edu.ucsal.campus.Fixtures.usuario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Publicações moderadas pela hierarquia: coordenação de vários cursos e moderação institucional. */
class PublicacaoServiceTest {

    private static final Long SOFTWARE = 1L;
    private static final Long DIREITO = 2L;
    private static final Long MEDICINA = 3L;

    // Coordena Engenharia de Software e Direito
    private static final FonteModeracao COORDENACAO = usuario -> usuario.isCoordenador()
            ? Stream.of(new Coordenador(List.of(SOFTWARE, DIREITO)))
            : Stream.empty();

    private final PublicacaoRepository publicacaoRepository = mock(PublicacaoRepository.class);
    private final AlunoRepository alunoRepository = mock(AlunoRepository.class);

    private final PublicacaoService service = new PublicacaoService(
            publicacaoRepository,
            mock(UsuarioRepository.class),
            mock(ProfessorRepository.class),
            alunoRepository,
            mock(CursoRepository.class),
            mock(EntidadeEstudantilRepository.class),
            mock(AutorizacaoEntidade.class),
            new Moderacoes(List.of(new FonteInstitucional(), COORDENACAO)),
            mock(AuditoriaService.class));

    private final UsuarioAutenticado coordenador = logado(5L, Papel.PROFESSOR, Papel.COORDENADOR);

    @Test
    void coordenadorConsultaTodosOsCursosQueCoordena() {
        when(publicacaoRepository.pesquisarPorCurso(any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(Page.empty());

        service.pesquisarAdministrativamente(null, coordenador, Pageable.unpaged());

        verify(publicacaoRepository).pesquisarPorCurso(
                isNull(), isNull(), isNull(), eq(Set.of(SOFTWARE, DIREITO)),
                eq(PublicoPublicacao.GERAL), eq(TipoAutorPublicacao.COORDENADOR), isNull(), any());
    }

    @Test
    void coordenadorFiltraUmDosSeusCursosMasNaoCursoAlheio() {
        when(publicacaoRepository.pesquisarPorCurso(any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(Page.empty());

        service.pesquisarAdministrativamente(filtroDoCurso(DIREITO), coordenador, Pageable.unpaged());
        verify(publicacaoRepository).pesquisarPorCurso(
                any(), any(), any(), eq(Set.of(DIREITO)), any(), any(), any(), any());

        assertThatThrownBy(() -> service.pesquisarAdministrativamente(
                filtroDoCurso(MEDICINA), coordenador, Pageable.unpaged()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void caexConsultaTudoEQuemNaoModeraNaoConsulta() {
        when(publicacaoRepository.pesquisarAdministrativamente(any(), any(), any(), any(), any(), any()))
                .thenReturn(Page.empty());

        service.pesquisarAdministrativamente(null, logado(1L, Papel.CAEX), Pageable.unpaged());
        verify(publicacaoRepository).pesquisarAdministrativamente(any(), any(), any(), any(), any(), any());

        assertThatThrownBy(() -> service.pesquisarAdministrativamente(
                null, logado(9L, Papel.ALUNO), Pageable.unpaged()))
                .isInstanceOf(AccessDeniedException.class);
        verify(publicacaoRepository, never()).pesquisarPorCurso(any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void publicacaoEspecificaEhVistaPelaCoordenacaoDeQualquerCursoQueEleCoordena() {
        when(publicacaoRepository.findByIdAndAtivaTrue(50L)).thenReturn(Optional.of(publicacaoPara(50L, DIREITO)));
        when(publicacaoRepository.findByIdAndAtivaTrue(60L)).thenReturn(Optional.of(publicacaoPara(60L, MEDICINA)));

        assertThat(service.buscarPorId(50L, coordenador).id()).isEqualTo(50L);
        assertThatThrownBy(() -> service.buscarPorId(60L, coordenador))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(service.buscarPorId(60L, logado(1L, Papel.ADMIN)).id()).isEqualTo(60L);
    }

    private static DTOPublicacaoFiltro filtroDoCurso(Long cursoId) {
        return new DTOPublicacaoFiltro(null, null, null, cursoId, null);
    }

    private static Publicacao publicacaoPara(Long id, Long cursoId) {
        Publicacao publicacao = comId(new Publicacao(), id);
        publicacao.setAutor(usuario(70L));
        publicacao.setTipoAutor(TipoAutorPublicacao.PROFESSOR);
        publicacao.setPublico(PublicoPublicacao.CURSO_ESPECIFICO);
        publicacao.setCursoDestino(curso(cursoId));
        publicacao.setTitulo("Aviso");
        publicacao.setConteudo("Conteúdo");
        return publicacao;
    }
}
