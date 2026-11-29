package br.edu.ufla.ppoo.zuul;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.Objects;

import br.edu.ufla.ppoo.cenario.CarregadorConfiguracao;
import br.edu.ufla.ppoo.cenario.ConfiguracaoJogo;

/**
 * Ponto de entrada da versão textual do World of Zuul.
 */
public final class Programa {
    /** Reserva a classe para o ponto de entrada da versão de terminal. */
    private Programa() {
    }

    /**
     * Lê comandos do terminal até o jogador sair ou a entrada terminar.
     *
     * @param args argumentos de execução, ignorados pela versão textual
     */
    public static void main(String[] args) {
        executar(new BufferedReader(new InputStreamReader(System.in)), System.out, System.err);
    }

    /**
     * Carrega a casa e grava o gabarito antes de iniciar uma sessão.
     * A sessão termina quando a partida acaba, a entrada termina ou ocorre falha de leitura.
     * Os fluxos pertencem ao chamador e permanecem abertos para reutilização.
     *
     * @param entrada origem das linhas de comando
     * @param saida destino das mensagens da sessão
     * @param erros destino dos diagnósticos de inicialização e leitura
     * @throws NullPointerException se algum dos fluxos for nulo
     */
    public static void executar(BufferedReader entrada, PrintStream saida, PrintStream erros) {
        executar(entrada, saida, erros, Path.of("gabarito.txt"));
    }

    /**
     * Executa a partida na casa padrão usando o caminho indicado para o gabarito.
     *
     * @param entrada origem das linhas de comando
     * @param saida destino das mensagens da partida
     * @param erros destino dos avisos de falha
     * @param arquivoGabarito arquivo que recebe os dados sorteados
     * @throws NullPointerException se algum fluxo ou o caminho do gabarito for nulo
     */
    static void executar(BufferedReader entrada, PrintStream saida, PrintStream erros, Path arquivoGabarito) {
        executar(entrada, saida, erros, arquivoGabarito, null);
    }

    /**
     * Carrega a casa indicada e prepara a partida. Se a leitura falhar,
     * informa a causa e encerra antes de aceitar comandos.
     *
     * @param entrada origem das linhas de comando
     * @param saida destino das mensagens da partida
     * @param erros destino dos avisos de falha
     * @param arquivoGabarito arquivo que recebe os dados sorteados
     * @param arquivoCasa caminho do cenário, ou {@code null} para usar a casa padrão
     * @throws NullPointerException se algum fluxo ou o caminho do gabarito for nulo
     */
    static void executar(BufferedReader entrada, PrintStream saida, PrintStream erros,
                         Path arquivoGabarito, Path arquivoCasa) {
        Objects.requireNonNull(entrada, "A entrada é obrigatória.");
        Objects.requireNonNull(saida, "A saída é obrigatória.");
        Objects.requireNonNull(erros, "A saída de erros é obrigatória.");
        CarregadorConfiguracao carregador = new CarregadorConfiguracao();
        ConfiguracaoJogo casa;
        String origem = "casa.txt";
        try {
            if (arquivoCasa == null) {
                casa = carregador.carregarPadrao();
            } else {
                origem = arquivoCasa.toString();
                casa = carregador.carregar(origem);
            }
        } catch (IOException erro) {
            erros.println("Não foi possível carregar o cenário de " + origem + ": " + erro.getMessage());
            erros.flush();
            return;
        }
        executarPartida(entrada, saida, erros, arquivoGabarito, new Jogo(saida, casa));
    }

    /**
     * Grava o gabarito antes de iniciar a partida. Depois lê os comandos
     * e mostra a despedida ao encerrar a sessão.
     *
     * @param entrada origem das linhas de comando
     * @param saida destino das mensagens do terminal
     * @param erros destino dos avisos de falha
     * @param arquivoGabarito arquivo que recebe os dados iniciais da partida
     * @param jogo partida preparada para receber os comandos
     */
    static void executarPartida(BufferedReader entrada, PrintStream saida, PrintStream erros,
                                Path arquivoGabarito, Jogo jogo) {
        try {
            new EscritorGabarito().gravar(arquivoGabarito, jogo.consultarGabarito());
        } catch (IOException erro) {
            erros.println("Não foi possível gravar o gabarito em " + arquivoGabarito + ": " + erro.getMessage());
            erros.flush();
            return;
        }

        Analisador analisador = new Analisador(false);

        jogo.iniciar();
        try {
            executarComandos(entrada, analisador, jogo, saida);
        } catch (IOException erro) {
            erros.println("Não foi possível ler os comandos do terminal.");
            erros.flush();
        }
        saida.println("Obrigado por explorar a casa mal-assombrada. Ate mais!");
        saida.flush();
    }

    /**
     * Lê e interpreta um comando por vez até a partida ou a entrada terminar.
     * Mostra a ajuda no terminal e encaminha os outros comandos ao jogo.
     *
     * @param entrada origem das linhas de comando
     * @param analisador objeto que interpreta as linhas digitadas
     * @param jogo partida que executa os comandos
     * @param saida destino do prompt e da ajuda
     * @throws IOException se ocorrer um erro na leitura de um comando
     */
    private static void executarComandos(BufferedReader entrada, Analisador analisador, Jogo jogo, PrintStream saida)
            throws IOException {
        while (true) {
            saida.print("> ");
            saida.flush();
            String linha = entrada.readLine();
            if (linha == null) {
                return;
            }

            Comando comando = analisador.interpretar(linha);
            if (Comando.AJUDA.equals(comando.getPalavraDeComando())) {
                imprimirAjuda(saida, analisador.consultarAjuda());
            } else {
                ResultadoAcao resultado = jogo.processarComando(comando);
                if (resultado.estado() == EstadoPartida.VITORIA
                        || resultado.estado() == EstadoPartida.DERROTA
                        || resultado.estado() == EstadoPartida.ENCERRADA) {
                    return;
                }
            }
        }
    }

    /**
     * Mostra o objetivo do jogo e os comandos aceitos no terminal.
     *
     * @param saida destino da mensagem de ajuda
     * @param palavrasAceitas texto com os comandos reconhecidos
     */
    private static void imprimirAjuda(PrintStream saida, String palavrasAceitas) {
        saida.println("Você está em uma casa abandonada e mal-assombrada.");
        saida.println("Explore os ambientes em busca do tesouro.");
        saida.println();
        saida.println("Suas palavras de comando sao:");
        saida.println("   " + palavrasAceitas);
    }
}
