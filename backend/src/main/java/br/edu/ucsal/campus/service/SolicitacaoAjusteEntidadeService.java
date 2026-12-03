package br.edu.ucsal.campus.service;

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

    private final SolicitacaoAjusteEntidadeRepository solicitacaoRepository;
    private final EntidadeEstudantilRepository entidadeEstudantilRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuditoriaService auditoriaService;

    public SolicitacaoAjusteEntidadeService(
            SolicitacaoAjusteEntidadeRepository solicitacaoRepository,
            EntidadeEstudantilRepository entidadeEstudantilRepository,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService) {

        this.solicitacaoRepository = solicitacaoRepository;
        this.entidadeEstudantilRepository = entidadeEstudantilRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaService = auditoriaService;
    }

    // RF46 - CAEX ou ADMIN solicita ajustes em uma entidade
    @Transactional
    public DTOSolicitacaoAjusteEntidadeResponse solicitarAjustes(
            Long entidadeId,
            DTOSolicitacaoAjusteEntidadeRequest request,
            UsuarioAutenticado usuario) {

        validarPermissaoAdministrativa(usuario);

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

        EntidadeEstudantil entidade = entidadeEstudantilRepository.findById(entidadeId)
                .orElseThrow(() -> new NaoEncontradoException(
                        "Entidade estudantil não encontrada"));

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

        Usuario solicitante = buscarUsuario(usuario);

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

        if (usuario == null) {
            throw new AccessDeniedException(
                    "Usuário não autenticado");
        }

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

        Usuario responsavel = buscarUsuario(usuario);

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

    // RF46 - CAEX ou ADMIN conclui a análise da resposta
    @Transactional
    public DTOSolicitacaoAjusteEntidadeResponse concluirAjustes(
            Long solicitacaoId,
            UsuarioAutenticado usuario) {

        validarPermissaoAdministrativa(usuario);

        SolicitacaoAjusteEntidade solicitacao =
                buscarSolicitacao(solicitacaoId);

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

        EntidadeEstudantil entidade = entidadeEstudantilRepository.findById(entidadeId)
                .orElseThrow(() -> new NaoEncontradoException(
                        "Entidade estudantil não encontrada"));

        if (!usuario.isGestaoInstitucional() && !entidade.isAlunoResponsavel(usuario.id())) {
            throw new AccessDeniedException(
                    "Você não tem permissão para consultar os ajustes desta entidade");
        }

        return solicitacaoRepository
                .findByEntidadeIdOrderByDataSolicitacaoDesc(entidadeId)
                .stream()
                .map(DTOSolicitacaoAjusteEntidadeResponse::fromEntity)
                .toList();
    }

    // Consulta solicitações que aguardam análise do CAEX
    @Transactional(readOnly = true)
    public List<DTOSolicitacaoAjusteEntidadeResponse> listarAguardandoAnalise(
            UsuarioAutenticado usuario) {

        validarPermissaoAdministrativa(usuario);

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

    private Usuario buscarUsuario(UsuarioAutenticado usuario) {

        return usuarioRepository.findById(usuario.id())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Usuário não encontrado"));
    }

    private void validarPermissaoAdministrativa(
            UsuarioAutenticado usuario) {

        UsuarioAutenticado.exigir(usuario);

        if (!usuario.isGestaoInstitucional()) {
            throw new AccessDeniedException(
                    "Apenas usuários do CAEX ou administradores podem executar esta operação");
        }
    }
}
