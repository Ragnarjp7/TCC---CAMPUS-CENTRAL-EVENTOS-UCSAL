package br.edu.ucsal.campus.security.moderacao;

import br.edu.ucsal.campus.model.Curso;
import br.edu.ucsal.campus.model.EntidadeEstudantil;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Set;

import static br.edu.ucsal.campus.Fixtures.curso;
import static br.edu.ucsal.campus.Fixtures.entidadeDoCurso;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Hierarquia de moderação: o que cada perfil pode e até onde. */
class ModeracaoTest {

    private final Curso software = curso(1L);
    private final Curso direito = curso(2L);
    private final EntidadeEstudantil ligaDeSoftware = entidadeDoCurso(10L, software);
    private final EntidadeEstudantil atleticaDeDireito = entidadeDoCurso(20L, direito);

    @Test
    void adminECaexTemTodosOsPoderesEmQualquerCurso() {
        for (Moderacao institucional : List.of(new Admin(), new Caex())) {
            for (Poder poder : Poder.values()) {
                assertThat(institucional.pode(poder, direito)).isTrue();
                assertThat(institucional.pode(poder, ligaDeSoftware)).isTrue();
            }
        }
    }

    @Test
    void coordenadorSoAlcancaOsCursosQueCoordena() {
        Coordenador coordenador = new Coordenador(List.of(software.getId()));

        assertThat(coordenador.pode(Poder.GERIR_ALUNOS, software)).isTrue();
        assertThat(coordenador.pode(Poder.GERIR_ALUNOS, direito)).isFalse();
        assertThat(coordenador.pode(Poder.GERIR_ENTIDADES, ligaDeSoftware)).isTrue();
        assertThat(coordenador.pode(Poder.GERIR_ENTIDADES, atleticaDeDireito)).isFalse();
        assertThat(coordenador.pode(Poder.TRANSFERIR_LIDERANCA, ligaDeSoftware)).isTrue();
    }

    @Test
    void soAModeracaoInstitucionalAlcancaAInstituicaoInteira() {
        Coordenador coordenador = new Coordenador(List.of(software.getId()));

        assertThat(new Caex().pode(Poder.MODERAR_PUBLICACOES)).isTrue();
        assertThat(new Admin().pode(Poder.ANALISAR_EVENTOS)).isTrue();
        // publicações gerais e análise de eventos não estão ao alcance da coordenação
        assertThat(coordenador.pode(Poder.MODERAR_PUBLICACOES)).isFalse();
        assertThat(coordenador.pode(Poder.ANALISAR_EVENTOS)).isFalse();
        assertThat(coordenador.pode(Poder.MODERAR_PUBLICACOES, software)).isTrue();
    }

    @Test
    void perfilSomaOsCursosDeTodasAsCoordenacoes() {
        PerfilModeracao perfil = new PerfilModeracao(List.of(
                new Coordenador(List.of(software.getId())),
                new Coordenador(List.of(direito.getId())),
                new LiderancaEstudantil(List.of(ligaDeSoftware.getId()))));

        assertThat(perfil.cursosSob(Poder.MODERAR_PUBLICACOES))
                .containsExactlyInAnyOrder(software.getId(), direito.getId());
        assertThat(perfil.cursosSob(Poder.ANALISAR_EVENTOS)).isEmpty();
        assertThat(perfil.pode(Poder.MODERAR_PUBLICACOES, direito)).isTrue();
    }

    @Test
    void consultaEscolheOEscopoPeloAlcance() {
        PerfilModeracao caex = new PerfilModeracao(List.of(new Caex()));
        PerfilModeracao coordenacao = new PerfilModeracao(List.of(new Coordenador(List.of(software.getId()))));
        PerfilModeracao ninguem = new PerfilModeracao(List.of());

        assertThat(consultarAlunos(caex)).isEqualTo("todos");
        assertThat(consultarAlunos(coordenacao)).isEqualTo("cursos " + Set.of(software.getId()));
        assertThat(consultarAlunos(ninguem)).isEqualTo("nada");
    }

    private static String consultarAlunos(PerfilModeracao perfil) {
        return perfil.consultar(Poder.GERIR_ALUNOS, () -> "todos", cursos -> "cursos " + cursos, () -> "nada");
    }

    @Test
    void liderancaSoTransfereALiderancaDaPropriaEntidade() {
        LiderancaEstudantil lideranca = new LiderancaEstudantil(List.of(ligaDeSoftware.getId()));

        assertThat(lideranca.pode(Poder.TRANSFERIR_LIDERANCA, ligaDeSoftware)).isTrue();
        assertThat(lideranca.pode(Poder.TRANSFERIR_LIDERANCA, atleticaDeDireito)).isFalse();
        // não gere alunos nem aprova entidades, nem as do próprio curso
        assertThat(lideranca.pode(Poder.GERIR_ALUNOS, software)).isFalse();
        assertThat(lideranca.pode(Poder.GERIR_ENTIDADES, ligaDeSoftware)).isFalse();
    }

    @Test
    void perfilPermiteQuandoAlgumaModeracaoPermite() {
        PerfilModeracao perfil = new PerfilModeracao(List.of(
                new Coordenador(List.of(software.getId())),
                new LiderancaEstudantil(List.of(atleticaDeDireito.getId()))));

        assertThat(perfil.pode(Poder.GERIR_ALUNOS, software)).isTrue();
        assertThat(perfil.pode(Poder.TRANSFERIR_LIDERANCA, atleticaDeDireito)).isTrue();
        assertThat(perfil.pode(Poder.GERIR_ALUNOS, direito)).isFalse();
    }

    @Test
    void perfilSemModeracaoNegaTudoComAMensagemInformada() {
        PerfilModeracao semModeracao = new PerfilModeracao(List.of());

        assertThatThrownBy(() -> semModeracao.exigir(Poder.GERIR_ALUNOS, software, "Fora do alcance"))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Fora do alcance");
        assertThatCode(() -> new PerfilModeracao(List.of(new Caex()))
                .exigir(Poder.GERIR_ALUNOS, software, "x"))
                .doesNotThrowAnyException();
    }
}
