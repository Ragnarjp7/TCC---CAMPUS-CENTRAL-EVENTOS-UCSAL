package br.edu.ucsal.campus.repository;
import br.edu.ucsal.campus.model.VagaEstagio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface VagaEstagioRepository extends JpaRepository<VagaEstagio,Long> {
 @Query("SELECT v FROM VagaEstagio v WHERE v.ativa = true AND (v.dataLimite IS NULL OR v.dataLimite >= :hoje) ORDER BY v.criadaEm DESC")
 List<VagaEstagio> listarDisponiveis(@Param("hoje") LocalDate hoje);
}
