package br.edu.ucsal.campus.dto;

import br.edu.ucsal.campus.model.MembroEntidade;
import br.edu.ucsal.campus.model.enums.Permissao;
import br.edu.ucsal.campus.model.enums.TipoEntidade;

import java.util.Set;

// Vínculo ativo do usuário com uma entidade; cargo nulo = membro padrão
public record DTOVinculoEntidadeResponse(
        Long entidadeId,
        String entidadeNome,
        TipoEntidade entidadeTipo,
        Long cargoId,
        String cargoNome,
        Set<Permissao> permissoes
) {
    public static DTOVinculoEntidadeResponse de(MembroEntidade membro) {
        boolean temCargo = membro.getCargo() != null;
        return new DTOVinculoEntidadeResponse(
                membro.getEntidade().getId(),
                membro.getEntidade().getNome(),
                membro.getEntidade().getTipo(),
                temCargo ? membro.getCargo().getId() : null,
                temCargo ? membro.getCargo().getNome() : null,
                temCargo ? Set.copyOf(membro.getCargo().getPermissoes()) : Set.of()
        );
    }
}
