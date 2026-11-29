package br.edu.ufla.ppoo.zuul;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Grava os valores iniciais de uma partida em UTF-8.
 */
public class EscritorGabarito {

    /**
     * Cria um gravador de gabaritos.
     */
    public EscritorGabarito() {
    }

    /**
     * Grava as configurações do jogo em um arquivo de texto.
     *
     * @param nomeArquivo nome do arquivo
     * @param configuracao configurações que serão armazenadas
     * @throws IOException caso ocorra um erro durante a gravação
     */
    public void gravar(String nomeArquivo, ConfiguracaoGabarito configuracao) throws IOException {
        gravar(Path.of(nomeArquivo), configuracao);
    }

    void gravar(Path arquivo, ConfiguracaoGabarito configuracao) throws IOException {
        try (BufferedWriter escritor = Files.newBufferedWriter(arquivo, StandardCharsets.UTF_8)) {

            escritor.write("tesouro=" + configuracao.getAmbienteTesouro() + "\n");

            escritor.write("dica1=" + configuracao.getAmbienteDica1() + "\n");

            escritor.write("dica2=" + configuracao.getAmbienteDica2() + "\n");

            escritor.write("ambienteNegadoDica1=" + configuracao.getAmbienteNegadoDica1() + "\n");

            escritor.write("ambienteNegadoDica2=" + configuracao.getAmbienteNegadoDica2() + "\n");

            escritor.write("chaveMestra=" + configuracao.getAmbienteChaveMestra() + "\n");

            escritor.write("durabilidadeChaveMestra=" + configuracao.getDurabilidadeChaveMestra() + "\n");

            escritor.write("tentativasIniciais=" + configuracao.getTentativasIniciais() + "\n");
        }
    }
}
