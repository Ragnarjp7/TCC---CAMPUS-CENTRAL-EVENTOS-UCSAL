package br.edu.ucsal.campus.dto;

import br.edu.ucsal.campus.model.Curso;

/** Tag que relaciona o usuário a um curso, como aluno ou como coordenador. */
public record DTOCursoTag(
        Long cursoId,
        String cursoNome,
        Vinculo vinculo
) {

    public enum Vinculo { ALUNO, COORDENADOR }

    public static DTOCursoTag de(Curso curso, Vinculo vinculo) {
        return new DTOCursoTag(curso.getId(), curso.getNome(), vinculo);
    }
}
