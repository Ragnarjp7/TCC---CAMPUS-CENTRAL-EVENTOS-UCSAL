package br.edu.ucsal.campus.controller;

import br.edu.ucsal.campus.dto.DTOEntidadeEstudantilRequest;
import br.edu.ucsal.campus.dto.DTOEntidadeEstudantilResponse;
import br.edu.ucsal.campus.dto.DTOTransferirLiderancaRequest;
import br.edu.ucsal.campus.security.UsuarioAutenticado;
import br.edu.ucsal.campus.service.EntidadeEstudantilService;
import br.edu.ucsal.campus.service.LiderancaService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/entidades")
public class EntidadeEstudantilController {

    private final EntidadeEstudantilService entidadeEstudantilService;
    private final LiderancaService liderancaService;

    public EntidadeEstudantilController(
            EntidadeEstudantilService entidadeEstudantilService,
            LiderancaService liderancaService) {
        this.entidadeEstudantilService = entidadeEstudantilService;
        this.liderancaService = liderancaService;
    }

    @PostMapping
    public ResponseEntity<DTOEntidadeEstudantilResponse> criar(
            @RequestBody DTOEntidadeEstudantilRequest request,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(entidadeEstudantilService.criar(request, usuario));
    }

    @GetMapping("/publicas")
    public ResponseEntity<List<DTOEntidadeEstudantilResponse>> listarPublicas() {

        return ResponseEntity.ok(
                entidadeEstudantilService.listarPublicas());
    }

    @GetMapping("/pendentes")
    public ResponseEntity<List<DTOEntidadeEstudantilResponse>> listarPendentes(
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        return ResponseEntity.ok(
                entidadeEstudantilService.listarPendentes(usuario));
    }

    @PutMapping("/{id}/aprovar")
    public ResponseEntity<DTOEntidadeEstudantilResponse> aprovar(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        return ResponseEntity.ok(
                entidadeEstudantilService.aprovar(id, usuario));
    }

    @PutMapping("/{id}/rejeitar")
    public ResponseEntity<DTOEntidadeEstudantilResponse> rejeitar(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        return ResponseEntity.ok(
                entidadeEstudantilService.rejeitar(id, usuario));
    }

    // RF22 - Atribui ou substitui o orientador da entidade
    @PutMapping("/{id}/orientador/{professorId}")
    public ResponseEntity<DTOEntidadeEstudantilResponse> atribuirOrientador(
            @PathVariable Long id,
            @PathVariable Long professorId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        return ResponseEntity.ok(
                entidadeEstudantilService.atribuirOrientador(
                        id, professorId, usuario));
    }

    // Mudança de liderança: a presidência passa para outro membro ativo
    @PutMapping("/{id}/lideranca")
    public ResponseEntity<DTOEntidadeEstudantilResponse> transferirLideranca(
            @PathVariable Long id,
            @Valid @RequestBody DTOTransferirLiderancaRequest request,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        return ResponseEntity.ok(
                liderancaService.transferir(id, request.membroId(), usuario));
    }

    // RF22 - Remove o orientador da entidade
    @DeleteMapping("/{id}/orientador")
    public ResponseEntity<DTOEntidadeEstudantilResponse> removerOrientador(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        return ResponseEntity.ok(
                entidadeEstudantilService.removerOrientador(id, usuario));
    }
}
