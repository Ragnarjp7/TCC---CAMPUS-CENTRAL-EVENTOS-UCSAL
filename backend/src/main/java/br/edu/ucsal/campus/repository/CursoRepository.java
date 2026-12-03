package br.edu.ucsal.campus.repository;

import br.edu.ucsal.campus.exception.NaoEncontradoException;
import br.edu.ucsal.campus.model.Curso;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface CursoRepository extends JpaRepository<Curso, Long> {

    /** Busca pelo id ou responde 404. */
    default Curso buscar(Long id) {
        return findById(id).orElseThrow(() -> new NaoEncontradoException("Curso não encontrado"));
    }

    /** Cursos coordenados pelo usuário (um professor pode coordenar mais de um). */
    List<Curso> findByCoordenadorUsuarioId(Long usuarioId);

    /** Só os ids, para montar a moderação a cada requisição sem carregar os cursos. */
    @Query("SELECT c.id FROM Curso c WHERE c.coordenador.usuario.id = :usuarioId")
    List<Long> buscarIdsCoordenadosPor(@Param("usuarioId") Long usuarioId);

    Optional<Curso> findByNomeIgnoreCase(String nome);

    Sort POR_NOME = Sort.by("nome");
}
