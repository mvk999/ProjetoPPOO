package br.edu.ufla.ppoo.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.Map;
import java.util.Objects;
import javax.imageio.ImageIO;
import javax.swing.JPanel;

import br.edu.ufla.ppoo.cenario.ConfiguracaoJogo.OrientacaoPorta;

/**
 * Desenha a grade e a posição visual do personagem.
 *
 * @author David J. Barnes and Michael Kolling and Luiz Merschmann
 */
final class VisaoMapa extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int TAMANHO_CELULA = 40;
    private static final int COMPRIMENTO_PORTA = 28;
    private static final int ESPESSURA_PORTA = 8;
    private static final Color COR_FUNDO = Color.WHITE;
    private static final Font FONTE_LETREIROS = new Font("Arial", Font.BOLD, 30);

    private final Mapa mapa;
    private final BufferedImage imagemMapa;
    private final BufferedImage imagemPersonagem;
    private Posicao posicaoVisual = null;

    /**
     * Prepara o desenho da geometria. O personagem aparece no primeiro quadro.
     *
     * @param mapa geometria a desenhar
     */
    VisaoMapa(Mapa mapa) {
        this.mapa = Objects.requireNonNull(mapa, "O mapa é obrigatório.");
        imagemMapa = desenharMapa(mapa, carregarImagem("/Imagens/tijolo.png"));
        imagemPersonagem = carregarImagem("/Imagens/pessoa.png");
        setBackground(COR_FUNDO);
        setPreferredSize(new Dimension(imagemMapa.getWidth(), imagemMapa.getHeight()));
    }

    /**
     * Atualiza a posição do personagem na thread de eventos para o próximo redesenho.
     *
     * @param posicao célula do personagem
     * @throws NullPointerException se a posição for nula
     */
    void atualizarPosicao(Posicao posicao) {
        posicaoVisual = Objects.requireNonNull(posicao, "A posição visual é obrigatória.");
        repaint();
    }

    /**
     * Centraliza a planta no painel e desenha o personagem na posição atual.
     *
     * @param graficos superfície de desenho entregue pelo Swing
     */
    @Override
    protected void paintComponent(Graphics graficos) {
        super.paintComponent(graficos);
        Graphics2D quadro = (Graphics2D) graficos.create();
        try {
            double escala = Math.min((double) getWidth() / imagemMapa.getWidth(),
                    (double) getHeight() / imagemMapa.getHeight());
            double margemX = (getWidth() - imagemMapa.getWidth() * escala) / 2;
            double margemY = (getHeight() - imagemMapa.getHeight() * escala) / 2;
            quadro.translate(margemX, margemY);
            quadro.scale(escala, escala);
            quadro.drawImage(imagemMapa, 0, 0, null);
            Posicao posicao = posicaoVisual;
            if (posicao != null) {
                if (!mapa.getPortas().containsKey(posicao)) {
                    quadro.setColor(COR_FUNDO);
                    quadro.fillRect(posicao.getX() * TAMANHO_CELULA + 1, posicao.getY() * TAMANHO_CELULA + 1,
                            TAMANHO_CELULA - 1, TAMANHO_CELULA - 1);
                }
                desenharNaCelula(quadro, imagemPersonagem, posicao);
            }
        } finally {
            quadro.dispose();
        }
    }

    /**
     * Desenha a parte fixa do mapa com a grade, as paredes, as portas e os letreiros.
     *
     * @param mapa posições dos elementos da planta
     * @param tijolo imagem usada nas células com parede
     * @return imagem de fundo reutilizada a cada quadro
     */
    private static BufferedImage desenharMapa(Mapa mapa, BufferedImage tijolo) {
        int largura = Math.multiplyExact(mapa.getLargura(), TAMANHO_CELULA);
        int altura = Math.multiplyExact(mapa.getAltura(), TAMANHO_CELULA);
        BufferedImage fundo = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
        Graphics2D quadro = fundo.createGraphics();
        try {
            quadro.setColor(COR_FUNDO);
            quadro.fillRect(0, 0, largura, altura);
            quadro.setColor(Color.GRAY);
            for (int x = 0; x < largura; x += TAMANHO_CELULA) {
                quadro.drawLine(x, 0, x, altura - 1);
            }
            for (int y = 0; y < altura; y += TAMANHO_CELULA) {
                quadro.drawLine(0, y, largura - 1, y);
            }
            for (Posicao parede : mapa.getParedes()) {
                desenharNaCelula(quadro, tijolo, parede);
            }
            if (!mapa.getPortas().isEmpty()) {
                desenharPortas(quadro, mapa, carregarImagem("/Imagens/porta.png"));
            }
            quadro.setColor(Color.BLACK);
            quadro.setFont(FONTE_LETREIROS);
            for (Map.Entry<Posicao, String> letreiro : mapa.getLetreiros().entrySet()) {
                desenharLetreiro(quadro, letreiro.getKey(), letreiro.getValue());
            }
        } finally {
            quadro.dispose();
        }
        return fundo;
    }

    /**
     * Desenha cada porta na orientação indicada pelo mapa. Se uma porta vertical
     * ocupa a mesma célula que um letreiro, desenha a porta na lateral.
     *
     * @param quadro superfície em que as portas serão desenhadas
     * @param mapa posições e orientações das portas da planta
     * @param imagem imagem usada para representar as portas
     */
    private static void desenharPortas(Graphics2D quadro, Mapa mapa, BufferedImage imagem) {
        for (Map.Entry<Posicao, OrientacaoPorta> porta : mapa.getPortas().entrySet()) {
            Posicao posicao = porta.getKey();
            int x = posicao.getX() * TAMANHO_CELULA;
            int y = posicao.getY() * TAMANHO_CELULA;
            if (porta.getValue() == OrientacaoPorta.HORIZONTAL) {
                quadro.drawImage(imagem, x + (TAMANHO_CELULA - COMPRIMENTO_PORTA) / 2,
                        y + (TAMANHO_CELULA - ESPESSURA_PORTA) / 2, COMPRIMENTO_PORTA, ESPESSURA_PORTA, null);
            } else {
                // Encosta a porta na lateral quando há uma letra na mesma célula.
                int deslocamentoX;
                if (mapa.getLetreiros().containsKey(posicao)) {
                    deslocamentoX = TAMANHO_CELULA - ESPESSURA_PORTA;
                } else {
                    deslocamentoX = (TAMANHO_CELULA - ESPESSURA_PORTA) / 2;
                }
                Graphics2D portaVertical = (Graphics2D) quadro.create();
                try {
                    portaVertical.translate(x + deslocamentoX + ESPESSURA_PORTA,
                            y + (TAMANHO_CELULA - COMPRIMENTO_PORTA) / 2);
                    portaVertical.rotate(Math.PI / 2);
                    portaVertical.drawImage(imagem, 0, 0, COMPRIMENTO_PORTA, ESPESSURA_PORTA, null);
                } finally {
                    portaVertical.dispose();
                }
            }
        }
    }

    /**
     * Ajusta uma imagem ao interior de uma célula da grade.
     *
     * @param quadro superfície em que a imagem será desenhada
     * @param imagem imagem a desenhar
     * @param posicao posição da célula
     */
    private static void desenharNaCelula(Graphics2D quadro, BufferedImage imagem, Posicao posicao) {
        quadro.drawImage(imagem, posicao.getX() * TAMANHO_CELULA + 1, posicao.getY() * TAMANHO_CELULA + 1,
                TAMANHO_CELULA - 1, TAMANHO_CELULA - 1, null);
    }

    /**
     * Escreve o texto no espaço de uma célula.
     *
     * @param quadro superfície em que o texto será desenhado
     * @param posicao célula que contém o letreiro
     * @param texto conteúdo a desenhar
     */
    private static void desenharLetreiro(Graphics2D quadro, Posicao posicao, String texto) {
        Graphics celula = quadro.create(posicao.getX() * TAMANHO_CELULA + 1,
                posicao.getY() * TAMANHO_CELULA + 1, TAMANHO_CELULA - 1, TAMANHO_CELULA - 1);
        try {
            celula.drawString(texto, 4, 29);
        } finally {
            celula.dispose();
        }
    }

    /**
     * Carrega uma imagem usada no desenho a partir dos recursos do projeto.
     *
     * @param caminho localização do recurso no classpath
     * @return imagem pronta para uso
     * @throws IllegalStateException se o recurso não existir ou o formato for inválido
     * @throws UncheckedIOException se ocorrer um erro ao ler a imagem
     */
    private static BufferedImage carregarImagem(String caminho) {
        URL recurso = VisaoMapa.class.getResource(caminho);
        if (recurso == null) {
            throw new IllegalStateException("Recurso gráfico ausente: " + caminho);
        }
        try {
            BufferedImage imagem = ImageIO.read(recurso);
            if (imagem == null) {
                throw new IllegalStateException("Formato de imagem inválido: " + caminho);
            }
            return imagem;
        } catch (IOException erro) {
            throw new UncheckedIOException("Falha ao ler a imagem " + caminho, erro);
        }
    }
}
