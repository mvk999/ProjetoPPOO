package br.edu.ufla.ppoo.gui;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * Exibe a visão do mapa em uma janela da demonstração.
 *
 * @author David J. Barnes and Michael Kolling and Luiz Merschmann
 */
public final class JanelaSimulacao extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final String CHAVE_NAO_ENCONTRADA = "--";

    /** Controlador que recebe os comandos digitados. */
    private ControladorGUI controlador;

    /** Painel que apresenta o mapa e a posição do personagem. */
    private final VisaoMapa visaoMapa;

    /* Rótulos da GUI */
    /** Rótulo que identifica o contador de tentativas. */
    private JLabel rotuloNumTentativasRestantes;
    /** Valor mostrado para as tentativas restantes. */
    private JLabel numTentativasRestantes;
    /** Rótulo que identifica o contador de usos da chave mestra. */
    private JLabel rotuloDurabilidadeChaveMestra;
    /** Valor mostrado para a durabilidade da chave mestra. */
    private JLabel durabilidadeChaveMestra;
    /** Painel que reúne as dicas encontradas. */
    private JTextArea areaDicas;
    /** Histórico das mensagens da partida. */
    private JTextArea areaMensagens;
    /** Campo em que o jogador digita o próximo comando. */
    private JTextField campoComando;
    /** Botão que permite iniciar outro jogo após o fim da partida. */
    private JButton botaoNovaPartida;

    /**
     * Configura a janela na thread de eventos do Swing.
     *
     * @param mapa geometria a ser desenhada
     */
    public JanelaSimulacao(Mapa mapa) {
        super("World of Zuul");

        setLayout(new BorderLayout(5, 5));

        /* =========================================================
        * Painel da Esquerda */
        JPanel painelEsq = new JPanel();
        painelEsq.setLayout(new BoxLayout(painelEsq, BoxLayout.Y_AXIS));
        

        rotuloNumTentativasRestantes = new JLabel("Nº de Tentativas Restantes:");
        numTentativasRestantes = new JLabel("");

        rotuloDurabilidadeChaveMestra = new JLabel("Durabilidade da Chave Mestra:");
        durabilidadeChaveMestra = new JLabel(CHAVE_NAO_ENCONTRADA);

        rotuloNumTentativasRestantes.setFont(new Font("Arial", Font.PLAIN, 16));
        numTentativasRestantes.setFont(new Font("Arial", Font.PLAIN, 16));
        rotuloDurabilidadeChaveMestra.setFont(new Font("Arial", Font.PLAIN, 16));
        durabilidadeChaveMestra.setFont(new Font("Arial", Font.PLAIN, 16));

        painelEsq.add(rotuloNumTentativasRestantes);
        painelEsq.add(numTentativasRestantes);
        painelEsq.add(javax.swing.Box.createVerticalStrut(20)); 
        painelEsq.add(rotuloDurabilidadeChaveMestra);
        painelEsq.add(durabilidadeChaveMestra);

        add(painelEsq, BorderLayout.WEST);

        /* =========================================================
        * Painel Central */
        visaoMapa = new VisaoMapa(mapa);
        add(visaoMapa, BorderLayout.CENTER);

        /* =========================================================
        * Painel da Direita */
        JPanel painelDir = new JPanel(new BorderLayout(5, 5));

        painelDir.setBorder(BorderFactory.createTitledBorder("Dicas Encontradas"));

        painelDir.setPreferredSize(new Dimension(220, 0));

        areaDicas = new JTextArea();
        areaDicas.setEditable(false);
        areaDicas.setLineWrap(true);
        areaDicas.setWrapStyleWord(true);
        areaDicas.setFont(new Font("Arial", Font.PLAIN, 16));

        painelDir.add(new JScrollPane(areaDicas), BorderLayout.CENTER);

        add(painelDir, BorderLayout.EAST);

        /* =========================================================
        * Painel Inferior */
        JPanel painelInf = new JPanel(new BorderLayout(5, 5));

        painelInf.setBorder(BorderFactory.createEmptyBorder(5, 10, 10, 10));
        painelInf.setPreferredSize(new Dimension(0, 160));

        areaMensagens = new JTextArea();
        areaMensagens.setEditable(false);
        areaMensagens.setLineWrap(true);
        areaMensagens.setWrapStyleWord(true);
        areaMensagens.setFont(new Font("Arial", Font.PLAIN, 14));

        JScrollPane rolagemMensagens = new JScrollPane(areaMensagens);

        painelInf.add(rolagemMensagens, BorderLayout.CENTER);

        JPanel painelComando = new JPanel(new BorderLayout(5, 5));

        JLabel indicadorComando = new JLabel(">");

        campoComando = new JTextField();
        botaoNovaPartida = new JButton("Nova partida");
        botaoNovaPartida.setEnabled(false);
        botaoNovaPartida.addActionListener(new ActionListener() {
            /**
             * Solicita uma nova partida ao controlador.
             *
             * @param evento clique no botão de nova partida
             */
            @Override
            public void actionPerformed(ActionEvent evento) {
                controlador.reiniciarPartida();
            }
        });

        campoComando.addActionListener(new ActionListener() {
            /**
             * Envia o texto digitado ao controlador e limpa o campo de comando.
             *
             * @param evento envio do comando pelo campo de texto
             */
            @Override
            public void actionPerformed(ActionEvent evento) {
                String comando = campoComando.getText();
                controlador.processarComando(comando);
                campoComando.setText("");
            }
        });

        painelComando.add(indicadorComando, BorderLayout.WEST);
        painelComando.add(campoComando, BorderLayout.CENTER);
        painelComando.add(botaoNovaPartida, BorderLayout.EAST);

        painelInf.add(painelComando, BorderLayout.SOUTH);

        add(painelInf, BorderLayout.SOUTH);


        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        pack();
        setLocationRelativeTo(null);
    }

    /**
     * Solicita a exibição de um quadro do percurso na thread de eventos.
     *
     * @param posicao posição visual do personagem
     * @throws NullPointerException se a posição for nula
     */
    void exibirPosicao(Posicao posicao) {
        visaoMapa.atualizarPosicao(posicao);
    }

    /**
     * Define quem deve receber os comandos enviados pela janela.
     *
     * @param controlador controlador da partida
     */
    public void setControlador(ControladorGUI controlador) {
        this.controlador = controlador;
    }

    /**
     * Ativa ou bloqueia o campo de comandos. Quando o campo é ativado,
     * solicita que o teclado volte para ele.
     *
     * @param habilitado {@code true} para permitir a entrada de comandos
     */
    public void definirComandosHabilitados(boolean habilitado) {
        campoComando.setEnabled(habilitado);
        if (habilitado) {
            SwingUtilities.invokeLater(new Runnable() {
                /** Devolve o foco ao campo para o jogador poder digitar novamente. */
                @Override
                public void run() {
                    campoComando.requestFocusInWindow();
                }
            });
        }
    }

    /**
     * Ativa ou bloqueia o botão de nova partida.
     *
     * @param habilitada {@code true} para permitir o clique
     */
    public void definirNovaPartidaHabilitada(boolean habilitada) {
        botaoNovaPartida.setEnabled(habilitada);
    }

    /**
     * Mostra o estado da partida no histórico de mensagens.
     *
     * @param estado texto que identifica o estado da partida
     */
    public void exibirEstado(String estado) {
        adicionarMensagem("Estado da partida: " + estado);
    }

    /**
     * Acrescenta uma mensagem ao histórico e rola até o texto mais recente.
     *
     * @param mensagem texto que será mostrado ao jogador
     */
    public void adicionarMensagem(String mensagem) {
        areaMensagens.append(mensagem);

        if (!mensagem.endsWith("\n")) {
            areaMensagens.append("\n");
        }
        // Move o cursor de texto para o fim para que o Swing role até a mensagem mais recente.
        areaMensagens.setCaretPosition(areaMensagens.getDocument().getLength());
    }

    /** Limpa o histórico para mostrar as mensagens da nova partida. */
    public void limparMensagens() {
        areaMensagens.setText("");
    }

    /**
     * Mostra o número atualizado de tentativas no painel.
     *
     * @param tentativas quantidade de tentativas restantes
     */
    public void atualizarTentativas(int tentativas) {
        numTentativasRestantes.setText("" + tentativas);
    }

    /**
     * Mostra a durabilidade da chave mestra no painel.
     *
     * @param durabilidade quantidade de usos restantes informada pelo jogo
     */
    public void atualizarDurabilidadeChave(int durabilidade) {
        durabilidadeChaveMestra.setText("" + durabilidade);
    }

    /** Mostra traços enquanto o jogador ainda não encontrou a chave. */
    void limparDurabilidadeChave() {
        durabilidadeChaveMestra.setText(CHAVE_NAO_ENCONTRADA);
    }

    /**
     * Acrescenta ao painel o texto de uma dica encontrada.
     *
     * @param dica texto que será mostrado no painel
     */
    public void adicionarDica(String dica) {
        areaDicas.append(dica + "\n\n");
    }

    /** Esvazia o painel de dicas para receber a lista atual da partida. */
    public void limparDicas() {
        areaDicas.setText("");
    }
}
