package br.edu.ucsal.campus.security;

import br.edu.ucsal.campus.model.Usuario;
import br.edu.ucsal.campus.model.enums.Papel;

import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;

import java.util.Set;

/**
 * Usuário logado, montado a partir do token JWT.
 *
 * Concentra as perguntas sobre os papéis globais do usuário, para que os
 * serviços não repitam verificações do tipo {@code papeis().contains(...)}.
 * O que é moderação (CAEX, ADMIN, coordenação, liderança) não é perguntado aqui:
 * fica em {@code security.moderacao}, pelos poderes de cada perfil.
 */
public record UsuarioAutenticado(
        Long id,
        String email,
        Set<Papel> papeis
) {

    // Papéis que respondem pela instituição e podem cadastrar eventos sem entidade
    private static final Set<Papel> INSTITUCIONAIS =
            Set.of(Papel.PROFESSOR, Papel.COORDENADOR, Papel.CAEX, Papel.ADMIN);

    public UsuarioAutenticado {
        papeis = papeis == null ? Set.of() : Set.copyOf(papeis);
    }

    public static UsuarioAutenticado de(Usuario usuario) {
        return new UsuarioAutenticado(usuario.getId(), usuario.getEmail(), Set.copyOf(usuario.getPapeis()));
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

    /** Professor, coordenador, CAEX ou ADMIN. */
    public boolean isInstitucional() {
        return papeis.stream().anyMatch(INSTITUCIONAIS::contains);
    }

    public boolean ehOUsuario(Long usuarioId) {
        return usuarioId != null && usuarioId.equals(id);
    }
}
