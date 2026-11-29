package br.edu.ufla.ppoo.gui;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

import br.edu.ufla.ppoo.zuul.Analisador;
import br.edu.ufla.ppoo.zuul.Comando;
import br.edu.ufla.ppoo.zuul.EscritorGabarito;
import br.edu.ufla.ppoo.zuul.EstadoPartida;
import br.edu.ufla.ppoo.zuul.Jogo;
import br.edu.ufla.ppoo.zuul.ResultadoAcao;

/**
 * Liga a janela ao jogo. Envia os comandos digitados para as regras da partida
 * e mostra as mensagens, os contadores e os movimentos do jogador.
 */
public class ControladorGUI {

    private final JanelaSimulacao janela;
    private Jogo jogo;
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

    /**
     * Prepara o controlador usando a planta da partida para montar o cenário gráfico.
     *
     * @param janela janela que apresenta a partida
     * @param jogo partida que recebe os comandos
     */
    ControladorGUI(JanelaSimulacao janela, Jogo jogo) {
        this(janela, jogo, new CenarioGrafico(jogo.consultarCasa()));
    }

    /**
     * Prepara a interpretação dos comandos e liga a animação à janela.
     *
     * @param janela janela que apresenta a partida
     * @param jogo partida que recebe os comandos
     * @param cenario cenário gráfico usado para localizar cômodos e portas
     */
    ControladorGUI(JanelaSimulacao janela, Jogo jogo, CenarioGrafico cenario) {
        this.janela = janela;
        this.jogo = jogo;
        this.cenario = cenario;
        this.analisador = new Analisador();

        this.partidaEncerrada = false;
        this.animacaoEmAndamento = false;

        Consumer<Posicao> exibidor = new Consumer<Posicao>() {

            /**
             * Mostra na janela a posição do quadro que acabou de chegar.
             *
             * @param posicao célula em que o personagem será desenhado
             */
            @Override
            public void accept(Posicao posicao) {
                ControladorGUI.this.janela.exibirPosicao(posicao);
            }

        };

        this.animacao = new AnimacaoMapa(exibidor);

        this.animacao.registrarOuvinteFim(new ActionListener() {

            /**
             * Habilita o campo ao fim do movimento. Se a partida acabou, libera o botão de reinício.
             *
             * @param evento aviso de fim da animação
             */
            @Override
            public void actionPerformed(ActionEvent evento) {

                animacaoEmAndamento = false;

                if (partidaEncerrada) {
                    janela.definirComandosHabilitados(false);
                    janela.definirNovaPartidaHabilitada(true);
                } else {
                    janela.definirComandosHabilitados(true);
                }
            }

        });
    }

    /** Inicia a partida, mostra os dados iniciais e desenha o jogador no primeiro cômodo. */
    public void iniciarJogo() {

        ResultadoAcao resultado = jogo.iniciar();

        atualizarInformacoes(resultado);
        apresentarMensagens(resultado);

        Posicao posicaoInicial = cenario.localizarComodo(resultado.ambienteId());

        if (posicaoInicial != null) {
            janela.exibirPosicao(posicaoInicial);
        }
    }

    /**
     * Interpreta o comando digitado e apresenta o resultado na janela.
     * O comando de reinício é tratado quando a partida já terminou e a animação acabou.
     * Os demais comandos só são executados durante a partida, entre as animações.
     *
     * @param texto comando digitado pelo jogador, como {@code ir norte}
     */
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

    /**
     * Acrescenta ao histórico as mensagens da ação na ordem em que foram geradas.
     *
     * @param resultado informações produzidas pela ação
     */
    private void apresentarMensagens(ResultadoAcao resultado) {

        for (String mensagem : resultado.mensagens()) {
            janela.adicionarMensagem(mensagem);
        }
    }

    /**
     * Atualiza as tentativas, a durabilidade da chave e o painel de dicas.
     *
     * @param resultado informações atuais da partida
     */
    private void atualizarInformacoes(ResultadoAcao resultado) {

        janela.atualizarTentativas(
            resultado.tentativasRestantes()
        );

        if (resultado.chaveEncontrada()) {
            janela.atualizarDurabilidadeChave(
                resultado.durabilidadeChave()
            );
        } else {
            janela.limparDurabilidadeChave();
        }

        janela.limparDicas();

        for (String dica : resultado.dicasEncontradas()) {
            janela.adicionarDica(dica);
        }
    }

    /**
     * Sorteia outra partida na mesma casa após o fim da anterior.
     * Atualiza o gabarito antes de mostrar o novo jogo.
     */
    public void reiniciarPartida() {
        if (!partidaEncerrada || animacaoEmAndamento) {
            return;
        }

        Jogo novoJogo;
        try {
            novoJogo = new Jogo(jogo.consultarCasa());
            new EscritorGabarito().gravar("gabarito.txt", novoJogo.consultarGabarito());
        } catch (IOException erro) {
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

    /**
     * Mostra o resultado da partida e libera o reinício assim que terminar a animação.
     *
     * @param estado estado atual da partida
     */
    private void verificarEncerramento(EstadoPartida estado) {

        if (estado == EstadoPartida.VITORIA
                || estado == EstadoPartida.DERROTA
                || estado == EstadoPartida.ENCERRADA) {

            partidaEncerrada = true;

            janela.exibirEstado(estado.toString());
            if (!animacaoEmAndamento) {
                janela.definirComandosHabilitados(false);
                janela.definirNovaPartidaHabilitada(true);
            }
        }
    }

    /**
     * Busca o caminho pela porta usada e anima o personagem até o destino.
     * Se não houver caminho, informa o problema no histórico.
     *
     * @param resultado ação que mudou o jogador de cômodo
     */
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
        janela.definirNovaPartidaHabilitada(false);

        animacao.animar(caminho);
    }

}
