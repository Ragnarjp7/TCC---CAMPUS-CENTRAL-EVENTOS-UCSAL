package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.dto.DTOLigaRequest;
import br.edu.ucsal.campus.dto.DTOLigaResponse;
import br.edu.ucsal.campus.exception.ConflitoException;
import br.edu.ucsal.campus.exception.NaoEncontradoException;
import br.edu.ucsal.campus.model.Aluno;
import br.edu.ucsal.campus.model.Cargo;
import br.edu.ucsal.campus.model.Curso;
import br.edu.ucsal.campus.model.Liga;
import br.edu.ucsal.campus.model.MembroLiga;
import br.edu.ucsal.campus.model.Professor;
import br.edu.ucsal.campus.model.enums.SituacaoAcademica;
import br.edu.ucsal.campus.model.enums.StatusAjusteLiga;
import br.edu.ucsal.campus.model.enums.StatusLiga;
import br.edu.ucsal.campus.model.enums.StatusMembro;
import br.edu.ucsal.campus.repository.AlunoRepository;
import br.edu.ucsal.campus.repository.CargoRepository;
import br.edu.ucsal.campus.repository.CursoRepository;
import br.edu.ucsal.campus.repository.LigaRepository;
import br.edu.ucsal.campus.repository.MembroLigaRepository;
import br.edu.ucsal.campus.repository.ProfessorRepository;
import br.edu.ucsal.campus.repository.SolicitacaoAjusteLigaRepository;
import br.edu.ucsal.campus.security.UsuarioAutenticado;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.time.LocalDateTime;

@Service
public class LigaService {

    private final LigaRepository ligaRepository;
    private final CursoRepository cursoRepository;
    private final ProfessorRepository professorRepository;
    private final AlunoRepository alunoRepository;
    private final CargoRepository cargoRepository;
    private final MembroLigaRepository membroLigaRepository;
    private final AuditoriaService auditoriaService;
    private final SolicitacaoAjusteLigaRepository solicitacaoAjusteLigaRepository;

    public LigaService(
            LigaRepository ligaRepository,
            CursoRepository cursoRepository,
            ProfessorRepository professorRepository,
            AlunoRepository alunoRepository,
            CargoRepository cargoRepository,
            MembroLigaRepository membroLigaRepository,
            AuditoriaService auditoriaService,
            SolicitacaoAjusteLigaRepository solicitacaoAjusteLigaRepository) {

        this.ligaRepository = ligaRepository;
        this.cursoRepository = cursoRepository;
        this.professorRepository = professorRepository;
        this.alunoRepository = alunoRepository;
        this.cargoRepository = cargoRepository;
        this.membroLigaRepository = membroLigaRepository;
        this.auditoriaService = auditoriaService;
        this.solicitacaoAjusteLigaRepository = solicitacaoAjusteLigaRepository;
    }

    // Identifica o curso coordenado pelo usuário autenticado
    private Curso buscarCursoDoCoordenador(UsuarioAutenticado usuario) {

        UsuarioAutenticado.exigir(usuario);

        if (!usuario.isCoordenador()) {
            throw new AccessDeniedException("Somente coordenadores de curso podem gerenciar ligas");
        }

        Professor coordenador = professorRepository
                .findByUsuarioId(usuario.id())
                .orElseThrow(() -> new AccessDeniedException(
                        "Não existe cadastro de professor para este coordenador"));

        if (coordenador.getCurso() == null) {
            throw new ConflitoException(
                    "O professor não está vinculado a um curso");
        }

        Curso curso = cursoRepository.findById(coordenador.getCurso().getId())
                .orElseThrow(() -> new NaoEncontradoException(
                        "Curso do coordenador não encontrado"));

        if (!curso.isCoordenadoPor(usuario.id())) {
            throw new AccessDeniedException("Você não é o coordenador deste curso");
        }

        return curso;
    }

    // Busca e valida um orientador pertencente ao curso da liga
    private Professor buscarOrientadorDoCurso(
            Long professorId,
            Long cursoId) {

        Professor orientador = professorRepository.findById(professorId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Orientador não encontrado"));

        if (orientador.getCurso() == null
                || !orientador.getCurso().getId().equals(cursoId)) {

            throw new ConflitoException(
                    "O orientador precisa estar vinculado ao mesmo curso da liga");
        }

        return orientador;
    }

    // Criar liga vinculada ao curso do coordenador
    @Transactional
    public DTOLigaResponse criar(
            DTOLigaRequest request,
            UsuarioAutenticado usuario) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Os dados da liga são obrigatórios");
        }

        if (request.nome() == null || request.nome().isBlank()) {
            throw new IllegalArgumentException(
                    "O nome da liga é obrigatório");
        }

        if (request.alunoResponsavelId() == null) {
            throw new IllegalArgumentException(
                    "O aluno responsável pela liga é obrigatório");
        }

        if (ligaRepository.existsByNomeIgnoreCaseAndAtivaTrue(request.nome().trim())) {
            throw new IllegalArgumentException(
                    "Já existe uma liga com esse nome");
        }

        Curso curso = buscarCursoDoCoordenador(usuario);

        Aluno alunoResponsavel = alunoRepository
                .findById(request.alunoResponsavelId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Aluno responsável não encontrado"));

        if (alunoResponsavel.getSituacao()
                != SituacaoAcademica.EM_ANDAMENTO) {

            throw new ConflitoException(
                    "O aluno responsável precisa estar com a situação acadêmica EM_ANDAMENTO");
        }

        if (!alunoResponsavel.getCurso().getId().equals(curso.getId())) {
            throw new ConflitoException(
                    "O aluno responsável precisa pertencer ao curso do coordenador");
        }

        Liga liga = new Liga();
        liga.setNome(request.nome().trim());
        liga.setDescricao(request.descricao());
        liga.setCurso(curso);
        liga.setAlunoResponsavel(alunoResponsavel);
        liga.setStatus(StatusLiga.PENDENTE);

        if (request.orientadorId() != null) {
            Professor orientador = buscarOrientadorDoCurso(
                    request.orientadorId(),
                    curso.getId());

            liga.setOrientador(orientador);
        }

        Liga ligaSalva = ligaRepository.save(liga);

        auditoriaService.registrar(
                usuario,
                "CRIAR",
                "LIGA",
                ligaSalva.getId(),
                null,
                "status=" + StatusLiga.PENDENTE,
                "Criação da liga " + ligaSalva.getNome()
        );

        return DTOLigaResponse.de(ligaSalva);
    }

    // RF22 - Atribui ou substitui o orientador de uma liga
    @Transactional
    public DTOLigaResponse atribuirOrientador(
            Long ligaId,
            Long professorId,
            UsuarioAutenticado usuario) {

        Curso curso = buscarCursoDoCoordenador(usuario);

        Liga liga = buscarLigaDoCurso(ligaId, curso.getId());

        Professor orientador = buscarOrientadorDoCurso(
                professorId,
                curso.getId());

        Long orientadorAnteriorId = liga.getOrientador() != null
                ? liga.getOrientador().getId()
                : null;

        liga.setOrientador(orientador);

        Liga ligaSalva = ligaRepository.save(liga);

        auditoriaService.registrar(
                usuario,
                "ATRIBUIR_ORIENTADOR",
                "LIGA",
                ligaSalva.getId(),
                "orientadorId=" + orientadorAnteriorId,
                "orientadorId=" + orientador.getId(),
                "Atribuição ou substituição do orientador da liga "
                        + ligaSalva.getNome()
        );

        return DTOLigaResponse.de(ligaSalva);
    }

    // RF22 - Remove o orientador de uma liga
    @Transactional
    public DTOLigaResponse removerOrientador(
            Long ligaId,
            UsuarioAutenticado usuario) {

        Curso curso = buscarCursoDoCoordenador(usuario);

        Liga liga = buscarLigaDoCurso(ligaId, curso.getId());

        if (liga.getOrientador() == null) {
            throw new ConflitoException(
                    "Esta liga não possui um orientador atribuído");
        }

        Long orientadorAnteriorId = liga.getOrientador().getId();

        liga.setOrientador(null);

        Liga ligaSalva = ligaRepository.save(liga);

        auditoriaService.registrar(
                usuario,
                "REMOVER_ORIENTADOR",
                "LIGA",
                ligaSalva.getId(),
                "orientadorId=" + orientadorAnteriorId,
                null,
                "Remoção do orientador da liga " + ligaSalva.getNome()
        );

        return DTOLigaResponse.de(ligaSalva);
    }

    // Listar ligas aprovadas publicamente
    @Transactional(readOnly = true)
    public List<DTOLigaResponse> listarPublicas() {

        return ligaRepository.findByAtivaTrueAndStatus(StatusLiga.APROVADA)
                .stream()
                .map(DTOLigaResponse::de)
                .toList();
    }

    // Listar ligas pendentes do curso do coordenador
    @Transactional(readOnly = true)
    public List<DTOLigaResponse> listarPendentes(
            UsuarioAutenticado usuario) {

        Curso curso = buscarCursoDoCoordenador(usuario);

        return ligaRepository.findByAtivaTrueAndStatusAndCursoId(
                        StatusLiga.PENDENTE,
                        curso.getId())
                .stream()
                .map(DTOLigaResponse::de)
                .toList();
    }

    // Aprovar liga do próprio curso e criar seu primeiro responsável
    @Transactional
    public DTOLigaResponse aprovar(
            Long id,
            UsuarioAutenticado usuario) {

        Curso curso = buscarCursoDoCoordenador(usuario);

        Liga liga = buscarLigaDoCurso(id, curso.getId());

        if (liga.getStatus() != StatusLiga.PENDENTE) {
            throw new IllegalArgumentException(
                    "Somente ligas pendentes podem ser aprovadas");
        }

        boolean possuiAjustesNaoConcluidos =
                solicitacaoAjusteLigaRepository.existsByLigaIdAndStatusNot(
                        liga.getId(),
                        StatusAjusteLiga.CONCLUIDA
                );

        if (possuiAjustesNaoConcluidos) {
            throw new ConflitoException(
                    "A liga possui solicitações de ajustes do CAEX que ainda precisam ser concluídas");
        }

        Aluno alunoResponsavel = liga.getAlunoResponsavel();

        if (alunoResponsavel == null) {
            throw new ConflitoException(
                    "A liga não possui um aluno responsável cadastrado");
        }

        if (alunoResponsavel.getSituacao()
                != SituacaoAcademica.EM_ANDAMENTO) {

            throw new ConflitoException(
                    "O aluno responsável não está mais com a situação acadêmica EM_ANDAMENTO");
        }

        if (!alunoResponsavel.getCurso().getId().equals(liga.getCurso().getId())) {
            throw new ConflitoException(
                    "O aluno responsável não pertence ao curso desta liga");
        }

        // Cria a presidência da liga (todas as permissões), ocupada pelo aluno responsável
        Cargo cargo = cargoRepository.save(Cargo.presidenciaDe(liga));

        // Cria ou atualiza o vínculo do aluno responsável
        MembroLiga membroResponsavel = membroLigaRepository
                .findByAlunoIdAndLigaId(
                        alunoResponsavel.getId(),
                        liga.getId()
                )
                .orElseGet(MembroLiga::new);

        membroResponsavel.setAluno(alunoResponsavel);
        membroResponsavel.setLiga(liga);
        membroResponsavel.setCargo(cargo);
        membroResponsavel.setStatus(StatusMembro.ATIVO);

        membroLigaRepository.save(membroResponsavel);

        // Aprova a liga após criar seu primeiro responsável
        liga.setStatus(StatusLiga.APROVADA);

        Liga ligaSalva = ligaRepository.save(liga);

        auditoriaService.registrar(
                usuario,
                "APROVAR",
                "LIGA",
                ligaSalva.getId(),
                "status=" + StatusLiga.PENDENTE,
                "status=" + StatusLiga.APROVADA,
                "Aprovação da liga " + ligaSalva.getNome()
        );

        return DTOLigaResponse.de(ligaSalva);
    }

    // Rejeitar liga do próprio curso
    @Transactional
    public DTOLigaResponse rejeitar(
            Long id,
            UsuarioAutenticado usuario) {

        Curso curso = buscarCursoDoCoordenador(usuario);

        Liga liga = buscarLigaDoCurso(id, curso.getId());

        if (liga.getStatus() != StatusLiga.PENDENTE) {
            throw new IllegalArgumentException(
                    "Somente ligas pendentes podem ser rejeitadas");
        }

        liga.setStatus(StatusLiga.REJEITADA);

        Liga ligaSalva = ligaRepository.save(liga);

        auditoriaService.registrar(
                usuario,
                "REJEITAR",
                "LIGA",
                ligaSalva.getId(),
                "status=" + StatusLiga.PENDENTE,
                "status=" + StatusLiga.REJEITADA,
                "Rejeição da liga " + ligaSalva.getNome()
        );

        return DTOLigaResponse.de(ligaSalva);
    }

    // RF32 - Exclusão lógica: preserva os vínculos e o histórico da liga.
    @Transactional
    public void excluir(Long id, UsuarioAutenticado usuario) {
        Curso curso = buscarCursoDoCoordenador(usuario);
        Liga liga = buscarLigaDoCurso(id, curso.getId());
        liga.setAtiva(false);
        liga.setDataExclusao(LocalDateTime.now());
        ligaRepository.save(liga);
        auditoriaService.registrar(
                usuario,
                "EXCLUIR_LOGICAMENTE",
                "LIGA",
                liga.getId(),
                "ativa=true",
                "ativa=false",
                "Exclusão lógica da liga " + liga.getNome());
    }

    private Liga buscarLigaDoCurso(Long id, Long cursoId) {

        Liga liga = ligaRepository.findByIdAndAtivaTrue(id)
                .orElseThrow(() -> new NaoEncontradoException("Liga não encontrada ou excluída"));

        if (!liga.pertenceAoCurso(cursoId)) {
            throw new AccessDeniedException("Esta liga não pertence ao seu curso");
        }

        return liga;
    }
}
