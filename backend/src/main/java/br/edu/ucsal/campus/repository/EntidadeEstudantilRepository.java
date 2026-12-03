package br.edu.ucsal.campus.repository;

import br.edu.ucsal.campus.exception.NaoEncontradoException;
import br.edu.ucsal.campus.model.EntidadeEstudantil;
import br.edu.ucsal.campus.model.enums.StatusEntidade;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EntidadeEstudantilRepository extends JpaRepository<EntidadeEstudantil, Long> {

    /** Busca pelo id ou responde 404: a mensagem é a mesma em todos os serviços. */
    default EntidadeEstudantil buscar(Long id) {
        return findById(id).orElseThrow(() -> new NaoEncontradoException("Entidade estudantil não encontrada"));
    }

    boolean existsByNomeIgnoreCase(String nome);

    @EntityGraph(attributePaths = {
            "curso",
            "orientador",
            "orientador.usuario",
            "alunoResponsavel",
            "alunoResponsavel.usuario"
    })
    List<EntidadeEstudantil> findByStatus(StatusEntidade status);

    @EntityGraph(attributePaths = {
            "curso",
            "orientador",
            "orientador.usuario",
            "alunoResponsavel",
            "alunoResponsavel.usuario"
    })
    List<EntidadeEstudantil> findByStatusAndCursoId(StatusEntidade status, Long cursoId);

    @EntityGraph(attributePaths = {
            "curso",
            "orientador",
            "orientador.usuario",
            "alunoResponsavel",
            "alunoResponsavel.usuario"
    })
    List<EntidadeEstudantil> findByStatusAndCursoIdIn(StatusEntidade status, Collection<Long> cursoIds);

    @Override
    @EntityGraph(attributePaths = {
            "curso",
            "orientador",
            "orientador.usuario",
            "alunoResponsavel",
            "alunoResponsavel.usuario"
    })
    Optional<EntidadeEstudantil> findById(Long id);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);

    // Entidades orientadas pelo professor (usuário) informado
    @Query("SELECT l.id FROM EntidadeEstudantil l WHERE l.orientador.usuario.id = :usuarioId")
    List<Long> buscarIdsOrientadasPor(@Param("usuarioId") Long usuarioId);

    // Entidades lideradas (aluno responsável = presidência) pelo usuário informado
    @Query("""
            SELECT e.id FROM EntidadeEstudantil e
            WHERE e.alunoResponsavel.usuario.id = :usuarioId AND e.status = :status
            """)
    List<Long> buscarIdsLideradasPor(
            @Param("usuarioId") Long usuarioId,
            @Param("status") StatusEntidade status);
}
