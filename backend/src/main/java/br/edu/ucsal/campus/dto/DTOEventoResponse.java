package br.edu.ucsal.campus.dto;

import br.edu.ucsal.campus.model.Evento;

import java.time.LocalDate;
import java.time.LocalTime;

// Evento exibido nas consultas, listas, filtros e detalhes.
public record DTOEventoResponse(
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
        long inscritos,
        Long categoriaId,
        String categoriaNome,
        Long entidadeId,
        String entidadeNome,
        Boolean inscrito
) {

    public static DTOEventoResponse de(
            Evento e,
            long inscritos,
            Boolean inscrito
    ) {
        boolean temEntidade = e.getEntidade() != null;
        boolean temCategoria = e.getCategoria() != null;

        return new DTOEventoResponse(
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
                inscritos,
                temCategoria ? e.getCategoria().getId() : null,
                temCategoria ? e.getCategoria().getNome() : null,
                temEntidade ? e.getEntidade().getId() : null,
                temEntidade ? e.getEntidade().getNome() : null,
                inscrito
        );
    }
}
