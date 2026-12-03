
package br.edu.ucsal.campus.controller;

import br.edu.ucsal.campus.dto.DTOMembroEntidadeResponse;
import br.edu.ucsal.campus.model.MembroEntidade;
import br.edu.ucsal.campus.security.UsuarioAutenticado;
import br.edu.ucsal.campus.service.MembroEntidadeService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/entidades")
public class MembroEntidadeController {

    private final MembroEntidadeService membroEntidadeService;

    public MembroEntidadeController(MembroEntidadeService membroEntidadeService) {
        this.membroEntidadeService = membroEntidadeService;
    }

    // Solicita participação em uma entidade
    @PostMapping("/{entidadeId}/solicitar-participacao")
    public ResponseEntity<DTOMembroEntidadeResponse> solicitarParticipacao(
            @PathVariable Long entidadeId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        MembroEntidade membro = membroEntidadeService.solicitarParticipacao(
                entidadeId, usuario);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(DTOMembroEntidadeResponse.de(membro));
    }

    // Lista solicitações pendentes de uma entidade
    @GetMapping("/{entidadeId}/solicitacoes")
    public ResponseEntity<List<DTOMembroEntidadeResponse>> listarSolicitacoes(
            @PathVariable Long entidadeId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        List<DTOMembroEntidadeResponse> solicitacoes = membroEntidadeService.listarSolicitacoesPendentes(entidadeId, usuario)
                .stream()
                .map(DTOMembroEntidadeResponse::de)
                .toList();

        return ResponseEntity.ok(solicitacoes);
    }

    // Aprova uma solicitação
    @PutMapping("/{entidadeId}/membros/{membroId}/aprovar")
    public ResponseEntity<DTOMembroEntidadeResponse> aprovar(
            @PathVariable Long entidadeId,
            @PathVariable Long membroId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        MembroEntidade membro = membroEntidadeService.aprovarSolicitacao(
                entidadeId, membroId, usuario);

        return ResponseEntity.ok(DTOMembroEntidadeResponse.de(membro));
    }

    // Recusa uma solicitação
    @PutMapping("/{entidadeId}/membros/{membroId}/recusar")
    public ResponseEntity<DTOMembroEntidadeResponse> recusar(
            @PathVariable Long entidadeId,
            @PathVariable Long membroId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        MembroEntidade membro = membroEntidadeService.recusarSolicitacao(
                entidadeId, membroId, usuario);

        return ResponseEntity.ok(DTOMembroEntidadeResponse.de(membro));
    }

    @PutMapping("/{entidadeId}/membros/{membroId}/desativar")
    public ResponseEntity<DTOMembroEntidadeResponse> desativarMembro(
            @PathVariable Long entidadeId,
            @PathVariable Long membroId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        MembroEntidade membro = membroEntidadeService.desativarMembro(
                entidadeId,
                membroId,
                usuario);

        return ResponseEntity.ok(DTOMembroEntidadeResponse.de(membro));
    }

    @GetMapping("/{entidadeId}/membros")
    public ResponseEntity<List<DTOMembroEntidadeResponse>> listarMembros(
            @PathVariable Long entidadeId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        List<DTOMembroEntidadeResponse> membros = membroEntidadeService.listarMembros(entidadeId, usuario)
                .stream()
                .map(DTOMembroEntidadeResponse::de)
                .toList();

        return ResponseEntity.ok(membros);
    }
}
