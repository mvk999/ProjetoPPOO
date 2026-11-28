package br.edu.ufla.ppoo.zuul;

/**
 * Representa uma dica sobre a localização do tesouro.
 */
public final class Dica extends ItemEncontravel {

    /**
     * Cria uma dica com o texto apresentado ao jogador.
     *
     * @param texto texto da dica
     */
    public Dica(String texto) {
        super(texto);
    }

    @Override
    public String coletar(Jogador jogador) {
        jogador.registrarDica(getDescricao());
        return "Voce encontrou uma dica: " + getDescricao();
    }
}
