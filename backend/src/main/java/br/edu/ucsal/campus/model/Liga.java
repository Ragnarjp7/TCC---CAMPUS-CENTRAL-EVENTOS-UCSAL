package br.edu.ucsal.campus.model;

import br.edu.ucsal.campus.model.enums.StatusLiga;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "ligas")
public class Liga {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 150)
    private String nome;

    @Column(length = 1000)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusLiga status = StatusLiga.PENDENTE;

    @Column(nullable = false)
    private boolean ativa = true;

    @Column(name = "data_exclusao")
    private LocalDateTime dataExclusao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "curso_id", nullable = false)
    private Curso curso;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "orientador_id")
    private Professor orientador;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aluno_responsavel_id", nullable = false)
    private Aluno alunoResponsavel;

    public Liga() {}

    public boolean isAprovada() {
        return status == StatusLiga.APROVADA;
    }

    public boolean pertenceAoCurso(Long cursoId) {
        return curso != null && curso.getId() != null && curso.getId().equals(cursoId);
    }

    public boolean isOrientadaPor(Long usuarioId) {
        return orientador != null
                && orientador.getUsuario() != null
                && orientador.getUsuario().getId().equals(usuarioId);
    }

    public boolean isAlunoResponsavel(Long usuarioId) {
        return alunoResponsavel != null
                && alunoResponsavel.getUsuario() != null
                && alunoResponsavel.getUsuario().getId().equals(usuarioId);
    }

    public Long getId() { return id; }
    public boolean isAtiva() { return ativa; }
    public void setAtiva(boolean ativa) { this.ativa = ativa; }
    public LocalDateTime getDataExclusao() { return dataExclusao; }
    public void setDataExclusao(LocalDateTime dataExclusao) { this.dataExclusao = dataExclusao; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public StatusLiga getStatus() { return status; }
    public void setStatus(StatusLiga status) { this.status = status; }
    public Curso getCurso() { return curso; }
    public void setCurso(Curso curso) { this.curso = curso; }
    public Professor getOrientador() { return orientador; }
    public void setOrientador(Professor orientador) { this.orientador = orientador; }

    public Aluno getAlunoResponsavel() {
        return alunoResponsavel;
    }

    public void setAlunoResponsavel(Aluno alunoResponsavel) {
        this.alunoResponsavel = alunoResponsavel;
    }
}
