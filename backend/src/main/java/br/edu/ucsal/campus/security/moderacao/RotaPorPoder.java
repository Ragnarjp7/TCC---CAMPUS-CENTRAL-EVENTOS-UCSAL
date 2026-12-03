package br.edu.ucsal.campus.security.moderacao;

import br.edu.ucsal.campus.security.UsuarioAutenticado;

import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

/**
 * Libera rotas pelo poder de moderação, e não por uma lista de papéis.
 *
 * Assim o {@code SecurityConfig} não precisa saber quais perfis existem: quem tem cada poder
 * é decidido só pelas filhas de {@link Moderacao}. Dar um poder novo a um perfil (ou criar um perfil)
 * não exige mexer nas rotas.
 */
@Component
public class RotaPorPoder {

    private final Moderacoes moderacoes;

    public RotaPorPoder(Moderacoes moderacoes) {
        this.moderacoes = moderacoes;
    }

    /** Exige o poder em algum alcance; o alvo exato (curso, entidade) é conferido no serviço. */
    public AuthorizationManager<RequestAuthorizationContext> exige(Poder poder) {
        return (autenticacao, contexto) -> new AuthorizationDecision(
                autenticacao.get() != null
                        && autenticacao.get().getPrincipal() instanceof UsuarioAutenticado usuario
                        && moderacoes.de(usuario).exerce(poder));
    }
}
