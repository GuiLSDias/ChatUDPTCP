package br.edu.ifsuldeminas.sd.chat;

import java.net.InetAddress;
import java.net.UnknownHostException;

public class ChatFactory {

    private static final int DEFAULT_RECEIVER_BUFFER_SIZE = 1000;

    /**
     * Cria um Sender e inicia um Receiver para o chat.
     *
     * @param isConnectionOriented true = TCP, false = UDP
     * @param serverName           IP ou hostname do destinatário
     * @param serverPort           porta remota (onde o outro lado está ouvindo)
     * @param localPort            porta local (onde este lado vai ouvir)
     * @param container            onde as mensagens recebidas serão exibidas
     */
    public static Sender build(boolean isConnectionOriented,
                               String serverName,
                               int serverPort,
                               int localPort,
                               MessageContainer container) throws ChatException {
        try {
            if (isConnectionOriented) {
                // TCP: inicia o receiver (ServerSocket) antes de tentar conectar
                new TCPReceiver(localPort, container);
                return new TCPSender(InetAddress.getByName(serverName), serverPort);
            } else {
                // UDP: sem conexão, apenas endereço e portas
                new UDPReceiver(localPort, DEFAULT_RECEIVER_BUFFER_SIZE, container);
                return new UDPSender(InetAddress.getByName(serverName), serverPort);
            }
        } catch (UnknownHostException unknownHostException) {
            throw new ChatException("Servidor/IP não encontrado: " + serverName,
                    unknownHostException);
        }
    }
}
