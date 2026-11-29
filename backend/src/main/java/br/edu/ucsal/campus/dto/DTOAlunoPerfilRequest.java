package br.edu.ucsal.campus.dto;

import jakarta.validation.constraints.Size;

public record DTOAlunoPerfilRequest(

        @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres")
        String nome,

        @Size(max = 500, message = "A descrição deve ter no máximo 500 caracteres")
        String descricao

) {
}
