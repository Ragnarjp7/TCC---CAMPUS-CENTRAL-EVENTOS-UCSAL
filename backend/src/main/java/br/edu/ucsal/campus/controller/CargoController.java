package br.edu.ucsal.campus.controller;

import br.edu.ucsal.campus.dto.DTOCargoRequest;
import br.edu.ucsal.campus.dto.DTOCargoResponse;
import br.edu.ucsal.campus.dto.DTOMembroEntidadeResponse;
import br.edu.ucsal.campus.model.Cargo;
import br.edu.ucsal.campus.model.MembroEntidade;
import br.edu.ucsal.campus.security.UsuarioAutenticado;
import br.edu.ucsal.campus.service.CargoService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/entidades/{entidadeId}/cargos")
public class CargoController {

    private final CargoService cargoService;

    public CargoController(CargoService cargoService) {
        this.cargoService = cargoService;
    }

    // Lista os cargos de uma entidade
    @GetMapping
    public ResponseEntity<List<DTOCargoResponse>> listar(
            @PathVariable Long entidadeId) {

        List<DTOCargoResponse> cargos = cargoService.listar(entidadeId)
                .stream()
                .map(DTOCargoResponse::de)
                .toList();

        return ResponseEntity.ok(cargos);
    }

    // Cria um cargo
    @PostMapping
    public ResponseEntity<DTOCargoResponse> criar(
            @PathVariable Long entidadeId,
            @RequestBody DTOCargoRequest request,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        Cargo cargo = cargoService.criar(
                entidadeId, request, usuario);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(DTOCargoResponse.de(cargo));
    }

    // Edita um cargo
    @PutMapping("/{cargoId}")
    public ResponseEntity<DTOCargoResponse> atualizar(
            @PathVariable Long entidadeId,
            @PathVariable Long cargoId,
            @RequestBody DTOCargoRequest request,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        Cargo cargo = cargoService.atualizar(
                entidadeId, cargoId, request, usuario);

        return ResponseEntity.ok(DTOCargoResponse.de(cargo));
    }

    // Exclui um cargo sem membros vinculados
    @DeleteMapping("/{cargoId}")
    public ResponseEntity<Void> excluir(
            @PathVariable Long entidadeId,
            @PathVariable Long cargoId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        cargoService.excluir(entidadeId, cargoId, usuario);

        return ResponseEntity.noContent().build();
    }

    // Atribui um cargo a um membro da entidade
    @PutMapping("/{membroId}/membros/cargo/{cargoId}")
    public ResponseEntity<DTOMembroEntidadeResponse> atribuirCargo(
            @PathVariable Long entidadeId,
            @PathVariable Long membroId,
            @PathVariable Long cargoId,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {

        MembroEntidade membro = cargoService.atribuirCargo(
                entidadeId, membroId, cargoId, usuario);

        return ResponseEntity.ok(DTOMembroEntidadeResponse.de(membro));
    }
}
