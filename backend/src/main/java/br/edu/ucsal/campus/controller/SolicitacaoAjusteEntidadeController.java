package br.edu.ucsal.campus.controller;

import br.edu.ucsal.campus.dto.DTOSolicitacaoAjusteEntidadeRequest;
import br.edu.ucsal.campus.dto.DTOSolicitacaoAjusteEntidadeResponse;
import br.edu.ucsal.campus.dto.DTORespostaAjusteEntidadeRequest;
import br.edu.ucsal.campus.security.UsuarioAutenticado;
import br.edu.ucsal.campus.service.SolicitacaoAjusteEntidadeService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/solicitacoes-ajustes-entidade")
public class SolicitacaoAjusteEntidadeController {

    private final SolicitacaoAjusteEntidadeService solicitacaoService;

    public SolicitacaoAjusteEntidadeController(
            SolicitacaoAjusteEntidadeService solicitacaoService) {

        this.solicitacaoService = solicitacaoService;
    }

    // CAEX ou ADMIN solicita ajustes em uma entidade
    @PostMapping("/entidade/{entidadeId}")
    public ResponseEntity<DTOSolicitacaoAjusteEntidadeResponse> solicitarAjustes(
            @PathVariable Long entidadeId,
            @RequestBody DTOSolicitacaoAjusteEntidadeRequest request,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(solicitacaoService.solicitarAjustes(
                        entidadeId, request, usuario));
    }

    // Responsável pela entidade responde à solicitação
    @PutMapping("/{solicitacaoId}/responder")
    public ResponseEntity<DTOSolicitacaoAjusteEntidadeResponse> responderAjustes(
            @PathVariable Long solicitacaoId,
            @RequestBody DTORespostaAjusteEntidadeRequest request,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        return ResponseEntity.ok(
                solicitacaoService.responderAjustes(
                        solicitacaoId,
                        request.respostaResponsavel(),
                        usuario));
    }

    // CAEX ou ADMIN conclui a análise dos ajustes
    @PutMapping("/{solicitacaoId}/concluir")
    public ResponseEntity<DTOSolicitacaoAjusteEntidadeResponse> concluirAjustes(
            @PathVariable Long solicitacaoId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        return ResponseEntity.ok(
                solicitacaoService.concluirAjustes(
                        solicitacaoId, usuario));
    }

    // Consulta o histórico de ajustes de uma entidade
    @GetMapping("/entidade/{entidadeId}")
    public ResponseEntity<List<DTOSolicitacaoAjusteEntidadeResponse>> listarPorEntidade(
            @PathVariable Long entidadeId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        return ResponseEntity.ok(
                solicitacaoService.listarPorEntidade(entidadeId, usuario));
    }

    // CAEX ou ADMIN lista respostas que aguardam análise
    @GetMapping("/aguardando-analise")
    public ResponseEntity<List<DTOSolicitacaoAjusteEntidadeResponse>> listarAguardandoAnalise(
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        return ResponseEntity.ok(
                solicitacaoService.listarAguardandoAnalise(usuario));
    }
}
