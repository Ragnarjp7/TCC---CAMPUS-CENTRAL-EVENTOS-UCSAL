package br.edu.ucsal.campus.dto;

import br.edu.ucsal.campus.model.enums.TipoEntidade;

/** Cadastro de entidade estudantil. {@code tipo} ausente = liga acadêmica. */
public record DTOEntidadeEstudantilRequest(
        String nome,
        String descricao,
        TipoEntidade tipo,
        Long cursoId,
        Long orientadorId,
        Long alunoResponsavelId
) {
}
