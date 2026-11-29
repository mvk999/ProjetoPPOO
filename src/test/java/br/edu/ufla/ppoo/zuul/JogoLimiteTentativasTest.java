package br.edu.ufla.ppoo.zuul;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JogoLimiteTentativasTest {
    private static final int TENTATIVAS_INICIAIS = 10;

    private final ByteArrayOutputStream mensagens = new ByteArrayOutputStream();
    private final Analisador analisador = new Analisador();

    @Test
    void iniciarDevolveAsMensagensEUmRetratoDoEstadoInicial() {
        SorteioPortas sorteio = new SorteioPortas(false);
        Jogo jogo = criarJogo(sorteio);

        ResultadoAcao resultado = jogo.iniciar();

        assertEquals(EstadoPartida.EM_ANDAMENTO, resultado.estado());
        assertEquals("sala-tv", resultado.ambienteId());
        assertEquals("Sala de TV", resultado.nomeAmbiente());
        assertEquals(TENTATIVAS_INICIAIS, resultado.tentativasRestantes());
        assertEquals(List.of("norte"), resultado.saidas());
        assertFalse(resultado.chaveEncontrada());
        assertEquals(0, resultado.durabilidadeChave());
        assertFalse(resultado.houveMovimento());
        assertEquals("", resultado.origemId());
        assertEquals("", resultado.portaId());
        assertTrue(resultado.mensagens().contains("Bem-vindo à casa mal-assombrada!"));
        assertTrue(resultado.mensagens().contains("Voce esta em Sala de TV"));
        assertEquals(8, sorteio.chamadas);
    }

    @Test
    void ultimaPortaEmperradaEncerraAPartidaEBloqueiaCavar() {
        Jogo jogo = iniciarJogo(new SorteioPortas(true));

        for (int tentativa = 1; tentativa < TENTATIVAS_INICIAIS; tentativa++) {
            assertFalse(processar(jogo, "ir norte"));
        }

        assertTrue(processar(jogo, "ir norte"));
        String mensagemDaDerrota = mensagens.toString(StandardCharsets.UTF_8);
        assertTrue(mensagemDaDerrota.contains("A porta está emperrada"));
        assertTrue(mensagemDaDerrota.contains("Game over."));

        assertTrue(processar(jogo, "cavar"));
        assertEquals(EstadoPartida.DERROTA, jogo.consultarEstado());
        assertTrue(jogo.temCargaDisponivel());
        assertEquals(mensagemDaDerrota, mensagens.toString(StandardCharsets.UTF_8));
    }

    @Test
    void ultimaPortaAbertaPermiteAChegadaEEncerraAPartida() {
        Jogo jogo = iniciarJogo(new SorteioPortas(false));

        for (int tentativa = 1; tentativa < TENTATIVAS_INICIAIS; tentativa++) {
            String comando;
            if (tentativa % 2 == 1) {
                comando = "ir norte";
            } else {
                comando = "ir sul";
            }
            assertFalse(processar(jogo, comando));
        }
        mensagens.reset();

        assertTrue(processar(jogo, "ir sul"));
        String mensagemDaDerrota = mensagens.toString(StandardCharsets.UTF_8);
        assertTrue(mensagemDaDerrota.contains("Voce esta em Sala de TV"));
        assertTrue(mensagemDaDerrota.contains("0 tentativas restantes"));
        assertTrue(mensagemDaDerrota.contains("Game over."));
        assertEquals(EstadoPartida.DERROTA, jogo.consultarEstado());
    }

    @Test
    void chaveAbrePortaEmperradaSemGastarAUltimaTentativa() {
        SorteioPortas sorteio = new SorteioPortas(false);
        Jogo jogo = iniciarJogo(sorteio);
        sorteio.emperrar = true;

        // A porta abre com o estado inicial. O sorteio seguinte emperra todas as portas.
        assertFalse(processar(jogo, "ir norte"));
        for (int tentativa = 2; tentativa < TENTATIVAS_INICIAIS; tentativa++) {
            assertFalse(processar(jogo, "ir sul"));
        }
        mensagens.reset();

        assertFalse(processar(jogo, "chave sul"));
        String mensagemDaChegada = mensagens.toString(StandardCharsets.UTF_8);
        assertTrue(mensagemDaChegada.contains("Durabilidade restante: 0."));
        assertTrue(mensagemDaChegada.contains("Voce esta em Sala de TV"));
        assertTrue(mensagemDaChegada.contains("1 tentativas restantes"));
        int sorteiosAposUsarChave = sorteio.chamadas;
        mensagens.reset();

        assertFalse(processar(jogo, "chave norte"));
        assertTrue(mensagens.toString(StandardCharsets.UTF_8).contains("Você não possui uma chave mestra utilizável."));
        assertEquals(sorteiosAposUsarChave, sorteio.chamadas);
        assertTrue(processar(jogo, "ir norte"));
    }

    @Test
    void cavarComCargaNoAmbienteCertoVenceComTentativasDisponiveis() {
        Jogo jogo = iniciarJogo(new SorteioPortas(true));

        assertTrue(processar(jogo, "cavar"));
        assertEquals(EstadoPartida.VITORIA, jogo.consultarEstado());
        assertFalse(jogo.temCargaDisponivel());
        assertTrue(mensagens.toString(StandardCharsets.UTF_8).contains("Você encontrou o tesouro."));
    }

    @Test
    void cavarNoAmbienteErradoEncerraComDerrota() {
        Jogo jogo = iniciarJogo(new SorteioPortas(false));

        assertFalse(processar(jogo, "ir norte"));
        assertFalse(processar(jogo, "cavar aqui"));
        assertTrue(jogo.temCargaDisponivel());
        assertTrue(processar(jogo, "cavar"));
        assertEquals(EstadoPartida.DERROTA, jogo.consultarEstado());
        assertFalse(jogo.temCargaDisponivel());
    }

    @Test
    void sorteiaAoIniciarEEvitaConsumoEmComandosInvalidosOuAposSair() {
        SorteioPortas sorteio = new SorteioPortas(false);
        Jogo jogo = criarJogo(sorteio);
        assertEquals(EstadoPartida.PREPARADA, jogo.consultarEstado());
        assertEquals(0, sorteio.chamadas);

        jogo.iniciar();
        assertEquals(EstadoPartida.EM_ANDAMENTO, jogo.consultarEstado());
        assertEquals(8, sorteio.chamadas);
        assertFalse(processar(jogo, "ir"));
        assertFalse(processar(jogo, "ir sul"));
        assertFalse(processar(jogo, "chave norte"));
        assertTrue(mensagens.toString(StandardCharsets.UTF_8).contains("Você não possui uma chave mestra utilizável."));
        assertFalse(processar(jogo, "sair agora"));
        assertEquals(8, sorteio.chamadas);

        assertFalse(processar(jogo, "ir norte"));
        assertEquals(16, sorteio.chamadas);
        assertTrue(mensagens.toString(StandardCharsets.UTF_8).contains("Atualmente voce possui 9 tentativas restantes."));
        assertTrue(processar(jogo, "sair"));
        jogo.iniciar();
        assertTrue(processar(jogo, "cavar"));
        assertEquals(EstadoPartida.ENCERRADA, jogo.consultarEstado());
        assertEquals(16, sorteio.chamadas);
        assertTrue(jogo.temCargaDisponivel());
    }

    private Jogo iniciarJogo(Random sorteio) {
        Jogo jogo = criarJogo(sorteio);
        jogo.iniciar();
        return jogo;
    }

    private Jogo criarJogo(Random sorteio) {
        ConfiguracaoGabarito gabarito = new ConfiguracaoGabarito("Sala de TV", "Quarto 1", "Quarto 2",
                "WC 1", "Cozinha", "Sala de Jantar", 1, TENTATIVAS_INICIAIS);
        PrintStream saida = new PrintStream(mensagens, true, StandardCharsets.UTF_8);
        return new Jogo(saida, sorteio, gabarito);
    }

    private boolean processar(Jogo jogo, String comando) {
        ResultadoAcao resultado = jogo.processarComando(analisador.interpretar(comando));
        return resultado.estado() == EstadoPartida.VITORIA
                || resultado.estado() == EstadoPartida.DERROTA
                || resultado.estado() == EstadoPartida.ENCERRADA;
    }

    private static final class SorteioPortas extends Random {
        private boolean emperrar;
        private int chamadas;

        SorteioPortas(boolean emperrar) {
            this.emperrar = emperrar;
        }

        @Override
        public int nextInt(int limite) {
            chamadas++;
            if (emperrar) {
                return 0;
            }
            return 1;
        }
    }
}
