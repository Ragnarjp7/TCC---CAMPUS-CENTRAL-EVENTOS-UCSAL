package br.edu.ucsal.campus.controller;

import br.edu.ucsal.campus.dto.*;
import br.edu.ucsal.campus.security.UsuarioAutenticado;
import br.edu.ucsal.campus.service.DisponibilidadeSemanalService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/disponibilidades/me")
public class DisponibilidadeSemanalController {
    private final DisponibilidadeSemanalService service;
    public DisponibilidadeSemanalController(DisponibilidadeSemanalService service) { this.service = service; }
    @GetMapping
    public ResponseEntity<List<DTODisponibilidadeResponse>> listar(@AuthenticationPrincipal UsuarioAutenticado usuario) { return ResponseEntity.ok(service.listar(usuario)); }
    @PutMapping
    public ResponseEntity<List<DTODisponibilidadeResponse>> substituir(@RequestBody List<DTODisponibilidadeRequest> request, @AuthenticationPrincipal UsuarioAutenticado usuario) { return ResponseEntity.ok(service.substituir(request, usuario)); }
}
