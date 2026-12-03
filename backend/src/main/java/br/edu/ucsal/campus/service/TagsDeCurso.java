package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.dto.DTOCursoTag;
import br.edu.ucsal.campus.dto.DTOCursoTag.Vinculo;
import br.edu.ucsal.campus.repository.AlunoRepository;
import br.edu.ucsal.campus.repository.CursoRepository;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Stream;

/** Cursos a que o usuário está ligado: o curso em que estuda e os que coordena. */
@Component
public class TagsDeCurso {

    private final AlunoRepository alunoRepository;
    private final CursoRepository cursoRepository;

    public TagsDeCurso(AlunoRepository alunoRepository, CursoRepository cursoRepository) {
        this.alunoRepository = alunoRepository;
        this.cursoRepository = cursoRepository;
    }

    @Transactional(readOnly = true)
    public List<DTOCursoTag> doUsuario(Long usuarioId) {
        Stream<DTOCursoTag> comoAluno = alunoRepository.findByUsuarioId(usuarioId).stream()
                .map(aluno -> DTOCursoTag.de(aluno.getCurso(), Vinculo.ALUNO));

        Stream<DTOCursoTag> comoCoordenador = cursoRepository.findByCoordenadorUsuarioId(usuarioId).stream()
                .map(curso -> DTOCursoTag.de(curso, Vinculo.COORDENADOR));

        return Stream.concat(comoAluno, comoCoordenador).toList();
    }
}
