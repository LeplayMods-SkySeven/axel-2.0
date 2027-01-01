package gg.axel.launcher.core;

import java.net.InetSocketAddress;
import java.net.Socket;

public final class ServerPinger {
    public enum State { NOT_SET, ONLINE, OFFLINE }

    public record PingResult(State state, long latencyMs, String label) {}

    public static PingResult ping(String host, int port) {
        if (host == null || host.isBlank()) {
            return new PingResult(State.NOT_SET, -1, "Укажи IP в Настройках");
        }
        long start = System.currentTimeMillis();
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host.trim(), port), 1800);
            long ms = Math.max(1, System.currentTimeMillis() - start);
            return new PingResult(State.ONLINE, ms, "Онлайн • " + ms + " мс");
        } catch (Exception e) {
            return new PingResult(State.OFFLINE, -1, "Сервер недоступен");
        }
    }

    private ServerPinger() {}
}
