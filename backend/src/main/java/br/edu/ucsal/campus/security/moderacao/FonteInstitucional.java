package br.edu.ucsal.campus.security.moderacao;

import br.edu.ucsal.campus.model.enums.Papel;
import br.edu.ucsal.campus.security.UsuarioAutenticado;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** Admin e CAEX vêm direto do papel global do usuário (sem consulta ao banco). */
@Component
public class FonteInstitucional implements FonteModeracao {

    private static final Map<Papel, Supplier<Moderacao>> POR_PAPEL = Map.of(
            Papel.ADMIN, Admin::new,
            Papel.CAEX, Caex::new
    );

    @Override
    public Stream<Moderacao> para(UsuarioAutenticado usuario) {
        return usuario.papeis().stream()
                .map(POR_PAPEL::get)
                .filter(Objects::nonNull)
                .map(Supplier::get);
    }
}
