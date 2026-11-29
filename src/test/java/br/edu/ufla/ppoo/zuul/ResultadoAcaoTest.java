package br.edu.ufla.ppoo.zuul;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResultadoAcaoTest {
    @Test
    void copiaAsListasEAsMantemImutaveis() {
        List<String> mensagens = new ArrayList<String>(List.<String>of("Você chegou."));
        List<String> saidas = new ArrayList<String>(List.<String>of("norte"));
        List<String> dicas = new ArrayList<String>(List.<String>of("O tesouro não está na Cozinha."));

        ResultadoAcao resultado = new ResultadoAcao(
                mensagens,
                saidas,
                dicas,
                "sala-jantar",
                "Sala de Jantar",
                EstadoPartida.EM_ANDAMENTO,
                9,
                true,
                0,
                true,
                "sala-tv",
                "porta-tv-jantar");

        mensagens.add("Mensagem posterior.");
        saidas.clear();
        dicas.clear();

        assertEquals(List.<String>of("Você chegou."), resultado.mensagens());
        assertEquals(List.<String>of("norte"), resultado.saidas());
        assertEquals(List.<String>of("O tesouro não está na Cozinha."), resultado.dicasEncontradas());
        assertTrue(resultado.chaveEncontrada());
        assertEquals(0, resultado.durabilidadeChave());
        assertTrue(resultado.houveMovimento());

        verificarListaImutavel(resultado.mensagens());
        verificarListaImutavel(resultado.saidas());
        verificarListaImutavel(resultado.dicasEncontradas());
    }

    private static void verificarListaImutavel(List<String> lista) {
        assertThrows(UnsupportedOperationException.class, new Executable() {
            @Override
            public void execute() {
                lista.add("alteração");
            }
        });
    }
}
