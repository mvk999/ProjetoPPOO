package br.edu.ufla.ppoo.zuul;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Representa o jogador da casa mal-assombrada.
 */
public final class Jogador {
    private boolean cargaDisponivel;
    private Ambiente ambienteAtual;
    private ChaveMestra chave;
    private final List<String> dicasEncontradas = new ArrayList<String>();

    /**
     * Cria um jogador com uma única carga explosiva.
     *
     * @param ambienteInicial ambiente em que o jogador começa
     * @throws NullPointerException se o ambiente for nulo
     */
    public Jogador(Ambiente ambienteInicial) {
        ambienteAtual = Objects.requireNonNull(ambienteInicial, "O ambiente inicial é obrigatório.");
        cargaDisponivel = true;
        chave = null;
        coletarItens(ambienteAtual.retirarItens());
    }

    /** {@return ambiente ocupado pelo jogador} */
    public Ambiente getAmbienteAtual() {
        return ambienteAtual;
    }

    /**
     * Move o jogador para o ambiente informado.
     *
     * @param destino ambiente de destino
     * @return mensagens dos itens encontrados, em ordem de coleta
     * @throws NullPointerException se o destino for nulo
     */
    public List<String> moverPara(Ambiente destino) {
        ambienteAtual = Objects.requireNonNull(destino, "O ambiente de destino é obrigatório.");
        return coletarItens(ambienteAtual.retirarItens());
    }

    /** {@return {@code true} enquanto a carga ainda pode ser usada} */
    public boolean getCargaDisponivel() {
        return cargaDisponivel;
    }

    /**
     * Consome a única carga explosiva do jogador.
     *
     * @return {@code true} se o tesouro foi recuperado, ou {@code false} se
     *         o ambiente não tinha tesouro ou a carga já foi usada
     */
    public boolean consumirCarga() {
        if (!cargaDisponivel) {
            return false;
        }
        cargaDisponivel = false;
        return ambienteAtual.recuperarTesouro();
    }

    /**
     * Recebe a chave mestra encontrada pelo jogador.
     *
     * @param chave chave encontrada
     * @throws NullPointerException se a chave for nula
     */
    public void receberChave(ChaveMestra chave) {
        this.chave = Objects.requireNonNull(chave, "A chave mestra não pode ser nula.");
    }

    /** {@return chave coletada, inclusive se esgotada, ou {@code null} antes da coleta} */
    public ChaveMestra getChave() {
        return chave;
    }

    /**
     * Usa uma unidade de durabilidade da chave mestra.
     *
     * @throws IllegalStateException se o jogador não tiver uma chave utilizável
     */
    public void usarChave() {
        if (!tentarUsarChave()) {
            throw new IllegalStateException("O jogador não possui uma chave mestra utilizável.");
        }
    }

    /**
     * Tenta usar uma unidade de durabilidade da chave mestra.
     *
     * @return {@code true} se a chave foi usada, ou {@code false} se estiver ausente ou esgotada
     */
    boolean tentarUsarChave() {
        if (chave == null || !chave.funcionando()) {
            return false;
        }
        chave.usar();
        return true;
    }

    /**
     * Anota o texto de uma dica na ordem em que foi descoberta.
     *
     * @param texto conteúdo da dica
     * @throws NullPointerException se o texto for nulo
     * @throws IllegalArgumentException se o texto estiver em branco
     */
    public void registrarDica(String texto) {
        Objects.requireNonNull(texto, "A dica não pode ser vazia.");
        if (texto.isBlank()) {
            throw new IllegalArgumentException("A dica não pode estar vazia.");
        }
        dicasEncontradas.add(texto);
    }

    /** {@return cópia imutável das dicas na ordem em que foram encontradas} */
    public List<String> getDicasEncontradas() {
        return List.<String>copyOf(dicasEncontradas);
    }

    /**
     * Aplica ao jogador os itens encontrados em um ambiente.
     *
     * @param itens itens encontrados
     * @return mensagens da descoberta, em ordem de coleta
     * @throws NullPointerException se a lista ou algum item for nulo
     */
    public List<String> coletarItens(List<ItemEncontravel> itens) {
        List<ItemEncontravel> itensEncontrados = List.<ItemEncontravel>copyOf(itens);
        List<String> mensagens = new ArrayList<String>();
        for (ItemEncontravel item : itensEncontrados) {
            mensagens.add(item.coletar(this));
        }
        return List.<String>copyOf(mensagens);
    }
}
