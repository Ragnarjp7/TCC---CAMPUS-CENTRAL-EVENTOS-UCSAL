package br.edu.ucsal.campus.security;

import br.edu.ucsal.campus.model.enums.Papel;

import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;

import java.util.Set;

/**
 * Usuário logado, montado a partir do token JWT.
 *
 * Concentra as perguntas sobre os papéis globais do usuário, para que os
 * serviços não repitam verificações do tipo {@code papeis().contains(...)}.
 */
public record UsuarioAutenticado(
        Long id,
        String email,
        Set<Papel> papeis
) {

    // Papéis que administram a plataforma (análise de eventos, entidades, alunos)
    private static final Set<Papel> GESTAO_INSTITUCIONAL = Set.of(Papel.CAEX, Papel.ADMIN);

    // Papéis que respondem pela instituição e podem cadastrar eventos sem entidade
    private static final Set<Papel> INSTITUCIONAIS =
            Set.of(Papel.PROFESSOR, Papel.COORDENADOR, Papel.CAEX, Papel.ADMIN);

    public UsuarioAutenticado {
        papeis = papeis == null ? Set.of() : Set.copyOf(papeis);
    }

    /** Garante que existe um usuário logado e o devolve. */
    public static UsuarioAutenticado exigir(UsuarioAutenticado usuario) {
        if (usuario == null || usuario.id() == null) {
            throw new AuthenticationCredentialsNotFoundException("Usuário não autenticado");
        }
        return usuario;
    }

    public boolean temPapel(Papel... alvos) {
        for (Papel papel : alvos) {
            if (papeis.contains(papel)) {
                return true;
            }
        }
        return false;
    }

    public boolean isAluno() {
        return papeis.contains(Papel.ALUNO);
    }

    public boolean isCoordenador() {
        return papeis.contains(Papel.COORDENADOR);
    }

    /** CAEX ou ADMIN. */
    public boolean isGestaoInstitucional() {
        return papeis.stream().anyMatch(GESTAO_INSTITUCIONAL::contains);
    }

    /** Professor, coordenador, CAEX ou ADMIN. */
    public boolean isInstitucional() {
        return papeis.stream().anyMatch(INSTITUCIONAIS::contains);
    }

    public boolean ehOUsuario(Long usuarioId) {
        return usuarioId != null && usuarioId.equals(id);
    }
}
