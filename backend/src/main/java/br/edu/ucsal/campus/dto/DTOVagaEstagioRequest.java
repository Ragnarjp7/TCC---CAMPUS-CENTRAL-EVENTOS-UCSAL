package br.edu.ucsal.campus.dto;
import java.time.LocalDate;
public record DTOVagaEstagioRequest(String titulo, String empresa, String descricao, String localidade, String modalidade, String linkInscricao, LocalDate dataLimite) {}
