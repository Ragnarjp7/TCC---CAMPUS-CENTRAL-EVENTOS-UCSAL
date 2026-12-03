package br.edu.ucsal.campus.dto;

import jakarta.validation.constraints.NotBlank;

/** Troca de senha do usuário logado. As regras da nova senha ficam na PoliticaSenha. */
public record DTOAlterarSenhaRequest(
        @NotBlank(message = "Informe a senha atual")
        String senhaAtual,

        @NotBlank(message = "Informe a nova senha")
        String novaSenha
) {
}
