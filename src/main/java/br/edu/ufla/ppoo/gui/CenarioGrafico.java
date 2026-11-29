package br.edu.ufla.ppoo.gui;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.edu.ufla.ppoo.cenario.CarregadorConfiguracao;
import br.edu.ufla.ppoo.cenario.ConfiguracaoJogo;
import br.edu.ufla.ppoo.cenario.ConfiguracaoJogo.Comodo;
import br.edu.ufla.ppoo.cenario.ConfiguracaoJogo.LocalizacaoPorta;
import br.edu.ufla.ppoo.cenario.ConfiguracaoJogo.OrientacaoPorta;
import br.edu.ufla.ppoo.cenario.ConfiguracaoJogo.Passagem;

/**
 * Converte a configuração da casa em geometria e posições usadas pela GUI.
 *
 * @author David J. Barnes and Michael Kolling and Luiz Merschmann
 */
final class CenarioGrafico {
    private final Mapa mapa;
    private final HeuristicaAEstrela busca;
    private final Map<String, Posicao> comodosPorId;
    private final Map<String, Posicao> comodosPorNome;
    private final Map<String, Posicao> portasPorId;

    CenarioGrafico(ConfiguracaoJogo casa) {
        List<String> grade = casa.getGrade();
        Set<Posicao> paredes = new HashSet<Posicao>();
        Map<Posicao, String> letreiros = new HashMap<Posicao, String>();
        for (int y = 0; y < grade.size(); y++) {
            String linha = grade.get(y);
            for (int x = 0; x < linha.length(); x++) {
                char celula = linha.charAt(x);
                if (celula == '#') {
                    paredes.add(new Posicao(x, y));
                } else if (celula != '.') {
                    letreiros.put(new Posicao(x, y), String.valueOf(celula));
                }
            }
        }

        Map<String, Posicao> porId = new HashMap<String, Posicao>();
        Map<String, Posicao> porNome = new LinkedHashMap<String, Posicao>();
        for (Comodo comodo : casa.getComodos()) {
            Posicao posicao = new Posicao(comodo.coluna(), comodo.linha());
            porId.put(comodo.id(), posicao);
            porNome.put(comodo.nome(), posicao);
        }
        comodosPorId = Map.<String, Posicao>copyOf(porId);
        comodosPorNome = Collections.<String, Posicao>unmodifiableMap(porNome);

        Map<String, Posicao> posicoesPortas = new HashMap<String, Posicao>();
        Map<Posicao, OrientacaoPorta> portas = new HashMap<Posicao, OrientacaoPorta>();
        for (Passagem passagem : casa.getPassagens()) {
            if (passagem.localizacao().isEmpty()) {
                throw new IllegalArgumentException("Porta " + passagem.id() + " sem coordenadas na planta.");
            }
            LocalizacaoPorta localizacao = passagem.localizacao().get();
            Posicao posicao = new Posicao(localizacao.coluna(), localizacao.linha());
            posicoesPortas.put(passagem.id(), posicao);
            portas.put(posicao, localizacao.orientacao());
        }
        portasPorId = Map.<String, Posicao>copyOf(posicoesPortas);
        mapa = new Mapa(grade.getFirst().length(), grade.size(), paredes, letreiros, portas);
        busca = new HeuristicaAEstrela(mapa);
    }

    static CenarioGrafico carregarPadrao() {
        try {
            return new CenarioGrafico(new CarregadorConfiguracao().carregarPadrao());
        } catch (IOException erro) {
            throw new UncheckedIOException("Não foi possível carregar a casa de casa.txt.", erro);
        }
    }

    Mapa mapa() {
        return mapa;
    }

    Map<String, Posicao> referencias() {
        return comodosPorNome;
    }

    Posicao localizarComodo(String id) {
        return comodosPorId.get(id);
    }

    List<Posicao> encontrarPercurso(String origemId, String portaId, String destinoId) {
        Posicao origem = localizarComodo(origemId);
        Posicao porta = portasPorId.get(portaId);
        Posicao destino = localizarComodo(destinoId);
        if (origem == null || porta == null || destino == null) {
            return List.<Posicao>of();
        }

        List<Posicao> atePorta = busca.encontrarCaminho(origem, porta);
        List<Posicao> depoisDaPorta = busca.encontrarCaminho(porta, destino);
        if (atePorta.isEmpty() || depoisDaPorta.isEmpty()) {
            return List.<Posicao>of();
        }
        List<Posicao> percurso = new ArrayList<Posicao>(atePorta);
        percurso.addAll(depoisDaPorta.subList(1, depoisDaPorta.size()));
        return percurso;
    }
}
