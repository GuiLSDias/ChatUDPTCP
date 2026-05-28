package br.edu.ifsuldeminas.sd.chat;

import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ConnectException;
import java.net.InetAddress;
import java.net.Socket;

public class TCPSender implements Sender {

    private Socket socket = null;
    private DataOutputStream outputFlow;
    private InetAddress receiver;
    private int receiverPort;

    public TCPSender(InetAddress receiver, int receiverPort) throws ChatException {
        this.receiver = receiver;
        this.receiverPort = receiverPort;
        try {
            boolean isConnected = false;
            while (!isConnected) {
                try {
                    this.socket = new Socket(this.receiver, receiverPort);
                    isConnected = true;
                } catch (ConnectException connectException) {
                    // Aguarda servidor estar disponível
                    try { Thread.sleep(500); } catch (InterruptedException ignored) {}
                }
            }
            this.outputFlow = new DataOutputStream(this.socket.getOutputStream());
        } catch (IOException ioException) {
            throw new ChatException("Houve algum erro ao iniciar o sender TCP.", ioException);
        }
    }

    @Override
    public void send(String message) throws ChatException {
        try {
            this.outputFlow.writeUTF(message);
            this.outputFlow.flush();
        } catch (IOException ioException) {
            throw new ChatException("Erro ao enviar mensagem via TCP.", ioException);
        }
    }
}
