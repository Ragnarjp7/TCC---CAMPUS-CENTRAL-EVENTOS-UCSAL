package br.edu.ucsal.campus.security;

import br.edu.ucsal.campus.model.Evento;
import br.edu.ucsal.campus.model.Liga;
import br.edu.ucsal.campus.model.enums.Permissao;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * Regras de acesso a eventos, compartilhadas por eventos, inscrições,
 * presença (QR Code) e certificados.
 *
 * Quem pode operar um evento:
 * - CAEX e ADMIN (gestão institucional), em qualquer evento;
 * - quem cadastrou o evento;
 * - o professor orientador da liga responsável;
 * - membro ativo da liga responsável cujo cargo tenha a permissão exigida.
 */
@Component
public class AutorizacaoEvento {

    private final AutorizacaoLiga autorizacaoLiga;

    public AutorizacaoEvento(AutorizacaoLiga autorizacaoLiga) {
        this.autorizacaoLiga = autorizacaoLiga;
    }

    /** RF27 - Pode cadastrar evento em nome da liga. */
    public boolean podeCriarPelaLiga(Liga liga, UsuarioAutenticado usuario) {
        return usuario != null
                && liga != null
                && (usuario.isGestaoInstitucional()
                    || liga.isOrientadaPor(usuario.id())
                    || autorizacaoLiga.temPermissao(usuario, liga.getId(), Permissao.CRIAR_EVENTO));
    }

    /** Responde pelo evento: vê a proposta completa e pode reenviá-la após ajustes. */
    public boolean respondePeloEvento(Evento evento, UsuarioAutenticado usuario) {
        return usuario != null
                && (evento.isCriadoPor(usuario.id())
                    || orientaALiga(evento, usuario)
                    || temPermissaoNaLiga(evento, usuario, Permissao.EDITAR_EVENTO)
                    || temPermissaoNaLiga(evento, usuario, Permissao.CRIAR_EVENTO));
    }

    /** Pode editar/reenviar o evento (CAEX não edita a proposta, só decide). */
    public boolean podeEditar(Evento evento, UsuarioAutenticado usuario) {
        return usuario != null
                && (evento.isCriadoPor(usuario.id())
                    || orientaALiga(evento, usuario)
                    || temPermissaoNaLiga(evento, usuario, Permissao.EDITAR_EVENTO));
    }

    /** Pode executar uma operação do evento que exige a permissão informada. */
    public boolean podeOperar(Evento evento, UsuarioAutenticado usuario, Permissao permissao) {
        return usuario != null
                && (usuario.isGestaoInstitucional()
                    || evento.isCriadoPor(usuario.id())
                    || orientaALiga(evento, usuario)
                    || temPermissaoNaLiga(evento, usuario, permissao));
    }

    public void exigirOperacao(
            Evento evento,
            UsuarioAutenticado usuario,
            Permissao permissao,
            String mensagemDeNegacao) {

        UsuarioAutenticado.exigir(usuario);

        if (!podeOperar(evento, usuario, permissao)) {
            throw new AccessDeniedException(mensagemDeNegacao);
        }
    }

    /**
     * Eventos aprovados são públicos. Os demais só são vistos pela gestão,
     * por quem responde pelo evento e pelos membros ativos da liga.
     */
    public boolean podeVisualizar(Evento evento, UsuarioAutenticado usuario) {
        if (evento.isAprovado()) {
            return true;
        }
        return usuario != null
                && (usuario.isGestaoInstitucional()
                    || evento.isCriadoPor(usuario.id())
                    || orientaALiga(evento, usuario)
                    || (evento.getLiga() != null
                        && autorizacaoLiga.isMembroAtivo(usuario, evento.getLiga().getId())));
    }

    private boolean orientaALiga(Evento evento, UsuarioAutenticado usuario) {
        return evento.getLiga() != null && evento.getLiga().isOrientadaPor(usuario.id());
    }

    private boolean temPermissaoNaLiga(Evento evento, UsuarioAutenticado usuario, Permissao permissao) {
        return evento.getLiga() != null
                && autorizacaoLiga.temPermissao(usuario, evento.getLiga().getId(), permissao);
    }
}
