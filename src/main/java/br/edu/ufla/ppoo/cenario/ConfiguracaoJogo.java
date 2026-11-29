package br.edu.ufla.ppoo.cenario;

import java.util.List;
import java.util.Optional;

/**
 * Descreve as posições, as passagens e o ponto de partida de uma casa.
 * A configuração pode ser reutilizada em partidas independentes.
 */
public final class ConfiguracaoJogo {
    private final List<String> grade;
    private final List<Comodo> comodos;
    private final List<Passagem> passagens;
    private final String inicio;

    ConfiguracaoJogo(List<String> grade, List<Comodo> comodos, List<Passagem> passagens, String inicio) {
        this.grade = List.<String>copyOf(grade);
        this.comodos = List.<Comodo>copyOf(comodos);
        this.passagens = List.<Passagem>copyOf(passagens);
        this.inicio = inicio;
    }

    /**
     * Consulta a planta da casa.
     *
     * @return linhas imutáveis da grade, em que {@code #} é parede,
     *         {@code .} é piso e os demais caracteres formam letreiros
     */
    public List<String> getGrade() {
        return grade;
    }

    /**
     * Consulta os ambientes na ordem de declaração.
     *
     * @return lista imutável dos cômodos
     */
    public List<Comodo> getComodos() {
        return comodos;
    }

    /**
     * Consulta as portas físicas na ordem de declaração.
     *
     * @return lista imutável das passagens
     */
    public List<Passagem> getPassagens() {
        return passagens;
    }

    /**
     * Consulta o ponto de partida.
     *
     * @return identificador do cômodo onde o jogador começa
     */
    public String getInicio() {
        return inicio;
    }

    /**
     * Identifica e localiza um ambiente na grade.
     *
     * @param id identificador estável do cômodo
     * @param nome nome apresentado ao jogador
     * @param coluna índice horizontal a partir de zero
     * @param linha índice vertical a partir de zero
     */
    public record Comodo(String id, String nome, int coluna, int linha) {
    }

    /**
     * Identifica uma porta física e as direções usadas nos seus dois lados.
     *
     * @param id identificador estável da porta
     * @param comodoA identificador do primeiro cômodo
     * @param direcaoA direção para sair do primeiro cômodo pelo lado A
     * @param comodoB identificador do segundo cômodo
     * @param direcaoB direção para sair do segundo cômodo pelo lado B
     * @param localizacao posição na planta, ausente em arquivos antigos
     */
    public record Passagem(String id, String comodoA, String direcaoA, String comodoB, String direcaoB,
                           Optional<LocalizacaoPorta> localizacao) {
        /** Cria uma passagem no formato original, sem coordenadas na planta.
         *
         * @param id identificador estável da porta
         * @param comodoA identificador do primeiro cômodo
         * @param direcaoA direção usada no primeiro cômodo
         * @param comodoB identificador do segundo cômodo
         * @param direcaoB direção usada no segundo cômodo
         */
        public Passagem(String id, String comodoA, String direcaoA, String comodoB, String direcaoB) {
            this(id, comodoA, direcaoA, comodoB, direcaoB, Optional.<LocalizacaoPorta>empty());
        }
    }

    /**
     * Localiza uma porta na planta.
     *
     * @param coluna índice horizontal a partir de zero
     * @param linha índice vertical a partir de zero
     * @param orientacao alinhamento da porta com a parede
     */
    public record LocalizacaoPorta(int coluna, int linha, OrientacaoPorta orientacao) {
    }

    /** Alinhamento da porta com a parede na planta. */
    public enum OrientacaoPorta {
        HORIZONTAL,
        VERTICAL
    }
}
