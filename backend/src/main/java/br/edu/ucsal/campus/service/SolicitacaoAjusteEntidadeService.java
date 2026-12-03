package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.security.moderacao.Poder;
import br.edu.ucsal.campus.security.moderacao.Moderacoes;
import br.edu.ucsal.campus.dto.DTOSolicitacaoAjusteEntidadeRequest;
import br.edu.ucsal.campus.dto.DTOSolicitacaoAjusteEntidadeResponse;
import br.edu.ucsal.campus.exception.ConflitoException;
import br.edu.ucsal.campus.model.EntidadeEstudantil;
import br.edu.ucsal.campus.model.SolicitacaoAjusteEntidade;
import br.edu.ucsal.campus.model.Usuario;
import br.edu.ucsal.campus.exception.NaoEncontradoException;
import br.edu.ucsal.campus.model.enums.StatusAjusteEntidade;
import br.edu.ucsal.campus.repository.EntidadeEstudantilRepository;
import br.edu.ucsal.campus.repository.SolicitacaoAjusteEntidadeRepository;
import br.edu.ucsal.campus.repository.UsuarioRepository;
import br.edu.ucsal.campus.security.UsuarioAutenticado;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SolicitacaoAjusteEntidadeService {

    private static final String NEGACAO = "Você não tem permissão para gerir os ajustes desta entidade";

    private final SolicitacaoAjusteEntidadeRepository solicitacaoRepository;
    private final EntidadeEstudantilRepository entidadeEstudantilRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuditoriaService auditoriaService;
    private final Moderacoes moderacoes;

    public SolicitacaoAjusteEntidadeService(
            SolicitacaoAjusteEntidadeRepository solicitacaoRepository,
            EntidadeEstudantilRepository entidadeEstudantilRepository,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService,
            Moderacoes moderacoes) {

        this.solicitacaoRepository = solicitacaoRepository;
        this.entidadeEstudantilRepository = entidadeEstudantilRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaService = auditoriaService;
        this.moderacoes = moderacoes;
    }

    // RF46 - Quem tem o poder SOLICITAR_AJUSTES_ENTIDADE sobre a entidade pede ajustes
    @Transactional
    public DTOSolicitacaoAjusteEntidadeResponse solicitarAjustes(
            Long entidadeId,
            DTOSolicitacaoAjusteEntidadeRequest request,
            UsuarioAutenticado usuario) {

        UsuarioAutenticado.exigir(usuario);

        if (entidadeId == null || request == null
                || request.descricaoAjustes() == null
                || request.descricaoAjustes().isBlank()) {

            throw new IllegalArgumentException(
                    "A entidade e a descrição dos ajustes são obrigatórias");
        }

        String descricao = request.descricaoAjustes().trim();

        if (descricao.length() > 10000) {
            throw new IllegalArgumentException(
                    "A descrição dos ajustes não pode ultrapassar 10.000 caracteres");
        }

        EntidadeEstudantil entidade = entidadeEstudantilRepository.buscar(entidadeId);
        exigirPoderSobre(entidade, usuario);

        // Impede mais de uma solicitação não concluída
        // para a mesma entidade.
        boolean existeSolicitacaoEmAndamento =
                solicitacaoRepository.existsByEntidadeIdAndStatusNot(
                        entidadeId,
                        StatusAjusteEntidade.CONCLUIDA);

        if (existeSolicitacaoEmAndamento) {
            throw new ConflitoException(
                    "Esta entidade já possui uma solicitação de ajustes em andamento");
        }

        Usuario solicitante = usuarioRepository.buscar(usuario.id());

        SolicitacaoAjusteEntidade solicitacao =
                new SolicitacaoAjusteEntidade();

        solicitacao.setEntidade(entidade);
        solicitacao.setSolicitante(solicitante);
        solicitacao.setDescricaoAjustes(descricao);
        solicitacao.setStatus(StatusAjusteEntidade.PENDENTE);

        SolicitacaoAjusteEntidade salva =
                solicitacaoRepository.save(solicitacao);

        auditoriaService.registrar(
                usuario,
                "SOLICITAR_AJUSTES",
                "SOLICITACAO_AJUSTE_ENTIDADE",
                salva.getId(),
                null,
                "status=" + StatusAjusteEntidade.PENDENTE,
                "Solicitação de ajustes criada para a entidade "
                        + entidade.getNome()
        );

        return DTOSolicitacaoAjusteEntidadeResponse.fromEntity(salva);
    }

    // RF46 - Responsável pela entidade responde à solicitação
    @Transactional
    public DTOSolicitacaoAjusteEntidadeResponse responderAjustes(
            Long solicitacaoId,
            String resposta,
            UsuarioAutenticado usuario) {

        UsuarioAutenticado.exigir(usuario);

        if (resposta == null || resposta.isBlank()) {
            throw new IllegalArgumentException(
                    "A resposta aos ajustes é obrigatória");
        }

        String respostaTratada = resposta.trim();

        if (respostaTratada.length() > 10000) {
            throw new IllegalArgumentException(
                    "A resposta não pode ultrapassar 10.000 caracteres");
        }

        SolicitacaoAjusteEntidade solicitacao =
                buscarSolicitacao(solicitacaoId);

        EntidadeEstudantil entidade = solicitacao.getEntidade();

        if (!entidade.isAlunoResponsavel(usuario.id())) {
            throw new AccessDeniedException(
                    "Somente o aluno responsável pela entidade pode responder aos ajustes");
        }

        if (solicitacao.getStatus() != StatusAjusteEntidade.PENDENTE) {
            throw new ConflitoException(
                    "Esta solicitação não está aguardando resposta");
        }

        Usuario responsavel = usuarioRepository.buscar(usuario.id());

        StatusAjusteEntidade statusAnterior = solicitacao.getStatus();

        solicitacao.setResponsavelResposta(responsavel);
        solicitacao.setRespostaResponsavel(respostaTratada);
        solicitacao.setDataResposta(LocalDateTime.now());
        solicitacao.setStatus(StatusAjusteEntidade.RESPONDIDA);

        SolicitacaoAjusteEntidade salva =
                solicitacaoRepository.save(solicitacao);

        auditoriaService.registrar(
                usuario,
                "RESPONDER_AJUSTES",
                "SOLICITACAO_AJUSTE_ENTIDADE",
                salva.getId(),
                "status=" + statusAnterior,
                "status=" + StatusAjusteEntidade.RESPONDIDA,
                "Responsável respondeu aos ajustes da entidade "
                        + entidade.getNome()
        );

        return DTOSolicitacaoAjusteEntidadeResponse.fromEntity(salva);
    }

    // RF46 - Quem pediu os ajustes (o mesmo poder) conclui a análise da resposta
    @Transactional
    public DTOSolicitacaoAjusteEntidadeResponse concluirAjustes(
            Long solicitacaoId,
            UsuarioAutenticado usuario) {

        UsuarioAutenticado.exigir(usuario);

        SolicitacaoAjusteEntidade solicitacao =
                buscarSolicitacao(solicitacaoId);
        exigirPoderSobre(solicitacao.getEntidade(), usuario);

        if (solicitacao.getStatus() != StatusAjusteEntidade.RESPONDIDA) {
            throw new ConflitoException(
                    "Somente solicitações respondidas podem ser concluídas");
        }

        StatusAjusteEntidade statusAnterior = solicitacao.getStatus();

        solicitacao.setStatus(StatusAjusteEntidade.CONCLUIDA);
        solicitacao.setDataConclusao(LocalDateTime.now());

        SolicitacaoAjusteEntidade salva =
                solicitacaoRepository.save(solicitacao);

        auditoriaService.registrar(
                usuario,
                "CONCLUIR_AJUSTES",
                "SOLICITACAO_AJUSTE_ENTIDADE",
                salva.getId(),
                "status=" + statusAnterior,
                "status=" + StatusAjusteEntidade.CONCLUIDA,
                "Análise dos ajustes concluída para a entidade "
                        + solicitacao.getEntidade().getNome()
        );

        return DTOSolicitacaoAjusteEntidadeResponse.fromEntity(salva);
    }

    // Consulta o histórico de ajustes de uma entidade
    @Transactional(readOnly = true)
    public List<DTOSolicitacaoAjusteEntidadeResponse> listarPorEntidade(
            Long entidadeId,
            UsuarioAutenticado usuario) {

        UsuarioAutenticado.exigir(usuario);

        EntidadeEstudantil entidade = entidadeEstudantilRepository.buscar(entidadeId);

        boolean acompanha = moderacoes.de(usuario).pode(Poder.SOLICITAR_AJUSTES_ENTIDADE, entidade);
        if (!acompanha && !entidade.isAlunoResponsavel(usuario.id())) {
            throw new AccessDeniedException(
                    "Você não tem permissão para consultar os ajustes desta entidade");
        }

        return solicitacaoRepository
                .findByEntidadeIdOrderByDataSolicitacaoDesc(entidadeId)
                .stream()
                .map(DTOSolicitacaoAjusteEntidadeResponse::fromEntity)
                .toList();
    }

    // Consulta, na instituição inteira, as solicitações que aguardam análise
    @Transactional(readOnly = true)
    public List<DTOSolicitacaoAjusteEntidadeResponse> listarAguardandoAnalise(
            UsuarioAutenticado usuario) {

        moderacoes.de(usuario).exigir(Poder.SOLICITAR_AJUSTES_ENTIDADE, NEGACAO);

        return solicitacaoRepository
                .findByStatusOrderByDataSolicitacaoAsc(
                        StatusAjusteEntidade.RESPONDIDA)
                .stream()
                .map(DTOSolicitacaoAjusteEntidadeResponse::fromEntity)
                .toList();
    }

    private SolicitacaoAjusteEntidade buscarSolicitacao(
            Long solicitacaoId) {

        if (solicitacaoId == null) {
            throw new IllegalArgumentException(
                    "O identificador da solicitação é obrigatório");
        }

        return solicitacaoRepository.findById(solicitacaoId)
                .orElseThrow(() -> new NaoEncontradoException(
                        "Solicitação de ajuste não encontrada"));
    }

    private void exigirPoderSobre(EntidadeEstudantil entidade, UsuarioAutenticado usuario) {
        moderacoes.de(usuario).exigir(Poder.SOLICITAR_AJUSTES_ENTIDADE, entidade, NEGACAO);
    }
}
