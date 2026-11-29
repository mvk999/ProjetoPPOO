package br.edu.ufla.ppoo.gui;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;

import br.edu.ufla.ppoo.zuul.Analisador;
import br.edu.ufla.ppoo.zuul.Comando;
import br.edu.ufla.ppoo.zuul.Jogo;

public class ControladorGUI {

    private final JanelaSimulacao janela;
    private final Jogo jogo;
    private final Analisador analisador;

    private final ByteArrayOutputStream buffer;
    private final PrintStream saida;

    public ControladorGUI(JanelaSimulacao janela) {

        this.janela = janela;

        buffer = new ByteArrayOutputStream();
        saida = new PrintStream(buffer);

        jogo = new Jogo(saida);
        analisador = new Analisador();

    }

    public void iniciarJogo() {
        jogo.iniciar();
        atualizarMensagens();
        atualizarInformacoes();
    }

    public void processarComando(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return;
        }

        Comando comando = analisador.interpretar(texto);

        if ("ajuda".equals(comando.getPalavraDeComando())) {
            janela.adicionarMensagem(
                "Comandos disponíveis: " + analisador.consultarAjuda()
            );
        } else {
            boolean encerrou = jogo.processarComando(comando);
            if (encerrou) {
                janela.adicionarMensagem("A partida foi encerrada.");
            }
        }
        atualizarMensagens();
        atualizarInformacoes();
    }

    private void atualizarMensagens() {
        saida.flush();
        String mensagens = buffer.toString();
        if (!mensagens.isEmpty()) {
            janela.adicionarMensagem(mensagens);
        }
        buffer.reset();
    }

    private void atualizarInformacoes() {
        janela.atualizarTentativas(
            jogo.getTentativasRestantes()
        );
        janela.atualizarDurabilidadeChave(
            jogo.getDurabilidadeChaveMestra()
        );
    }

    private Posicao consultarPosicao(String idAmbiente) {
        switch (idAmbiente) {
            case "quarto-1":
                return new Posicao(4, 2);
            case "quarto-2":
                return new Posicao(16, 2);
            case "lavabo":
                return new Posicao(4, 6);
            case "banheiro":
                return new Posicao(16, 6);
            case "sala-jantar":
                return new Posicao(4, 10);
            case "cozinha":
                return new Posicao(16, 10);
            case "sala-tv":
                return new Posicao(4, 14);
            case "area-servico":
                return new Posicao(16, 14);
            case "corredor":
                return new Posicao(9, 6);
            default:
                return null;
        }
    }

    private void atualizarDicas() {
        List<String> dicas = jogo.getDicasEncontradas();
        janela.limparDicas();
        for (String dica : dicas) {
            janela.adicionarDica(dica);
        }
    }

}