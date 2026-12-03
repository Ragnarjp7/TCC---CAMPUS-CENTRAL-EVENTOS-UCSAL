package br.edu.ucsal.campus.security;

import br.edu.ucsal.campus.model.enums.Papel;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.AuthenticationException;

import static br.edu.ucsal.campus.Fixtures.logado;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UsuarioAutenticadoTest {

    @Test
    void caexEAdminSaoGestaoInstitucional() {
        assertThat(logado(1L, Papel.CAEX).isGestaoInstitucional()).isTrue();
        assertThat(logado(1L, Papel.ADMIN).isGestaoInstitucional()).isTrue();
        assertThat(logado(1L, Papel.COORDENADOR).isGestaoInstitucional()).isFalse();
        assertThat(logado(1L, Papel.ALUNO).isGestaoInstitucional()).isFalse();
    }

    // RF27: sem entidade, cadastram evento professor, coordenador, CAEX e ADMIN (nunca aluno)
    @Test
    void institucionaisPodemCriarEventoSemEntidade() {
        assertThat(logado(1L, Papel.PROFESSOR).isInstitucional()).isTrue();
        assertThat(logado(1L, Papel.COORDENADOR).isInstitucional()).isTrue();
        assertThat(logado(1L, Papel.CAEX).isInstitucional()).isTrue();
        assertThat(logado(1L, Papel.ADMIN).isInstitucional()).isTrue();
        assertThat(logado(1L, Papel.ALUNO).isInstitucional()).isFalse();
        assertThat(logado(1L, Papel.CEPRO).isInstitucional()).isFalse();
    }

    @Test
    void papeisNulosViramConjuntoVazio() {
        UsuarioAutenticado usuario = new UsuarioAutenticado(1L, "a@b.c", null);

        assertThat(usuario.papeis()).isEmpty();
        assertThat(usuario.isAluno()).isFalse();
    }

    @Test
    void exigirFalhaSemUsuario() {
        assertThatThrownBy(() -> UsuarioAutenticado.exigir(null))
                .isInstanceOf(AuthenticationException.class);
    }
}
