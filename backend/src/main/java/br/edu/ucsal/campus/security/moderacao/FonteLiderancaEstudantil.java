package br.edu.ucsal.campus.security.moderacao;

import br.edu.ucsal.campus.model.enums.StatusEntidade;
import br.edu.ucsal.campus.repository.EntidadeEstudantilRepository;
import br.edu.ucsal.campus.security.UsuarioAutenticado;

import org.springframework.stereotype.Component;

import java.util.stream.Stream;

/** Liderança estudantil: aluno responsável (presidência) por entidades aprovadas. */
@Component
class FonteLiderancaEstudantil implements FonteModeracao {

    private final EntidadeEstudantilRepository entidadeRepository;

    FonteLiderancaEstudantil(EntidadeEstudantilRepository entidadeRepository) {
        this.entidadeRepository = entidadeRepository;
    }

    @Override
    public Stream<Moderacao> para(UsuarioAutenticado usuario) {
        // Só aluno preside entidade: os demais perfis não pagam a consulta
        return Stream.of(usuario)
                .filter(UsuarioAutenticado::isAluno)
                .map(u -> entidadeRepository.buscarIdsLideradasPor(u.id(), StatusEntidade.APROVADA))
                .filter(ids -> !ids.isEmpty())
                .map(LiderancaEstudantil::new);
    }
}
