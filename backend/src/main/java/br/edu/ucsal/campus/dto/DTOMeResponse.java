package br.edu.ucsal.campus.dto;

import br.edu.ucsal.campus.security.moderacao.Poder;
import br.edu.ucsal.campus.model.MembroEntidade;
import br.edu.ucsal.campus.model.Usuario;
import br.edu.ucsal.campus.model.enums.Papel;
import java.util.List;
import java.util.Set;

public record DTOMeResponse(
        Long id,
        String nome,
        String email,
        Set<Papel> papeis,
        List<DTOVinculoEntidadeResponse> entidades,
        List<DTOCursoTag> cursos,
        /** Poderes de moderação em algum alcance: o app mostra as telas a partir deles, sem repetir as regras. */
        Set<Poder> poderes
) {
    public static DTOMeResponse de(
            Usuario usuario,
            List<MembroEntidade> vinculos,
            List<DTOCursoTag> cursos,
            Set<Poder> poderes) {
        return new DTOMeResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                Set.copyOf(usuario.getPapeis()),
                vinculos.stream().map(DTOVinculoEntidadeResponse::de).toList(),
                List.copyOf(cursos),
                Set.copyOf(poderes)
        );
    }
}
