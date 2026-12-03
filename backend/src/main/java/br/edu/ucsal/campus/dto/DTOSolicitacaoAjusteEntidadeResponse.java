package br.edu.ucsal.campus.dto;

import br.edu.ucsal.campus.model.SolicitacaoAjusteEntidade;
import br.edu.ucsal.campus.model.enums.StatusAjusteEntidade;

import java.time.LocalDateTime;

public record DTOSolicitacaoAjusteEntidadeResponse(
        Long id,
        Long entidadeId,
        String entidadeNome,
        Long solicitanteId,
        String solicitanteNome,
        Long responsavelRespostaId,
        String responsavelRespostaNome,
        String descricaoAjustes,
        String respostaResponsavel,
        StatusAjusteEntidade status,
        LocalDateTime dataSolicitacao,
        LocalDateTime dataResposta,
        LocalDateTime dataConclusao
) {

    public static DTOSolicitacaoAjusteEntidadeResponse fromEntity(
            SolicitacaoAjusteEntidade solicitacao
    ) {
        return new DTOSolicitacaoAjusteEntidadeResponse(
                solicitacao.getId(),
                solicitacao.getEntidade().getId(),
                solicitacao.getEntidade().getNome(),
                solicitacao.getSolicitante().getId(),
                solicitacao.getSolicitante().getNome(),
                solicitacao.getResponsavelResposta() != null
                        ? solicitacao.getResponsavelResposta().getId()
                        : null,
                solicitacao.getResponsavelResposta() != null
                        ? solicitacao.getResponsavelResposta().getNome()
                        : null,
                solicitacao.getDescricaoAjustes(),
                solicitacao.getRespostaResponsavel(),
                solicitacao.getStatus(),
                solicitacao.getDataSolicitacao(),
                solicitacao.getDataResposta(),
                solicitacao.getDataConclusao()
        );
    }
}
