package br.edu.ufla.ppoo.gui;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import br.edu.ufla.ppoo.zuul.Analisador;
import br.edu.ufla.ppoo.zuul.Comando;
import br.edu.ufla.ppoo.zuul.EscritorGabarito;
import br.edu.ufla.ppoo.zuul.EstadoPartida;
import br.edu.ufla.ppoo.zuul.Jogo;
import br.edu.ufla.ppoo.zuul.ResultadoAcao;

public class ControladorGUI {

    private final JanelaSimulacao janela;
    private Jogo jogo;
    private final Analisador analisador;

    private final HeuristicaAEstrela busca;
    private final AnimacaoMapa animacao;
    private final Map<String, Posicao> posicoes;

    private boolean partidaEncerrada;
    private boolean animacaoEmAndamento;

    /**
     * Cria o controlador de uma nova partida para a janela informada.
     *
     * @param janela janela que exibe a partida
     */
    public ControladorGUI(JanelaSimulacao janela) {
        this(janela, new Jogo());
    }

    ControladorGUI(JanelaSimulacao janela, Jogo jogo) {
        this.janela = janela;
        this.jogo = jogo;
        this.analisador = new Analisador();

        this.busca = new HeuristicaAEstrela(
            CenarioDemonstracao.mapa()
        );

        this.posicoes = CenarioDemonstracao.posicoesPorId();

        this.partidaEncerrada = false;
        this.animacaoEmAndamento = false;

        Consumer<Posicao> exibidor = new Consumer<Posicao>() {

            @Override
            public void accept(Posicao posicao) {
                ControladorGUI.this.janela.exibirPosicao(posicao);
            }

        };

        this.animacao = new AnimacaoMapa(exibidor);

        this.animacao.registrarOuvinteFim(new ActionListener() {

            @Override
            public void actionPerformed(ActionEvent evento) {

                animacaoEmAndamento = false;

                janela.definirComandosHabilitados(true);
                if (partidaEncerrada) {
                    janela.definirNovaPartidaHabilitada(true);
                }
            }

        });
    }

    public void iniciarJogo() {

        ResultadoAcao resultado = jogo.iniciar();

        atualizarInformacoes(resultado);
        apresentarMensagens(resultado);

        Posicao posicaoInicial = posicoes.get(resultado.ambienteId());

        if (posicaoInicial != null) {
            janela.exibirPosicao(posicaoInicial);
        }
    }

    public void processarComando(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return;
        }

        Comando comando = analisador.interpretar(texto);

        if ("reiniciar".equals(comando.getPalavraDeComando())) {
            if (animacaoEmAndamento) {
                janela.adicionarMensagem("Aguarde o fim da movimentação para reiniciar.");
            } else if (!partidaEncerrada) {
                janela.adicionarMensagem("Você só pode reiniciar depois que a partida terminar.");
            } else {
                reiniciarPartida();
            }
            return;
        }

        
        if (partidaEncerrada || animacaoEmAndamento) {
            return;
        }


        if ("ajuda".equals(comando.getPalavraDeComando())) {

            janela.adicionarMensagem(
                "Comandos disponíveis: " + analisador.consultarAjuda()
            );

            return;
        }

        ResultadoAcao resultado = jogo.processarComando(comando);

        apresentarMensagens(resultado);
        atualizarInformacoes(resultado);

        if (resultado.houveMovimento()) {
            movimentarPersonagem(resultado);
        }
        verificarEncerramento(resultado.estado());
    }

    private void apresentarMensagens(ResultadoAcao resultado) {

        for (String mensagem : resultado.mensagens()) {
            janela.adicionarMensagem(mensagem);
        }
    }

    private void atualizarInformacoes(ResultadoAcao resultado) {

        janela.atualizarTentativas(
            resultado.tentativasRestantes()
        );

        if (resultado.chaveEncontrada()) {
            janela.atualizarDurabilidadeChave(
                resultado.durabilidadeChave()
            );
        }

        janela.limparDicas();

        for (String dica : resultado.dicasEncontradas()) {
            janela.adicionarDica(dica);
        }
    }

    public void reiniciarPartida() {
        if (!partidaEncerrada || animacaoEmAndamento) {
            return;
        }

        Jogo novoJogo;
        try {
            novoJogo = new Jogo();
            new EscritorGabarito().gravar("gabarito.txt", novoJogo.consultarGabarito());
        } catch (IOException | UncheckedIOException erro) {
            janela.adicionarMensagem("Não foi possível iniciar outra partida: " + erro.getMessage());
            return;
        }

        jogo = novoJogo;
        partidaEncerrada = false;
        animacaoEmAndamento = false;

        janela.limparMensagens();
        janela.limparDicas();
        janela.definirComandosHabilitados(true);
        janela.definirNovaPartidaHabilitada(false);
        iniciarJogo();
    }

    private void verificarEncerramento(EstadoPartida estado) {

        if (estado == EstadoPartida.VITORIA
                || estado == EstadoPartida.DERROTA
                || estado == EstadoPartida.ENCERRADA) {

            partidaEncerrada = true;

            janela.exibirEstado(estado.toString());
            if (!animacaoEmAndamento) {
                janela.definirComandosHabilitados(true);
                janela.definirNovaPartidaHabilitada(true);
            }
        }
    }

    private void movimentarPersonagem(ResultadoAcao resultado) {

        Posicao origem = posicoes.get(resultado.origemId());
        Posicao destino = posicoes.get(resultado.ambienteId());

        if (origem == null || destino == null) {

            janela.adicionarMensagem(
                "Não foi possível localizar a posição do ambiente no mapa."
            );

            return;
        }

        List<Posicao> caminho = busca.encontrarCaminho(origem, destino);

        if (caminho.isEmpty()) {

            janela.adicionarMensagem(
                "Não foi possível encontrar um caminho no mapa."
            );

            return;
        }

        animacaoEmAndamento = true;

        janela.definirComandosHabilitados(false);
        janela.definirNovaPartidaHabilitada(false);

        animacao.animar(caminho);
    }

}
