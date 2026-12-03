package br.edu.ucsal.campus;

import java.util.HashSet;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import br.edu.ucsal.campus.model.*;
import br.edu.ucsal.campus.model.enums.Papel;
import br.edu.ucsal.campus.model.enums.StatusEntidade;
import br.edu.ucsal.campus.model.enums.StatusMembro;
import br.edu.ucsal.campus.model.enums.TipoEntidade;
import br.edu.ucsal.campus.repository.*;

import jakarta.transaction.Transactional;

@Component
@ConditionalOnProperty(
    name = "campus.seed.enabled",
    havingValue = "true"
)
public class CargaInicial implements CommandLineRunner {

    private static final String CURSO_DE_EXEMPLO = "Engenharia de Software";

    private final UsuarioRepository usuarioRepository;
    private final CursoRepository cursoRepository;
    private final ProfessorRepository professorRepository;
    private final AlunoRepository alunoRepository;
    private final EntidadeEstudantilRepository entidadeEstudantilRepository;
    private final CargoRepository cargoRepository;
    private final MembroEntidadeRepository membroEntidadeRepository;
    private final CategoriaRepository categoriaRepository;
    private final PasswordEncoder passwordEncoder;
    private final String senhaInicial;

    public CargaInicial(
            UsuarioRepository usuarioRepository,
            CursoRepository cursoRepository,
            ProfessorRepository professorRepository,
            AlunoRepository alunoRepository,
            EntidadeEstudantilRepository entidadeEstudantilRepository,
            CargoRepository cargoRepository,
            MembroEntidadeRepository membroEntidadeRepository,
            CategoriaRepository categoriaRepository,
            PasswordEncoder passwordEncoder,
            @Value("123456") String senhaInicial) {

        this.usuarioRepository = usuarioRepository;
        this.cursoRepository = cursoRepository;
        this.professorRepository = professorRepository;
        this.alunoRepository = alunoRepository;
        this.entidadeEstudantilRepository = entidadeEstudantilRepository;
        this.cargoRepository = cargoRepository;
        this.membroEntidadeRepository = membroEntidadeRepository;
        this.categoriaRepository = categoriaRepository;
        this.passwordEncoder = passwordEncoder;
        this.senhaInicial = senhaInicial;
    }

    private Usuario criarUsuario(
            String nome,
            String email,
            Papel... papeis) {

        Usuario usuario = new Usuario();

        usuario.setNome(nome);
        usuario.setEmail(email);
        usuario.setSenhaHash(passwordEncoder.encode(senhaInicial));
        usuario.setPapeis(new HashSet<>(Set.of(papeis)));

        return usuarioRepository.save(usuario);
    }

    @Override
    @Transactional
    public void run(String... args) {

        if (senhaInicial == null || senhaInicial.isBlank()) {
            throw new IllegalStateException(
                "A variável SEED_INITIAL_PASSWORD deve ser configurada para executar a carga inicial."
            );
        }

        // Os cursos vêm da migração V4; a carga só roda num banco ainda sem usuários
        if (usuarioRepository.count() > 0) {
            return;
        }

        Curso curso = cursoRepository.findByNomeIgnoreCase(CURSO_DE_EXEMPLO)
            .orElseThrow(() -> new IllegalStateException(
                "Curso " + CURSO_DE_EXEMPLO + " não encontrado: verifique as migrações"));

        // Criação dos usuários iniciais
        criarUsuario(
            "Administrador Geral",
            "admin@ucsal.edu.br",
            Papel.ADMIN
        );

        criarUsuario(
            "Analista CAEX",
            "caex@ucsal.edu.br",
            Papel.CAEX
        );

        criarUsuario(
            "Núcleo de Estágio",
            "estagio@ucsal.edu.br",
            Papel.CEPRO
        );

        // Criação do professor
        Professor professor = new Professor();

        professor.setUsuario(
            criarUsuario(
                "Prof. Carlos Lima",
                "carlos@ucsal.edu.br",
                Papel.PROFESSOR,
                Papel.COORDENADOR
            )
        );

        professor.setRegistro("PROF001");
        professor.setCurso(curso);

        professor = professorRepository.save(professor);

        // Define o coordenador do curso
        curso.setCoordenador(professor);
        cursoRepository.save(curso);

        // Criação do aluno (presidente e responsável pela entidade)
        Aluno aluno = new Aluno();

        aluno.setUsuario(
            criarUsuario(
                "Maria Souza",
                "maria@ucsal.edu.br",
                Papel.ALUNO
            )
        );

        aluno.setMatricula("2026001");
        aluno.setCurso(curso);

        aluno = alunoRepository.save(aluno);

        // Criação da entidade estudantil (uma liga acadêmica)
        EntidadeEstudantil entidade = new EntidadeEstudantil();

        entidade.setNome("Liga Acadêmica de Tecnologia");
        entidade.setDescricao("Entidade de exemplo para testes");
        entidade.setTipo(TipoEntidade.LIGA_ACADEMICA);
        entidade.setStatus(StatusEntidade.APROVADA);
        entidade.setCurso(curso);
        entidade.setOrientador(professor);
        entidade.setAlunoResponsavel(aluno);

        entidade = entidadeEstudantilRepository.save(entidade);

        // Criação do cargo de presidente
        Cargo presidente = cargoRepository.save(Cargo.presidenciaDe(entidade));

        // Categorias de evento (obrigatórias no cadastro de eventos)
        if (categoriaRepository.count() == 0) {
            categoriaRepository.save(new Categoria("Palestra", "Exposição sobre um tema"));
            categoriaRepository.save(new Categoria("Workshop", "Atividade prática"));
            categoriaRepository.save(new Categoria("Minicurso", "Curso de curta duração"));
            categoriaRepository.save(new Categoria("Seminário", "Apresentações e debates"));
            categoriaRepository.save(new Categoria("Esportivo", "Eventos de atléticas e competições"));
            categoriaRepository.save(new Categoria("Cultural", "Eventos culturais e de integração"));
        }

        // Vinculação do aluno à EntidadeEstudantil
        MembroEntidade membro = new MembroEntidade();

        membro.setAluno(aluno);
        membro.setEntidade(entidade);
        membro.setCargo(presidente);
        membro.setStatus(StatusMembro.ATIVO);

        membroEntidadeRepository.save(membro);
    }
}
