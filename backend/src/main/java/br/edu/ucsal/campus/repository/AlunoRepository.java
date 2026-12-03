package br.edu.ucsal.campus.repository;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import br.edu.ucsal.campus.model.Aluno;
import java.util.Optional;

public interface AlunoRepository extends JpaRepository<Aluno, Long> {

    boolean existsByMatricula(String matricula);

    @Query("SELECT a FROM Aluno a JOIN FETCH a.usuario JOIN FETCH a.curso")
    List<Aluno> findAllCompleto();

    @Query("SELECT a FROM Aluno a JOIN FETCH a.usuario JOIN FETCH a.curso c WHERE c.id IN :cursoIds")
    List<Aluno> findCompletoPorCursos(@Param("cursoIds") Collection<Long> cursoIds);

    Optional<Aluno> findByUsuarioId(Long usuarioId);

}
