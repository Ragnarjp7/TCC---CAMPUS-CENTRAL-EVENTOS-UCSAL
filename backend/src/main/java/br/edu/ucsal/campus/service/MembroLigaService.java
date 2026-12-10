package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.exception.ConflitoException;
import br.edu.ucsal.campus.exception.NaoEncontradoException;
import br.edu.ucsal.campus.model.Aluno;
import br.edu.ucsal.campus.model.Liga;
import br.edu.ucsal.campus.model.MembroLiga;
import br.edu.ucsal.campus.model.enums.Permissao;
import br.edu.ucsal.campus.model.enums.SituacaoAcademica;
import br.edu.ucsal.campus.model.enums.StatusMembro;
import br.edu.ucsal.campus.repository.AlunoRepository;
import br.edu.ucsal.campus.repository.LigaRepository;
import br.edu.ucsal.campus.repository.MembroLigaRepository;
import br.edu.ucsal.campus.security.AutorizacaoLiga;
import br.edu.ucsal.campus.security.UsuarioAutenticado;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * RF19/RF20 - Participação de alunos nas ligas.
 *
 * Aprovar, recusar e desativar exigem GERENCIAR_MEMBROS. Ninguém desativa
 * a si mesmo, a presidência ou quem tem permissões que ele não tem.
 */
@Service
public class MembroLigaService {

    private final MembroLigaRepository membroLigaRepository;
    private final AlunoRepository alunoRepository;
    private final LigaRepository ligaRepository;
    private final AutorizacaoLiga autorizacaoLiga;
    private final AuditoriaService auditoriaService;

    public MembroLigaService(
            MembroLigaRepository membroLigaRepository,
            AlunoRepository alunoRepository,
            LigaRepository ligaRepository,
            AutorizacaoLiga autorizacaoLiga,
            AuditoriaService auditoriaService) {

        this.membroLigaRepository = membroLigaRepository;
        this.alunoRepository = alunoRepository;
        this.ligaRepository = ligaRepository;
        this.autorizacaoLiga = autorizacaoLiga;
        this.auditoriaService = auditoriaService;
    }

    // RF19 - Solicita participação em uma liga
    @Transactional
    public MembroLiga solicitarParticipacao(
            Long ligaId,
            UsuarioAutenticado usuario) {

        UsuarioAutenticado.exigir(usuario);

        if (ligaId == null) {
            throw new IllegalArgumentException("A liga é obrigatória");
        }

        Aluno aluno = alunoRepository.findByUsuarioId(usuario.id())
                .orElseThrow(() -> new AccessDeniedException(
                        "Não existe um cadastro de aluno associado a este usuário"));

        validarSituacaoAcademica(aluno);

        Liga liga = ligaRepository.findByIdAndAtivaTrue(ligaId)
                .orElseThrow(() -> new NaoEncontradoException("Liga não encontrada"));

        if (!liga.isAprovada()) {
            throw new ConflitoException(
                    "Não é possível solicitar participação em uma liga que não está aprovada");
        }

        MembroLiga membro = membroLigaRepository
                .findByAlunoIdAndLigaId(aluno.getId(), liga.getId())
                .orElse(null);

        StatusMembro statusAnterior = null;

        if (membro != null) {
            statusAnterior = membro.getStatus();

            boolean podeReenviar = statusAnterior == StatusMembro.RECUSADO
                    || statusAnterior == StatusMembro.INATIVO;

            if (!podeReenviar) {
                throw new ConflitoException(
                        "Você já possui uma solicitação ou vínculo com esta liga");
            }
        } else {
            membro = new MembroLiga();
            membro.setAluno(aluno);
            membro.setLiga(liga);
        }

        // Toda (re)entrada começa sem cargo e aguardando aprovação
        membro.setCargo(null);
        membro.setStatus(StatusMembro.SOLICITADO);

        MembroLiga membroSalvo = membroLigaRepository.save(membro);

        auditoriaService.registrar(
                usuario,
                statusAnterior == null ? "SOLICITAR_PARTICIPACAO" : "REATIVAR_SOLICITACAO",
                "MEMBRO_LIGA",
                membroSalvo.getId(),
                statusAnterior == null ? null : "status=" + statusAnterior,
                "status=" + StatusMembro.SOLICITADO,
                "Solicitação de participação na liga " + liga.getNome());

        return membroSalvo;
    }

    // Lista solicitações pendentes de uma liga
    @Transactional(readOnly = true)
    public List<MembroLiga> listarSolicitacoesPendentes(
            Long ligaId,
            UsuarioAutenticado usuario) {

        exigirGestorDeMembros(ligaId, usuario);

        return membroLigaRepository.findByLigaIdAndStatus(ligaId, StatusMembro.SOLICITADO);
    }

    // RF20 - Aprova a solicitação de participação
    @Transactional
    public MembroLiga aprovarSolicitacao(
            Long ligaId,
            Long membroId,
            UsuarioAutenticado usuario) {

        exigirGestorDeMembros(ligaId, usuario);

        MembroLiga membro = buscarSolicitacaoPendente(ligaId, membroId);

        // A situação pode ter mudado desde o pedido
        validarSituacaoAcademica(membro.getAluno());

        membro.setCargo(null);
        membro.setStatus(StatusMembro.ATIVO);

        MembroLiga membroSalvo = membroLigaRepository.save(membro);

        auditoriaService.registrar(
                usuario,
                "APROVAR_SOLICITACAO",
                "MEMBRO_LIGA",
                membroSalvo.getId(),
                "status=" + StatusMembro.SOLICITADO,
                "status=" + StatusMembro.ATIVO + "; tipo=" + membroSalvo.getTipoMembro(),
                "Aprovação da participação do aluno na liga " + membro.getLiga().getNome());

        return membroSalvo;
    }

    // Recusa a solicitação de participação
    @Transactional
    public MembroLiga recusarSolicitacao(
            Long ligaId,
            Long membroId,
            UsuarioAutenticado usuario) {

        exigirGestorDeMembros(ligaId, usuario);

        MembroLiga membro = buscarSolicitacaoPendente(ligaId, membroId);
        membro.setStatus(StatusMembro.RECUSADO);

        MembroLiga membroSalvo = membroLigaRepository.save(membro);

        auditoriaService.registrar(
                usuario,
                "RECUSAR_SOLICITACAO",
                "MEMBRO_LIGA",
                membroSalvo.getId(),
                "status=" + StatusMembro.SOLICITADO,
                "status=" + StatusMembro.RECUSADO,
                "Recusa da solicitação de participação na liga " + membro.getLiga().getNome());

        return membroSalvo;
    }

    // Desativa um membro da liga
    @Transactional
    public MembroLiga desativarMembro(
            Long ligaId,
            Long membroId,
            UsuarioAutenticado usuario) {

        MembroLiga gestor = exigirGestorDeMembros(ligaId, usuario);

        MembroLiga membro = buscarMembroDaLiga(ligaId, membroId);

        if (!membro.isAtivo()) {
            throw new ConflitoException("Somente membros ativos podem ser desativados");
        }

        if (!gestor.podeGerenciar(membro)) {
            throw new AccessDeniedException(
                    "Você não pode desativar este membro: não é permitido desativar "
                            + "a si mesmo, a presidência ou quem tem permissões que você não tem");
        }

        String cargoAnterior = membro.getCargo() == null ? "nenhum" : membro.getCargo().getNome();

        // Quem sai da liga perde o cargo; ao voltar, recomeça como ligante
        membro.setCargo(null);
        membro.setStatus(StatusMembro.INATIVO);

        MembroLiga membroSalvo = membroLigaRepository.save(membro);

        auditoriaService.registrar(
                usuario,
                "DESATIVAR_MEMBRO",
                "MEMBRO_LIGA",
                membroSalvo.getId(),
                "status=" + StatusMembro.ATIVO + "; cargo=" + cargoAnterior,
                "status=" + StatusMembro.INATIVO + "; cargo=nenhum",
                "Desativação de membro da liga " + membro.getLiga().getNome());

        return membroSalvo;
    }

    // Lista somente os membros ativos de uma liga para usuários autenticados
    @Transactional(readOnly = true)
    public List<MembroLiga> listarMembros(
            Long ligaId,
            UsuarioAutenticado usuario) {

        UsuarioAutenticado.exigir(usuario);

        if (ligaId == null) {
            throw new IllegalArgumentException("A liga é obrigatória");
        }

        return membroLigaRepository.findByLigaIdAndStatus(ligaId, StatusMembro.ATIVO);
    }

    // ---------- Auxiliares ----------

    private MembroLiga exigirGestorDeMembros(Long ligaId, UsuarioAutenticado usuario) {
        return autorizacaoLiga.exigirPermissao(
                usuario, ligaId, Permissao.GERENCIAR_MEMBROS, "gerenciar membros");
    }

    private MembroLiga buscarMembroDaLiga(Long ligaId, Long membroId) {
        return membroLigaRepository.findById(membroId)
                .filter(m -> m.pertenceA(ligaId))
                .orElseThrow(() -> new NaoEncontradoException("Membro não encontrado nesta liga"));
    }

    private MembroLiga buscarSolicitacaoPendente(Long ligaId, Long membroId) {
        MembroLiga membro = buscarMembroDaLiga(ligaId, membroId);

        if (membro.getStatus() != StatusMembro.SOLICITADO) {
            throw new ConflitoException("Esta solicitação não está pendente");
        }

        return membro;
    }

    private void validarSituacaoAcademica(Aluno aluno) {
        if (aluno.getSituacao() != SituacaoAcademica.EM_ANDAMENTO) {
            throw new ConflitoException(
                    "Somente alunos com situação acadêmica em andamento podem participar de uma liga");
        }
    }
}
