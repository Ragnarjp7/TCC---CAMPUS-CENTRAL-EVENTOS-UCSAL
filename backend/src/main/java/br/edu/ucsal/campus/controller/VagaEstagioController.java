package br.edu.ucsal.campus.controller;
import br.edu.ucsal.campus.dto.*;
import br.edu.ucsal.campus.security.UsuarioAutenticado;
import br.edu.ucsal.campus.service.VagaEstagioService;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/vagas-estagio")
public class VagaEstagioController {
 private final VagaEstagioService service; public VagaEstagioController(VagaEstagioService service){this.service=service;}
 @GetMapping public ResponseEntity<List<DTOVagaEstagioResponse>> listar(@AuthenticationPrincipal UsuarioAutenticado u){return ResponseEntity.ok(service.listar(u));}
 @GetMapping("/{id}") public ResponseEntity<DTOVagaEstagioResponse> buscar(@PathVariable Long id,@AuthenticationPrincipal UsuarioAutenticado u){return ResponseEntity.ok(service.buscar(id,u));}
 @PostMapping public ResponseEntity<DTOVagaEstagioResponse> criar(@RequestBody DTOVagaEstagioRequest r){return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(r));}
 @PutMapping("/{id}") public ResponseEntity<DTOVagaEstagioResponse> atualizar(@PathVariable Long id,@RequestBody DTOVagaEstagioRequest r){return ResponseEntity.ok(service.atualizar(id,r));}
 @DeleteMapping("/{id}") public ResponseEntity<Void> excluir(@PathVariable Long id){service.excluir(id);return ResponseEntity.noContent().build();}
}
