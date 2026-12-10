package br.edu.ucsal.campus.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "vagas_estagio")
public class VagaEstagio {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, length=180) private String titulo;
    @Column(nullable=false, length=150) private String empresa;
    @Column(nullable=false, columnDefinition="TEXT") private String descricao;
    @Column(length=180) private String localidade;
    @Column(length=30) private String modalidade;
    @Column(name="link_inscricao", nullable=false, length=1000) private String linkInscricao;
    @Column(name="data_limite") private LocalDate dataLimite;
    @Column(nullable=false) private boolean ativa = true;
    @Column(name="criada_em", nullable=false) private LocalDateTime criadaEm = LocalDateTime.now();
    public VagaEstagio() {}
    public Long getId(){return id;} public String getTitulo(){return titulo;} public void setTitulo(String v){titulo=v;}
    public String getEmpresa(){return empresa;} public void setEmpresa(String v){empresa=v;} public String getDescricao(){return descricao;} public void setDescricao(String v){descricao=v;}
    public String getLocalidade(){return localidade;} public void setLocalidade(String v){localidade=v;} public String getModalidade(){return modalidade;} public void setModalidade(String v){modalidade=v;}
    public String getLinkInscricao(){return linkInscricao;} public void setLinkInscricao(String v){linkInscricao=v;} public LocalDate getDataLimite(){return dataLimite;} public void setDataLimite(LocalDate v){dataLimite=v;}
    public boolean isAtiva(){return ativa;} public void setAtiva(boolean v){ativa=v;} public LocalDateTime getCriadaEm(){return criadaEm;}
}
