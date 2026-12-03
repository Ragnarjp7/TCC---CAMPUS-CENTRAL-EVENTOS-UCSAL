package br.edu.ucsal.campus.security.moderacao;

import br.edu.ucsal.campus.model.Curso;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;

/** Coordenação de curso: gere alunos, entidades e publicações só dos cursos que coordena (um ou vários). */
public final class Coordenador extends Moderacao {

    private final Set<Long> cursoIds;

    public Coordenador(Collection<Long> cursoIds) {
        super(EnumSet.of(
                Poder.GERIR_ALUNOS,
                Poder.GERIR_ENTIDADES,
                Poder.TRANSFERIR_LIDERANCA,
                Poder.MODERAR_PUBLICACOES));
        this.cursoIds = Set.copyOf(cursoIds);
    }

    @Override
    protected boolean alcanca(Curso curso) {
        return cursoIds.contains(curso.getId());
    }

    @Override
    protected Set<Long> cursos() {
        return cursoIds;
    }
}
