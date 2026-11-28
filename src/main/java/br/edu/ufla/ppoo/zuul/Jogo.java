package br.edu.ufla.ppoo.zuul;

import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

import br.edu.ufla.ppoo.cenario.CarregadorConfiguracao;
import br.edu.ufla.ppoo.cenario.ConfiguracaoJogo;
import br.edu.ufla.ppoo.cenario.ConfiguracaoJogo.Comodo;
import br.edu.ufla.ppoo.cenario.ConfiguracaoJogo.Passagem;

/**
 * Mantém o cenário e executa os comandos já interpretados do World of Zuul.
 *
 * @author Michael Kölling and David J. Barnes (traduzido por Julio Cesar Alves)
 * @version 2011.07.31 (2016.02.01)
 */
public class Jogo {
    private final PrintStream saida;
    private final Jogador jogador;
    private final Random sorteio;
    private final List<Porta> portas = new ArrayList<Porta>();
    private final ConfiguracaoGabarito configuracaoGabarito;
    private int tentativasRestantes;
    private EstadoPartida estadoPartida;

    /**
     * Cria o cenário e posiciona o jogador no ambiente inicial.
     * As mensagens são direcionadas à saída padrão atual.
     *
     * @throws UncheckedIOException se o cenário padrão estiver ausente, ilegível ou inválido
     */
    public Jogo() {
        this(System.out, carregarCasaPadrao());
    }

    Jogo(PrintStream saida, ConfiguracaoJogo casa) {
        this(saida, new Random(), casa, null);
    }

    Jogo(PrintStream saida, Random sorteio, ConfiguracaoGabarito gabarito) {
        this(saida, sorteio, carregarCasaPadrao(), Objects.requireNonNull(gabarito, "O gabarito é obrigatório."));
    }

    private Jogo(PrintStream saida, Random sorteio, ConfiguracaoJogo casa, ConfiguracaoGabarito gabarito) {
        this.saida = Objects.requireNonNull(saida, "A saída é obrigatória.");
        this.sorteio = Objects.requireNonNull(sorteio, "O sorteio de portas é obrigatório.");

        Map<String, Ambiente> ambientesPorId = new LinkedHashMap<String, Ambiente>();
        Map<String, Ambiente> ambientesPorNome = new LinkedHashMap<String, Ambiente>();
        for (Comodo comodo : casa.getComodos()) {
            Ambiente ambiente = new Ambiente(comodo.id(), comodo.nome());
            ambientesPorId.put(comodo.id(), ambiente);
            ambientesPorNome.put(comodo.nome(), ambiente);
        }
        for (Passagem passagem : casa.getPassagens()) {
            conectarAmbientes(ambientesPorId.get(passagem.comodoA()), passagem.direcaoA(),
                    ambientesPorId.get(passagem.comodoB()), passagem.direcaoB(), passagem.id());
        }

        Ambiente ambienteInicial = ambientesPorId.get(casa.getInicio());
        if (gabarito == null) {
            List<String> nomesAmbientes = new ArrayList<String>(ambientesPorNome.keySet());
            configuracaoGabarito = new SorteadorGabarito().sortear(nomesAmbientes, ambienteInicial.getNome());
        } else {
            configuracaoGabarito = gabarito;
        }
        distribuirTesouroEItens(ambientesPorNome);
        jogador = new Jogador(ambienteInicial);
        tentativasRestantes = configuracaoGabarito.getTentativasIniciais();
        estadoPartida = EstadoPartida.PREPARADA;
    }

    private static ConfiguracaoJogo carregarCasaPadrao() {
        try {
            return new CarregadorConfiguracao().carregarPadrao();
        } catch (IOException erro) {
            throw new UncheckedIOException("Não foi possível carregar a casa de casa.txt.", erro);
        }
    }

    /**
     * Fornece os valores usados no início da partida.
     *
     * @return configuração imutável do gabarito
     */
    public ConfiguracaoGabarito consultarGabarito() {
        return configuracaoGabarito;
    }

    private void distribuirTesouroEItens(Map<String, Ambiente> ambientes) {
        Ambiente ambienteTesouro = ambientes.get(configuracaoGabarito.getAmbienteTesouro());
        if (ambienteTesouro == null) {
            throw new IllegalStateException("O gabarito indica um ambiente de tesouro inexistente.");
        }
        ambienteTesouro.definirTesouroEnterrado(true);

        Ambiente ambienteChave = ambientes.get(configuracaoGabarito.getAmbienteChaveMestra());
        if (ambienteChave == null) {
            throw new IllegalStateException("O gabarito indica um ambiente de chave inexistente.");
        }
        ambienteChave.adicionarItem(new ChaveMestra(configuracaoGabarito.getDurabilidadeChaveMestra()));

        colocarDica(ambientes, configuracaoGabarito.getAmbienteDica1(),
                configuracaoGabarito.getAmbienteNegadoDica1(), "primeira");
        colocarDica(ambientes, configuracaoGabarito.getAmbienteDica2(),
                configuracaoGabarito.getAmbienteNegadoDica2(), "segunda");
    }

    private void colocarDica(Map<String, Ambiente> ambientes, String nomeAmbiente,
                            String ambienteNegado, String ordemDaDica) {
        Ambiente ambiente = ambientes.get(nomeAmbiente);
        if (ambiente == null) {
            throw new IllegalStateException("O gabarito indica um ambiente para a " + ordemDaDica + " dica inexistente.");
        }
        ambiente.adicionarItem(new Dica("O tesouro não está no(a) " + ambienteNegado + "."));
    }

    EstadoPartida consultarEstado() {
        return estadoPartida;
    }

    boolean temCargaDisponivel() {
        return jogador.getCargaDisponivel();
    }

    /**
     * Sorteia o estado inicial das portas e apresenta a abertura de uma partida preparada.
     */
    void iniciar() {
        if (estadoPartida != EstadoPartida.PREPARADA) {
            return;
        }
        sortearTodasAsPortas();
        estadoPartida = EstadoPartida.EM_ANDAMENTO;
        saida.println();
        saida.println("Bem-vindo à casa mal-assombrada!");
        saida.println("Você é um caçador de tesouros procurando por uma fortuna enterrada.");
        saida.println("Você possui " + tentativasRestantes + " tentativas.");
        saida.println("Digite '" + Comando.AJUDA + "' se voce precisar de ajuda.");
        saida.println();
        imprimirAmbienteAtual();
    }

    private void imprimirAmbienteAtual() {
        Ambiente ambienteAtual = jogador.getAmbienteAtual();
        saida.println("Voce esta em " + ambienteAtual.getDescricao());
        saida.println("Atualmente voce possui " + tentativasRestantes + " tentativas restantes.");
        saida.println("Saidas: " + String.join(" ", ambienteAtual.listarSaidas()));
    }

    /**
     * Executa um comando do jogo já interpretado. A apresentação da ajuda
     * cabe ao ponto de entrada. Se a partida ainda estiver preparada, inicia a sessão.
     *
     * @param comando ação recebida do analisador
     * @return {@code true} se o comando encerra a sessão ou se a partida já terminou
     */
    boolean processarComando(Comando comando) {
        if (partidaTerminou()) {
            return true;
        }
        iniciar();
        String palavra = comando.getPalavraDeComando();

        if (Comando.SAIR.equals(palavra)) {
            return sair(comando);
        }
        if (Comando.CAVAR.equals(palavra)) {
            cavar(comando);
            return partidaTerminou();
        }
        if (Comando.CHAVE.equals(palavra)) {
            irParaAmbiente(comando, true);
            return partidaTerminou();
        }
        if (Comando.IR.equals(palavra)) {
            irParaAmbiente(comando, false);
            return partidaTerminou();
        }

        saida.println("Eu nao entendi o que voce disse...");
        return false;
    }

    private void irParaAmbiente(Comando comando, boolean usarChave) {
        if (!comando.temArgumento()) {
            saida.println(usarChave ? "Usar a chave para onde?" : "Ir pra onde?");
            return;
        }

        String direcao = comando.getArgumento();
        Ambiente ambienteAtual = jogador.getAmbienteAtual();
        Porta porta = ambienteAtual.consultarPortaNaDirecao(direcao);
        if (porta == null) {
            saida.println("Nao ha passagem!");
            return;
        }

        boolean abriu;
        if (usarChave) {
            abriu = jogador.tentarUsarChave();
            if (!abriu) {
                saida.println("Você não possui uma chave mestra utilizável.");
                return;
            }
            saida.println("Você usou a chave mestra. Durabilidade restante: "
                    + jogador.getChave().getDurabilidade() + ".");
        } else {
            abriu = porta.abreNormalmente();
            tentativasRestantes--;
        }
        sortearTodasAsPortas();

        if (abriu) {
            Ambiente proximoAmbiente = porta.outroLado(ambienteAtual);
            for (String mensagem : jogador.moverPara(proximoAmbiente)) {
                saida.println(mensagem);
            }
            imprimirAmbienteAtual();
        } else {
            saida.println("A porta está emperrada. Não foi possível abrir. " + tentativasRestantes + " tentativas restantes.");
        }

        if (tentativasRestantes == 0) {
            estadoPartida = EstadoPartida.DERROTA;
            saida.println("Você não possui tentativas restantes. Game over.");
        }
    }

    private void conectarAmbientes(Ambiente ambienteA, String direcaoA,
                                          Ambiente ambienteB, String direcaoB, String idPorta) {
        Porta porta = new Porta(idPorta, ambienteA, ambienteB);
        ambienteA.definirSaida(direcaoA, porta);
        ambienteB.definirSaida(direcaoB, porta);
        portas.add(porta);
    }

    private void sortearTodasAsPortas() {
        for (Porta porta : portas) {
            porta.sortearEstado(sorteio);
        }
    }

    private boolean sair(Comando comando) {
        if (comando.temArgumento()) {
            saida.println("Sair o que?");
            return false;
        }
        estadoPartida = EstadoPartida.ENCERRADA;
        return true;
    }

    private void cavar(Comando comando) {
        if (comando.temArgumento()) {
            saida.println("Cavar o que?");
            return;
        }
        if (jogador.consumirCarga()) {
            estadoPartida = EstadoPartida.VITORIA;
            saida.println("Você encontrou o tesouro. Parabéns!");
        } else {
            estadoPartida = EstadoPartida.DERROTA;
            saida.println("Você cavou e não encontrou nada. Game Over.");
        }
    }

    private boolean partidaTerminou() {
        return estadoPartida == EstadoPartida.VITORIA || estadoPartida == EstadoPartida.DERROTA
                || estadoPartida == EstadoPartida.ENCERRADA;
    }
}
