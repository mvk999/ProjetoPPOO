package br.edu.ufla.ppoo.zuul;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ItemEncontravelTest {
    @Test
    void coletaPolimorficaAplicaOsEfeitosEDevolveAsMensagens() {
        Jogador jogador = new Jogador(new Ambiente("Sala de TV"));
        ItemEncontravel dica = new Dica("O tesouro não está no(a) Quarto 1.");
        ItemEncontravel chave = new ChaveMestra(3);

        assertEquals("Voce encontrou uma dica: " + dica.getDescricao(), dica.coletar(jogador));
        assertEquals("Voce encontrou uma chave mestra com durabilidade 3.", chave.coletar(jogador));
        assertEquals(List.<String>of(dica.getDescricao()), jogador.getDicasEncontradas());
        assertSame(chave, jogador.getChave());
    }
}
