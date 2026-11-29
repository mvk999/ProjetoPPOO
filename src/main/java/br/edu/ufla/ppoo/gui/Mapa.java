package br.edu.ufla.ppoo.gui;

import java.util.Map;
import java.util.Set;

import br.edu.ufla.ppoo.cenario.ConfiguracaoJogo.OrientacaoPorta;

/**
 * Representa os dados fixos da grade, usados pela busca e pela visualização.
 *
 * @author David J. Barnes and Michael Kolling and Luiz Merschmann
 */
public final class Mapa {
    private final int largura;
    private final int altura;
    private final Set<Posicao> paredes;
    private final Map<Posicao, String> letreiros;
    private final Map<Posicao, OrientacaoPorta> portas;

    /**
     * Cria uma grade com cópias imutáveis dos dados fornecidos.
     *
     * @param largura número de colunas
     * @param altura número de linhas
     * @param paredes células bloqueadas por paredes
     * @param letreiros textos nas células transitáveis
     * @throws IllegalArgumentException se as dimensões não forem positivas,
     *         alguma posição estiver fora da grade ou um letreiro estiver em uma parede
     * @throws NullPointerException se alguma coleção, posição ou texto for nulo
     */
    public Mapa(int largura, int altura, Set<Posicao> paredes, Map<Posicao, String> letreiros) {
        this(largura, altura, paredes, letreiros, Map.<Posicao, OrientacaoPorta>of());
    }

    /**
     * Cria uma grade com portas visuais nas células transitáveis.
     *
     * @param largura número de colunas
     * @param altura número de linhas
     * @param paredes células bloqueadas por paredes
     * @param letreiros textos nas células transitáveis
     * @param portas orientação das portas por célula
     */
    Mapa(int largura, int altura, Set<Posicao> paredes, Map<Posicao, String> letreiros,
            Map<Posicao, OrientacaoPorta> portas) {
        if (largura <= 0 || altura <= 0) {
            throw new IllegalArgumentException("As dimensões do mapa devem ser positivas.");
        }
        this.largura = largura;
        this.altura = altura;
        this.paredes = Set.<Posicao>copyOf(paredes);
        this.letreiros = Map.<Posicao, String>copyOf(letreiros);
        this.portas = Map.<Posicao, OrientacaoPorta>copyOf(portas);

        for (Posicao parede : this.paredes) {
            validarPosicao(parede);
        }
        for (Posicao letreiro : this.letreiros.keySet()) {
            validarPosicao(letreiro);
            if (this.paredes.contains(letreiro)) {
                throw new IllegalArgumentException("Letreiro sobre uma parede em " + letreiro);
            }
        }
        for (Posicao porta : this.portas.keySet()) {
            validarPosicao(porta);
            if (this.paredes.contains(porta)) {
                throw new IllegalArgumentException("Porta visual sobre uma parede em " + porta);
            }
        }
    }

    /**
     * Confere se a posição pertence à grade.
     *
     * @param posicao posição a conferir
     * @throws IllegalArgumentException se a posição estiver fora do mapa
     */
    private void validarPosicao(Posicao posicao) {
        if (!estaDentro(posicao.getX(), posicao.getY())) {
            throw new IllegalArgumentException("Posição fora do mapa: " + posicao);
        }
    }

    /**
     * Informa a extensão horizontal da grade.
     *
     * @return número de colunas
     */
    public int getLargura() {
        return largura;
    }

    /**
     * Informa a extensão vertical da grade.
     *
     * @return número de linhas
     */
    public int getAltura() {
        return altura;
    }

    /**
     * Fornece as células bloqueadas por paredes.
     *
     * @return conjunto imutável de posições de parede
     */
    public Set<Posicao> getParedes() {
        return paredes;
    }

    /**
     * Fornece os textos a apresentar na grade.
     *
     * @return mapa imutável de posição para texto
     */
    public Map<Posicao, String> getLetreiros() {
        return letreiros;
    }

    /**
     * Fornece a posição e a orientação das portas para o desenho do mapa.
     *
     * @return mapa imutável de portas por célula
     */
    Map<Posicao, OrientacaoPorta> getPortas() {
        return portas;
    }

    /**
     * Verifica se uma célula pode ser utilizada em um percurso.
     *
     * @param x coluna da célula
     * @param y linha da célula
     * @return {@code true} se a célula estiver dentro da grade e não tiver parede
     */
    public boolean podePassar(int x, int y) {
        return estaDentro(x, y) && !paredes.contains(new Posicao(x, y));
    }

    /**
     * Verifica se as coordenadas pertencem à grade.
     *
     * @param x coluna da célula
     * @param y linha da célula
     * @return {@code true} se as coordenadas estiverem dentro dos limites
     */
    public boolean estaDentro(int x, int y) {
        return x >= 0 && x < largura && y >= 0 && y < altura;
    }
}
