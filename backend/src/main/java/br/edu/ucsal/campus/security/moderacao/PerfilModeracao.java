package br.edu.ucsal.campus.security.moderacao;

import br.edu.ucsal.campus.model.Curso;
import br.edu.ucsal.campus.model.EntidadeEstudantil;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Todas as moderações de um usuário (ex.: coordenador de dois cursos que também é CAEX).
 * Basta uma delas permitir.
 */
public record PerfilModeracao(List<Moderacao> moderacoes) {

    public PerfilModeracao {
        moderacoes = List.copyOf(moderacoes);
    }

    public boolean pode(Poder poder) {
        return alguma(m -> m.pode(poder));
    }

    public boolean pode(Poder poder, Curso curso) {
        return alguma(m -> m.pode(poder, curso));
    }

    public boolean pode(Poder poder, EntidadeEstudantil entidade) {
        return alguma(m -> m.pode(poder, entidade));
    }

    /**
     * Tem o poder em algum alcance (instituição, cursos ou entidades). Serve para liberar a rota;
     * o alvo específico continua sendo conferido no serviço com {@code pode(poder, alvo)}.
     */
    public boolean exerce(Poder poder) {
        return alguma(m -> m.poderes().contains(poder));
    }

    /** Todos os poderes que o usuário exerce em algum alcance (para o app decidir o que mostrar). */
    public Set<Poder> poderes() {
        return moderacoes.stream()
                .flatMap(m -> m.poderes().stream())
                .collect(Collectors.toUnmodifiableSet());
    }

    /** União dos cursos sob o poder, somando todas as moderações do usuário. */
    public Set<Long> cursosSob(Poder poder) {
        return moderacoes.stream()
                .flatMap(m -> m.cursosSob(poder).stream())
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Monta uma consulta pelo alcance do poder, para o filtro acontecer no banco e não na memória:
     * quem alcança a instituição consulta tudo; quem alcança cursos, só os seus; os demais, nada.
     */
    public <T> T consultar(
            Poder poder,
            Supplier<T> tudo,
            Function<Set<Long>, T> porCursos,
            Supplier<T> nada) {

        if (pode(poder)) {
            return tudo.get();
        }
        Set<Long> cursos = cursosSob(poder);
        return cursos.isEmpty() ? nada.get() : porCursos.apply(cursos);
    }

    public void exigir(Poder poder, String negacao) {
        exigir(pode(poder), negacao);
    }

    public void exigir(Poder poder, Curso curso, String negacao) {
        exigir(pode(poder, curso), negacao);
    }

    public void exigir(Poder poder, EntidadeEstudantil entidade, String negacao) {
        exigir(pode(poder, entidade), negacao);
    }

    private boolean alguma(Predicate<Moderacao> regra) {
        return moderacoes.stream().anyMatch(regra);
    }

    private static void exigir(boolean permitido, String negacao) {
        if (!permitido) {
            throw new AccessDeniedException(negacao);
        }
    }
}
