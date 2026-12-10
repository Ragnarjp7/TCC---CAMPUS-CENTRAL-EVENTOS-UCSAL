package br.edu.ucsal.campus.dto;
import br.edu.ucsal.campus.model.VagaEstagio;
import java.time.LocalDate;
import java.time.LocalDateTime;
public record DTOVagaEstagioResponse(Long id, String titulo, String empresa, String descricao, String localidade, String modalidade, String linkInscricao, LocalDate dataLimite, LocalDateTime criadaEm) {
 public static DTOVagaEstagioResponse de(VagaEstagio v){return new DTOVagaEstagioResponse(v.getId(),v.getTitulo(),v.getEmpresa(),v.getDescricao(),v.getLocalidade(),v.getModalidade(),v.getLinkInscricao(),v.getDataLimite(),v.getCriadaEm());}
}
