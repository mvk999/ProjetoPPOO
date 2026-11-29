package br.edu.ufla.ppoo.gui;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.List;
import java.util.function.Consumer;

import br.edu.ufla.ppoo.zuul.Analisador;
import br.edu.ufla.ppoo.zuul.Comando;
import br.edu.ufla.ppoo.zuul.EstadoPartida;
import br.edu.ufla.ppoo.zuul.Jogo;
import br.edu.ufla.ppoo.zuul.ResultadoAcao;

public class ControladorGUI {

    private final JanelaSimulacao janela;
    private final Jogo jogo;
    private final Analisador analisador;

    private final CenarioGrafico cenario;
    private final AnimacaoMapa animacao;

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
        this(janela, jogo, new CenarioGrafico(jogo.consultarCasa()));
    }

    ControladorGUI(JanelaSimulacao janela, Jogo jogo, CenarioGrafico cenario) {
        this.janela = janela;
        this.jogo = jogo;
        this.cenario = cenario;
        this.analisador = new Analisador();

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

                if (!partidaEncerrada) {
                    janela.definirComandosHabilitados(true);
                }
            }

        });
    }

    public void iniciarJogo() {

        ResultadoAcao resultado = jogo.iniciar();

        atualizarInformacoes(resultado);
        apresentarMensagens(resultado);

        Posicao posicaoInicial = cenario.localizarComodo(resultado.ambienteId());

        if (posicaoInicial != null) {
            janela.exibirPosicao(posicaoInicial);
        }
    }

    public void processarComando(String texto) {

        if (partidaEncerrada || animacaoEmAndamento) {
            return;
        }

        if (texto == null || texto.trim().isEmpty()) {
            return;
        }

        Comando comando = analisador.interpretar(texto);

        if ("ajuda".equals(comando.getPalavraDeComando())) {

            janela.adicionarMensagem(
                "Comandos disponíveis: " + analisador.consultarAjuda()
            );

            return;
        }

        ResultadoAcao resultado = jogo.processarComando(comando);

        apresentarMensagens(resultado);
        atualizarInformacoes(resultado);
        verificarEncerramento(resultado.estado());

        if (resultado.houveMovimento()) {
            movimentarPersonagem(resultado);
        }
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

        janela.atualizarDurabilidadeChave(
            resultado.durabilidadeChave()
        );

        janela.limparDicas();

        for (String dica : resultado.dicasEncontradas()) {
            janela.adicionarDica(dica);
        }
    }

    private void verificarEncerramento(EstadoPartida estado) {

        if (estado == EstadoPartida.VITORIA
                || estado == EstadoPartida.DERROTA
                || estado == EstadoPartida.ENCERRADA) {

            partidaEncerrada = true;

            janela.definirComandosHabilitados(false);

            janela.exibirEstado(estado.toString());
        }
    }

    private void movimentarPersonagem(ResultadoAcao resultado) {

        List<Posicao> caminho =
                cenario.encontrarPercurso(resultado.origemId(), resultado.portaId(), resultado.ambienteId());

        if (caminho.isEmpty()) {

            janela.adicionarMensagem(
                "Não foi possível encontrar um caminho no mapa."
            );

            return;
        }

        animacaoEmAndamento = true;

        janela.definirComandosHabilitados(false);

        animacao.animar(caminho);
    }

}
