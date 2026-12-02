package br.edu.ucsal.campus.security;

import br.edu.ucsal.campus.model.MembroLiga;
import br.edu.ucsal.campus.model.enums.Permissao;
import br.edu.ucsal.campus.model.enums.StatusMembro;
import br.edu.ucsal.campus.repository.MembroLigaRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Ponto único para as perguntas "este usuário é membro ativo da liga?" e
 * "o cargo dele tem a permissão X?". Antes cada serviço repetia essa consulta.
 */
@Component
public class AutorizacaoLiga {

    private final MembroLigaRepository membroLigaRepository;

    public AutorizacaoLiga(MembroLigaRepository membroLigaRepository) {
        this.membroLigaRepository = membroLigaRepository;
    }

    public Optional<MembroLiga> vinculoAtivo(UsuarioAutenticado usuario, Long ligaId) {
        if (usuario == null || usuario.id() == null || ligaId == null) {
            return Optional.empty();
        }
        return membroLigaRepository.buscarMembroAtivo(usuario.id(), ligaId, StatusMembro.ATIVO);
    }

    public boolean isMembroAtivo(UsuarioAutenticado usuario, Long ligaId) {
        return vinculoAtivo(usuario, ligaId).isPresent();
    }

    public boolean temPermissao(UsuarioAutenticado usuario, Long ligaId, Permissao permissao) {
        return vinculoAtivo(usuario, ligaId)
                .map(membro -> membro.possui(permissao))
                .orElse(false);
    }

    /**
     * Devolve o vínculo do usuário com a liga, exigindo que o cargo dele tenha a permissão.
     *
     * @param acao complemento da mensagem de erro, ex.: "gerenciar membros"
     */
    public MembroLiga exigirPermissao(
            UsuarioAutenticado usuario,
            Long ligaId,
            Permissao permissao,
            String acao) {

        UsuarioAutenticado.exigir(usuario);

        MembroLiga membro = vinculoAtivo(usuario, ligaId)
                .orElseThrow(() -> new AccessDeniedException(
                        "Você não é membro ativo desta liga"));

        if (!membro.possui(permissao)) {
            throw new AccessDeniedException(
                    "Seu cargo não possui permissão para " + acao);
        }

        return membro;
    }
}
