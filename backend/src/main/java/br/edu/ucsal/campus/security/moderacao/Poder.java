package br.edu.ucsal.campus.security.moderacao;

/** Poderes de moderação. Quem tem cada um, e até onde, é definido pelas filhas de {@link Moderacao}. */
public enum Poder {

    /** Cadastrar alunos, consultá-los e alterar a situação acadêmica. */
    GERIR_ALUNOS,

    /** Criar, aprovar e rejeitar entidades estudantis e definir o orientador. */
    GERIR_ENTIDADES,

    /** Passar a liderança (presidência) de uma entidade para outro membro. */
    TRANSFERIR_LIDERANCA,

    /** Ver, editar e excluir publicações de terceiros e consultá-las administrativamente. */
    MODERAR_PUBLICACOES,

    /** Decidir sobre propostas de eventos e operar qualquer evento; o que cria já nasce aprovado. */
    ANALISAR_EVENTOS,

    /** RF46 - Pedir ajustes às entidades, acompanhar as respostas e concluir as solicitações. */
    SOLICITAR_AJUSTES_ENTIDADE,

    /** Cadastrar categorias de evento. */
    GERIR_CATEGORIAS
}
