package br.edu.ucsal.campus.dto;

import br.edu.ucsal.campus.model.Certificado;
import br.edu.ucsal.campus.model.Evento;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record DTOCertificadoResponse(
        Long id,
        Long eventoId,
        String nomeEvento,
        LocalDate dataEvento,
        String nomeParticipante,
        String emailDestinatario,
        LocalDateTime dataGeracao,
        boolean emailEnviado
) {

    public static DTOCertificadoResponse de(Certificado certificado) {
        Evento evento = certificado.getPresenca().getEvento();

        return new DTOCertificadoResponse(
                certificado.getId(),
                evento.getId(),
                evento.getTitulo(),
                evento.getDataInicio(),
                certificado.getNomeParticipante(),
                certificado.getEmailDestinatario(),
                certificado.getDataGeracao(),
                certificado.isEmailEnviado()
        );
    }
}
