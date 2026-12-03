package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.dto.DTOEntidadeEstudantilRequest;
import br.edu.ucsal.campus.dto.DTOEntidadeEstudantilResponse;
import br.edu.ucsal.campus.exception.ConflitoException;
import br.edu.ucsal.campus.exception.NaoEncontradoException;
import br.edu.ucsal.campus.model.Aluno;
import br.edu.ucsal.campus.model.Cargo;
import br.edu.ucsal.campus.model.Curso;
import br.edu.ucsal.campus.model.EntidadeEstudantil;
import br.edu.ucsal.campus.model.MembroEntidade;
import br.edu.ucsal.campus.model.Professor;
import br.edu.ucsal.campus.model.enums.StatusAjusteEntidade;
import br.edu.ucsal.campus.model.enums.StatusEntidade;
import br.edu.ucsal.campus.model.enums.StatusMembro;
import br.edu.ucsal.campus.model.enums.TipoEntidade;
import br.edu.ucsal.campus.repository.AlunoRepository;
import br.edu.ucsal.campus.repository.CargoRepository;
import br.edu.ucsal.campus.repository.CursoRepository;
import br.edu.ucsal.campus.repository.EntidadeEstudantilRepository;
import br.edu.ucsal.campus.repository.MembroEntidadeRepository;
import br.edu.ucsal.campus.repository.ProfessorRepository;
import br.edu.ucsal.campus.repository.SolicitacaoAjusteEntidadeRepository;
import br.edu.ucsal.campus.security.UsuarioAutenticado;
import br.edu.ucsal.campus.security.moderacao.Moderacoes;
import br.edu.ucsal.campus.security.moderacao.Poder;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Cadastro e aprovação de entidades estudantis (ligas, atléticas, empresas júnior...).
 * Quem pode agir sobre cada entidade vem da moderação ({@link Poder#GERIR_ENTIDADES}):
 * Admin e CAEX em qualquer curso; o coordenador, só nos cursos que coordena.
 */
@Service
public class EntidadeEstudantilService {

    private static final String SEM_PERMISSAO =
            "Você só pode gerir entidades dos cursos que modera";

    private final EntidadeEstudantilRepository entidadeEstudantilRepository;
    private final CursoRepository cursoRepository;
    private final ProfessorRepository professorRepository;
    private final AlunoRepository alunoRepository;
    private final CargoRepository cargoRepository;
    private final MembroEntidadeRepository membroEntidadeRepository;
    private final AuditoriaService auditoriaService;
    private final SolicitacaoAjusteEntidadeRepository solicitacaoAjusteEntidadeRepository;
    private final Moderacoes moderacoes;

    public EntidadeEstudantilService(
            EntidadeEstudantilRepository entidadeEstudantilRepository,
            CursoRepository cursoRepository,
            ProfessorRepository professorRepository,
            AlunoRepository alunoRepository,
            CargoRepository cargoRepository,
            MembroEntidadeRepository membroEntidadeRepository,
            AuditoriaService auditoriaService,
            SolicitacaoAjusteEntidadeRepository solicitacaoAjusteEntidadeRepository,
            Moderacoes moderacoes) {

        this.entidadeEstudantilRepository = entidadeEstudantilRepository;
        this.cursoRepository = cursoRepository;
        this.professorRepository = professorRepository;
        this.alunoRepository = alunoRepository;
        this.cargoRepository = cargoRepository;
        this.membroEntidadeRepository = membroEntidadeRepository;
        this.auditoriaService = auditoriaService;
        this.solicitacaoAjusteEntidadeRepository = solicitacaoAjusteEntidadeRepository;
        this.moderacoes = moderacoes;
    }

    @Transactional
    public DTOEntidadeEstudantilResponse criar(
            DTOEntidadeEstudantilRequest request,
            UsuarioAutenticado usuario) {

        validarPedido(request);

        Curso curso = cursoRepository.findById(request.cursoId())
                .orElseThrow(() -> new NaoEncontradoException("Curso não encontrado"));

        moderacoes.de(usuario).exigir(Poder.GERIR_ENTIDADES, curso, SEM_PERMISSAO);

        Aluno alunoResponsavel = alunoRepository.findById(request.alunoResponsavelId())
                .orElseThrow(() -> new IllegalArgumentException("Aluno responsável não encontrado"));

        exigirResponsavelValido(alunoResponsavel, curso);

        EntidadeEstudantil entidade = new EntidadeEstudantil();
        entidade.setNome(request.nome().trim());
        entidade.setDescricao(request.descricao());
        entidade.setTipo(Optional.ofNullable(request.tipo()).orElse(TipoEntidade.LIGA_ACADEMICA));
        entidade.setCurso(curso);
        entidade.setAlunoResponsavel(alunoResponsavel);
        entidade.setStatus(StatusEntidade.PENDENTE);

        Optional.ofNullable(request.orientadorId())
                .map(id -> buscarOrientadorDoCurso(id, curso.getId()))
                .ifPresent(entidade::setOrientador);

        EntidadeEstudantil salva = entidadeEstudantilRepository.save(entidade);

        registrar(usuario, "CRIAR", salva, null, "status=" + StatusEntidade.PENDENTE,
                "Criação da entidade " + salva.getNome());

        return DTOEntidadeEstudantilResponse.de(salva);
    }

    // RF22 - Atribui ou substitui o orientador de uma entidade
    @Transactional
    public DTOEntidadeEstudantilResponse atribuirOrientador(
            Long entidadeId,
            Long professorId,
            UsuarioAutenticado usuario) {

        EntidadeEstudantil entidade = buscarModeravel(entidadeId, usuario);
        Professor orientador = buscarOrientadorDoCurso(professorId, entidade.getCurso().getId());
        Long anteriorId = Optional.ofNullable(entidade.getOrientador()).map(Professor::getId).orElse(null);

        entidade.setOrientador(orientador);
        EntidadeEstudantil salva = entidadeEstudantilRepository.save(entidade);

        registrar(usuario, "ATRIBUIR_ORIENTADOR", salva,
                "orientadorId=" + anteriorId, "orientadorId=" + orientador.getId(),
                "Atribuição ou substituição do orientador da entidade " + salva.getNome());

        return DTOEntidadeEstudantilResponse.de(salva);
    }

    // RF22 - Remove o orientador de uma entidade
    @Transactional
    public DTOEntidadeEstudantilResponse removerOrientador(
            Long entidadeId,
            UsuarioAutenticado usuario) {

        EntidadeEstudantil entidade = buscarModeravel(entidadeId, usuario);

        Professor anterior = Optional.ofNullable(entidade.getOrientador())
                .orElseThrow(() -> new ConflitoException("Esta entidade não possui um orientador atribuído"));

        entidade.setOrientador(null);
        EntidadeEstudantil salva = entidadeEstudantilRepository.save(entidade);

        registrar(usuario, "REMOVER_ORIENTADOR", salva, "orientadorId=" + anterior.getId(), null,
                "Remoção do orientador da entidade " + salva.getNome());

        return DTOEntidadeEstudantilResponse.de(salva);
    }

    @Transactional(readOnly = true)
    public List<DTOEntidadeEstudantilResponse> listarPublicas() {
        return entidadeEstudantilRepository.findByStatus(StatusEntidade.APROVADA)
                .stream()
                .map(DTOEntidadeEstudantilResponse::de)
                .toList();
    }

    /** Pendentes que o usuário pode analisar: todas (Admin/CAEX) ou as dos cursos que coordena. */
    @Transactional(readOnly = true)
    public List<DTOEntidadeEstudantilResponse> listarPendentes(UsuarioAutenticado usuario) {
        List<EntidadeEstudantil> pendentes = moderacoes.de(usuario).consultar(
                Poder.GERIR_ENTIDADES,
                () -> entidadeEstudantilRepository.findByStatus(StatusEntidade.PENDENTE),
                cursos -> entidadeEstudantilRepository.findByStatusAndCursoIdIn(StatusEntidade.PENDENTE, cursos),
                List::of);

        return pendentes.stream().map(DTOEntidadeEstudantilResponse::de).toList();
    }

    /** Aprova a entidade e dá a presidência (todas as permissões) ao aluno responsável. */
    @Transactional
    public DTOEntidadeEstudantilResponse aprovar(Long id, UsuarioAutenticado usuario) {

        EntidadeEstudantil entidade = buscarPendenteModeravel(id, usuario);

        if (solicitacaoAjusteEntidadeRepository.existsByEntidadeIdAndStatusNot(
                entidade.getId(), StatusAjusteEntidade.CONCLUIDA)) {
            throw new ConflitoException(
                    "A entidade possui solicitações de ajustes do CAEX que ainda precisam ser concluídas");
        }

        Aluno responsavel = Optional.ofNullable(entidade.getAlunoResponsavel())
                .orElseThrow(() -> new ConflitoException("A entidade não possui um aluno responsável cadastrado"));

        exigirResponsavelValido(responsavel, entidade.getCurso());

        Cargo presidencia = cargoRepository.save(Cargo.presidenciaDe(entidade));

        MembroEntidade membro = membroEntidadeRepository
                .findByAlunoIdAndEntidadeId(responsavel.getId(), entidade.getId())
                .orElseGet(MembroEntidade::new);
        membro.setAluno(responsavel);
        membro.setEntidade(entidade);
        membro.setCargo(presidencia);
        membro.setStatus(StatusMembro.ATIVO);
        membroEntidadeRepository.save(membro);

        return mudarStatus(entidade, StatusEntidade.APROVADA, "APROVAR", "Aprovação", usuario);
    }

    @Transactional
    public DTOEntidadeEstudantilResponse rejeitar(Long id, UsuarioAutenticado usuario) {
        EntidadeEstudantil entidade = buscarPendenteModeravel(id, usuario);
        return mudarStatus(entidade, StatusEntidade.REJEITADA, "REJEITAR", "Rejeição", usuario);
    }

    // ---------- apoio ----------

    private void validarPedido(DTOEntidadeEstudantilRequest request) {
        if (request == null || request.nome() == null || request.nome().isBlank()) {
            throw new IllegalArgumentException("O nome da entidade é obrigatório");
        }
        if (request.cursoId() == null) {
            throw new IllegalArgumentException("O curso da entidade é obrigatório");
        }
        if (request.alunoResponsavelId() == null) {
            throw new IllegalArgumentException("O aluno responsável pela entidade é obrigatório");
        }
        if (entidadeEstudantilRepository.existsByNomeIgnoreCase(request.nome().trim())) {
            throw new ConflitoException("Já existe uma entidade com esse nome");
        }
    }

    private void exigirResponsavelValido(Aluno aluno, Curso curso) {
        if (!aluno.isCursando()) {
            throw new ConflitoException("O aluno responsável precisa estar com o curso em andamento");
        }
        if (!aluno.pertenceAoCurso(curso)) {
            throw new ConflitoException("O aluno responsável precisa pertencer ao curso da entidade");
        }
    }

    private Professor buscarOrientadorDoCurso(Long professorId, Long cursoId) {
        Professor orientador = professorRepository.findById(professorId)
                .orElseThrow(() -> new IllegalArgumentException("Orientador não encontrado"));

        if (orientador.getCurso() == null || !orientador.getCurso().getId().equals(cursoId)) {
            throw new ConflitoException("O orientador precisa estar vinculado ao mesmo curso da entidade");
        }
        return orientador;
    }

    /** Busca a entidade exigindo que o usuário possa geri-la. */
    private EntidadeEstudantil buscarModeravel(Long id, UsuarioAutenticado usuario) {
        EntidadeEstudantil entidade = entidadeEstudantilRepository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Entidade estudantil não encontrada"));

        moderacoes.de(usuario).exigir(Poder.GERIR_ENTIDADES, entidade, SEM_PERMISSAO);
        return entidade;
    }

    private EntidadeEstudantil buscarPendenteModeravel(Long id, UsuarioAutenticado usuario) {
        EntidadeEstudantil entidade = buscarModeravel(id, usuario);
        if (entidade.getStatus() != StatusEntidade.PENDENTE) {
            throw new ConflitoException("Somente entidades pendentes podem ser aprovadas ou rejeitadas");
        }
        return entidade;
    }

    private DTOEntidadeEstudantilResponse mudarStatus(
            EntidadeEstudantil entidade,
            StatusEntidade novo,
            String acao,
            String descricaoAcao,
            UsuarioAutenticado usuario) {

        StatusEntidade anterior = entidade.getStatus();
        entidade.setStatus(novo);
        EntidadeEstudantil salva = entidadeEstudantilRepository.save(entidade);

        registrar(usuario, acao, salva, "status=" + anterior, "status=" + novo,
                descricaoAcao + " da entidade " + salva.getNome());

        return DTOEntidadeEstudantilResponse.de(salva);
    }

    private void registrar(
            UsuarioAutenticado usuario,
            String acao,
            EntidadeEstudantil entidade,
            String antes,
            String depois,
            String descricao) {

        auditoriaService.registrar(usuario, acao, "ENTIDADE", entidade.getId(), antes, depois, descricao);
    }
}
