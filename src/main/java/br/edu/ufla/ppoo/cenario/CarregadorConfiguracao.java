package br.edu.ufla.ppoo.cenario;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;

import br.edu.ufla.ppoo.cenario.ConfiguracaoJogo.Comodo;
import br.edu.ufla.ppoo.cenario.ConfiguracaoJogo.LocalizacaoPorta;
import br.edu.ufla.ppoo.cenario.ConfiguracaoJogo.OrientacaoPorta;
import br.edu.ufla.ppoo.cenario.ConfiguracaoJogo.Passagem;

/**
 * Lê e valida a configuração textual da casa em UTF-8.
 */
public final class CarregadorConfiguracao {
    private static final String RECURSO = "/casa.txt";
    private static final List<String> SECOES = List.<String>of("[mapa]", "[ambientes]", "[portas]", "[inicio]");
    private static final int[][] VIZINHOS = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

    /**
     * Cria um carregador dos dados de configuração do jogo.
     */
    public CarregadorConfiguracao() {
    }

    /**
     * Carrega o cenário padrão a partir do classpath, com coordenadas para todas as portas.
     *
     * @return configuração validada da casa
     * @throws IOException se o recurso estiver ausente, ilegível ou inválido
     */
    public ConfiguracaoJogo carregarPadrao() throws IOException {
        InputStream entrada = CarregadorConfiguracao.class.getResourceAsStream(RECURSO);
        if (entrada == null) {
            throw new IOException("Recurso ausente no classpath: " + RECURSO);
        }
        try (BufferedReader leitor = new BufferedReader(new InputStreamReader(
                entrada, StandardCharsets.UTF_8.newDecoder()))) {
            ConfiguracaoJogo casa = carregar(leitor);
            for (Passagem passagem : casa.getPassagens()) {
                if (passagem.localizacao().isEmpty()) {
                    throw new IOException("Porta " + passagem.id() + " sem coordenadas na planta.");
                }
            }
            return casa;
        }
    }

    /**
     * Carrega um cenário a partir de um arquivo de texto.
     *
     * @param arquivo caminho do arquivo em UTF-8
     * @return configuração validada da casa
     * @throws IOException se o arquivo estiver ausente, ilegível ou inválido
     */
    public ConfiguracaoJogo carregar(String arquivo) throws IOException {
        try (BufferedReader leitor = Files.newBufferedReader(Path.of(arquivo), StandardCharsets.UTF_8)) {
            return carregar(leitor);
        }
    }

    /**
     * Lê as seções do arquivo, valida a planta e monta a configuração da casa.
     *
     * @param leitor origem das linhas do arquivo
     * @return configuração pronta para criar uma partida
     * @throws IOException se a leitura falhar ou os dados da casa forem inválidos
     */
    private static ConfiguracaoJogo carregar(BufferedReader leitor) throws IOException {
        Map<String, List<String>> secoes = lerSecoes(leitor);
        List<String> grade = secoes.get("[mapa]");
        int largura = grade.getFirst().length();
        for (String linha : grade) {
            if (linha.length() != largura) {
                throw new IOException("A grade da casa deve ter a mesma largura em todas as linhas.");
            }
        }
        Map<String, Comodo> comodosPorId = lerComodos(grade, secoes.get("[ambientes]"));
        List<Passagem> passagens = lerPassagens(secoes.get("[portas]"), comodosPorId.keySet());
        List<String> inicio = secoes.get("[inicio]");
        if (inicio.size() != 1 || !comodosPorId.containsKey(inicio.getFirst())) {
            throw new IOException("A seção [inicio] deve indicar um único ambiente existente.");
        }
        String comodoInicial = inicio.getFirst();
        List<Comodo> comodos = new ArrayList<Comodo>(comodosPorId.values());
        validarAlcanceDosComodos(comodos, passagens, comodoInicial);
        validarPortasNaGrade(grade, comodosPorId, passagens);
        return new ConfiguracaoJogo(grade, comodos, passagens, comodoInicial);
    }

    /**
     * Separa as linhas do arquivo por seção, ignorando linhas em branco.
     * Na seção do mapa, guarda cada linha como ela foi lida para preservar a grade.
     *
     * @param leitor origem das linhas do arquivo
     * @return linhas agrupadas pelo nome da seção
     * @throws IOException se a leitura falhar ou houver seções inválidas, repetidas ou faltando
     */
    private static Map<String, List<String>> lerSecoes(BufferedReader leitor) throws IOException {
        Map<String, List<String>> secoes = new HashMap<String, List<String>>();
        List<String> registros = null;
        String linha;
        int numeroLinha = 0;
        while ((linha = leitor.readLine()) != null) {
            numeroLinha++;
            if (linha.isBlank()) {
                continue;
            }
            String texto = linha.strip();
            if (SECOES.contains(texto)) {
                registros = new ArrayList<String>();
                if (secoes.putIfAbsent(texto, registros) != null) {
                    throw new IOException("Seção duplicada na linha " + numeroLinha + ": " + texto);
                }
            } else if (registros == null || (texto.startsWith("[") && texto.endsWith("]"))) {
                throw new IOException("Seção inválida na linha " + numeroLinha + ": " + texto);
            } else if (registros == secoes.get("[mapa]")) {
                registros.add(linha);
            } else {
                registros.add(texto);
            }
        }
        for (String secao : SECOES) {
            if (secoes.getOrDefault(secao, List.<String>of()).isEmpty()) {
                throw new IOException("Seção ausente ou vazia: " + secao);
            }
        }
        return secoes;
    }

    /**
     * Lê o identificador, o nome e a posição de cada cômodo na planta.
     *
     * @param grade linhas do mapa usadas para conferir as posições
     * @param registros linhas da seção de ambientes
     * @return cômodos por identificador, na ordem do arquivo
     * @throws IOException se algum registro for inválido ou houver menos de cinco cômodos
     */
    private static Map<String, Comodo> lerComodos(List<String> grade, List<String> registros) throws IOException {
        Map<String, Comodo> comodosPorId = new LinkedHashMap<String, Comodo>();
        Set<String> nomes = new HashSet<String>();
        for (String registro : registros) {
            String[] campos = separar(registro, "[ambientes]", 4);
            int coluna;
            int linha;
            try {
                coluna = Integer.parseInt(campos[2]);
                linha = Integer.parseInt(campos[3]);
            } catch (NumberFormatException erro) {
                throw new IOException("Coordenadas inválidas para " + campos[0] + ": " + registro, erro);
            }
            if (!temPiso(grade, coluna, linha)) {
                throw new IOException("Posição fora do piso para " + campos[0] + ": " + registro);
            }
            Comodo comodo = new Comodo(campos[0], campos[1], coluna, linha);
            if (comodosPorId.putIfAbsent(comodo.id(), comodo) != null) {
                throw new IOException("ID de ambiente duplicado: " + comodo.id());
            }
            if (!nomes.add(comodo.nome())) {
                throw new IOException("Nome de ambiente duplicado: " + comodo.nome());
            }
        }
        if (comodosPorId.size() < 5) {
            throw new IOException("São necessários pelo menos cinco ambientes para sortear o tesouro e os itens.");
        }
        return comodosPorId;
    }

    /**
     * Lê as portas e as direções usadas para atravessá-las a partir de cada lado.
     *
     * @param registros linhas da seção de portas
     * @param comodos identificadores dos cômodos cadastrados
     * @return portas na ordem em que aparecem no arquivo
     * @throws IOException se alguma porta for inválida ou repetir um identificador ou uma saída
     */
    private static List<Passagem> lerPassagens(List<String> registros, Set<String> comodos) throws IOException {
        List<Passagem> passagens = new ArrayList<Passagem>();
        Set<String> ids = new HashSet<String>();
        Set<List<String>> saidas = new HashSet<List<String>>();
        for (String registro : registros) {
            String[] campos = separar(registro, "[portas]", 5, 8);
            Passagem passagem = new Passagem(campos[0], campos[1], campos[2], campos[3], campos[4],
                    lerLocalizacaoPorta(campos));
            if (!ids.add(passagem.id())) {
                throw new IOException("ID de porta duplicado: " + passagem.id());
            }
            if (passagem.comodoA().equals(passagem.comodoB())) {
                throw new IOException("A porta deve ligar dois ambientes diferentes: " + passagem.id());
            }
            validarSaida(passagem.comodoA(), passagem.direcaoA(), passagem.id(), comodos, saidas);
            validarSaida(passagem.comodoB(), passagem.direcaoB(), passagem.id(), comodos, saidas);
            passagens.add(passagem);
        }
        return passagens;
    }

    /**
     * Lê as coordenadas e a orientação da porta quando esses campos estão no registro.
     *
     * @param campos campos do registro da porta na ordem do arquivo
     * @return localização da porta, ou vazio no formato de cinco campos
     * @throws IOException se as coordenadas não forem inteiras ou a orientação for inválida
     */
    private static Optional<LocalizacaoPorta> lerLocalizacaoPorta(String[] campos) throws IOException {
        if (campos.length == 5) {
            return Optional.<LocalizacaoPorta>empty();
        }
        try {
            int coluna = Integer.parseInt(campos[5]);
            int linha = Integer.parseInt(campos[6]);
            OrientacaoPorta orientacao = OrientacaoPorta.valueOf(campos[7]);
            return Optional.<LocalizacaoPorta>of(new LocalizacaoPorta(coluna, linha, orientacao));
        } catch (IllegalArgumentException erro) {
            throw new IOException("Localização inválida para a porta " + campos[0] + " em ("
                    + campos[5] + ", " + campos[6] + ") com orientação " + campos[7] + ".", erro);
        }
    }

    /**
     * Confere as portas com coordenadas na planta. Cada porta precisa estar em uma célula
     * livre e exclusiva, com piso dos dois lados. Os dois cômodos ligados devem conseguir
     * alcançar essa célula na grade.
     *
     * @param grade linhas do mapa
     * @param comodos cômodos por identificador
     * @param passagens portas declaradas no arquivo
     * @throws IOException se alguma porta ficar fora da planta, sobre uma parede, na
     *         mesma célula de outra porta ou sem acesso pelo piso conforme a orientação
     */
    private static void validarPortasNaGrade(List<String> grade, Map<String, Comodo> comodos,
                                            List<Passagem> passagens) throws IOException {
        int[][] regioes = identificarRegioes(grade);
        Set<List<Integer>> posicoes = new HashSet<List<Integer>>();
        for (Passagem passagem : passagens) {
            if (passagem.localizacao().isEmpty()) {
                continue;
            }
            LocalizacaoPorta localizacao = passagem.localizacao().get();
            int coluna = localizacao.coluna();
            int linha = localizacao.linha();
            String identificacao = "Porta " + passagem.id() + " em (" + coluna + ", " + linha + ")";
            if (!temPiso(grade, coluna, linha)) {
                throw new IOException(identificacao + " está sobre uma parede ou fora da planta.");
            }
            if (!posicoes.add(List.<Integer>of(coluna, linha))) {
                throw new IOException(identificacao + " ocupa a mesma posição de outra porta.");
            }

            int dx;
            int dy;
            if (localizacao.orientacao() == OrientacaoPorta.VERTICAL) {
                dx = 1;
                dy = 0;
            } else {
                dx = 0;
                dy = 1;
            }
            if (!temPiso(grade, coluna - dx, linha - dy) || !temPiso(grade, coluna + dx, linha + dy)) {
                throw new IOException(identificacao + " precisa de piso dos dois lados na orientação indicada.");
            }
            Comodo comodoA = comodos.get(passagem.comodoA());
            Comodo comodoB = comodos.get(passagem.comodoB());
            int regiaoPorta = regioes[linha][coluna];
            if (regioes[comodoA.linha()][comodoA.coluna()] != regiaoPorta
                    || regioes[comodoB.linha()][comodoB.coluna()] != regiaoPorta) {
                throw new IOException(identificacao + " não é acessível na planta a partir de "
                        + comodoA.nome() + " e " + comodoB.nome() + ".");
            }
        }
    }

    /**
     * Agrupa as células livres que podem ser alcançadas umas pelas outras.
     * A busca usa vizinhos de cima, de baixo e dos lados.
     *
     * @param grade linhas do mapa
     * @return matriz por linha e coluna com o número da região, ou zero nas paredes
     */
    private static int[][] identificarRegioes(List<String> grade) {
        int largura = grade.getFirst().length();
        int[][] regioes = new int[grade.size()][largura];
        Queue<Integer> pendentes = new ArrayDeque<Integer>();
        int regiao = 0;
        for (int linha = 0; linha < grade.size(); linha++) {
            for (int coluna = 0; coluna < largura; coluna++) {
                if (!temPiso(grade, coluna, linha) || regioes[linha][coluna] != 0) {
                    continue;
                }
                regioes[linha][coluna] = ++regiao;
                pendentes.add(linha * largura + coluna);
                while (!pendentes.isEmpty()) {
                    int celula = pendentes.remove();
                    for (int[] deslocamento : VIZINHOS) {
                        int x = celula % largura + deslocamento[0];
                        int y = celula / largura + deslocamento[1];
                        if (temPiso(grade, x, y) && regioes[y][x] == 0) {
                            regioes[y][x] = regiao;
                            pendentes.add(y * largura + x);
                        }
                    }
                }
            }
        }
        return regioes;
    }

    /**
     * Verifica se a célula fica dentro da planta e permite passagem.
     *
     * @param grade linhas do mapa
     * @param coluna posição horizontal a partir de zero
     * @param linha posição vertical a partir de zero
     * @return {@code true} para uma célula dentro da planta e sem parede
     */
    private static boolean temPiso(List<String> grade, int coluna, int linha) {
        return linha >= 0 && linha < grade.size() && coluna >= 0 && coluna < grade.getFirst().length()
                && grade.get(linha).charAt(coluna) != '#';
    }

    /**
     * Registra a direção de saída de uma porta se o ambiente existir e a direção
     * ainda estiver livre nesse ambiente.
     *
     * @param ambiente identificador do ambiente de origem
     * @param direcao direção usada no comando do jogador
     * @param porta identificador da porta usado nas mensagens de erro
     * @param comodos identificadores dos cômodos cadastrados
     * @param saidas pares de ambiente e direção já cadastrados
     * @throws IOException se o ambiente for desconhecido ou a direção já estiver cadastrada
     */
    private static void validarSaida(String ambiente, String direcao, String porta,
                                     Set<String> comodos, Set<List<String>> saidas) throws IOException {
        if (!comodos.contains(ambiente)) {
            throw new IOException("Ambiente desconhecido na porta " + porta + ": " + ambiente);
        }
        if (!saidas.add(List.<String>of(ambiente, direcao))) {
            throw new IOException("Direção duplicada no ambiente " + ambiente + ": " + direcao);
        }
    }

    /**
     * Percorre as ligações entre os cômodos a partir do início para ver se todos
     * podem ser alcançados pelas portas declaradas.
     *
     * @param comodos cômodos da casa
     * @param passagens portas que ligam os cômodos
     * @param inicio identificador do primeiro cômodo
     * @throws IOException se algum cômodo não puder ser alcançado
     */
    private static void validarAlcanceDosComodos(List<Comodo> comodos, List<Passagem> passagens,
                                                String inicio) throws IOException {
        Map<String, List<String>> vizinhosPorComodo = new HashMap<String, List<String>>();
        for (Comodo comodo : comodos) {
            vizinhosPorComodo.put(comodo.id(), new ArrayList<String>());
        }
        for (Passagem passagem : passagens) {
            vizinhosPorComodo.get(passagem.comodoA()).add(passagem.comodoB());
            vizinhosPorComodo.get(passagem.comodoB()).add(passagem.comodoA());
        }

        Set<String> alcancados = new HashSet<String>();
        Queue<String> pendentes = new ArrayDeque<String>();
        alcancados.add(inicio);
        pendentes.add(inicio);
        while (!pendentes.isEmpty()) {
            String atual = pendentes.remove();
            for (String vizinho : vizinhosPorComodo.get(atual)) {
                if (alcancados.add(vizinho)) {
                    pendentes.add(vizinho);
                }
            }
        }

        for (Comodo comodo : comodos) {
            if (!alcancados.contains(comodo.id())) {
                throw new IOException("Ambiente inalcançável a partir de " + inicio + ": " + comodo.id());
            }
        }
    }

    /**
     * Separa os campos pelos pontos e vírgulas e remove os espaços nas pontas.
     *
     * @param registro linha que contém os campos
     * @param secao nome da seção usado nas mensagens de erro
     * @param quantidades números de campos aceitos para o registro
     * @return campos preenchidos na ordem do arquivo
     * @throws IOException se a quantidade de campos for inválida ou algum campo ficar vazio
     */
    private static String[] separar(String registro, String secao, int... quantidades) throws IOException {
        String[] campos = registro.split(";", -1);
        boolean quantidadeValida = false;
        for (int quantidade : quantidades) {
            if (campos.length == quantidade) {
                quantidadeValida = true;
                break;
            }
        }
        if (!quantidadeValida) {
            throw new IOException("Quantidade de campos inválida em " + secao + ": " + registro);
        }
        for (int indice = 0; indice < campos.length; indice++) {
            campos[indice] = campos[indice].strip();
            if (campos[indice].isEmpty()) {
                throw new IOException("Campo vazio em " + secao + ": " + registro);
            }
        }
        return campos;
    }
}
