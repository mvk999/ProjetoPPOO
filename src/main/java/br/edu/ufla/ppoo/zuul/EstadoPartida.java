package br.edu.ufla.ppoo.zuul;

/**
 * Representa o progresso ou o resultado de uma partida.
 */
public enum EstadoPartida {
    /** Cenário montado e partida ainda por iniciar. */
    PREPARADA,
    /** Partida aceitando comandos do jogador. */
    EM_ANDAMENTO,
    /** Tesouro recuperado. */
    VITORIA,
    /** Tentativas esgotadas ou carga usada no ambiente errado. */
    DERROTA,
    /** Partida encerrada pelo comando de saída. */
    ENCERRADA
}
