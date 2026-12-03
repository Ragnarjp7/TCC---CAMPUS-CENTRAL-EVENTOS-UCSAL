package br.edu.ucsal.campus.security.moderacao;

import br.edu.ucsal.campus.model.enums.Papel;
import br.edu.ucsal.campus.security.UsuarioAutenticado;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;

import static br.edu.ucsal.campus.Fixtures.logado;
import static org.assertj.core.api.Assertions.assertThat;

/** A rota pergunta à hierarquia, e não a uma lista de papéis. */
class RotaPorPoderTest {

    // Só a fonte institucional: não precisa de banco
    private final RotaPorPoder rota = new RotaPorPoder(new Moderacoes(List.of(new FonteInstitucional())));

    @Test
    void liberaQuemTemOPoder() {
        assertThat(libera(logado(1L, Papel.CAEX), Poder.ANALISAR_EVENTOS)).isTrue();
        assertThat(libera(logado(2L, Papel.ADMIN), Poder.GERIR_CATEGORIAS)).isTrue();
    }

    @Test
    void negaQuemNaoTemOPoder() {
        assertThat(libera(logado(3L, Papel.ALUNO), Poder.ANALISAR_EVENTOS)).isFalse();
        assertThat(libera(logado(4L, Papel.PROFESSOR), Poder.GERIR_CATEGORIAS)).isFalse();
    }

    @Test
    void negaVisitante() {
        assertThat(rota.exige(Poder.ANALISAR_EVENTOS).authorize(() -> null, null).isGranted()).isFalse();
    }

    private boolean libera(UsuarioAutenticado usuario, Poder poder) {
        Authentication autenticacao = new UsernamePasswordAuthenticationToken(usuario, null, List.of());
        return rota.exige(poder).authorize(() -> autenticacao, null).isGranted();
    }
}
