package br.edu.ufla.ppoo.gui;

import java.io.IOException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import br.edu.ufla.ppoo.cenario.CarregadorConfiguracao;
import br.edu.ufla.ppoo.cenario.ConfiguracaoJogo;
import br.edu.ufla.ppoo.zuul.EscritorGabarito;
import br.edu.ufla.ppoo.zuul.Jogo;

/** Ponto de entrada da partida gráfica. */
public class PrincipalJogo {

    /** Cria uma instância da classe. A partida gráfica começa em {@code main}. */
    public PrincipalJogo() {
    }

    /**
     * Grava o gabarito do novo sorteio e abre a janela da partida.
     *
     * @param args argumentos do programa, ignorados
     */
    public static void main(String[] args) {

        SwingUtilities.invokeLater(new Runnable() {

            /** Carrega a casa, prepara a partida e grava o gabarito antes de abrir a janela. */
            @Override
            public void run() {
                Jogo jogo;
                CenarioGrafico cenario;
                try {
                    ConfiguracaoJogo casa = new CarregadorConfiguracao().carregarPadrao();
                    cenario = new CenarioGrafico(casa);
                    jogo = new Jogo(casa);
                    new EscritorGabarito().gravar("gabarito.txt", jogo.consultarGabarito());
                } catch (IOException erro) {
                    JOptionPane.showMessageDialog(null,
                            "Não foi possível iniciar a partida.\n" + erro.getMessage(),
                            "World of Zuul", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                JanelaSimulacao janela = new JanelaSimulacao(cenario.mapa());
                ControladorGUI controlador = new ControladorGUI(janela, jogo, cenario);

                janela.setControlador(controlador);

                controlador.iniciarJogo();

                janela.setVisible(true);
            }
        });
    }
}
