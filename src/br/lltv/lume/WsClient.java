package br.lltv.lume;

import java.io.*;
import java.net.*;
import java.security.SecureRandom;
import java.util.Base64;
import javax.net.ssl.SSLSocketFactory;

/** Cliente WebSocket mínimo (TLS + frames binários mascarados) para enviar quadros JPEG ao Worker lltv-tela. */
public class WsClient {
    private Socket socket;
    private OutputStream out;
    private InputStream in;
    private final SecureRandom rnd = new SecureRandom();
    private volatile boolean aberto = false;
    private final String host;
    private final String codigo;

    public WsClient(String host, String codigo) {
        this.host = (host == null || host.trim().isEmpty()) ? Config.HOST_PADRAO : host.trim();
        this.codigo = codigo == null ? "" : codigo.trim();
    }

    public synchronized boolean conectar() {
        fechar();
        try {
            socket = SSLSocketFactory.getDefault().createSocket(host, 443);
            socket.setSoTimeout(15000);
            out = socket.getOutputStream();
            in = socket.getInputStream();
            byte[] chave = new byte[16]; rnd.nextBytes(chave);
            String req = "GET /ws?s=" + URLEncoder.encode(codigo, "UTF-8") + " HTTP/1.1\r\n"
                + "Host: " + host + "\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n"
                + "Sec-WebSocket-Key: " + Base64.getEncoder().encodeToString(chave) + "\r\n"
                + "Sec-WebSocket-Version: 13\r\n\r\n";
            out.write(req.getBytes("UTF-8")); out.flush();
            StringBuilder sb = new StringBuilder();
            int c; int estado = 0;
            while ((c = in.read()) != -1) {
                sb.append((char) c);
                if (sb.length() > 8192) break;
                if (sb.toString().endsWith("\r\n\r\n")) break;
            }
            aberto = sb.toString().contains("101");
            if (aberto) {
                socket.setSoTimeout(0);
                Thread t = new Thread(this::lerLoop); t.setDaemon(true); t.start();
            }
            return aberto;
        } catch (Exception e) { aberto = false; return false; }
    }

    private void lerLoop() {
        try {
            byte[] buf = new byte[4096];
            while (aberto && in.read(buf) != -1) { /* respostas "ok" ignoradas */ }
        } catch (Exception ignored) {}
        aberto = false;
    }

    public synchronized boolean enviar(byte[] dados) {
        if (!aberto && !conectar()) return false;
        try {
            ByteArrayOutputStream f = new ByteArrayOutputStream();
            f.write(0x82); // FIN + binário
            int len = dados.length;
            if (len < 126) f.write(0x80 | len);
            else if (len < 65536) { f.write(0x80 | 126); f.write(len >> 8); f.write(len); }
            else { f.write(0x80 | 127); for (int i = 7; i >= 0; i--) f.write((int) ((long) len >> (8 * i)) & 0xff); }
            byte[] mascara = new byte[4]; rnd.nextBytes(mascara);
            f.write(mascara);
            byte[] mascarado = new byte[len];
            for (int i = 0; i < len; i++) mascarado[i] = (byte) (dados[i] ^ mascara[i % 4]);
            f.write(mascarado);
            out.write(f.toByteArray()); out.flush();
            return true;
        } catch (Exception e) {
            aberto = false; // próximo quadro reconecta sozinho
            return false;
        }
    }

    public synchronized void fechar() {
        aberto = false;
        try { if (socket != null) socket.close(); } catch (Exception ignored) {}
        socket = null;
    }
    public boolean isAberto() { return aberto; }
}
