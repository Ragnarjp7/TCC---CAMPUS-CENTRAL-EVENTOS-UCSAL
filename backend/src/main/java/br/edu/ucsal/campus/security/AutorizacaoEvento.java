package br.edu.ucsal.campus.security;

import br.edu.ucsal.campus.model.Evento;
import br.edu.ucsal.campus.model.EntidadeEstudantil;
import br.edu.ucsal.campus.model.enums.Permissao;
import br.edu.ucsal.campus.security.moderacao.Moderacoes;
import br.edu.ucsal.campus.security.moderacao.Poder;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * Regras de acesso a eventos, compartilhadas por eventos, inscrições,
 * presença (QR Code) e certificados.
 *
 * Quem pode operar um evento:
 * - quem tem o poder de moderação {@link Poder#ANALISAR_EVENTOS} (hoje Admin e CAEX), em qualquer evento;
 * - quem cadastrou o evento;
 * - o professor orientador da entidade responsável;
 * - membro ativo da entidade responsável cujo cargo tenha a permissão exigida.
 */
@Component
public class AutorizacaoEvento {

    private final AutorizacaoEntidade autorizacaoEntidade;
    private final Moderacoes moderacoes;

    public AutorizacaoEvento(AutorizacaoEntidade autorizacaoEntidade, Moderacoes moderacoes) {
        this.autorizacaoEntidade = autorizacaoEntidade;
        this.moderacoes = moderacoes;
    }

    /** RF29 - Decide sobre propostas de eventos; o que essa pessoa cadastra já nasce aprovado. */
    public boolean analisaEventos(UsuarioAutenticado usuario) {
        return usuario != null && moderacoes.de(usuario).pode(Poder.ANALISAR_EVENTOS);
    }

    public void exigirAnalise(UsuarioAutenticado usuario) {
        moderacoes.de(usuario).exigir(Poder.ANALISAR_EVENTOS,
                "Somente CAEX ou ADMIN podem atualizar o status do evento");
    }

    /** RF27 - Sem entidade, cadastram eventos professores, coordenadores, CAEX e ADMIN. */
    public boolean podeCriarSemEntidade(UsuarioAutenticado usuario) {
        return usuario != null && usuario.isInstitucional();
    }

    /** RF27 - Pode cadastrar evento em nome da entidade. */
    public boolean podeCriarPelaEntidade(EntidadeEstudantil entidade, UsuarioAutenticado usuario) {
        return usuario != null
                && entidade != null
                && (entidade.isOrientadaPor(usuario.id())
                    || analisaEventos(usuario)
                    || autorizacaoEntidade.temPermissao(usuario, entidade.getId(), Permissao.CRIAR_EVENTO));
    }

    /** Responde pelo evento: vê a proposta completa e pode reenviá-la após ajustes. */
    public boolean respondePeloEvento(Evento evento, UsuarioAutenticado usuario) {
        return usuario != null
                && (evento.isCriadoPor(usuario.id())
                    || orientaAEntidade(evento, usuario)
                    || temPermissaoNaEntidade(evento, usuario, Permissao.EDITAR_EVENTO)
                    || temPermissaoNaEntidade(evento, usuario, Permissao.CRIAR_EVENTO));
    }

    /** RF29 - Vê a proposta completa: quem analisa ou quem responde pelo evento. */
    public boolean podeVerProposta(Evento evento, UsuarioAutenticado usuario) {
        return respondePeloEvento(evento, usuario) || analisaEventos(usuario);
    }

    /** Pode editar/reenviar o evento (quem analisa não edita a proposta, só decide). */
    public boolean podeEditar(Evento evento, UsuarioAutenticado usuario) {
        return usuario != null
                && (evento.isCriadoPor(usuario.id())
                    || orientaAEntidade(evento, usuario)
                    || temPermissaoNaEntidade(evento, usuario, Permissao.EDITAR_EVENTO));
    }

    /** Pode executar uma operação do evento que exige a permissão informada. */
    public boolean podeOperar(Evento evento, UsuarioAutenticado usuario, Permissao permissao) {
        return usuario != null
                && (evento.isCriadoPor(usuario.id())
                    || orientaAEntidade(evento, usuario)
                    || analisaEventos(usuario)
                    || temPermissaoNaEntidade(evento, usuario, permissao));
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
     * Eventos aprovados são públicos. Os demais só são vistos por quem analisa,
     * por quem responde pelo evento e pelos membros ativos da entidade.
     */
    public boolean podeVisualizar(Evento evento, UsuarioAutenticado usuario) {
        if (evento.isAprovado()) {
            return true;
        }
        return usuario != null
                && (evento.isCriadoPor(usuario.id())
                    || orientaAEntidade(evento, usuario)
                    || analisaEventos(usuario)
                    || (evento.getEntidade() != null
                        && autorizacaoEntidade.isMembroAtivo(usuario, evento.getEntidade().getId())));
    }

    private boolean orientaAEntidade(Evento evento, UsuarioAutenticado usuario) {
        return evento.getEntidade() != null && evento.getEntidade().isOrientadaPor(usuario.id());
    }

    private boolean temPermissaoNaEntidade(Evento evento, UsuarioAutenticado usuario, Permissao permissao) {
        return evento.getEntidade() != null
                && autorizacaoEntidade.temPermissao(usuario, evento.getEntidade().getId(), permissao);
    }
}
