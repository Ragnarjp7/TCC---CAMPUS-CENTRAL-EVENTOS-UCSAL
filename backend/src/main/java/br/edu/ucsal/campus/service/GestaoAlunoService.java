package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.dto.DTOAlunoRequest;
import br.edu.ucsal.campus.dto.DTOAlunoResponse;
import br.edu.ucsal.campus.exception.ConflitoException;
import br.edu.ucsal.campus.exception.NaoEncontradoException;
import br.edu.ucsal.campus.model.Aluno;
import br.edu.ucsal.campus.model.Curso;
import br.edu.ucsal.campus.model.Usuario;
import br.edu.ucsal.campus.model.enums.Papel;
import br.edu.ucsal.campus.model.enums.SituacaoAcademica;
import br.edu.ucsal.campus.repository.AlunoRepository;
import br.edu.ucsal.campus.repository.CursoRepository;
import br.edu.ucsal.campus.repository.UsuarioRepository;
import br.edu.ucsal.campus.security.UsuarioAutenticado;
import br.edu.ucsal.campus.security.moderacao.Moderacoes;
import br.edu.ucsal.campus.security.moderacao.Poder;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Gestão de alunos pela moderação ({@link Poder#GERIR_ALUNOS}): Admin e CAEX em qualquer curso;
 * o coordenador, só nos cursos que coordena. O perfil do próprio aluno fica no {@link AlunoService}.
 */
@Service
public class GestaoAlunoService {

    private static final String FORA_DO_ALCANCE = "Você só pode gerir alunos dos cursos que modera";

    private final AlunoRepository alunoRepository;
    private final CursoRepository cursoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditoriaService auditoriaService;
    private final Moderacoes moderacoes;

    public GestaoAlunoService(
            AlunoRepository alunoRepository,
            CursoRepository cursoRepository,
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            AuditoriaService auditoriaService,
            Moderacoes moderacoes) {

        this.alunoRepository = alunoRepository;
        this.cursoRepository = cursoRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditoriaService = auditoriaService;
        this.moderacoes = moderacoes;
    }

    /** Alunos que o usuário modera: todos (Admin/CAEX) ou os dos cursos que coordena. */
    @Transactional(readOnly = true)
    public List<DTOAlunoResponse> listar(UsuarioAutenticado usuario) {
        List<Aluno> alunos = moderacoes.de(usuario).consultar(
                Poder.GERIR_ALUNOS,
                alunoRepository::findAllCompleto,
                alunoRepository::findCompletoPorCursos,
                List::of);

        return alunos.stream().map(DTOAlunoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public DTOAlunoResponse buscar(Long id, UsuarioAutenticado usuario) {
        return DTOAlunoResponse.de(buscarModeravel(id, usuario));
    }

    /** Garante que o usuário modera o aluno (ex.: antes de mostrar as inscrições dele). */
    @Transactional(readOnly = true)
    public void exigirModeracao(Long alunoId, UsuarioAutenticado usuario) {
        buscarModeravel(alunoId, usuario);
    }

    @Transactional
    public DTOAlunoResponse criar(DTOAlunoRequest pedido, UsuarioAutenticado usuario) {

        validarCampos(pedido);

        Curso curso = cursoRepository.findById(pedido.cursoId())
                .orElseThrow(() -> new NaoEncontradoException("Curso não encontrado"));

        moderacoes.de(usuario).exigir(Poder.GERIR_ALUNOS, curso, FORA_DO_ALCANCE);

        String email = pedido.email().trim();
        String matricula = pedido.matricula().trim();

        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflitoException("Já existe um usuário com esse email");
        }
        if (alunoRepository.existsByMatricula(matricula)) {
            throw new ConflitoException("Já existe um aluno com essa matrícula");
        }

        Usuario conta = new Usuario();
        conta.setNome(pedido.nome().trim());
        conta.setEmail(email);
        conta.setSenhaHash(passwordEncoder.encode(pedido.senha()));
        // O papel é fixo: a API nunca aceita papéis vindos do cliente
        conta.setPapeis(new HashSet<>(Set.of(Papel.ALUNO)));

        Aluno aluno = new Aluno();
        aluno.setUsuario(usuarioRepository.save(conta));
        aluno.setMatricula(matricula);
        aluno.setCurso(curso);
        Aluno salvo = alunoRepository.save(aluno);

        auditoriaService.registrar(usuario, "CADASTRAR_ALUNO", "ALUNO", salvo.getId(), null,
                "curso=" + curso.getNome(), "Cadastro do aluno " + matricula);

        return DTOAlunoResponse.de(salvo);
    }

    @Transactional
    public DTOAlunoResponse atualizarSituacaoAcademica(
            Long alunoId,
            SituacaoAcademica novaSituacao,
            UsuarioAutenticado usuario) {

        if (novaSituacao == null) {
            throw new IllegalArgumentException("A nova situação acadêmica é obrigatória");
        }

        Aluno aluno = buscarModeravel(alunoId, usuario);
        SituacaoAcademica anterior = aluno.getSituacao();

        if (anterior == novaSituacao) {
            throw new ConflitoException("O aluno já possui essa situação acadêmica");
        }

        aluno.setSituacao(novaSituacao);
        Aluno atualizado = alunoRepository.save(aluno);

        auditoriaService.registrar(usuario, "ATUALIZAR_SITUACAO_ACADEMICA", "ALUNO", aluno.getId(),
                "Situação acadêmica: " + anterior, "Situação acadêmica: " + novaSituacao,
                "Atualização manual da situação acadêmica do aluno " + aluno.getMatricula());

        return DTOAlunoResponse.de(atualizado);
    }

    private Aluno buscarModeravel(Long id, UsuarioAutenticado usuario) {
        Aluno aluno = alunoRepository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Aluno não encontrado"));

        moderacoes.de(usuario).exigir(Poder.GERIR_ALUNOS, aluno.getCurso(), FORA_DO_ALCANCE);
        return aluno;
    }

    private static void validarCampos(DTOAlunoRequest pedido) {
        if (pedido == null
                || pedido.cursoId() == null
                || Stream.of(pedido.nome(), pedido.email(), pedido.matricula(), pedido.senha())
                        .anyMatch(valor -> valor == null || valor.isBlank())) {
            throw new IllegalArgumentException("Nome, email, matrícula, curso e senha são obrigatórios");
        }
        if (!pedido.email().contains("@")) {
            throw new IllegalArgumentException("Email inválido");
        }
        PoliticaSenha.validar(pedido.senha());
    }
}
