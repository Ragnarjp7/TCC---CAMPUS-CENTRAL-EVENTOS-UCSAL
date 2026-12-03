package br.edu.ucsal.campus.dto;

import br.edu.ucsal.campus.model.MembroEntidade;
import br.edu.ucsal.campus.model.enums.StatusMembro;

public record DTOMembroEntidadeResponse(
        Long id,
        Long alunoId,
        String alunoNome,
        String alunoEmail,
        String matricula,
        Long entidadeId,
        String entidadeNome,
        StatusMembro status,
        Long cargoId,
        String cargoNome) {
    public static DTOMembroEntidadeResponse de(MembroEntidade membro) {
        return new DTOMembroEntidadeResponse(
                membro.getId(),
                membro.getAluno().getId(),
                membro.getAluno().getUsuario().getNome(),
                membro.getAluno().getUsuario().getEmail(),
                membro.getAluno().getMatricula(),
                membro.getEntidade().getId(),
                membro.getEntidade().getNome(),
                membro.getStatus(),
                membro.getCargo() != null ? membro.getCargo().getId() : null,
                membro.getCargo() != null ? membro.getCargo().getNome() : null);
    }
}