package br.edu.ucsal.campus.model.enums;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;

/**
 * Em nome de quem a publicação sai.
 * A ordem das constantes é a prioridade: vale a primeira cujos papéis o usuário tiver
 * (um coordenador que também é professor publica como coordenação).
 */
public enum TipoAutorPublicacao {

    CAEX(false, Papel.ADMIN, Papel.CAEX),
    COORDENADOR(true, Papel.COORDENADOR),
    PROFESSOR(true, Papel.PROFESSOR),
    ENTIDADE(false, Papel.ALUNO);

    private final boolean docente;
    private final Set<Papel> papeis;

    TipoAutorPublicacao(boolean docente, Papel... papeis) {
        this.docente = docente;
        this.papeis = Set.of(papeis);
    }

    /** Publica em nome da docência: exige cadastro de professor vinculado ao usuário. */
    public boolean isDocente() {
        return docente;
    }

    public static Optional<TipoAutorPublicacao> de(Set<Papel> papeisDoUsuario) {
        return Arrays.stream(values())
                .filter(tipo -> papeisDoUsuario.stream().anyMatch(tipo.papeis::contains))
                .findFirst();
    }
}
