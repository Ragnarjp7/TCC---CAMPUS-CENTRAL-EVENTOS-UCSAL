package br.edu.ucsal.campus.controller;

import br.edu.ucsal.campus.dto.DTOAlterarSenhaRequest;
import br.edu.ucsal.campus.dto.DTOLoginRequest;
import br.edu.ucsal.campus.dto.DTOLoginResponse;
import br.edu.ucsal.campus.dto.DTOMeResponse;
import br.edu.ucsal.campus.security.UsuarioAutenticado;
import br.edu.ucsal.campus.service.AuthService;
import br.edu.ucsal.campus.service.SenhaService;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final SenhaService senhaService;

    public AuthController(AuthService authService, SenhaService senhaService) {
        this.authService = authService;
        this.senhaService = senhaService;
    }

    @PostMapping("/login")
    public ResponseEntity<DTOLoginResponse> login(@RequestBody DTOLoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ResponseEntity<DTOMeResponse> me(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(authService.buscarUsuario(usuario.id()));
    }

    // Troca da própria senha (qualquer usuário logado)
    @PatchMapping("/senha")
    public ResponseEntity<Void> alterarSenha(
            @Valid @RequestBody DTOAlterarSenhaRequest request,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        senhaService.alterar(request, usuario);
        return ResponseEntity.noContent().build();
    }
}
