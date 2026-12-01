package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.dto.DTOAlunoRequest;
import br.edu.ucsal.campus.dto.DTOAlunoResponse;
import br.edu.ucsal.campus.dto.DTOAlunoPerfilRequest;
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

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Set;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AlunoService {

        private final AlunoRepository alunoRepository;
        private final CursoRepository cursoRepository;
        private final UsuarioRepository usuarioRepository;
        private final PasswordEncoder passwordEncoder;
        private final AuditoriaService auditoriaService;
        private final FotoPerfilStorageService fotoPerfilStorageService;

        public AlunoService(
                        AlunoRepository alunoRepository,
                        CursoRepository cursoRepository,
                        UsuarioRepository usuarioRepository,
                        PasswordEncoder passwordEncoder,
                        AuditoriaService auditoriaService,
                        FotoPerfilStorageService fotoPerfilStorageService) {

                this.alunoRepository = alunoRepository;
                this.cursoRepository = cursoRepository;
                this.usuarioRepository = usuarioRepository;
                this.passwordEncoder = passwordEncoder;
                this.auditoriaService = auditoriaService;
                this.fotoPerfilStorageService = fotoPerfilStorageService;
        }

        @Transactional(readOnly = true)
        public List<DTOAlunoResponse> listarTodos() {
                return alunoRepository.findAllCompleto()
                                .stream()
                                .map(DTOAlunoResponse::de)
                                .toList();
        }

        @Transactional(readOnly = true)
        public DTOAlunoResponse buscarPorId(Long id) {
                Aluno aluno = alunoRepository.findById(id)
                                .orElseThrow(() -> new NaoEncontradoException("Aluno não encontrado"));

                return DTOAlunoResponse.de(aluno);
        }

        @Transactional
        public DTOAlunoResponse criar(
                        DTOAlunoRequest aluno,
                        UsuarioAutenticado usuario) {

                if (vazio(aluno.nome())
                                || vazio(aluno.email())
                                || vazio(aluno.matricula())
                                || aluno.cursoId() == null
                                || vazio(aluno.senha())) {

                        throw new IllegalArgumentException(
                                        "Nome, email, matrícula, curso e senha são obrigatórios");
                }

                Curso curso = cursoRepository.findById(aluno.cursoId())
                                .orElseThrow(() -> new NaoEncontradoException("Curso não encontrado"));

                validarPermissaoCadastro(usuario, curso);

                if (!aluno.email().contains("@")) {
                        throw new IllegalArgumentException("Email inválido");
                }

                if (aluno.senha().length() < 6) {
                        throw new IllegalArgumentException(
                                        "A senha deve ter no mínimo 6 caracteres");
                }

                if (usuarioRepository.existsByEmailIgnoreCase(
                                aluno.email().trim())) {

                        throw new ConflitoException(
                                        "Já existe um usuário com esse email");
                }

                if (alunoRepository.existsByMatricula(
                                aluno.matricula().trim())) {

                        throw new ConflitoException(
                                        "Já existe um aluno com essa matrícula");
                }

                Usuario novoUsuario = new Usuario();

                novoUsuario.setNome(aluno.nome().trim());
                novoUsuario.setEmail(aluno.email().trim());

                novoUsuario.setSenhaHash(
                                passwordEncoder.encode(aluno.senha()));

                novoUsuario.setPapeis(Set.of(Papel.ALUNO));

                novoUsuario = usuarioRepository.save(novoUsuario);

                Aluno novoAluno = new Aluno();

                novoAluno.setUsuario(novoUsuario);
                novoAluno.setMatricula(aluno.matricula().trim());
                novoAluno.setCurso(curso);

                return DTOAlunoResponse.de(
                                alunoRepository.save(novoAluno));
        }

        // Atualiza a situação acadêmica do aluno.
        // Operação restrita aos perfis ADMIN e CAEX.
        @Transactional
        public DTOAlunoResponse atualizarSituacaoAcademica(
                        Long alunoId,
                        SituacaoAcademica novaSituacao,
                        UsuarioAutenticado usuario) {

                validarPermissaoAtualizarSituacao(usuario);

                if (alunoId == null) {
                        throw new IllegalArgumentException(
                                        "O ID do aluno é obrigatório");
                }

                if (novaSituacao == null) {
                        throw new IllegalArgumentException(
                                        "A nova situação acadêmica é obrigatória");
                }

                Aluno aluno = alunoRepository.findById(alunoId)
                                .orElseThrow(() -> new NaoEncontradoException("Aluno não encontrado"));

                SituacaoAcademica situacaoAnterior = aluno.getSituacao();

                if (situacaoAnterior == novaSituacao) {
                        throw new ConflitoException(
                                        "O aluno já possui essa situação acadêmica");
                }

                aluno.setSituacao(novaSituacao);

                Aluno alunoAtualizado = alunoRepository.save(aluno);

                auditoriaService.registrar(
                                usuario,
                                "ATUALIZAR_SITUACAO_ACADEMICA",
                                "ALUNO",
                                aluno.getId(),
                                "Situação acadêmica: " + situacaoAnterior,
                                "Situação acadêmica: " + novaSituacao,
                                "Atualização manual da situação acadêmica do aluno "
                                                + aluno.getMatricula());

                return DTOAlunoResponse.de(alunoAtualizado);
        }

        // ADMIN cadastra em qualquer curso; o COORDENADOR só no curso que coordena.
        private void validarPermissaoCadastro(
                        UsuarioAutenticado usuario,
                        Curso curso) {

                if (usuario == null || usuario.papeis() == null) {
                        throw new AccessDeniedException(
                                        "Você não tem permissão para cadastrar alunos");
                }

                if (usuario.papeis().contains(Papel.ADMIN)) {
                        return;
                }

                boolean coordenaOCurso = usuario.papeis().contains(Papel.COORDENADOR)
                                && curso.getCoordenador() != null
                                && curso.getCoordenador().getUsuario() != null
                                && curso.getCoordenador().getUsuario().getId()
                                                .equals(usuario.id());

                if (!coordenaOCurso) {
                        throw new AccessDeniedException(
                                        "Você só pode cadastrar alunos do curso que coordena");
                }
        }

        private void validarPermissaoAtualizarSituacao(
                        UsuarioAutenticado usuario) {

                if (usuario == null
                                || usuario.papeis() == null
                                || (!usuario.papeis().contains(Papel.ADMIN)
                                                && !usuario.papeis().contains(Papel.CAEX))) {

                        throw new AccessDeniedException(
                                        "Você não tem permissão para atualizar a situação acadêmica");
                }
        }

        @Transactional(readOnly = true)
        public Long buscarIdPorUsuario(Long usuarioId) {

                return alunoRepository.findByUsuarioId(usuarioId)
                                .orElseThrow(() -> new NaoEncontradoException(
                                                "Perfil de aluno não encontrado"))
                                .getId();
        }

        @Transactional(readOnly = true)
        public DTOAlunoResponse buscarPorUsuarioId(Long usuarioId) {

                Aluno aluno = alunoRepository.findByUsuarioId(usuarioId)
                                .orElseThrow(() -> new NaoEncontradoException(
                                                "Perfil de aluno não encontrado"));

                return DTOAlunoResponse.de(aluno);
        }

        // Atualiza somente os campos enviados pelo aluno.
        @Transactional
        public DTOAlunoResponse atualizarMeuPerfil(
                        Long usuarioId,
                        DTOAlunoPerfilRequest request,
                        UsuarioAutenticado usuarioAutenticado) {

                if (usuarioAutenticado == null
                                || !usuarioAutenticado.id().equals(usuarioId)) {

                        throw new AccessDeniedException(
                                        "Você só pode atualizar o próprio perfil");
                }

                if (request == null
                                || (request.nome() == null && request.descricao() == null)) {

                        throw new IllegalArgumentException(
                                        "Informe pelo menos um campo para atualizar");
                }

                if (request.nome() != null && request.nome().isBlank()) {
                        throw new IllegalArgumentException(
                                        "O nome não pode ficar vazio");
                }

                Aluno aluno = alunoRepository.findByUsuarioId(usuarioId)
                                .orElseThrow(() -> new NaoEncontradoException(
                                                "Perfil de aluno não encontrado"));

                Usuario usuario = aluno.getUsuario();

                String nomeAnterior = usuario.getNome();
                String descricaoAnterior = aluno.getDescricao();

                // Atualiza somente os campos enviados.
                if (request.nome() != null) {
                        usuario.setNome(request.nome().trim());
                }

                if (request.descricao() != null) {
                        aluno.setDescricao(request.descricao().trim());
                }

                usuarioRepository.save(usuario);
                Aluno atualizado = alunoRepository.save(aluno);

                auditoriaService.registrar(
                                usuarioAutenticado,
                                "ATUALIZAR_PERFIL",
                                "ALUNO",
                                aluno.getId(),
                                "Nome: " + nomeAnterior
                                                + "; descrição: " + descricaoAnterior,
                                "Nome: " + usuario.getNome()
                                                + "; descrição: " + aluno.getDescricao(),
                                "Aluno atualizou o próprio perfil");

                return DTOAlunoResponse.de(atualizado);
        }

        // Recebe a foto, armazena no Cloudinary e salva somente a URL no banco.
        @Transactional
        public DTOAlunoResponse atualizarMinhaFoto(
                        Long usuarioId,
                        MultipartFile arquivo,
                        UsuarioAutenticado usuarioAutenticado) {

                if (usuarioAutenticado == null
                                || !usuarioAutenticado.id().equals(usuarioId)) {

                        throw new AccessDeniedException(
                                        "Você só pode atualizar a própria foto");
                }

                Aluno aluno = alunoRepository.findByUsuarioId(usuarioId)
                                .orElseThrow(() -> new NaoEncontradoException(
                                                "Perfil de aluno não encontrado"));

                String fotoAnterior = aluno.getFotoUrl();

                // Primeiro envia a nova foto ao Cloudinary.
                FotoPerfilStorageService.FotoArmazenada fotoArmazenada = fotoPerfilStorageService.armazenar(arquivo);

                try {
                        aluno.setFotoUrl(fotoArmazenada.url());

                        Aluno atualizado = alunoRepository.save(aluno);

                        auditoriaService.registrar(
                                        usuarioAutenticado,
                                        "ATUALIZAR_FOTO_PERFIL",
                                        "ALUNO",
                                        aluno.getId(),
                                        "Foto anterior: " + fotoAnterior,
                                        "Nova foto: " + fotoArmazenada.url(),
                                        "Aluno substituiu a foto do próprio perfil");

                        return DTOAlunoResponse.de(atualizado);

                } catch (RuntimeException ex) {

                        // Se a atualização falhar, tenta remover a nova imagem.
                        // A foto anterior permanece armazenada.
                        try {
                                fotoPerfilStorageService.excluir(
                                                fotoArmazenada.publicId());

                        } catch (RuntimeException erroExclusao) {
                                ex.addSuppressed(erroExclusao);
                        }

                        throw ex;
                }
        }

        private boolean vazio(String s) {
                return s == null || s.isBlank();
        }
}
