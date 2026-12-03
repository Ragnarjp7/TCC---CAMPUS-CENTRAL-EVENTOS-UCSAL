package br.edu.ucsal.campus.security.moderacao;

import br.edu.ucsal.campus.security.UsuarioAutenticado;

import java.util.stream.Stream;

/**
 * Descobre quais moderações de um tipo o usuário exerce. Cada filha de {@link Moderacao}
 * tem a sua fonte (um @Component); o {@link Moderacoes} junta todas.
 */
@FunctionalInterface
public interface FonteModeracao {

    Stream<Moderacao> para(UsuarioAutenticado usuario);
}
