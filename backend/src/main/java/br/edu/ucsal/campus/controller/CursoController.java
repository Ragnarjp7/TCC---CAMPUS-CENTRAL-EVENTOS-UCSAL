package br.edu.ucsal.campus.controller;

import br.edu.ucsal.campus.model.Curso;
import br.edu.ucsal.campus.repository.CursoRepository;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/cursos")
public class CursoController {

    /** {@code semestres} é nulo quando a duração não foi informada. */
    public record CursoResponse(Long id, String nome, Integer semestres) {

        static CursoResponse de(Curso curso) {
            return new CursoResponse(curso.getId(), curso.getNome(), curso.getSemestres());
        }
    }

    private final CursoRepository cursoRepository;

    public CursoController(CursoRepository cursoRepository) {
        this.cursoRepository = cursoRepository;
    }

    @GetMapping
    public List<CursoResponse> listar() {
        return cursoRepository.findAll(CursoRepository.POR_NOME).stream()
                .map(CursoResponse::de)
                .toList();
    }
}
