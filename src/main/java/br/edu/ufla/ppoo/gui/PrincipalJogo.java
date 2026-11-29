package br.edu.ufla.ppoo.gui;

import javax.swing.SwingUtilities;

public class PrincipalJogo {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(new Runnable() {

            @Override
            public void run() {

                Mapa mapa = CenarioDemonstracao.mapa();

                JanelaSimulacao janela =
                        new JanelaSimulacao(mapa);

                ControladorGUI controlador =
                        new ControladorGUI(janela);

                janela.setControlador(controlador);

                controlador.iniciarJogo();

                janela.setVisible(true);

            }

        });

    }

}