package br.edu.ucsal.campus.security.moderacao;

import br.edu.ucsal.campus.security.UsuarioAutenticado;

import org.springframework.stereotype.Component;

import java.util.List;

/** Ponto de entrada dos serviços: monta o {@link PerfilModeracao} do usuário a partir de todas as fontes. */
@Component
public class Moderacoes {

    private final List<FonteModeracao> fontes;

    public Moderacoes(List<FonteModeracao> fontes) {
        this.fontes = List.copyOf(fontes);
    }

    public PerfilModeracao de(UsuarioAutenticado usuario) {
        UsuarioAutenticado.exigir(usuario);
        return new PerfilModeracao(
                fontes.stream().flatMap(fonte -> fonte.para(usuario)).toList());
    }
}
