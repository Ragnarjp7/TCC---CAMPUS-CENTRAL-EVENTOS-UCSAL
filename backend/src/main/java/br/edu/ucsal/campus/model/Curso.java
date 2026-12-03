package br.edu.ucsal.campus.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;


@Entity
@Table(name = "cursos")
public class Curso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 150)
    private String nome;

    /** Duração em semestres; nulo quando não informada. */
    @Column
    private Integer semestres;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "coordenador_id")
    private Professor coordenador;

    public Curso() {}
    public Curso(String nome) { this.nome = nome; }

    public boolean isCoordenadoPor(Long usuarioId) {
        return coordenador != null
                && coordenador.getUsuario() != null
                && coordenador.getUsuario().getId().equals(usuarioId);
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public Integer getSemestres() { return semestres; }
    public void setSemestres(Integer semestres) { this.semestres = semestres; }
    public Professor getCoordenador() { return coordenador; }
    public void setCoordenador(Professor coordenador) { this.coordenador = coordenador; }
}