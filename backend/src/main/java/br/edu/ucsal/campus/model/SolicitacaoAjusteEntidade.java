package br.edu.ucsal.campus.model;

import br.edu.ucsal.campus.model.enums.StatusAjusteEntidade;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "solicitacoes_ajuste_entidade")
public class SolicitacaoAjusteEntidade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entidade_id", nullable = false)
    private EntidadeEstudantil entidade;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitante_id", nullable = false)
    private Usuario solicitante;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "responsavel_resposta_id")
    private Usuario responsavelResposta;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String descricaoAjustes;

    @Column(columnDefinition = "TEXT")
    private String respostaResponsavel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusAjusteEntidade status = StatusAjusteEntidade.PENDENTE;

    @Column(nullable = false)
    private LocalDateTime dataSolicitacao;

    private LocalDateTime dataResposta;

    private LocalDateTime dataConclusao;

    public SolicitacaoAjusteEntidade() {}

    @PrePersist
    protected void prePersist() {
        if (dataSolicitacao == null) {
            dataSolicitacao = LocalDateTime.now();
        }

        if (status == null) {
            status = StatusAjusteEntidade.PENDENTE;
        }
    }

    public Long getId() {
        return id;
    }

    public EntidadeEstudantil getEntidade() {
        return entidade;
    }

    public void setEntidade(EntidadeEstudantil entidade) {
        this.entidade = entidade;
    }

    public Usuario getSolicitante() {
        return solicitante;
    }

    public void setSolicitante(Usuario solicitante) {
        this.solicitante = solicitante;
    }

    public Usuario getResponsavelResposta() {
        return responsavelResposta;
    }

    public void setResponsavelResposta(Usuario responsavelResposta) {
        this.responsavelResposta = responsavelResposta;
    }

    public String getDescricaoAjustes() {
        return descricaoAjustes;
    }

    public void setDescricaoAjustes(String descricaoAjustes) {
        this.descricaoAjustes = descricaoAjustes;
    }

    public String getRespostaResponsavel() {
        return respostaResponsavel;
    }

    public void setRespostaResponsavel(String respostaResponsavel) {
        this.respostaResponsavel = respostaResponsavel;
    }

    public StatusAjusteEntidade getStatus() {
        return status;
    }

    public void setStatus(StatusAjusteEntidade status) {
        this.status = status;
    }

    public LocalDateTime getDataSolicitacao() {
        return dataSolicitacao;
    }

    public void setDataSolicitacao(LocalDateTime dataSolicitacao) {
        this.dataSolicitacao = dataSolicitacao;
    }

    public LocalDateTime getDataResposta() {
        return dataResposta;
    }

    public void setDataResposta(LocalDateTime dataResposta) {
        this.dataResposta = dataResposta;
    }

    public LocalDateTime getDataConclusao() {
        return dataConclusao;
    }

    public void setDataConclusao(LocalDateTime dataConclusao) {
        this.dataConclusao = dataConclusao;
    }
}
