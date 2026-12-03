package br.edu.ucsal.campus.security;

import br.edu.ucsal.campus.model.MembroEntidade;
import br.edu.ucsal.campus.model.enums.Permissao;
import br.edu.ucsal.campus.model.enums.StatusMembro;
import br.edu.ucsal.campus.repository.MembroEntidadeRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Ponto único para as perguntas "este usuário é membro ativo da entidade?" e
 * "o cargo dele tem a permissão X?". Antes cada serviço repetia essa consulta.
 */
@Component
public class AutorizacaoEntidade {

    private final MembroEntidadeRepository membroEntidadeRepository;

    public AutorizacaoEntidade(MembroEntidadeRepository membroEntidadeRepository) {
        this.membroEntidadeRepository = membroEntidadeRepository;
    }

    public Optional<MembroEntidade> vinculoAtivo(UsuarioAutenticado usuario, Long entidadeId) {
        if (usuario == null || usuario.id() == null || entidadeId == null) {
            return Optional.empty();
        }
        return membroEntidadeRepository.buscarMembroAtivo(usuario.id(), entidadeId, StatusMembro.ATIVO);
    }

    public boolean isMembroAtivo(UsuarioAutenticado usuario, Long entidadeId) {
        return vinculoAtivo(usuario, entidadeId).isPresent();
    }

    public boolean temPermissao(UsuarioAutenticado usuario, Long entidadeId, Permissao permissao) {
        return vinculoAtivo(usuario, entidadeId)
                .map(membro -> membro.possui(permissao))
                .orElse(false);
    }

    /**
     * Devolve o vínculo do usuário com a entidade, exigindo que o cargo dele tenha a permissão.
     *
     * @param acao complemento da mensagem de erro, ex.: "gerenciar membros"
     */
    public MembroEntidade exigirPermissao(
            UsuarioAutenticado usuario,
            Long entidadeId,
            Permissao permissao,
            String acao) {

        UsuarioAutenticado.exigir(usuario);

        MembroEntidade membro = vinculoAtivo(usuario, entidadeId)
                .orElseThrow(() -> new AccessDeniedException(
                        "Você não é membro ativo desta entidade"));

        if (!membro.possui(permissao)) {
            throw new AccessDeniedException(
                    "Seu cargo não possui permissão para " + acao);
        }

        return membro;
    }
}
