package br.edu.ucsal.campus.service;

import br.edu.ucsal.campus.dto.DTOAlunoResponse;
import br.edu.ucsal.campus.dto.DTOAlunoPerfilRequest;
import br.edu.ucsal.campus.exception.NaoEncontradoException;
import br.edu.ucsal.campus.model.Aluno;
import br.edu.ucsal.campus.model.Usuario;
import br.edu.ucsal.campus.repository.AlunoRepository;
import br.edu.ucsal.campus.repository.UsuarioRepository;
import br.edu.ucsal.campus.security.UsuarioAutenticado;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.multipart.MultipartFile;

/** Perfil do próprio aluno (RF05). A gestão de alunos pela moderação fica no {@link GestaoAlunoService}. */
@Service
public class AlunoService {

        private final AlunoRepository alunoRepository;
        private final UsuarioRepository usuarioRepository;
        private final AuditoriaService auditoriaService;
        private final FotoPerfilStorageService fotoPerfilStorageService;

        public AlunoService(
                        AlunoRepository alunoRepository,
                        UsuarioRepository usuarioRepository,
                        AuditoriaService auditoriaService,
                        FotoPerfilStorageService fotoPerfilStorageService) {

                this.alunoRepository = alunoRepository;
                this.usuarioRepository = usuarioRepository;
                this.auditoriaService = auditoriaService;
                this.fotoPerfilStorageService = fotoPerfilStorageService;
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
}
