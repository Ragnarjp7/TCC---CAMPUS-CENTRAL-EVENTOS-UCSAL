package br.edu.ucsal.campus.security.moderacao;

import br.edu.ucsal.campus.repository.CursoRepository;
import br.edu.ucsal.campus.security.UsuarioAutenticado;

import org.springframework.stereotype.Component;

import java.util.stream.Stream;

/** Coordenador: papel COORDENADOR + os cursos em que ele está registrado como coordenador. */
@Component
class FonteCoordenador implements FonteModeracao {

    private final CursoRepository cursoRepository;

    FonteCoordenador(CursoRepository cursoRepository) {
        this.cursoRepository = cursoRepository;
    }

    @Override
    public Stream<Moderacao> para(UsuarioAutenticado usuario) {
        return Stream.of(usuario)
                .filter(UsuarioAutenticado::isCoordenador)
                .map(u -> cursoRepository.buscarIdsCoordenadosPor(u.id()))
                .filter(ids -> !ids.isEmpty())
                .map(Coordenador::new);
    }
}
