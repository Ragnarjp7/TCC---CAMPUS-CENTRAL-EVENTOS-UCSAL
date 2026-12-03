package br.edu.ucsal.campus.dto;

import br.edu.ucsal.campus.model.Evento;
import br.edu.ucsal.campus.model.Usuario;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

// RF29 - Evento como o CAEX analisa.
// Inclui informações do responsável, entidade e proposta completa.
public record DTOEventoAnaliseResponse(
        Long id,
        String titulo,
        String descricao,
        String local,
        LocalDate dataInicio,
        LocalDate dataFim,
        LocalTime horaInicio,
        LocalTime horaFim,
        String modalidade,
        Evento.StatusEvento status,
        Integer capacidade,
        Long categoriaId,
        String categoriaNome,
        Long entidadeId,
        String entidadeNome,
        Long responsavelId,
        String responsavelNome,
        String responsavelEmail,
        String observacaoCaex,
        String proposta,
        LocalDateTime criadoEm,
        LocalDateTime enviadoEm
) {

    public static DTOEventoAnaliseResponse de(Evento e) {
        boolean temEntidade = e.getEntidade() != null;
        boolean temCategoria = e.getCategoria() != null;

        Usuario responsavel = e.getCriadoPor();

        return new DTOEventoAnaliseResponse(
                e.getId(),
                e.getTitulo(),
                e.getDescricao(),
                e.getLocal(),
                e.getDataInicio(),
                e.getDataFim(),
                e.getHoraInicio(),
                e.getHoraFim(),
                e.getModalidade(),
                e.getStatus(),
                e.getCapacidade(),
                temCategoria ? e.getCategoria().getId() : null,
                temCategoria ? e.getCategoria().getNome() : null,
                temEntidade ? e.getEntidade().getId() : null,
                temEntidade ? e.getEntidade().getNome() : null,
                responsavel != null ? responsavel.getId() : null,
                responsavel != null ? responsavel.getNome() : null,
                responsavel != null ? responsavel.getEmail() : null,
                e.getObservacaoCaex(),
                e.getProposta(),
                e.getCriadoEm(),
                e.getEnviadoEm()
        );
    }
}
