package br.edu.ifsuldeminas.sd.chat.client;

import br.edu.ifsuldeminas.sd.chat.ChatException;
import br.edu.ifsuldeminas.sd.chat.ChatFactory;
import br.edu.ifsuldeminas.sd.chat.MessageContainer;
import br.edu.ifsuldeminas.sd.chat.Sender;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.text.*;
import java.awt.*;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Enumeration;

public class ChatView extends JFrame implements MessageContainer {

    private static final Color BG_WINDOW = new Color(212, 208, 200);
    private static final Color BG_CHAT = Color.WHITE;
    private static final Color TEXT_NORMAL = Color.BLACK;
    private static final Color COLOR_SENT = Color.BLUE;
    private static final Color COLOR_RECV = new Color(0, 128, 0);
    private static final Color BORDER_SIMPLE = Color.GRAY;

    private static final Font MONO_FONT = new Font("Monospaced", Font.PLAIN, 12);
    private static final Font MONO_BOLD = new Font("Monospaced", Font.BOLD, 12);
    private static final Font UI_FONT = new Font("SansSerif", Font.PLAIN, 12);

    private JTextPane chatArea;
    private JTextField inputField;
    private JTextField localPortField;
    private JTextField remoteIpField;
    private JTextField remotePortField;
    private JTextField usernameField;
    private JButton connectButton;
    private JButton sendButton;
    private JLabel statusLabel;
    private JLabel myIpLabel;
    private JRadioButton tcpRadio;
    private JRadioButton udpRadio;

    private Sender sender;
    private boolean connected = false;
    private String username = "Anon";
    private boolean useTCP = false;

    private StyledDocument doc;
    private Style nameSentStyle, nameRecvStyle, textStyle, sysStyle, timeStyle;

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    public ChatView() {
        setTitle("CHAT // UDP·TCP");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(700, 550);
        setMinimumSize(new Dimension(600, 450));
        setLocationRelativeTo(null);

        UIManager.put("Label.font", UI_FONT);
        UIManager.put("Button.font", UI_FONT);
        UIManager.put("TextField.font", MONO_FONT);
        UIManager.put("RadioButton.font", UI_FONT);

        buildUI();
        setupStyles();

        String myIp = detectLocalIp();
        appendSystem("Sistema iniciado. Escolha o protocolo e configure a conexão.");
        appendSystem("Seu IP nesta rede: " + myIp);
        appendSystem("UDP: sem conexão, peer-to-peer simétrico.");
        appendSystem("TCP: com conexão — um lado conecta, o outro aceita.");

        setVisible(true);
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(5, 5));
        root.setBackground(BG_WINDOW);
        root.setBorder(new EmptyBorder(5, 5, 5, 5));
        setContentPane(root);

        root.add(buildTitleBar(), BorderLayout.NORTH);
        root.add(buildCenter(), BorderLayout.CENTER);
        root.add(buildConfigPanel(), BorderLayout.EAST);
    }

    private JPanel buildTitleBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(BG_WINDOW);
        bar.setBorder(BorderFactory.createEtchedBorder(EtchedBorder.LOWERED));

        JLabel title = new JLabel(" CHAT // TERMINAL");
        title.setFont(new Font("SansSerif", Font.BOLD, 12));

        statusLabel = new JLabel("Status: OFFLINE ");
        statusLabel.setForeground(Color.RED);

        bar.add(title, BorderLayout.WEST);
        bar.add(statusLabel, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildCenter() {
        JPanel center = new JPanel(new BorderLayout(0, 5));
        center.setBackground(BG_WINDOW);

        chatArea = new JTextPane();
        chatArea.setEditable(false);
        chatArea.setBackground(BG_CHAT);
        chatArea.setForeground(TEXT_NORMAL);
        chatArea.setFont(MONO_FONT);
        chatArea.setBorder(new LineBorder(Color.BLACK));

        DefaultCaret caret = (DefaultCaret) chatArea.getCaret();
        caret.setUpdatePolicy(DefaultCaret.ALWAYS_UPDATE);

        doc = chatArea.getStyledDocument();

        JScrollPane scroll = new JScrollPane(chatArea);
        scroll.setBorder(null);

        center.add(scroll, BorderLayout.CENTER);
        center.add(buildInputPanel(), BorderLayout.SOUTH);
        return center;
    }

    private JPanel buildInputPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 0));
        panel.setBackground(BG_WINDOW);

        JLabel prompt = new JLabel(" >");
        prompt.setFont(MONO_BOLD);

        inputField = new JTextField();
        inputField.setBorder(new LineBorder(BORDER_SIMPLE));
        inputField.setEnabled(false);
        inputField.addActionListener(e -> doSend());

        sendButton = new JButton("Enviar");
        sendButton.setEnabled(false);
        sendButton.addActionListener(e -> doSend());

        panel.add(prompt, BorderLayout.WEST);
        panel.add(inputField, BorderLayout.CENTER);
        panel.add(sendButton, BorderLayout.EAST);
        return panel;
    }

    private JPanel buildConfigPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(BG_WINDOW);
        panel.setPreferredSize(new Dimension(200, 0));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEtchedBorder(EtchedBorder.LOWERED),
                new EmptyBorder(10, 10, 10, 10)));

        JLabel cfgTitle = new JLabel("Configuração");
        cfgTitle.setFont(new Font("SansSerif", Font.BOLD, 12));
        cfgTitle.setAlignmentX(LEFT_ALIGNMENT);
        panel.add(cfgTitle);
        panel.add(Box.createVerticalStrut(15));

        JLabel protoLabel = new JLabel("Protocolo:");
        protoLabel.setAlignmentX(LEFT_ALIGNMENT);
        panel.add(protoLabel);

        JPanel protoRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        protoRow.setBackground(BG_WINDOW);
        protoRow.setAlignmentX(LEFT_ALIGNMENT);

        udpRadio = new JRadioButton("UDP", true);
        tcpRadio = new JRadioButton("TCP", false);
        udpRadio.setBackground(BG_WINDOW);
        tcpRadio.setBackground(BG_WINDOW);

        ButtonGroup protoGroup = new ButtonGroup();
        protoGroup.add(udpRadio);
        protoGroup.add(tcpRadio);

        udpRadio.addActionListener(e -> {
            useTCP = false;
            appendSystem("Protocolo: UDP selecionado.");
        });
        tcpRadio.addActionListener(e -> {
            useTCP = true;
            appendSystem("Protocolo: TCP selecionado.");
        });

        protoRow.add(udpRadio);
        protoRow.add(tcpRadio);
        panel.add(protoRow);
        panel.add(Box.createVerticalStrut(10));

        usernameField = addConfigField(panel, "Usuário:", "Eu");
        localPortField = addConfigField(panel, "Porta Local:", "5000");
        remoteIpField = addConfigField(panel, "IP Remoto:", "192.168.1.100");
        remotePortField = addConfigField(panel, "Porta Remota:", "5001");

        panel.add(Box.createVerticalStrut(5));

        JLabel ipInfoLabel = new JLabel("Seu IP na Rede:");
        ipInfoLabel.setAlignmentX(LEFT_ALIGNMENT);
        myIpLabel = new JLabel(detectLocalIp());
        myIpLabel.setFont(MONO_BOLD);
        myIpLabel.setAlignmentX(LEFT_ALIGNMENT);

        panel.add(ipInfoLabel);
        panel.add(myIpLabel);
        panel.add(Box.createVerticalStrut(15));

        connectButton = new JButton("Conectar");
        connectButton.setAlignmentX(LEFT_ALIGNMENT);
        connectButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        connectButton.addActionListener(e -> doConnect());
        panel.add(connectButton);

        panel.add(Box.createVerticalGlue());

        return panel;
    }

    private JTextField addConfigField(JPanel parent, String labelText, String value) {
        JLabel lbl = new JLabel(labelText);
        lbl.setAlignmentX(LEFT_ALIGNMENT);

        JTextField field = new JTextField(value);
        field.setBorder(new LineBorder(BORDER_SIMPLE));
        field.setAlignmentX(LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));

        parent.add(lbl);
        parent.add(field);
        parent.add(Box.createVerticalStrut(5));
        return field;
    }

    private void setupStyles() {
        StyleContext sc = StyleContext.getDefaultStyleContext();
        Style def = sc.getStyle(StyleContext.DEFAULT_STYLE);

        textStyle = doc.addStyle("text", def);
        StyleConstants.setForeground(textStyle, TEXT_NORMAL);

        nameSentStyle = doc.addStyle("nameSent", textStyle);
        StyleConstants.setForeground(nameSentStyle, COLOR_SENT);
        StyleConstants.setBold(nameSentStyle, true);

        nameRecvStyle = doc.addStyle("nameRecv", textStyle);
        StyleConstants.setForeground(nameRecvStyle, COLOR_RECV);
        StyleConstants.setBold(nameRecvStyle, true);

        sysStyle = doc.addStyle("sys", def);
        StyleConstants.setForeground(sysStyle, Color.DARK_GRAY);
        StyleConstants.setItalic(sysStyle, true);

        timeStyle = doc.addStyle("time", def);
        StyleConstants.setForeground(timeStyle, Color.GRAY);
    }

    private void doConnect() {
        if (connected) return;
        try {
            int localPort = Integer.parseInt(localPortField.getText().trim());
            int remotePort = Integer.parseInt(remotePortField.getText().trim());
            String remoteIp = remoteIpField.getText().trim();
            username = usernameField.getText().trim();
            if (username.isEmpty()) username = "Anon";

            String proto = useTCP ? "TCP" : "UDP";
            appendSystem("Conectando via " + proto + "...");

            new Thread(() -> {
                try {
                    sender = ChatFactory.build(useTCP, remoteIp, remotePort, localPort, this);
                    connected = true;
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("Status: ONLINE (" + proto + ") ");
                        statusLabel.setForeground(COLOR_RECV);
                        connectButton.setEnabled(false);
                        localPortField.setEnabled(false);
                        remoteIpField.setEnabled(false);
                        remotePortField.setEnabled(false);
                        usernameField.setEnabled(false);
                        tcpRadio.setEnabled(false);
                        udpRadio.setEnabled(false);
                        inputField.setEnabled(true);
                        sendButton.setEnabled(true);
                        inputField.requestFocusInWindow();
                    });
                    appendSystem(String.format("Conectado! [%s] Usuário: %s | Local: %d | Remoto: %s:%d",
                            proto, username, localPort, remoteIp, remotePort));
                } catch (IllegalArgumentException ex) {
                    showError("Configuração inválida:\n" + ex.getMessage());
                } catch (ChatException ex) {
                    Throwable cause = ex.getCause();
                    String detail = (cause != null) ? cause.getMessage() : ex.getMessage();
                    if (detail != null && detail.toLowerCase().contains("address already in use")) {
                        showError("Porta " + localPort + " já está em uso!");
                    } else {
                        showError("Erro ao conectar:\n" + detail);
                    }
                }
            }).start();
        } catch (NumberFormatException e) {
            showError("Portas devem ser números inteiros.");
        }
    }

    private void doSend() {
        if (!connected || sender == null) return;
        String text = inputField.getText().trim();
        if (text.isEmpty()) return;

        String fullMsg = String.format("%s%s%s", text, MessageContainer.FROM, username);
        try {
            sender.send(fullMsg);
            appendMessage(username, text, nameSentStyle);
            inputField.setText("");
        } catch (ChatException e) {
            appendSystem("Erro ao enviar: " + e.getMessage());
        }
    }

    @Override
    public void newMessage(String message) {
        if (message == null || message.trim().isEmpty()) return;
        SwingUtilities.invokeLater(() -> {
            if (message.contains(MessageContainer.FROM)) {
                String[] parts = message.split(MessageContainer.FROM, 2);
                if (parts.length == 2) {
                    appendMessage(parts[1].trim(), parts[0].trim(), nameRecvStyle);
                } else {
                    appendSystem(message);
                }
            } else {
                appendSystem(message);
            }
        });
    }

    private void appendMessage(String from, String text, Style nameStyle) {
        String time = LocalTime.now().format(TIME_FMT);
        try {
            doc.insertString(doc.getLength(), "[" + time + "] ", timeStyle);
            doc.insertString(doc.getLength(), "<" + from + "> ", nameStyle);
            doc.insertString(doc.getLength(), text + "\n", textStyle);
        } catch (BadLocationException ignored) {}
        chatArea.setCaretPosition(doc.getLength());
    }

    private void appendSystem(String text) {
        SwingUtilities.invokeLater(() -> {
            try {
                doc.insertString(doc.getLength(), "*** " + text + "\n", sysStyle);
            } catch (BadLocationException ignored) {}
            chatArea.setCaretPosition(doc.getLength());
        });
    }

    private void showError(String msg) {
        SwingUtilities.invokeLater(() ->
                JOptionPane.showMessageDialog(this, msg, "Erro", JOptionPane.ERROR_MESSAGE));
    }

    private String detectLocalIp() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (ni.isLoopback() || !ni.isUp()) continue;
                Enumeration<InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    String ip = addr.getHostAddress();
                    if (ip.contains(".") && !ip.startsWith("127.")) {
                        return ip;
                    }
                }
            }
        } catch (Exception ignored) {}
        return "desconhecido";
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
        SwingUtilities.invokeLater(ChatView::new);
    }
}