package br.edu.ucsal.campus.dto;

import jakarta.validation.constraints.NotNull;

/** Membro (vínculo ativo da entidade) que assume a liderança. */
public record DTOTransferirLiderancaRequest(
        @NotNull(message = "Informe o membro que assumirá a liderança")
        Long membroId
) {
}
