package br.edu.ucsal.campus.exception;

public class EventoNaoEncontradoException extends NaoEncontradoException {

    public static final String MENSAGEM = "Evento não encontrado";

    public EventoNaoEncontradoException() {
        this(MENSAGEM);
    }

    public EventoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
