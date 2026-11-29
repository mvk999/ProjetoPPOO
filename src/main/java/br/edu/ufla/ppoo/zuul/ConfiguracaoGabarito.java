package br.edu.ufla.ppoo.zuul;

/**
 * Guarda os valores iniciais de uma partida para consulta e gravação.
 */
public final class ConfiguracaoGabarito {

    private final String ambienteTesouro;
    private final String ambienteDica1;
    private final String ambienteDica2;
    private final String ambienteNegadoDica1;
    private final String ambienteNegadoDica2;
    private final String ambienteChaveMestra;
    private final int durabilidadeChaveMestra;
    private final int tentativasIniciais;

    /**
     * Reúne os locais e limites escolhidos para a partida.
     *
     * @param ambienteTesouro nome do ambiente do tesouro
     * @param ambienteDica1 nome do ambiente da primeira dica
     * @param ambienteDica2 nome do ambiente da segunda dica
     * @param ambienteNegadoDica1 ambiente descartado pela primeira dica
     * @param ambienteNegadoDica2 ambiente descartado pela segunda dica
     * @param ambienteChaveMestra nome do ambiente da chave
     * @param durabilidadeChaveMestra quantidade inicial de usos da chave
     * @param tentativasIniciais limite de tentativas comuns de abertura
     */
    public ConfiguracaoGabarito(String ambienteTesouro, String ambienteDica1, String ambienteDica2,
                                String ambienteNegadoDica1, String ambienteNegadoDica2,
                                String ambienteChaveMestra, int durabilidadeChaveMestra, int tentativasIniciais) {

        this.ambienteTesouro = ambienteTesouro;
        this.ambienteDica1 = ambienteDica1;
        this.ambienteDica2 = ambienteDica2;
        this.ambienteNegadoDica1 = ambienteNegadoDica1;
        this.ambienteNegadoDica2 = ambienteNegadoDica2;
        this.ambienteChaveMestra = ambienteChaveMestra;
        this.durabilidadeChaveMestra = durabilidadeChaveMestra;
        this.tentativasIniciais = tentativasIniciais;
    }

    /** {@return ambiente com o tesouro enterrado} */
    public String getAmbienteTesouro() {
        return ambienteTesouro;
    }

    /** {@return ambiente em que a primeira dica foi colocada} */
    public String getAmbienteDica1() {
        return ambienteDica1;
    }

    /** {@return ambiente em que a segunda dica foi colocada} */
    public String getAmbienteDica2() {
        return ambienteDica2;
    }

    /** {@return ambiente que a primeira dica descarta como local do tesouro} */
    public String getAmbienteNegadoDica1() {
        return ambienteNegadoDica1;
    }

    /** {@return ambiente que a segunda dica descarta como local do tesouro} */
    public String getAmbienteNegadoDica2() {
        return ambienteNegadoDica2;
    }

    /** {@return ambiente em que a chave foi colocada} */
    public String getAmbienteChaveMestra() {
        return ambienteChaveMestra;
    }

    /** {@return quantidade inicial de usos da chave} */
    public int getDurabilidadeChaveMestra() {
        return durabilidadeChaveMestra;
    }

    /** {@return limite inicial de tentativas comuns} */
    public int getTentativasIniciais() {
        return tentativasIniciais;
    }
}
