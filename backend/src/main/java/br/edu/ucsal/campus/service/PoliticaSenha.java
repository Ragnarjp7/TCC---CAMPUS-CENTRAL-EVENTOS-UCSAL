package br.edu.ucsal.campus.service;

/** Regras de senha, iguais no cadastro e na troca. */
public final class PoliticaSenha {

    public static final int MINIMO = 6;

    /** O BCrypt ignora o que passa de 72 bytes. */
    public static final int MAXIMO = 72;

    private PoliticaSenha() {
    }

    public static void validar(String senha) {
        if (senha == null || senha.length() < MINIMO) {
            throw new IllegalArgumentException("A senha deve ter no mínimo " + MINIMO + " caracteres");
        }
        if (senha.length() > MAXIMO) {
            throw new IllegalArgumentException("A senha deve ter no máximo " + MAXIMO + " caracteres");
        }
    }
}
