package br.edu.ucsal.campus.security.moderacao;

import br.edu.ucsal.campus.model.Curso;
import br.edu.ucsal.campus.model.EntidadeEstudantil;

import java.util.Set;

/**
 * Superclasse dos perfis de moderação (Admin, CAEX, Coordenador, Liderança Estudantil).
 *
 * Cada filha só declara QUAIS poderes tem e ATÉ ONDE eles alcançam; a pergunta
 * "pode exercer o poder X sobre Y?" é respondida aqui, igual para todas.
 * Para criar um novo perfil, basta uma nova filha e a sua {@link FonteModeracao}.
 */
public abstract class Moderacao {

    private final Set<Poder> poderes;

    protected Moderacao(Set<Poder> poderes) {
        this.poderes = Set.copyOf(poderes);
    }

    /** Exerce o poder sobre a instituição inteira (sem alvo específico, ex.: publicações gerais). */
    public final boolean pode(Poder poder) {
        return poderes.contains(poder) && alcancaInstituicao();
    }

    public final boolean pode(Poder poder, Curso curso) {
        return poderes.contains(poder) && curso != null && alcanca(curso);
    }

    public final boolean pode(Poder poder, EntidadeEstudantil entidade) {
        return poderes.contains(poder) && entidade != null && alcanca(entidade);
    }

    /** Ids dos cursos sobre os quais exerce o poder (vazio para quem alcança a instituição toda ou nenhum curso). */
    public final Set<Long> cursosSob(Poder poder) {
        return poderes.contains(poder) ? cursos() : Set.of();
    }

    public final Set<Poder> poderes() {
        return poderes;
    }

    /** Cursos sob esta moderação. */
    protected abstract boolean alcanca(Curso curso);

    /** Por padrão, as entidades alcançadas são as dos cursos alcançados. */
    protected boolean alcanca(EntidadeEstudantil entidade) {
        return alcanca(entidade.getCurso());
    }

    /** Por padrão, ninguém alcança a instituição inteira. */
    protected boolean alcancaInstituicao() {
        return false;
    }

    /** Cursos enumeráveis desta moderação, para consultas filtradas por curso. */
    protected Set<Long> cursos() {
        return Set.of();
    }
}
