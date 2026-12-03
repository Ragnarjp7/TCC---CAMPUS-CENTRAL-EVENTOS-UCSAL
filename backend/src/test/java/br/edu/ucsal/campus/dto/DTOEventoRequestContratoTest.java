package br.edu.ucsal.campus.dto;

import br.edu.ucsal.campus.model.Categoria;
import br.edu.ucsal.campus.model.Evento;
import br.edu.ucsal.campus.service.EventoPropostaValidador;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import static br.edu.ucsal.campus.Fixtures.comId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * Contrato com o app: o corpo de POST /eventos montado por
 * frontend/src/features/events/mappers/eventoRequestMapper.ts precisa ser lido pelo DTOEventoRequest
 * e passar nas regras do formulário CAEX. Se um lado mudar o formato, este teste quebra.
 */
class DTOEventoRequestContratoTest {

    private static final String DATA_FUTURA = LocalDate.now().plusDays(30).toString();

    // Mesmo formato que o app envia (datas e horários separados, enums em maiúsculas)
    private static final String CORPO_DO_APP = """
            {
              "entidadeId": 1,
              "categoriaId": 3,
              "proposta": "{\\"versao\\":1}",
              "titulo": "Hackathon",
              "descricao": "Texto",
              "local": "Campus da UCSAL - Pituaçu · Lab 3",
              "dataInicio": "%1$s",
              "dataFim": "%1$s",
              "horaInicio": "08:30:00",
              "horaFim": "20:00:00",
              "modalidade": "presencial",
              "capacidade": 50,
              "proponenteNome": "Maria",
              "proponenteCpf": "529.982.247-25",
              "proponenteEmail": "m@ucsal.br",
              "proponenteTelefone": "(71) 99999-0000",
              "proponenteLattes": "lattes.cnpq.br/1",
              "proponenteMiniCurriculo": "Aluna",
              "caracterizacaoAtividade": "Maratona",
              "areaTematica": "TECNOLOGIA_PRODUCAO",
              "abrangencia": "LOCAL",
              "tipoExtensao": "INICIACAO",
              "apresentacao": "Texto",
              "publicarNoCampus": true,
              "objetivoGeral": "OG",
              "objetivosEspecificos": "OE",
              "publicoAlvo": "Alunos",
              "tipoLocal": "CAMPUS_PITUACU",
              "localDetalhe": null,
              "espacoRealizacao": "LABORATORIO",
              "especificacaoEspaco": "Lab 3 · 2 espaço(s)",
              "faixaVagas": "ATE_50",
              "recursos": ["PROJETOR", "OUTRO"],
              "recursosOutro": "Tablet",
              "diasHorarios": "Sábado",
              "programacao": "Prog",
              "emiteCertificado": true,
              "tipoInvestimento": "PAGO",
              "valor": 1234.56,
              "linkPecasPublicitarias": null,
              "observacoes": null,
              "autorizacaoLgpd": true
            }
            """.formatted(DATA_FUTURA);

    @Test
    void corpoEnviadoPeloAppViraEventoValido() {
        DTOEventoRequest request = JsonMapper.builder().build().readValue(CORPO_DO_APP, DTOEventoRequest.class);

        Evento evento = request.toEvento();
        evento.setCategoria(comId(new Categoria(), request.categoriaId()));

        assertThat(evento.getDataInicio()).isEqualTo(LocalDate.parse(DATA_FUTURA));
        assertThat(evento.getHoraInicio()).isEqualTo(LocalTime.of(8, 30));
        assertThat(evento.getFaixaVagas()).isEqualTo(Evento.FaixaVagas.ATE_50);
        assertThat(evento.getRecursos()).containsExactlyInAnyOrder(
                Evento.RecursoAudiovisual.PROJETOR, Evento.RecursoAudiovisual.OUTRO);
        assertThat(evento.getValor()).isEqualByComparingTo(new BigDecimal("1234.56"));

        assertThatCode(() -> new EventoPropostaValidador().validar(evento)).doesNotThrowAnyException();
    }
}
