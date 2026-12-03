package br.edu.ucsal.campus.model;

import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import br.edu.ucsal.campus.model.enums.Permissao;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "cargos", uniqueConstraints = @UniqueConstraint(columnNames = {"entidade_id", "nome"}))
public class Cargo {

    /**
     * Cargo criado automaticamente na aprovação da entidade e ocupado pelo aluno
     * responsável. É protegido: os alunos não podem editá-lo, excluí-lo,
     * duplicá-lo nem atribuí-lo a outro membro.
     */
    public static final String NOME_PRESIDENCIA = "Presidente";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String nome;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entidade_id", nullable = false)
    private EntidadeEstudantil entidade;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "cargo_permissoes", joinColumns = @JoinColumn(name = "cargo_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "permissao", length = 40)
    private Set<Permissao> permissoes = new HashSet<>();

    public Cargo() {}

    /** Cargo de presidência da entidade, com todas as permissões. */
    public static Cargo presidenciaDe(EntidadeEstudantil entidade) {
        Cargo cargo = new Cargo();
        cargo.setNome(NOME_PRESIDENCIA);
        cargo.setEntidade(entidade);
        cargo.setPermissoes(EnumSet.allOf(Permissao.class));
        return cargo;
    }

    public static boolean isNomeDaPresidencia(String nome) {
        return nome != null && nome.trim().equalsIgnoreCase(NOME_PRESIDENCIA);
    }

    public boolean isPresidencia() {
        return isNomeDaPresidencia(nome);
    }

    public boolean possui(Permissao permissao) {
        return permissoes != null && permissoes.contains(permissao);
    }

    public boolean pertenceA(Long entidadeId) {
        return entidade != null && entidade.getId() != null && entidade.getId().equals(entidadeId);
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public EntidadeEstudantil getEntidade() { return entidade; }
    public void setEntidade(EntidadeEstudantil entidade) { this.entidade = entidade; }
    public Set<Permissao> getPermissoes() { return permissoes; }
    public void setPermissoes(Set<Permissao> permissoes) {
        this.permissoes = permissoes == null ? new HashSet<>() : new HashSet<>(permissoes);
    }
}
