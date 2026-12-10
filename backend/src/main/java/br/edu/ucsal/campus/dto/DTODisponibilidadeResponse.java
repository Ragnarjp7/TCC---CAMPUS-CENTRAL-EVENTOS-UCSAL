package br.edu.ucsal.campus.dto;

import br.edu.ucsal.campus.model.DisponibilidadeSemanal;
import java.time.DayOfWeek;
import java.time.LocalTime;

public record DTODisponibilidadeResponse(
        Long id, DayOfWeek diaSemana, LocalTime horaInicio, LocalTime horaFim) {
    public static DTODisponibilidadeResponse de(DisponibilidadeSemanal d) {
        return new DTODisponibilidadeResponse(d.getId(), d.getDiaSemana(), d.getHoraInicio(), d.getHoraFim());
    }
}
