package br.edu.ucsal.campus.model;

import br.edu.ucsal.campus.model.enums.Permissao;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static br.edu.ucsal.campus.Fixtures.cargo;
import static br.edu.ucsal.campus.Fixtures.entidade;
import static br.edu.ucsal.campus.Fixtures.membro;
import static br.edu.ucsal.campus.Fixtures.presidencia;
import static org.assertj.core.api.Assertions.assertThat;

/** Regras de hierarquia dentro da entidade (anti-escalada de privilégio). */
class MembroEntidadeRegrasTest {

    private final EntidadeEstudantil entidade = entidade(1L);
    private final MembroEntidade presidente = membro(1L, 10L, entidade, presidencia(1L, entidade));
    private final MembroEntidade diretor = membro(2L, 20L, entidade,
            cargo(2L, entidade, "Diretor", Permissao.GERENCIAR_CARGOS, Permissao.GERENCIAR_MEMBROS, Permissao.PUBLICAR));
    private final MembroEntidade membroSemCargo = membro(3L, 30L, entidade, null);

    @Test
    void presidenciaTemTodasAsPermissoesEConcedeQualquerUma() {
        assertThat(presidente.isPresidente()).isTrue();
        assertThat(presidente.getPermissoes()).containsExactlyInAnyOrderElementsOf(EnumSet.allOf(Permissao.class));
        assertThat(presidente.podeConceder(EnumSet.allOf(Permissao.class))).isTrue();
    }

    @Test
    void membroNaoConcedePermissaoQueNaoTem() {
        assertThat(diretor.podeConceder(Set.of(Permissao.PUBLICAR))).isTrue();
        assertThat(diretor.podeConceder(Set.of(Permissao.EMITIR_CERTIFICADO))).isFalse();
        assertThat(membroSemCargo.podeConceder(Set.of(Permissao.PUBLICAR))).isFalse();
    }

    @Test
    void ninguemGerenciaASiMesmo() {
        assertThat(diretor.podeGerenciar(diretor)).isFalse();
        assertThat(presidente.podeGerenciar(presidente)).isFalse();
    }

    @Test
    void ninguemGerenciaAPresidencia() {
        assertThat(diretor.podeGerenciar(presidente)).isFalse();
    }

    @Test
    void naoGerenciaQuemTemPermissoesAMais() {
        MembroEntidade tesoureiro = membro(4L, 40L, entidade,
                cargo(4L, entidade, "Tesoureiro", Permissao.EMITIR_CERTIFICADO));

        assertThat(diretor.podeGerenciar(tesoureiro)).isFalse();
        assertThat(presidente.podeGerenciar(tesoureiro)).isTrue();
    }

    @Test
    void gerenciaQuemEstaAbaixo() {
        assertThat(diretor.podeGerenciar(membroSemCargo)).isTrue();
        assertThat(presidente.podeGerenciar(diretor)).isTrue();
    }

    @Test
    void nomeDaPresidenciaEhReconhecidoSemDiferenciarMaiusculas() {
        assertThat(Cargo.isNomeDaPresidencia("  presidente ")).isTrue();
        assertThat(Cargo.isNomeDaPresidencia("Vice-presidente")).isFalse();
    }
}
