package br.edu.ucsal.campus.model;

import br.edu.ucsal.campus.model.enums.Papel;
import br.edu.ucsal.campus.model.enums.TipoAutorPublicacao;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Em nome de quem cada perfil publica, pela ordem de prioridade do enum. */
class TipoAutorPublicacaoTest {

    @Test
    void valeOPapelDeMaiorPrioridade() {
        assertThat(TipoAutorPublicacao.de(Set.of(Papel.ADMIN))).contains(TipoAutorPublicacao.CAEX);
        assertThat(TipoAutorPublicacao.de(Set.of(Papel.PROFESSOR, Papel.COORDENADOR)))
                .contains(TipoAutorPublicacao.COORDENADOR);
        assertThat(TipoAutorPublicacao.de(Set.of(Papel.PROFESSOR))).contains(TipoAutorPublicacao.PROFESSOR);
        assertThat(TipoAutorPublicacao.de(Set.of(Papel.ALUNO))).contains(TipoAutorPublicacao.ENTIDADE);
    }

    @Test
    void perfilSemVozDePublicacaoNaoPublica() {
        assertThat(TipoAutorPublicacao.de(Set.of(Papel.CEPRO))).isEmpty();
        assertThat(TipoAutorPublicacao.de(Set.of())).isEmpty();
    }

    @Test
    void docenciaExigeCadastroDeProfessor() {
        assertThat(TipoAutorPublicacao.COORDENADOR.isDocente()).isTrue();
        assertThat(TipoAutorPublicacao.PROFESSOR.isDocente()).isTrue();
        assertThat(TipoAutorPublicacao.CAEX.isDocente()).isFalse();
        assertThat(TipoAutorPublicacao.ENTIDADE.isDocente()).isFalse();
    }
}
