package br.edu.ucsal.campus.security.moderacao;

import br.edu.ucsal.campus.model.Curso;
import br.edu.ucsal.campus.model.EntidadeEstudantil;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;

/**
 * Liderança (presidência) de entidades estudantis: modera só as próprias entidades.
 * Membros e cargos internos seguem as permissões de cargo (AutorizacaoEntidade).
 */
public final class LiderancaEstudantil extends Moderacao {

    private final Set<Long> entidadeIds;

    public LiderancaEstudantil(Collection<Long> entidadeIds) {
        super(EnumSet.of(Poder.TRANSFERIR_LIDERANCA));
        this.entidadeIds = Set.copyOf(entidadeIds);
    }

    @Override
    protected boolean alcanca(Curso curso) {
        return false;
    }

    @Override
    protected boolean alcanca(EntidadeEstudantil entidade) {
        return entidadeIds.contains(entidade.getId());
    }
}
