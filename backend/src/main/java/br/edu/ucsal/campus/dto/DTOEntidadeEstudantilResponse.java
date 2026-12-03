package br.edu.ucsal.campus.dto;

import br.edu.ucsal.campus.model.EntidadeEstudantil;
import br.edu.ucsal.campus.model.enums.StatusEntidade;
import br.edu.ucsal.campus.model.enums.TipoEntidade;

public record DTOEntidadeEstudantilResponse(
        Long id,
        String nome,
        String descricao,
        TipoEntidade tipo,
        StatusEntidade status,
        Long cursoId,
        String cursoNome,
        Long orientadorId,
        String orientadorNome,
        Long alunoResponsavelId,
        String alunoResponsavelNome,
        String alunoResponsavelEmail,
        String alunoResponsavelMatricula
) {

    public static DTOEntidadeEstudantilResponse de(EntidadeEstudantil entidade) {
        return new DTOEntidadeEstudantilResponse(
                entidade.getId(),
                entidade.getNome(),
                entidade.getDescricao(),
                entidade.getTipo(),
                entidade.getStatus(),
                entidade.getCurso().getId(),
                entidade.getCurso().getNome(),
                entidade.getOrientador() != null
                        ? entidade.getOrientador().getId()
                        : null,
                entidade.getOrientador() != null
                        ? entidade.getOrientador().getUsuario().getNome()
                        : null,
                entidade.getAlunoResponsavel() != null
                        ? entidade.getAlunoResponsavel().getId()
                        : null,
                entidade.getAlunoResponsavel() != null
                        ? entidade.getAlunoResponsavel().getUsuario().getNome()
                        : null,
                entidade.getAlunoResponsavel() != null
                        ? entidade.getAlunoResponsavel().getUsuario().getEmail()
                        : null,
                entidade.getAlunoResponsavel() != null
                        ? entidade.getAlunoResponsavel().getMatricula()
                        : null
        );
    }
}
