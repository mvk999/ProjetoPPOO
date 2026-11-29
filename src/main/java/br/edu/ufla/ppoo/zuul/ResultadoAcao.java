package br.edu.ufla.ppoo.zuul;

import java.util.List;
import java.util.Objects;

/**
 * Registra o estado do jogo e os efeitos observáveis após uma ação.
 *
 * @param mensagens mensagens a apresentar, na ordem em que ocorreram
 * @param saidas direções disponíveis no ambiente atual
 * @param dicasEncontradas dicas já descobertas pelo jogador
 * @param ambienteId identificador do ambiente atual
 * @param nomeAmbiente nome apresentado para o ambiente atual
 * @param estado estado atual da partida
 * @param tentativasRestantes quantidade de tentativas comuns restantes
 * @param chaveEncontrada indica se o jogador encontrou a chave
 * @param durabilidadeChave durabilidade atual da chave, ou zero se ainda não foi encontrada
 * @param houveMovimento indica se a ação moveu o jogador
 * @param origemId identificador da origem, vazio quando não houve movimento
 * @param portaId identificador da porta usada, vazio quando não houve movimento
 */
public record ResultadoAcao(
        List<String> mensagens,
        List<String> saidas,
        List<String> dicasEncontradas,
        String ambienteId,
        String nomeAmbiente,
        EstadoPartida estado,
        int tentativasRestantes,
        boolean chaveEncontrada,
        int durabilidadeChave,
        boolean houveMovimento,
        String origemId,
        String portaId) {

    public ResultadoAcao {
        mensagens = List.copyOf(Objects.requireNonNull(mensagens, "As mensagens são obrigatórias."));
        saidas = List.copyOf(Objects.requireNonNull(saidas, "As saídas são obrigatórias."));
        dicasEncontradas = List.copyOf(Objects.requireNonNull(dicasEncontradas, "As dicas são obrigatórias."));
        Objects.requireNonNull(ambienteId, "O identificador do ambiente é obrigatório.");
        Objects.requireNonNull(nomeAmbiente, "O nome do ambiente é obrigatório.");
        Objects.requireNonNull(estado, "O estado da partida é obrigatório.");
        Objects.requireNonNull(origemId, "O identificador da origem é obrigatório.");
        Objects.requireNonNull(portaId, "O identificador da porta é obrigatório.");

        if (ambienteId.isBlank() || nomeAmbiente.isBlank()) {
            throw new IllegalArgumentException("O ambiente deve ter identificador e nome.");
        }
        if (tentativasRestantes < 0) {
            throw new IllegalArgumentException("As tentativas restantes não podem ser negativas.");
        }
        if (durabilidadeChave < 0 || durabilidadeChave > 10) {
            throw new IllegalArgumentException("A durabilidade da chave deve estar entre 0 e 10.");
        }
        if (!chaveEncontrada && durabilidadeChave != 0) {
            throw new IllegalArgumentException("Sem chave encontrada, a durabilidade deve ser zero.");
        }
        if (houveMovimento && (origemId.isBlank() || portaId.isBlank())) {
            throw new IllegalArgumentException("Um movimento deve informar origem e porta.");
        }
        if (!houveMovimento && (!origemId.isEmpty() || !portaId.isEmpty())) {
            throw new IllegalArgumentException("Sem movimento, origem e porta devem estar vazias.");
        }
    }
}
