package br.edu.ucsal.campus.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record DTODisponibilidadeRequest(
        DayOfWeek diaSemana, LocalTime horaInicio, LocalTime horaFim) {}
