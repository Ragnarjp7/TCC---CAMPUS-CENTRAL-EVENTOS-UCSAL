package br.edu.ucsal.campus.controller;

import br.edu.ucsal.campus.dto.DTOCodigoPresencaResponse;
import br.edu.ucsal.campus.security.UsuarioAutenticado;
import br.edu.ucsal.campus.service.CodigoPresencaService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/eventos")
public class CodigoPresencaController {

    private final CodigoPresencaService codigoPresencaService;

    public CodigoPresencaController(
            CodigoPresencaService codigoPresencaService) {

        this.codigoPresencaService = codigoPresencaService;
    }

    @PostMapping("/{eventoId}/codigo-presenca")
    public ResponseEntity<DTOCodigoPresencaResponse> gerar(
            @PathVariable Long eventoId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        DTOCodigoPresencaResponse resposta =
                codigoPresencaService.gerar(
                        eventoId,
                        usuario);

        return ResponseEntity.ok(resposta);
    }
    @PostMapping("/{eventoId}/codigo-presenca/desativar")
    public ResponseEntity<Void> desativar(
            @PathVariable Long eventoId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        codigoPresencaService.desativar(eventoId, usuario);
        return ResponseEntity.noContent().build();
    }

}
