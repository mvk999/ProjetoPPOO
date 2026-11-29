package br.edu.ufla.ppoo.gui;

import java.io.IOException;
import java.io.UncheckedIOException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import br.edu.ufla.ppoo.zuul.EscritorGabarito;
import br.edu.ufla.ppoo.zuul.Jogo;

/** Ponto de entrada da partida gráfica. */
public class PrincipalJogo {

    /**
     * Grava o gabarito do novo sorteio e abre a janela da partida.
     *
     * @param args argumentos do programa, ignorados
     */
    public static void main(String[] args) {

        SwingUtilities.invokeLater(new Runnable() {

            @Override
            public void run() {
                Jogo jogo;
                try {
                    jogo = new Jogo();
                    new EscritorGabarito().gravar("gabarito.txt", jogo.consultarGabarito());
                } catch (IOException | UncheckedIOException erro) {
                    JOptionPane.showMessageDialog(null,
                            "Não foi possível iniciar a partida.\n" + erro.getMessage(),
                            "World of Zuul", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                Mapa mapa = CenarioDemonstracao.mapa();

                JanelaSimulacao janela =
                        new JanelaSimulacao(mapa);

                ControladorGUI controlador =
                        new ControladorGUI(janela, jogo);

                janela.setControlador(controlador);

                controlador.iniciarJogo();

                janela.setVisible(true);
            }
        });
    }
}
