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
    private final ConfiguracaoJogo casa;
    private final ConfiguracaoGabarito configuracaoGabarito;
    private final String pistaRegional;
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

    /**
     * Prepara uma partida na casa fornecida, com mensagens na saída padrão.
     *
     * @param casa configuração validada da casa
     */
    public Jogo(ConfiguracaoJogo casa) {
        this(System.out, casa);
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
        this.casa = Objects.requireNonNull(casa, "A configuração da casa é obrigatória.");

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
        pistaRegional = criarPistaRegional(casa, configuracaoGabarito.getAmbienteTesouro());
        jogador = new Jogador(ambienteInicial);
        tentativasRestantes = configuracaoGabarito.getTentativasIniciais();
        estadoPartida = EstadoPartida.PREPARADA;
    }

    /**
     * Consulta a configuração usada para montar os ambientes desta partida.
     *
     * @return configuração imutável da casa
     */
    public ConfiguracaoJogo consultarCasa() {
        return casa;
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

    private static String criarPistaRegional(ConfiguracaoJogo casa, String nomeAmbienteTesouro) {
        int metadeDaLargura = casa.getGrade().getFirst().length() / 2;
        for (Comodo comodo : casa.getComodos()) {
            if (comodo.nome().equals(nomeAmbienteTesouro)) {
                String lado = comodo.coluna() < metadeDaLargura ? "esquerda" : "direita";
                return "Pista extra: o tesouro está na metade " + lado + " da planta.";
            }
        }
        throw new IllegalStateException("O gabarito indica um ambiente de tesouro inexistente.");
    }

    EstadoPartida consultarEstado() {
        return estadoPartida;
    }

    boolean temCargaDisponivel() {
        return jogador.getCargaDisponivel();
    }

    /**
     * Sorteia o estado inicial das portas e apresenta a abertura de uma partida preparada.
     *
     * @return resultado com as mensagens e o estado atual do jogo
     */
    public ResultadoAcao iniciar() {
        List<String> mensagens = new ArrayList<String>();
        if (estadoPartida != EstadoPartida.PREPARADA) {
            return criarResultado(mensagens, false, "", "");
        }
        sortearTodasAsPortas();
        estadoPartida = EstadoPartida.EM_ANDAMENTO;
        adicionarMensagem(mensagens, "");
        adicionarMensagem(mensagens, "Bem-vindo à casa mal-assombrada!");
        adicionarMensagem(mensagens, "Você é um caçador de tesouros procurando por uma fortuna enterrada.");
        adicionarMensagem(mensagens, "Você possui " + tentativasRestantes + " tentativas.");
        adicionarMensagem(mensagens, "Digite '" + Comando.AJUDA + "' se voce precisar de ajuda.");
        adicionarMensagem(mensagens, "");
        mensagens.addAll(imprimirAmbienteAtual());
        return criarResultado(mensagens, false, "", "");
    }

    private List<String> imprimirAmbienteAtual() {
        List<String> mensagens = new ArrayList<String>();
        Ambiente ambienteAtual = jogador.getAmbienteAtual();
        adicionarMensagem(mensagens, "Voce esta em " + ambienteAtual.getDescricao());
        adicionarMensagem(mensagens, "Atualmente voce possui " + tentativasRestantes + " tentativas restantes.");
        adicionarMensagem(mensagens, "Saidas: " + String.join(" ", ambienteAtual.listarSaidas()));
        return List.copyOf(mensagens);
    }

    private void adicionarMensagem(List<String> mensagens, String mensagem) {
        mensagens.add(mensagem);
        saida.println(mensagem);
    }

    /**
     * Executa um comando do jogo já interpretado. A apresentação da ajuda
     * cabe ao ponto de entrada. Se a partida ainda estiver preparada, inicia a sessão.
     *
     * @param comando ação recebida do analisador
     * @return resultado com as mensagens, o estado e os dados da ação
     */
    public ResultadoAcao processarComando(Comando comando) {
        if (partidaTerminou()) {
            return criarResultado(List.<String>of(), false, "", "");
        }
        List<String> mensagens = new ArrayList<String>();
        mensagens.addAll(iniciar().mensagens());
        String palavra = comando.getPalavraDeComando();

        if (Comando.SAIR.equals(palavra)) {
            sair(comando, mensagens);
            return criarResultado(mensagens, false, "", "");
        }
        if (Comando.CAVAR.equals(palavra)) {
            cavar(comando, mensagens);
            return criarResultado(mensagens, false, "", "");
        }
        if (Comando.CHAVE.equals(palavra)) {
            return irParaAmbiente(comando, true, mensagens);
        }
        if (Comando.IR.equals(palavra)) {
            return irParaAmbiente(comando, false, mensagens);
        }

        adicionarMensagem(mensagens, "Eu nao entendi o que voce disse...");
        return criarResultado(mensagens, false, "", "");
    }

    private ResultadoAcao irParaAmbiente(Comando comando, boolean usarChave, List<String> mensagens) {
        if (!comando.temArgumento()) {
            adicionarMensagem(mensagens, usarChave ? "Usar a chave para onde?" : "Ir pra onde?");
            return criarResultado(mensagens, false, "", "");
        }

        String direcao = comando.getArgumento();
        Ambiente ambienteAtual = jogador.getAmbienteAtual();
        Porta porta = ambienteAtual.consultarPortaNaDirecao(direcao);
        if (porta == null) {
            adicionarMensagem(mensagens, "Nao ha passagem!");
            return criarResultado(mensagens, false, "", "");
        }

        boolean abriu;
        if (usarChave) {
            abriu = jogador.tentarUsarChave();
            if (!abriu) {
                adicionarMensagem(mensagens, "Você não possui uma chave mestra utilizável.");
                return criarResultado(mensagens, false, "", "");
            }
            adicionarMensagem(mensagens, "Você usou a chave mestra. Durabilidade restante: "
                    + jogador.getChave().getDurabilidade() + ".");
        } else {
            abriu = porta.abreNormalmente();
            tentativasRestantes--;
        }
        sortearTodasAsPortas();

        if (abriu) {
            Ambiente proximoAmbiente = porta.outroLado(ambienteAtual);
            boolean aguardandoPrimeiraDica = jogador.getDicasEncontradas().isEmpty();
            for (String mensagem : jogador.moverPara(proximoAmbiente)) {
                adicionarMensagem(mensagens, mensagem);
            }
            if (aguardandoPrimeiraDica && !jogador.getDicasEncontradas().isEmpty()) {
                jogador.registrarDica(pistaRegional);
                adicionarMensagem(mensagens, pistaRegional);
            }
            mensagens.addAll(imprimirAmbienteAtual());
        } else {
            adicionarMensagem(mensagens, "A porta está emperrada. Não foi possível abrir. " + tentativasRestantes + " tentativas restantes.");
        }

        if (tentativasRestantes == 0) {
            estadoPartida = EstadoPartida.DERROTA;
            adicionarMensagem(mensagens, "Você não possui tentativas restantes. Game over.");
        }
        if (abriu) {
            return criarResultado(mensagens, true, ambienteAtual.getId(), porta.getId());
        }
        return criarResultado(mensagens, false, "", "");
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

    private boolean sair(Comando comando, List<String> mensagens) {
        if (comando.temArgumento()) {
            adicionarMensagem(mensagens, "Sair o que?");
            return false;
        }
        estadoPartida = EstadoPartida.ENCERRADA;
        return true;
    }

    private void cavar(Comando comando, List<String> mensagens) {
        if (comando.temArgumento()) {
            adicionarMensagem(mensagens, "Cavar o que?");
            return;
        }
        if (jogador.consumirCarga()) {
            estadoPartida = EstadoPartida.VITORIA;
            adicionarMensagem(mensagens, "Você encontrou o tesouro. Parabéns!");
        } else {
            estadoPartida = EstadoPartida.DERROTA;
            adicionarMensagem(mensagens, "Você cavou e não encontrou nada. Game Over.");
        }
    }

    private boolean partidaTerminou() {
        return estadoPartida == EstadoPartida.VITORIA || estadoPartida == EstadoPartida.DERROTA
                || estadoPartida == EstadoPartida.ENCERRADA;
    }

    private ResultadoAcao criarResultado(
        List<String> mensagens, boolean houveMovimento, String origemId, String portaId) {

        Ambiente ambienteAtual = jogador.getAmbienteAtual();
        ChaveMestra chave = jogador.getChave();
        boolean chaveEncontrada = chave != null;
        int durabilidadeChave = chaveEncontrada ? chave.getDurabilidade() : 0;

        return new ResultadoAcao(
                mensagens, ambienteAtual.listarSaidas(), jogador.getDicasEncontradas(), ambienteAtual.getId(),
                ambienteAtual.getNome(), estadoPartida, tentativasRestantes, chaveEncontrada, durabilidadeChave,
                houveMovimento, origemId, portaId);
    }
}
