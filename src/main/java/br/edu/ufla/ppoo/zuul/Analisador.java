package br.edu.ufla.ppoo.zuul;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Interpreta uma linha de texto usando o vocabulário do jogo.
 *
 * @author Michael Kölling and David J. Barnes (traduzido por Julio Cesar Alves)
 * @version 2011.07.31 (2016.02.01)
 */
public final class Analisador {
    private static final Pattern SEPARADOR = Pattern.compile("\\p{javaWhitespace}+");
    private final Map<String, String> vocabulario;

    /**
     * Cria um analisador com todos os comandos, incluindo o reinício pela GUI.
     */
    public Analisador() {
        this(true);
    }

    /**
     * Prepara o vocabulário de acordo com os recursos do ponto de entrada.
     *
     * @param permiteReiniciar indica se o ponto de entrada aceita o comando de reinício
     */
    Analisador(boolean permiteReiniciar) {
        Map<String, String> comandos = new LinkedHashMap<String, String>();
        comandos.put(Comando.IR, Comando.IR);
        comandos.put(Comando.CHAVE, Comando.CHAVE);
        comandos.put(Comando.SAIR, Comando.SAIR);
        comandos.put(Comando.AJUDA, Comando.AJUDA);
        comandos.put(Comando.CAVAR, Comando.CAVAR);
        if (permiteReiniciar) {
            comandos.put(Comando.REINICIAR, Comando.REINICIAR);
        }
        vocabulario = Collections.<String, String>unmodifiableMap(comandos);
    }

    /**
     * Separa a primeira palavra do restante do texto. Ignora o espaço em branco
     * nas extremidades e entre a palavra e o argumento. Preserva o argumento
     * inteiro, incluindo o espaço em branco entre suas palavras. O vocabulário
     * distingue maiúsculas de minúsculas.
     *
     * @param texto linha de texto a interpretar
     * @return comando reconhecido ou marcado como desconhecido para texto vazio
     *         ou palavra fora do vocabulário
     * @throws NullPointerException se o texto for nulo
     */
    public Comando interpretar(String texto) {
        String linha = Objects.requireNonNull(texto, "O texto do comando é obrigatório.").strip();
        String[] partes = SEPARADOR.split(linha, 2);
        String palavra = vocabulario.get(partes[0]);
        String argumento;
        if (partes.length == 2) {
            argumento = partes[1];
        } else {
            argumento = null;
        }
        return new Comando(palavra, argumento);
    }

    /**
     * Lista as palavras de comando que o jogador pode digitar.
     *
     * @return palavras aceitas, separadas por espaço e na ordem de cadastro
     */
    public String consultarAjuda() {
        return String.join(" ", vocabulario.keySet());
    }
}
