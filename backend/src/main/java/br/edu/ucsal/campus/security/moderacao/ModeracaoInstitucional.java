package br.edu.ucsal.campus.security.moderacao;

import br.edu.ucsal.campus.model.Curso;

import java.util.EnumSet;

/** Moderação da instituição inteira: todos os poderes, em todos os cursos e entidades. */
public abstract class ModeracaoInstitucional extends Moderacao {

    protected ModeracaoInstitucional() {
        super(EnumSet.allOf(Poder.class));
    }

    @Override
    protected boolean alcanca(Curso curso) {
        return true;
    }

    @Override
    protected boolean alcancaInstituicao() {
        return true;
    }
}
