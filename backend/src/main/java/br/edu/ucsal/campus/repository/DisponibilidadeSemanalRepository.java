package br.edu.ucsal.campus.repository;

import br.edu.ucsal.campus.model.DisponibilidadeSemanal;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DisponibilidadeSemanalRepository extends JpaRepository<DisponibilidadeSemanal, Long> {
    List<DisponibilidadeSemanal> findByAlunoIdOrderByDiaSemanaAscHoraInicioAsc(Long alunoId);
    void deleteByAlunoId(Long alunoId);
}
