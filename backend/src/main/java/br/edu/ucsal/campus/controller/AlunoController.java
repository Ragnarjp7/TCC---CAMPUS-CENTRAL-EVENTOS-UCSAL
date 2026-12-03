package br.edu.ucsal.campus.controller;

import br.edu.ucsal.campus.dto.DTOAlunoRequest;
import br.edu.ucsal.campus.dto.DTOAlunoResponse;
import br.edu.ucsal.campus.dto.DTOAlunoPerfilRequest;
import br.edu.ucsal.campus.dto.DTOInscricaoResponse;
import br.edu.ucsal.campus.model.enums.SituacaoAcademica;
import br.edu.ucsal.campus.security.UsuarioAutenticado;
import br.edu.ucsal.campus.service.AlunoService;
import br.edu.ucsal.campus.service.GestaoAlunoService;
import br.edu.ucsal.campus.service.InscricaoService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/alunos")
public class AlunoController {

    private final AlunoService alunoService;
    private final GestaoAlunoService gestaoAlunoService;
    private final InscricaoService inscricaoService;

    public AlunoController(
            AlunoService alunoService,
            GestaoAlunoService gestaoAlunoService,
            InscricaoService inscricaoService) {

        this.alunoService = alunoService;
        this.gestaoAlunoService = gestaoAlunoService;
        this.inscricaoService = inscricaoService;
    }

    // ---------- Gestão pela moderação: Admin/CAEX (todos) e coordenador (cursos que coordena) ----------

    @GetMapping
    public ResponseEntity<List<DTOAlunoResponse>> listar(
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        return ResponseEntity.ok(gestaoAlunoService.listar(usuario));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DTOAlunoResponse> buscarPorId(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        return ResponseEntity.ok(gestaoAlunoService.buscar(id, usuario));
    }

    @PostMapping
    public ResponseEntity<DTOAlunoResponse> criar(
            @RequestBody DTOAlunoRequest aluno,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(gestaoAlunoService.criar(aluno, usuario));
    }

    @PatchMapping("/{id}/situacao-academica")
    public ResponseEntity<DTOAlunoResponse> atualizarSituacaoAcademica(
            @PathVariable Long id,
            @RequestBody SituacaoAcademica novaSituacao,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        return ResponseEntity.ok(
                gestaoAlunoService.atualizarSituacaoAcademica(id, novaSituacao, usuario));
    }

    @GetMapping("/{id}/inscricoes")
    public ResponseEntity<List<DTOInscricaoResponse>> listarInscricoes(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        gestaoAlunoService.exigirModeracao(id, usuario);
        return ResponseEntity.ok(inscricaoService.listarPorAluno(id));
    }

    // ---------- Perfil do próprio aluno ----------

    // Perfil do aluno logado
    @GetMapping("/me")
    public ResponseEntity<DTOAlunoResponse> meuPerfil(
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        return ResponseEntity.ok(
                alunoService.buscarPorUsuarioId(usuario.id())
        );
    }


    // RF05 - Atualiza nome e descrição do próprio aluno.
    @PatchMapping("/me/perfil")
    public ResponseEntity<DTOAlunoResponse> atualizarMeuPerfil(
            @Valid @RequestBody DTOAlunoPerfilRequest request,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        return ResponseEntity.ok(
                alunoService.atualizarMeuPerfil(usuario.id(), request, usuario)
        );
    }

    // RF05 - Envia/substitui a foto de perfil do próprio aluno.
    @PostMapping(value = "/me/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DTOAlunoResponse> atualizarMinhaFoto(
            @RequestParam("arquivo") MultipartFile arquivo,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        return ResponseEntity.ok(
                alunoService.atualizarMinhaFoto(usuario.id(), arquivo, usuario)
        );
    }

    // Inscrições do próprio aluno logado
    @GetMapping("/me/inscricoes")
    public ResponseEntity<List<DTOInscricaoResponse>> minhasInscricoes(
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        Long alunoId = alunoService.buscarIdPorUsuario(usuario.id());

        return ResponseEntity.ok(
                inscricaoService.listarPorAluno(alunoId)
        );
    }
}
