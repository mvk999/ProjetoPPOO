package br.edu.ufla.ppoo.gui;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.edu.ufla.ppoo.cenario.CarregadorConfiguracao;
import br.edu.ufla.ppoo.cenario.ConfiguracaoJogo.OrientacaoPorta;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapaTest {
    private static final CenarioGrafico CENARIO = CenarioGrafico.carregarPadrao();
    @Test
    void demonstracaoPreservaDimensoesParedesLetreirosEReferencias() {
        Mapa mapa = CENARIO.mapa();

        assertEquals(20, mapa.getLargura());
        assertEquals(17, mapa.getAltura());
        assertEquals(121, mapa.getParedes().size());
        assertEquals(62, mapa.getLetreiros().size());
        assertEquals(9, CENARIO.referencias().size());
        assertEquals(new Posicao(4, 14), CENARIO.referencias().get("Sala de TV"));
        assertFalse(mapa.podePassar(7, 1));
        assertTrue(mapa.podePassar(7, 2));
        assertEquals("1", mapa.getLetreiros().get(new Posicao(7, 2)));
        assertEquals("Ç", mapa.getLetreiros().get(new Posicao(17, 14)));
        for (Posicao referencia : CENARIO.referencias().values()) {
            assertTrue(mapa.podePassar(referencia.getX(), referencia.getY()), referencia.toString());
        }
    }

    @Test
    void portasVisuaisMarcamAsOitoAberturasTransitaveis() {
        Mapa mapa = CENARIO.mapa();

        assertEquals(Map.<Posicao, OrientacaoPorta>of(
                new Posicao(7, 2), OrientacaoPorta.VERTICAL,
                new Posicao(12, 2), OrientacaoPorta.VERTICAL,
                new Posicao(7, 6), OrientacaoPorta.VERTICAL,
                new Posicao(12, 6), OrientacaoPorta.VERTICAL,
                new Posicao(7, 10), OrientacaoPorta.VERTICAL,
                new Posicao(12, 10), OrientacaoPorta.VERTICAL,
                new Posicao(4, 12), OrientacaoPorta.HORIZONTAL,
                new Posicao(16, 12), OrientacaoPorta.HORIZONTAL), mapa.getPortas());
        for (Posicao porta : mapa.getPortas().keySet()) {
            assertTrue(mapa.podePassar(porta.getX(), porta.getY()), porta.toString());
        }
    }

    @Test
    void plantaAlteradaReposicionaPortaELetraEUsaONovoVaoNosDoisSentidos(@TempDir Path diretorio)
            throws IOException {
        String planta;
        try (InputStream entrada = MapaTest.class.getResourceAsStream("/casa.txt")) {
            planta = new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
        }
        Path arquivo = Files.writeString(diretorio.resolve("casa.txt"), planta
                .replace("##.....######.....##", "#####.#######.....##")
                .replace("sala-jantar;sul;4;12;HORIZONTAL", "sala-jantar;sul;5;12;HORIZONTAL")
                .replace("#SALA.TV.#", "#NOVA.TV.#")
                .replace("sala-tv;Sala de TV;4;14", "sala-tv;Sala de TV;5;14"));
        CenarioGrafico cenario = new CenarioGrafico(new CarregadorConfiguracao().carregar(arquivo.toString()));
        Posicao porta = new Posicao(5, 12);
        Posicao salaTv = new Posicao(5, 14);
        Posicao salaJantar = new Posicao(4, 10);
        assertFalse(cenario.mapa().podePassar(4, 12));
        assertEquals(OrientacaoPorta.HORIZONTAL, cenario.mapa().getPortas().get(porta));
        assertEquals("N", cenario.mapa().getLetreiros().get(new Posicao(1, 14)));
        assertEquals(salaTv, cenario.localizarComodo("sala-tv"));
        List<Posicao> ida = cenario.encontrarPercurso("sala-tv", "porta-tv-jantar", "sala-jantar");
        assertEquals(salaTv, ida.getFirst());
        assertEquals(salaJantar, ida.getLast());
        assertTrue(ida.contains(porta));
        List<Posicao> volta = cenario.encontrarPercurso("sala-jantar", "porta-tv-jantar", "sala-tv");
        assertEquals(salaJantar, volta.getFirst());
        assertEquals(salaTv, volta.getLast());
        assertTrue(volta.contains(porta));
    }

    @Test
    void mapaPequenoIsolaGeometriaDeColecoesMutaveis() {
        Posicao parede = new Posicao(0, 0);
        Posicao letreiro = new Posicao(1, 1);
        Set<Posicao> paredes = new HashSet<Posicao>();
        Map<Posicao, String> letreiros = new HashMap<Posicao, String>();
        paredes.add(parede);
        letreiros.put(letreiro, "X");
        Mapa mapa = new Mapa(2, 2, paredes, letreiros);

        paredes.clear();
        letreiros.put(letreiro, "Y");
        assertFalse(mapa.podePassar(0, 0));
        assertTrue(mapa.podePassar(1, 1));
        assertEquals("X", mapa.getLetreiros().get(letreiro));
        assertFalse(mapa.podePassar(-1, 0));
        assertFalse(mapa.podePassar(2, 0));
        assertFalse(mapa.podePassar(0, -1));
        assertFalse(mapa.podePassar(0, 2));
        assertThrows(UnsupportedOperationException.class, new Executable() {
            @Override
            public void execute() {
                mapa.getParedes().remove(parede);
            }
        });
        assertThrows(UnsupportedOperationException.class, new Executable() {
            @Override
            public void execute() {
                mapa.getLetreiros().put(letreiro, "Z");
            }
        });
    }

    @ParameterizedTest
    @CsvSource({"0, 2", "2, -1"})
    void rejeitaDimensoesInvalidas(int largura, int altura) {
        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                new Mapa(largura, altura, Set.<Posicao>of(), Map.<Posicao, String>of());
            }
        });
    }

    @Test
    void rejeitaPosicoesDeParedeOuLetreiroForaDoLimite() {
        Posicao externa = new Posicao(2, 1);
        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                new Mapa(2, 2, Set.<Posicao>of(externa), Map.<Posicao, String>of());
            }
        });
        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                new Mapa(2, 2, Set.<Posicao>of(), Map.<Posicao, String>of(externa, "X"));
            }
        });
    }

    @Test
    void rejeitaLetreiroSobreParede() {
        Posicao posicao = new Posicao(1, 1);
        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                new Mapa(2, 2, Set.<Posicao>of(posicao), Map.<Posicao, String>of(posicao, "X"));
            }
        });
    }
}
