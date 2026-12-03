package br.edu.ucsal.campus.repository;

import br.edu.ucsal.campus.model.Cargo;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CargoRepository extends JpaRepository<Cargo, Long> {

    /** Use com {@link Cargo#NOME_PRESIDENCIA} para achar a presidência da entidade. */
    Optional<Cargo> findByEntidadeIdAndNomeIgnoreCase(Long entidadeId, String nome);

    @EntityGraph(attributePaths = {"entidade"})
    List<Cargo> findByEntidadeId(Long entidadeId);

    // Verifica se já existe um cargo com esse nome na entidade
    boolean existsByEntidadeIdAndNomeIgnoreCase(
            Long entidadeId,
            String nome
    );

    // Verifica duplicidade ao editar, ignorando o próprio cargo
    boolean existsByEntidadeIdAndNomeIgnoreCaseAndIdNot(
            Long entidadeId,
            String nome,
            Long id
    );
}
