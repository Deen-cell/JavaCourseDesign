package util;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.URLDecoder;
import java.util.Enumeration;

/**
 * 二维码登录使用的内置 HTTP 服务。
 * 手机扫码访问 /qr-login?token=xxx 后，服务会把对应 token 标记为已验证。
 */
public class QRLoginHttpServer {

    public static final int PORT = 8088;
    private static HttpServer httpServer;

    public static synchronized void startIfNeeded() throws IOException {
        if (httpServer != null) {
            return;
        }

        httpServer = HttpServer.create(new InetSocketAddress(PORT), 0);
        httpServer.createContext("/qr-login", new QRLoginHandler());
        httpServer.setExecutor(null);
        httpServer.start();
    }

    public static String buildLoginUrl(String token) {
        return "http://" + getLocalIpAddress() + ":" + PORT + "/qr-login?token=" + token;
    }

    private static String getLocalIpAddress() {
        try {
            Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();
            while (networkInterfaces.hasMoreElements()) {
                NetworkInterface networkInterface = networkInterfaces.nextElement();
                if (!networkInterface.isUp() || networkInterface.isLoopback()) {
                    continue;
                }

                Enumeration<InetAddress> addresses = networkInterface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();
                    if (address instanceof Inet4Address && !address.isLoopbackAddress()) {
                        return address.getHostAddress();
                    }
                }
            }
        } catch (Exception e) {
            return "127.0.0.1";
        }

        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            return "127.0.0.1";
        }
    }

    private static String getTokenFromQuery(String query) throws IOException {
        if (query == null || query.length() == 0) {
            return "";
        }

        String[] items = query.split("&");
        for (int i = 0; i < items.length; i++) {
            String[] parts = items[i].split("=", 2);
            if (parts.length == 2 && "token".equals(parts[0])) {
                return URLDecoder.decode(parts[1], "UTF-8");
            }
        }
        return "";
    }

    private static void writeHtml(HttpExchange exchange, String title, String message) throws IOException {
        String html = "<!doctype html><html><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<title>" + title + "</title>"
                + "<style>body{font-family:Arial,'Microsoft YaHei',sans-serif;background:#e2f2ff;"
                + "color:#1f5c91;text-align:center;padding:48px 18px}."
                + "card{max-width:420px;margin:0 auto;background:white;border-radius:16px;padding:28px;"
                + "box-shadow:0 8px 24px rgba(60,120,180,.16)}h1{font-size:24px}p{font-size:16px}</style>"
                + "</head><body><div class='card'><h1>" + title + "</h1><p>" + message
                + "</p></div></body></html>";
        byte[] bytes = html.getBytes("UTF-8");
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(200, bytes.length);
        OutputStream outputStream = exchange.getResponseBody();
        outputStream.write(bytes);
        outputStream.close();
    }

    private static class QRLoginHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String token = getTokenFromQuery(exchange.getRequestURI().getRawQuery());
            QRTokenManager.VerifyResult result = QRTokenManager.markVerifiedByPhone(token);
            if (result.isSuccess()) {
                writeHtml(exchange, "扫码成功", "请回到电脑端继续登录。");
            } else {
                writeHtml(exchange, "扫码失败", result.getMessage());
            }
        }
    }
}
