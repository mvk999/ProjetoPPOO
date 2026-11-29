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

    static void executar(BufferedReader entrada, PrintStream saida, PrintStream erros, Path arquivoGabarito) {
        executar(entrada, saida, erros, arquivoGabarito, null);
    }

    static void executar(BufferedReader entrada, PrintStream saida, PrintStream erros,
                         Path arquivoGabarito, Path arquivoCasa) {
        Objects.requireNonNull(entrada, "A entrada é obrigatória.");
        Objects.requireNonNull(saida, "A saída é obrigatória.");
        Objects.requireNonNull(erros, "A saída de erros é obrigatória.");
        CarregadorConfiguracao carregador = new CarregadorConfiguracao();
        ConfiguracaoJogo casa;
        try {
            casa = arquivoCasa == null ? carregador.carregarPadrao() : carregador.carregar(arquivoCasa.toString());
        } catch (IOException erro) {
            String origem = arquivoCasa == null ? "casa.txt" : arquivoCasa.toString();
            erros.println("Não foi possível carregar o cenário de " + origem + ": " + erro.getMessage());
            erros.flush();
            return;
        }
        executarPartida(entrada, saida, erros, arquivoGabarito, new Jogo(saida, casa));
    }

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

    private static void imprimirAjuda(PrintStream saida, String palavrasAceitas) {
        saida.println("Você está em uma casa abandonada e mal-assombrada.");
        saida.println("Explore os ambientes em busca do tesouro.");
        saida.println();
        saida.println("Suas palavras de comando sao:");
        saida.println("   " + palavrasAceitas);
    }
}
