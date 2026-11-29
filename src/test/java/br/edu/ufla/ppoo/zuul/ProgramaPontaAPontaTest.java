package br.edu.ufla.ppoo.zuul;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.edu.ufla.ppoo.cenario.CarregadorConfiguracao;
import br.edu.ufla.ppoo.cenario.ConfiguracaoJogo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgramaPontaAPontaTest {
    private static final int PORTAS_DA_CASA = 8;

    @TempDir
    Path diretorio;

    private final SaidaMonitorada mensagens = new SaidaMonitorada();
    private final SaidaMonitorada diagnosticos = new SaidaMonitorada();
    private final PrintStream saida = new PrintStream(mensagens, false, StandardCharsets.UTF_8);
    private final PrintStream erros = new PrintStream(diagnosticos, false, StandardCharsets.UTF_8);

    @Test
    void coletaUsaAChaveCavaEVencePeloTerminalComOGabaritoCorrespondente() throws IOException {
        ConfiguracaoGabarito gabarito = new ConfiguracaoGabarito("Sala de TV", "Sala de Jantar", "Quarto 2",
                "Área de Serviço", "Cozinha", "Sala de Jantar", 2, 10);
        Random sorteio = new Random() {
            private int chamadas;

            @Override
            public int nextInt(int limite) {
                // Emperra somente no sorteio entre a primeira ida e o uso da chave.
                if (chamadas++ / PORTAS_DA_CASA == 1) {
                    return 0;
                }
                return 1;
            }
        };
        Jogo jogo = new Jogo(saida, sorteio, gabarito);
        Path arquivo = diretorio.resolve("gabarito.txt");
        try (BufferedReader entrada = new BufferedReader(new StringReader(
                "ajuda\nir norte\nchave sul\nir norte\nchave sul\ncavar\nsair\n"))) {
            assertFalse(Files.exists(arquivo));
            Programa.executarPartida(entrada, saida, erros, arquivo, jogo);
            assertEquals("sair", entrada.readLine());
        }

        String texto = mensagens.texto();
        assertEquals(EstadoPartida.VITORIA, jogo.consultarEstado());
        assertTrue(texto.contains("ir chave sair ajuda cavar"));
        assertEquals(1, contarLinhasCom(texto, "Voce encontrou uma dica:"));
        assertEquals(1, contarLinhasCom(texto, "Voce encontrou uma chave mestra"));
        assertTrue(texto.contains("com durabilidade 2."));
        assertTrue(texto.contains("Durabilidade restante: 1."));
        assertTrue(texto.contains("Durabilidade restante: 0."));
        assertTrue(texto.contains("Atualmente voce possui 8 tentativas restantes."));
        assertTrue(texto.contains("Você encontrou o tesouro."));
        assertEquals(List.<String>of(
                "tesouro=" + gabarito.getAmbienteTesouro(),
                "dica1=" + gabarito.getAmbienteDica1(),
                "dica2=" + gabarito.getAmbienteDica2(),
                "ambienteNegadoDica1=" + gabarito.getAmbienteNegadoDica1(),
                "ambienteNegadoDica2=" + gabarito.getAmbienteNegadoDica2(),
                "chaveMestra=" + gabarito.getAmbienteChaveMestra(),
                "durabilidadeChaveMestra=" + gabarito.getDurabilidadeChaveMestra(),
                "tentativasIniciais=" + gabarito.getTentativasIniciais()),
                Files.readAllLines(arquivo, StandardCharsets.UTF_8));
        assertEquals("", diagnosticos.texto());
    }

    @Test
    void encerraNoUltimoMovimentoAbertoSemLerOCavarSeguinte() throws IOException {
        verificarDerrotaPorTentativas(false, "ir norte\nir sul\n".repeat(5),
                "Voce esta em Sala de TV\nAtualmente voce possui 0 tentativas restantes.");
    }

    @Test
    void encerraNaUltimaPortaEmperradaSemLerOCavarSeguinte() throws IOException {
        verificarDerrotaPorTentativas(true, "ir norte\n".repeat(10),
                "A porta está emperrada. Não foi possível abrir. 0 tentativas restantes.");
    }

    @Test
    void falhaDeEscritaMantemEntradaESaidasAbertasEInformaACausa() throws IOException {
        try (BufferedReader entrada = new BufferedReader(new StringReader("ajuda\n"))) {
            Programa.executar(entrada, saida, erros, diretorio);

            assertEquals("ajuda", entrada.readLine());
            assertEquals("", mensagens.texto());
            assertTrue(diagnosticos.texto().strip().startsWith(
                    "Não foi possível gravar o gabarito em " + diretorio + ": "));
            assertTrue(diagnosticos.foiDescarregado());
            assertFalse(mensagens.foiFechado());
            assertFalse(diagnosticos.foiFechado());
        }
    }

    @Test
    void casaAusenteImpedeGravacaoELeituraDeComandos() throws IOException {
        verificarFalhaDeCenario(diretorio.resolve("ausente.txt"), "ausente.txt");
    }

    @Test
    void casaInvalidaRecebeDiagnosticoAntesDaSessao() throws IOException {
        String padrao = lerCasaPadrao();
        Path casa = diretorio.resolve("casa.txt");
        Files.writeString(casa, padrao.replace("#......#....#......#", "#..#"), StandardCharsets.UTF_8);
        verificarFalhaDeCenario(casa, "mesma largura");
        diagnosticos.reset();

        Files.writeString(casa, padrao.replace("lavabo;WC 1", "quarto-1;WC 1"), StandardCharsets.UTF_8);
        verificarFalhaDeCenario(casa, "ID de ambiente duplicado");
        diagnosticos.reset();

        Files.writeString(casa, padrao.replace("porta-tv-jantar;sala-tv;", "porta-tv-jantar;desconhecido;"),
                StandardCharsets.UTF_8);
        verificarFalhaDeCenario(casa, "Ambiente desconhecido");
    }

    @Test
    void casaComGrupoDeComodosInalcancaveisImpedeInicioDaPartida() throws IOException {
        String planta = lerCasaPadrao()
                .replace("porta-jantar-corredor;corredor;sudoeste;sala-jantar;leste;7;10;VERTICAL\n", "");
        Path casa = diretorio.resolve("casa.txt");
        Files.writeString(casa, planta, StandardCharsets.UTF_8);

        verificarFalhaDeCenario(casa, "inalcançável");
    }

    @Test
    void portaTvJantarComVaoFechadoImpedeInicioDaPartida() throws IOException {
        String planta = lerCasaPadrao().replace("##.....######.....##", "#############.....##");
        Path casa = diretorio.resolve("casa.txt");
        Files.writeString(casa, planta, StandardCharsets.UTF_8);
        verificarFalhaDeCenario(casa, "porta-tv-jantar em (4, 12) está sobre uma parede");
    }

    @Test
    void terminalMontaInicioESaidasAPartirDoArquivoFornecido() throws IOException {
        String planta = lerCasaPadrao()
                .replaceAll(";[0-9]+;[0-9]+;(HORIZONTAL|VERTICAL)", "")
                .replace("porta-tv-jantar;sala-tv;norte;sala-jantar;sul",
                        "porta-tv-jantar;sala-tv;norte;sala-jantar;retorno")
                .replace("sala-tv;Sala de TV;", "sala-tv;Sala de Televisão;")
                .replace("[inicio]\nsala-tv", "[inicio]\nsala-jantar");
        Path casa = diretorio.resolve("casa.txt");
        Files.writeString(casa, planta, StandardCharsets.UTF_8);
        Path gabarito = diretorio.resolve("gabarito.txt");
        try (BufferedReader entrada = new BufferedReader(new StringReader("sair\ncavar\n"))) {
            Programa.executar(entrada, saida, erros, gabarito, casa);
            assertEquals("cavar", entrada.readLine());
        }
        assertTrue(mensagens.texto().contains("Voce esta em Sala de Jantar"));
        assertTrue(mensagens.texto().lines().toList()
                .contains("Saídas: retorno -> Sala de Televisão, leste -> Corredor"));
        assertEquals(8, Files.readAllLines(gabarito, StandardCharsets.UTF_8).size());
        assertEquals("", diagnosticos.texto());
    }

    @Test
    void carregadorExpoeGradeECoordenadasDaSalaDeTvParaIntegracao() throws IOException {
        ConfiguracaoJogo casa = new CarregadorConfiguracao().carregarPadrao();
        List<String> idsDosComodos = new ArrayList<String>();
        for (ConfiguracaoJogo.Comodo comodo : casa.getComodos()) {
            idsDosComodos.add(comodo.id());
        }

        assertEquals(17, casa.getGrade().size());
        assertEquals(20, casa.getGrade().getFirst().length());
        assertEquals(List.<String>of("quarto-1", "quarto-2", "lavabo", "banheiro", "sala-jantar",
                "cozinha", "sala-tv", "area-servico", "corredor"), idsDosComodos);
        assertEquals(8, casa.getPassagens().size());
        assertEquals("sala-tv", casa.getInicio());
        assertTrue(casa.getComodos().contains(new ConfiguracaoJogo.Comodo("sala-tv", "Sala de TV", 4, 14)));
        assertTrue(casa.getGrade().get(14).contains("SERVIÇO"));
    }

    private void verificarDerrotaPorTentativas(boolean emperrada, String comandos, String mensagemFinal)
            throws IOException {
        ConfiguracaoGabarito gabarito = new ConfiguracaoGabarito("Sala de TV", "Quarto 1", "Quarto 2",
                "WC 1", "Cozinha", "Sala de Jantar", 1, 10);
        Random sorteio = new Random() {
            @Override
            public int nextInt(int limite) {
                if (emperrada) {
                    return 0;
                }
                return 1;
            }
        };
        Jogo jogo = new Jogo(saida, sorteio, gabarito);
        try (BufferedReader entrada = new BufferedReader(new StringReader(comandos + "cavar\n"))) {
            Programa.executarPartida(entrada, saida, erros, diretorio.resolve("gabarito.txt"), jogo);
            assertEquals("cavar", entrada.readLine());
        }
        String texto = mensagens.texto().replace("\r\n", "\n");
        assertEquals(EstadoPartida.DERROTA, jogo.consultarEstado());
        assertTrue(jogo.temCargaDisponivel());
        int posicaoDaUltimaTentativa = texto.indexOf(mensagemFinal);
        assertTrue(posicaoDaUltimaTentativa >= 0);
        assertTrue(texto.indexOf("Game over.") > posicaoDaUltimaTentativa);
        assertEquals("", diagnosticos.texto());
    }

    private void verificarFalhaDeCenario(Path casa, String causa) throws IOException {
        Path gabarito = diretorio.resolve("gabarito.txt");
        try (BufferedReader entrada = new BufferedReader(new StringReader("ajuda\n"))) {
            Programa.executar(entrada, saida, erros, gabarito, casa);
            assertEquals("ajuda", entrada.readLine());
        }
        assertFalse(Files.exists(gabarito));
        assertTrue(diagnosticos.texto().contains("Não foi possível carregar o cenário de " + casa + ": "));
        assertTrue(diagnosticos.texto().contains(causa));
        assertEquals("", mensagens.texto());
    }

    private static String lerCasaPadrao() throws IOException {
        try (InputStream arquivo = Programa.class.getResourceAsStream("/casa.txt")) {
            return new String(arquivo.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
    }

    private static int contarLinhasCom(String texto, String trecho) {
        int total = 0;
        for (String linha : texto.lines().toList()) {
            if (linha.contains(trecho)) {
                total++;
            }
        }
        return total;
    }

    private static final class SaidaMonitorada extends ByteArrayOutputStream {
        private boolean fechado;
        private boolean descarregado;

        @Override
        public void close() {
            fechado = true;
        }

        @Override
        public void flush() {
            descarregado = true;
        }

        boolean foiFechado() {
            return fechado;
        }

        boolean foiDescarregado() {
            return descarregado;
        }

        String texto() {
            return toString(StandardCharsets.UTF_8);
        }
    }
}
