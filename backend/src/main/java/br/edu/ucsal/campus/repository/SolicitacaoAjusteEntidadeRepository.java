package br.edu.ucsal.campus.repository;

import br.edu.ucsal.campus.model.SolicitacaoAjusteEntidade;
import br.edu.ucsal.campus.model.enums.StatusAjusteEntidade;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SolicitacaoAjusteEntidadeRepository extends JpaRepository<SolicitacaoAjusteEntidade, Long> {

    @EntityGraph(attributePaths = {
            "entidade",
            "solicitante",
            "responsavelResposta"
    })
    List<SolicitacaoAjusteEntidade> findByEntidadeIdOrderByDataSolicitacaoDesc(
            Long entidadeId
    );

    @EntityGraph(attributePaths = {
            "entidade",
            "solicitante",
            "responsavelResposta"
    })
    List<SolicitacaoAjusteEntidade> findByStatusOrderByDataSolicitacaoAsc(
            StatusAjusteEntidade status
    );

    boolean existsByEntidadeIdAndStatusNot(
            Long entidadeId,
            StatusAjusteEntidade status
    );

    @Override
    @EntityGraph(attributePaths = {
            "entidade",
            "solicitante",
            "responsavelResposta"
    })
    Optional<SolicitacaoAjusteEntidade> findById(Long id);
    
}
