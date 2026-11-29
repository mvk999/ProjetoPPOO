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

    /**
     * Monta o mapa da janela a partir da planta e guarda as posições dos cômodos e das portas.
     *
     * @param casa configuração da casa com as coordenadas das portas
     * @throws IllegalArgumentException se alguma porta não tiver coordenadas na planta
     */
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

    /**
     * Monta o cenário gráfico com o arquivo de configuração padrão.
     *
     * @return cenário pronto para exibição
     * @throws UncheckedIOException se o arquivo padrão não puder ser lido ou for inválido
     */
    static CenarioGrafico carregarPadrao() {
        try {
            return new CenarioGrafico(new CarregadorConfiguracao().carregarPadrao());
        } catch (IOException erro) {
            throw new UncheckedIOException("Não foi possível carregar a casa de casa.txt.", erro);
        }
    }

    /** {@return mapa com as paredes, os letreiros e as portas} */
    Mapa mapa() {
        return mapa;
    }

    /** {@return posições dos cômodos por nome, na ordem da configuração} */
    Map<String, Posicao> referencias() {
        return comodosPorNome;
    }

    /**
     * Localiza o cômodo na planta pelo seu identificador.
     *
     * @param id identificador do cômodo
     * @return posição do cômodo, ou {@code null} se o identificador não existir
     */
    Posicao localizarComodo(String id) {
        return comodosPorId.get(id);
    }

    /**
     * Busca um caminho da origem até a porta e outro da porta até o destino.
     * Junta os trechos deixando a célula da porta apenas uma vez na junção.
     *
     * @param origemId identificador do cômodo de saída
     * @param portaId identificador da porta que o jogador atravessou
     * @param destinoId identificador do cômodo de chegada
     * @return posições da origem ao destino, ou lista vazia se faltar um ponto ou um trecho
     */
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
