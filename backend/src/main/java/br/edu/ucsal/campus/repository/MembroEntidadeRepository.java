package br.edu.ucsal.campus.repository;

import br.edu.ucsal.campus.model.MembroEntidade;
import br.edu.ucsal.campus.model.enums.StatusMembro;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;
import java.util.Optional;

public interface MembroEntidadeRepository extends JpaRepository<MembroEntidade, Long> {

    @EntityGraph(attributePaths = { "aluno", "aluno.usuario", "entidade", "cargo" })
    Optional<MembroEntidade> findByAlunoIdAndEntidadeId(Long alunoId, Long entidadeId);

    @Override
    @EntityGraph(attributePaths = { "aluno", "aluno.usuario", "entidade", "cargo" })
    Optional<MembroEntidade> findById(Long id);

    @EntityGraph(attributePaths = { "aluno", "aluno.usuario", "entidade", "cargo" })
    List<MembroEntidade> findByEntidadeId(Long entidadeId);

    // Busca membros de uma entidade por situação
    @EntityGraph(attributePaths = { "aluno", "aluno.usuario", "entidade", "cargo" })
    List<MembroEntidade> findByEntidadeIdAndStatus(
            Long entidadeId,
            StatusMembro status);

    @EntityGraph(attributePaths = { "aluno", "aluno.usuario", "entidade", "cargo" })
    @Query("""
                SELECT m FROM MembroEntidade m
                JOIN m.aluno a
                JOIN a.usuario u
                WHERE u.id = :usuarioId
                AND m.entidade.id = :entidadeId
                AND m.status = :status
            """)
    Optional<MembroEntidade> buscarMembroAtivo(
            @Param("usuarioId") Long usuarioId,
            @Param("entidadeId") Long entidadeId,
            @Param("status") StatusMembro status);

    // Verifica se existe algum vínculo histórico com o cargo
    boolean existsByCargoId(Long cargoId);

    // Vínculos do usuário (com entidade e cargo) para montar o perfil logado
    @EntityGraph(attributePaths = { "entidade", "cargo" })
    @Query("""
            SELECT m FROM MembroEntidade m
            JOIN m.aluno a
            WHERE a.usuario.id = :usuarioId
            AND m.status = :status
            """)
    List<MembroEntidade> buscarVinculosDoUsuario(
            @Param("usuarioId") Long usuarioId,
            @Param("status") StatusMembro status);
}
