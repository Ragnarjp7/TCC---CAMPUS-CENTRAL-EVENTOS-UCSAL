package br.edu.ucsal.campus.repository;

import br.edu.ucsal.campus.exception.NaoEncontradoException;
import br.edu.ucsal.campus.model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CategoriaRepository
        extends JpaRepository<Categoria, Long> {

    /** Busca pelo id ou responde 404. */
    default Categoria buscar(Long id) {
        return findById(id).orElseThrow(() -> new NaoEncontradoException("Categoria não encontrada"));
    }

    Optional<Categoria> findByNomeIgnoreCase(String nome);
}
