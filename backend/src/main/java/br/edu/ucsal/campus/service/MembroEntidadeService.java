package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.exception.ConflitoException;
import br.edu.ucsal.campus.exception.NaoEncontradoException;
import br.edu.ucsal.campus.model.Aluno;
import br.edu.ucsal.campus.model.EntidadeEstudantil;
import br.edu.ucsal.campus.model.MembroEntidade;
import br.edu.ucsal.campus.model.enums.Permissao;
import br.edu.ucsal.campus.model.enums.SituacaoAcademica;
import br.edu.ucsal.campus.model.enums.StatusMembro;
import br.edu.ucsal.campus.repository.AlunoRepository;
import br.edu.ucsal.campus.repository.EntidadeEstudantilRepository;
import br.edu.ucsal.campus.repository.MembroEntidadeRepository;
import br.edu.ucsal.campus.security.AutorizacaoEntidade;
import br.edu.ucsal.campus.security.UsuarioAutenticado;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * RF19/RF20 - Participação de alunos nas entidades.
 *
 * Aprovar, recusar e desativar exigem GERENCIAR_MEMBROS. Ninguém desativa
 * a si mesmo, a presidência ou quem tem permissões que ele não tem.
 */
@Service
public class MembroEntidadeService {

    private final MembroEntidadeRepository membroEntidadeRepository;
    private final AlunoRepository alunoRepository;
    private final EntidadeEstudantilRepository entidadeEstudantilRepository;
    private final AutorizacaoEntidade autorizacaoEntidade;
    private final AuditoriaService auditoriaService;

    public MembroEntidadeService(
            MembroEntidadeRepository membroEntidadeRepository,
            AlunoRepository alunoRepository,
            EntidadeEstudantilRepository entidadeEstudantilRepository,
            AutorizacaoEntidade autorizacaoEntidade,
            AuditoriaService auditoriaService) {

        this.membroEntidadeRepository = membroEntidadeRepository;
        this.alunoRepository = alunoRepository;
        this.entidadeEstudantilRepository = entidadeEstudantilRepository;
        this.autorizacaoEntidade = autorizacaoEntidade;
        this.auditoriaService = auditoriaService;
    }

    // RF19 - Solicita participação em uma entidade
    @Transactional
    public MembroEntidade solicitarParticipacao(
            Long entidadeId,
            UsuarioAutenticado usuario) {

        UsuarioAutenticado.exigir(usuario);

        if (entidadeId == null) {
            throw new IllegalArgumentException("A entidade é obrigatória");
        }

        Aluno aluno = alunoRepository.findByUsuarioId(usuario.id())
                .orElseThrow(() -> new AccessDeniedException(
                        "Não existe um cadastro de aluno associado a este usuário"));

        validarSituacaoAcademica(aluno);

        EntidadeEstudantil entidade = entidadeEstudantilRepository.findById(entidadeId)
                .orElseThrow(() -> new NaoEncontradoException("Entidade estudantil não encontrada"));

        if (!entidade.isAprovada()) {
            throw new ConflitoException(
                    "Não é possível solicitar participação em uma entidade que não está aprovada");
        }

        MembroEntidade membro = membroEntidadeRepository
                .findByAlunoIdAndEntidadeId(aluno.getId(), entidade.getId())
                .orElse(null);

        StatusMembro statusAnterior = null;

        if (membro != null) {
            statusAnterior = membro.getStatus();

            boolean podeReenviar = statusAnterior == StatusMembro.RECUSADO
                    || statusAnterior == StatusMembro.INATIVO;

            if (!podeReenviar) {
                throw new ConflitoException(
                        "Você já possui uma solicitação ou vínculo com esta entidade");
            }
        } else {
            membro = new MembroEntidade();
            membro.setAluno(aluno);
            membro.setEntidade(entidade);
        }

        // Toda (re)entrada começa sem cargo e aguardando aprovação
        membro.setCargo(null);
        membro.setStatus(StatusMembro.SOLICITADO);

        MembroEntidade membroSalvo = membroEntidadeRepository.save(membro);

        auditoriaService.registrar(
                usuario,
                statusAnterior == null ? "SOLICITAR_PARTICIPACAO" : "REATIVAR_SOLICITACAO",
                "MEMBRO_ENTIDADE",
                membroSalvo.getId(),
                statusAnterior == null ? null : "status=" + statusAnterior,
                "status=" + StatusMembro.SOLICITADO,
                "Solicitação de participação na entidade " + entidade.getNome());

        return membroSalvo;
    }

    // Lista solicitações pendentes de uma entidade
    @Transactional(readOnly = true)
    public List<MembroEntidade> listarSolicitacoesPendentes(
            Long entidadeId,
            UsuarioAutenticado usuario) {

        exigirGestorDeMembros(entidadeId, usuario);

        return membroEntidadeRepository.findByEntidadeIdAndStatus(entidadeId, StatusMembro.SOLICITADO);
    }

    // RF20 - Aprova a solicitação de participação
    @Transactional
    public MembroEntidade aprovarSolicitacao(
            Long entidadeId,
            Long membroId,
            UsuarioAutenticado usuario) {

        exigirGestorDeMembros(entidadeId, usuario);

        MembroEntidade membro = buscarSolicitacaoPendente(entidadeId, membroId);

        // A situação pode ter mudado desde o pedido
        validarSituacaoAcademica(membro.getAluno());

        membro.setCargo(null);
        membro.setStatus(StatusMembro.ATIVO);

        MembroEntidade membroSalvo = membroEntidadeRepository.save(membro);

        auditoriaService.registrar(
                usuario,
                "APROVAR_SOLICITACAO",
                "MEMBRO_ENTIDADE",
                membroSalvo.getId(),
                "status=" + StatusMembro.SOLICITADO,
                "status=" + StatusMembro.ATIVO + "; tipo=" + membroSalvo.getTipoMembro(),
                "Aprovação da participação do aluno na entidade " + membro.getEntidade().getNome());

        return membroSalvo;
    }

    // Recusa a solicitação de participação
    @Transactional
    public MembroEntidade recusarSolicitacao(
            Long entidadeId,
            Long membroId,
            UsuarioAutenticado usuario) {

        exigirGestorDeMembros(entidadeId, usuario);

        MembroEntidade membro = buscarSolicitacaoPendente(entidadeId, membroId);
        membro.setStatus(StatusMembro.RECUSADO);

        MembroEntidade membroSalvo = membroEntidadeRepository.save(membro);

        auditoriaService.registrar(
                usuario,
                "RECUSAR_SOLICITACAO",
                "MEMBRO_ENTIDADE",
                membroSalvo.getId(),
                "status=" + StatusMembro.SOLICITADO,
                "status=" + StatusMembro.RECUSADO,
                "Recusa da solicitação de participação na entidade " + membro.getEntidade().getNome());

        return membroSalvo;
    }

    // Desativa um membro da entidade
    @Transactional
    public MembroEntidade desativarMembro(
            Long entidadeId,
            Long membroId,
            UsuarioAutenticado usuario) {

        MembroEntidade gestor = exigirGestorDeMembros(entidadeId, usuario);

        MembroEntidade membro = buscarMembroDaEntidade(entidadeId, membroId);

        if (!membro.isAtivo()) {
            throw new ConflitoException("Somente membros ativos podem ser desativados");
        }

        if (!gestor.podeGerenciar(membro)) {
            throw new AccessDeniedException(
                    "Você não pode desativar este membro: não é permitido desativar "
                            + "a si mesmo, a presidência ou quem tem permissões que você não tem");
        }

        String cargoAnterior = membro.getCargo() == null ? "nenhum" : membro.getCargo().getNome();

        // Quem sai da entidade perde o cargo; ao voltar, recomeça como membro
        membro.setCargo(null);
        membro.setStatus(StatusMembro.INATIVO);

        MembroEntidade membroSalvo = membroEntidadeRepository.save(membro);

        auditoriaService.registrar(
                usuario,
                "DESATIVAR_MEMBRO",
                "MEMBRO_ENTIDADE",
                membroSalvo.getId(),
                "status=" + StatusMembro.ATIVO + "; cargo=" + cargoAnterior,
                "status=" + StatusMembro.INATIVO + "; cargo=nenhum",
                "Desativação de membro da entidade " + membro.getEntidade().getNome());

        return membroSalvo;
    }

    // Lista somente os membros ativos de uma entidade para usuários autenticados
    @Transactional(readOnly = true)
    public List<MembroEntidade> listarMembros(
            Long entidadeId,
            UsuarioAutenticado usuario) {

        UsuarioAutenticado.exigir(usuario);

        if (entidadeId == null) {
            throw new IllegalArgumentException("A entidade é obrigatória");
        }

        return membroEntidadeRepository.findByEntidadeIdAndStatus(entidadeId, StatusMembro.ATIVO);
    }

    // ---------- Auxiliares ----------

    private MembroEntidade exigirGestorDeMembros(Long entidadeId, UsuarioAutenticado usuario) {
        return autorizacaoEntidade.exigirPermissao(
                usuario, entidadeId, Permissao.GERENCIAR_MEMBROS, "gerenciar membros");
    }

    private MembroEntidade buscarMembroDaEntidade(Long entidadeId, Long membroId) {
        return membroEntidadeRepository.findById(membroId)
                .filter(m -> m.pertenceA(entidadeId))
                .orElseThrow(() -> new NaoEncontradoException("Membro não encontrado nesta entidade"));
    }

    private MembroEntidade buscarSolicitacaoPendente(Long entidadeId, Long membroId) {
        MembroEntidade membro = buscarMembroDaEntidade(entidadeId, membroId);

        if (membro.getStatus() != StatusMembro.SOLICITADO) {
            throw new ConflitoException("Esta solicitação não está pendente");
        }

        return membro;
    }

    private void validarSituacaoAcademica(Aluno aluno) {
        if (!aluno.isCursando()) {
            throw new ConflitoException(
                    "Somente alunos com situação acadêmica em andamento podem participar de uma entidade");
        }
    }
}
