package dev.quietweb;

import android.util.Log;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Loopback-only bridge for the ego-browser Skill. */
public final class LocalApi {
    private final MainActivity activity;
    private final ExecutorService workers = Executors.newCachedThreadPool();
    private volatile boolean running;
    private ServerSocket server;
    private int port;

    public LocalApi(MainActivity activity) { this.activity = activity; }

    public void start() {
        if (running) return;
        running = true;
        workers.execute(() -> {
            try {
                server = new ServerSocket(17321, 8, InetAddress.getByName("127.0.0.1"));
                port = server.getLocalPort();
                Log.i("QuietWeb", "automation API: http://127.0.0.1:" + port);
                while (running) {
                    Socket socket = server.accept();
                    workers.execute(() -> serve(socket));
                }
            } catch (Exception e) {
                if (running) Log.e("QuietWeb", "local API stopped", e);
            }
        });
    }

    private void serve(Socket socket) {
        try (Socket client = socket;
             BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
             OutputStream out = client.getOutputStream()) {
            String first = in.readLine();
            if (first == null || first.length() > 2048) {
                respond(out, 400, new JSONObject().put("error", "bad request"));
                return;
            }
            String[] parts = first.split(" ");
            String line;
            int length = 0;
            while ((line = in.readLine()) != null && !line.isEmpty()) {
                if (line.toLowerCase().startsWith("content-length:")) {
                    length = Integer.parseInt(line.substring(15).trim());
                }
            }
            if (parts.length < 2 || !"POST".equals(parts[0]) || !"/command".equals(parts[1]) ||
                    length < 0 || length > 65536) {
                respond(out, 404, new JSONObject().put("error", "use POST /command; body limit 64KB"));
                return;
            }
            char[] chars = new char[length];
            int read = 0;
            while (read < length) {
                int n = in.read(chars, read, length - read);
                if (n < 0) break;
                read += n;
            }
            if (read != length) {
                respond(out, 400, new JSONObject().put("error", "incomplete body"));
                return;
            }
            JSONObject request = new JSONObject(new String(chars));
            JSONObject result = activity.command(
                    request.optString("command"),
                    request.optString("target"),
                    request.optString("value"));
            respond(out, 200, result);
        } catch (Exception e) {
            try {
                respond(socket.getOutputStream(), 500, new JSONObject().put("error", e.toString()));
            } catch (Exception ignored) { }
        }
    }

    private static void respond(OutputStream out, int status, JSONObject body) throws Exception {
        byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
        String header = "HTTP/1.1 " + status + (status == 200 ? " OK" : " Error") +
                "\r\nContent-Type: application/json; charset=utf-8\r\n" +
                "Access-Control-Allow-Origin: null\r\nContent-Length: " + bytes.length +
                "\r\nConnection: close\r\n\r\n";
        out.write(header.getBytes(StandardCharsets.US_ASCII));
        out.write(bytes);
        out.flush();
    }

    public int getPort() { return port; }

    public void stop() {
        running = false;
        try { if (server != null) server.close(); } catch (Exception ignored) { }
        workers.shutdownNow();
    }
}
