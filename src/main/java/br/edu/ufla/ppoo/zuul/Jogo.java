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

    /**
     * Prepara uma partida com a casa indicada e um novo sorteio.
     *
     * @param saida fluxo que recebe as mensagens da partida
     * @param casa configuração da casa
     * @throws NullPointerException se a saída ou a configuração da casa for nula
     */
    Jogo(PrintStream saida, ConfiguracaoJogo casa) {
        this(saida, new Random(), casa, null);
    }

    /**
     * Prepara uma partida na casa padrão com um gabarito já definido.
     *
     * @param saida fluxo que recebe as mensagens da partida
     * @param sorteio gerador usado para sortear o estado das portas
     * @param gabarito locais e valores iniciais da partida
     * @throws NullPointerException se a saída, o gerador ou o gabarito for nulo
     * @throws UncheckedIOException se a casa padrão não puder ser carregada
     */
    Jogo(PrintStream saida, Random sorteio, ConfiguracaoGabarito gabarito) {
        this(saida, sorteio, carregarCasaPadrao(), Objects.requireNonNull(gabarito, "O gabarito é obrigatório."));
    }

    /**
     * Cria os ambientes e as portas, distribui os itens e posiciona o jogador.
     * Se nenhum gabarito for fornecido, sorteia um antes de colocar os itens.
     *
     * @param saida fluxo que recebe as mensagens da partida
     * @param sorteio gerador usado para sortear o estado das portas
     * @param casa configuração da casa
     * @param gabarito valores iniciais da partida, ou {@code null} para sortear
     * @throws NullPointerException se a saída, o gerador ou a configuração da casa for nulo
     */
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

    /**
     * Carrega a casa usada quando o jogador inicia com o cenário padrão.
     *
     * @return configuração da casa padrão
     * @throws UncheckedIOException se o arquivo padrão não puder ser lido ou for inválido
     */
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

    /**
     * Marca o local do tesouro e coloca a chave e as duas dicas
     * nos ambientes indicados pelo gabarito.
     *
     * @param ambientes ambientes da partida, identificados pelo nome
     * @throws IllegalStateException se o gabarito apontar para um ambiente inexistente
     */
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

    /**
     * Cria o texto que descarta um local do tesouro e guarda a dica no ambiente indicado.
     *
     * @param ambientes ambientes da partida, identificados pelo nome
     * @param nomeAmbiente nome do ambiente onde a dica será encontrada
     * @param ambienteNegado nome do ambiente descartado pela dica
     * @param ordemDaDica identificação da dica usada na mensagem de erro
     * @throws IllegalStateException se o local da dica não existir
     */
    private void colocarDica(Map<String, Ambiente> ambientes, String nomeAmbiente,
                            String ambienteNegado, String ordemDaDica) {
        Ambiente ambiente = ambientes.get(nomeAmbiente);
        if (ambiente == null) {
            throw new IllegalStateException("O gabarito indica um ambiente para a " + ordemDaDica + " dica inexistente.");
        }
        ambiente.adicionarItem(new Dica("O tesouro não está no(a) " + ambienteNegado + "."));
    }

    /**
     * Usa a coluna do cômodo para indicar se o tesouro está à esquerda, no centro
     * ou à direita. O centro ocupa duas colunas em uma planta de largura par
     * e uma coluna em uma planta de largura ímpar.
     *
     * @param casa configuração que guarda a planta e as posições dos cômodos
     * @param nomeAmbienteTesouro nome do cômodo do tesouro
     * @return texto da pista sobre a região da planta
     * @throws IllegalStateException se o cômodo do tesouro não existir
     */
    private static String criarPistaRegional(ConfiguracaoJogo casa, String nomeAmbienteTesouro) {
        int largura = casa.getGrade().getFirst().length();
        int inicioDoCentro = (largura - 1) / 2;
        int fimDoCentro = largura / 2;
        for (Comodo comodo : casa.getComodos()) {
            if (comodo.nome().equals(nomeAmbienteTesouro)) {
                int coluna = comodo.coluna();
                if (coluna >= inicioDoCentro && coluna <= fimDoCentro) {
                    return "Pista extra: o tesouro está na região central da planta.";
                }
                String lado;
                if (coluna < inicioDoCentro) {
                    lado = "esquerda";
                } else {
                    lado = "direita";
                }
                return "Pista extra: o tesouro está na metade " + lado + " da planta.";
            }
        }
        throw new IllegalStateException("O gabarito indica um ambiente de tesouro inexistente.");
    }

    /** {@return estado atual da partida} */
    EstadoPartida consultarEstado() {
        return estadoPartida;
    }

    /** {@return {@code true} se o jogador ainda puder usar sua carga explosiva} */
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

    /**
     * Mostra o nome do ambiente atual, as tentativas restantes e as saídas cadastradas.
     *
     * @return as mesmas mensagens em uma lista imutável
     */
    private List<String> imprimirAmbienteAtual() {
        List<String> mensagens = new ArrayList<String>();
        Ambiente ambienteAtual = jogador.getAmbienteAtual();
        adicionarMensagem(mensagens, "Voce esta em " + ambienteAtual.getDescricao());
        adicionarMensagem(mensagens, "Atualmente voce possui " + tentativasRestantes + " tentativas restantes.");
        adicionarMensagem(mensagens, "Saídas: " + ambienteAtual.descreverSaidas());
        return List.copyOf(mensagens);
    }

    /**
     * Guarda a mensagem no resultado em construção e a escreve no fluxo de saída.
     *
     * @param mensagens lista que recebe a mensagem
     * @param mensagem texto produzido pelo jogo
     */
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

    /**
     * Procura a porta na direção pedida e tenta abri-la. Uma tentativa comum
     * consome uma unidade do contador. Usar a chave consome um uso da chave.
     * Depois de tentar abrir a porta, sorteia novamente o estado das portas.
     * Se a passagem abrir, move o jogador e recolhe os itens do destino.
     *
     * @param comando ação com a direção informada pelo jogador
     * @param usarChave {@code true} para tentar abrir a porta com a chave mestra
     * @param mensagens lista que recebe os avisos da ação
     * @return estado da partida e informações sobre a tentativa e o deslocamento
     */
    private ResultadoAcao irParaAmbiente(Comando comando, boolean usarChave, List<String> mensagens) {
        if (!comando.temArgumento()) {
            if (usarChave) {
                adicionarMensagem(mensagens, "Usar a chave para onde?");
            } else {
                adicionarMensagem(mensagens, "Ir pra onde?");
            }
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

    /**
     * Cria uma porta e cadastra a mesma passagem como saída nos dois ambientes.
     *
     * @param ambienteA ambiente de um lado da porta
     * @param direcaoA direção para atravessar saindo do primeiro ambiente
     * @param ambienteB ambiente do outro lado da porta
     * @param direcaoB direção para atravessar saindo do segundo ambiente
     * @param idPorta identificador da porta na configuração
     */
    private void conectarAmbientes(Ambiente ambienteA, String direcaoA,
                                   Ambiente ambienteB, String direcaoB, String idPorta) {
        Porta porta = new Porta(idPorta, ambienteA, ambienteB);
        ambienteA.definirSaida(direcaoA, porta);
        ambienteB.definirSaida(direcaoB, porta);
        portas.add(porta);
    }

    /** Sorteia novamente, para cada porta da casa, se ela abre ou está emperrada. */
    private void sortearTodasAsPortas() {
        for (Porta porta : portas) {
            porta.sortearEstado(sorteio);
        }
    }

    /**
     * Encerra a partida quando o jogador digita o comando de saída sem argumento.
     *
     * @param comando ação solicitada pelo jogador
     * @param mensagens lista que recebe o aviso se houver argumento
     * @return {@code true} se a partida foi encerrada
     */
    private boolean sair(Comando comando, List<String> mensagens) {
        if (comando.temArgumento()) {
            adicionarMensagem(mensagens, "Sair o que?");
            return false;
        }
        estadoPartida = EstadoPartida.ENCERRADA;
        return true;
    }

    /**
     * Usa a carga no ambiente atual quando o comando vem sem argumento.
     * O jogador vence se encontrar o tesouro e perde se o local estiver errado.
     *
     * @param comando ação solicitada pelo jogador
     * @param mensagens lista que recebe o aviso ou o resultado da busca
     */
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

    /** {@return {@code true} após vitória, derrota ou encerramento pelo jogador} */
    private boolean partidaTerminou() {
        return estadoPartida == EstadoPartida.VITORIA || estadoPartida == EstadoPartida.DERROTA
                || estadoPartida == EstadoPartida.ENCERRADA;
    }

    /**
     * Reúne as mensagens da ação e os dados atuais da partida para apresentação.
     *
     * @param mensagens mensagens geradas pela ação
     * @param houveMovimento indica se o jogador mudou de ambiente
     * @param origemId identificador do ambiente anterior, vazio se não houve movimento
     * @param portaId identificador da porta usada, vazio se não houve movimento
     * @return resultado para quem apresenta a partida
     */
    private ResultadoAcao criarResultado(
        List<String> mensagens, boolean houveMovimento, String origemId, String portaId) {

        Ambiente ambienteAtual = jogador.getAmbienteAtual();
        ChaveMestra chave = jogador.getChave();
        boolean chaveEncontrada = chave != null;
        int durabilidadeChave;
        if (chaveEncontrada) {
            durabilidadeChave = chave.getDurabilidade();
        } else {
            durabilidadeChave = 0;
        }

        return new ResultadoAcao(
                mensagens, ambienteAtual.listarSaidas(), jogador.getDicasEncontradas(), ambienteAtual.getId(),
                ambienteAtual.getNome(), estadoPartida, tentativasRestantes, chaveEncontrada, durabilidadeChave,
                houveMovimento, origemId, portaId);
    }
}
