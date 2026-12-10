package br.edu.ucsal.campus.repository;

import br.edu.ucsal.campus.model.Liga;
import br.edu.ucsal.campus.model.enums.StatusLiga;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LigaRepository extends JpaRepository<Liga, Long> {

    boolean existsByNomeIgnoreCaseAndAtivaTrue(String nome);

    @EntityGraph(attributePaths = {
            "curso",
            "orientador",
            "orientador.usuario",
            "alunoResponsavel",
            "alunoResponsavel.usuario"
    })
    List<Liga> findByAtivaTrueAndStatus(StatusLiga status);

    @EntityGraph(attributePaths = {
            "curso",
            "orientador",
            "orientador.usuario",
            "alunoResponsavel",
            "alunoResponsavel.usuario"
    })
    List<Liga> findByAtivaTrueAndStatusAndCursoId(StatusLiga status, Long cursoId);

    @EntityGraph(attributePaths = {
            "curso",
            "orientador",
            "orientador.usuario",
            "alunoResponsavel",
            "alunoResponsavel.usuario"
    })
    Optional<Liga> findByIdAndAtivaTrue(Long id);

    boolean existsByNomeIgnoreCaseAndIdNotAndAtivaTrue(String nome, Long id);

    boolean existsByIdAndAtivaTrue(Long id);

    // Ligas orientadas pelo professor (usuário) informado
    @Query("SELECT l.id FROM Liga l WHERE l.ativa = true AND l.orientador.usuario.id = :usuarioId")
    List<Long> buscarIdsOrientadasPor(@Param("usuarioId") Long usuarioId);
}
