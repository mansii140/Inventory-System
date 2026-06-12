import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

/**
 * InventoryServer.java — Java HTTP Server
 * Port: 8080
 * Routes:
 *   GET/POST/DELETE  /api/products
 *   GET              /api/products/search?q=term
 *   GET              /api/products/lowstock
 *   PUT              /api/products/{id}
 *   GET/POST         /api/sales
 *   GET              /api/stats
 */
public class InventoryServer {

    private static final int PORT = 8080;
    private static Store store;

    public static void main(String[] args) throws Exception {
        store = new Store();
        store.initialize();

        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/api/products", new ProductsHandler());
        server.createContext("/api/sales",    new SalesHandler());
        server.createContext("/api/stats",    new StatsHandler());
        server.createContext("/",             new StaticHandler());
        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();

        System.out.println("====================================");
        System.out.println("  Inventory Management System");
        System.out.println("  Server started on port " + PORT);
        System.out.println("  Open: http://localhost:" + PORT);
        System.out.println("====================================");
    }

    // URL se ID nikalo
    static String getId(HttpExchange exchange) {
        String path = exchange.getRequestURI().getPath();
        String[] parts = path.split("/");
        if (parts.length >= 4 && !parts[3].trim().isEmpty()) {
            return parts[3].trim();
        }
        return null;
    }

    // ─── PRODUCTS HANDLER ─────────────────────────────────────────────────────
    static class ProductsHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            setCORSHeaders(exchange);
            String method = exchange.getRequestMethod();
            String path   = exchange.getRequestURI().getPath();
            String query  = exchange.getRequestURI().getQuery();
            String id     = getId(exchange);

            try {
                if ("OPTIONS".equals(method)) { sendResponse(exchange, 200, "{}"); return; }

                if ("GET".equals(method)) {
                    if (path.contains("/lowstock")) {
                        sendResponse(exchange, 200, store.getLowStockProducts());
                    } else if (query != null && query.startsWith("q=")) {
                        String term = java.net.URLDecoder.decode(query.substring(2), "UTF-8");
                        sendResponse(exchange, 200, store.searchProducts(term));
                    } else if (id != null) {
                        String p = store.getProduct(id);
                        sendResponse(exchange, p != null ? 200 : 404,
                            p != null ? p : "{\"error\":\"Not found\"}");
                    } else {
                        sendResponse(exchange, 200, store.getAllProducts());
                    }

                } else if ("POST".equals(method)) {
                    String result = store.addProduct(readBody(exchange));
                    sendResponse(exchange, 201, result);

                } else if ("PUT".equals(method) && id != null) {
                    String result = store.updateStock(id, readBody(exchange));
                    sendResponse(exchange, 200, result);

                } else if ("DELETE".equals(method) && id != null) {
                    boolean deleted = store.deleteProduct(id);
                    sendResponse(exchange, deleted ? 200 : 404,
                        deleted ? "{\"message\":\"Deleted\"}" : "{\"error\":\"Not found\"}");
                }
            } catch (Exception e) {
                sendResponse(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
            }
        }
    }

    // ─── SALES HANDLER ────────────────────────────────────────────────────────
    static class SalesHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            setCORSHeaders(exchange);
            String method = exchange.getRequestMethod();

            try {
                if ("OPTIONS".equals(method)) { sendResponse(exchange, 200, "{}"); return; }

                if ("GET".equals(method)) {
                    sendResponse(exchange, 200, store.getAllSales());
                } else if ("POST".equals(method)) {
                    String result = store.makeSale(readBody(exchange));
                    sendResponse(exchange, result.contains("error") ? 400 : 201, result);
                }
            } catch (Exception e) {
                sendResponse(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
            }
        }
    }

    // ─── STATS HANDLER ────────────────────────────────────────────────────────
    static class StatsHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            setCORSHeaders(exchange);
            if ("OPTIONS".equals(exchange.getRequestMethod())) { sendResponse(exchange, 200, "{}"); return; }
            sendResponse(exchange, 200, store.getStats());
        }
    }

    // ─── STATIC FILE HANDLER ──────────────────────────────────────────────────
    static class StaticHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) path = "/index.html";

            String contentType = "text/plain";
            if (path.endsWith(".html")) contentType = "text/html";
            else if (path.endsWith(".css"))  contentType = "text/css";
            else if (path.endsWith(".js"))   contentType = "application/javascript";

            File f = new File("../Frontend" + path);
            if (f.exists()) {
                byte[] bytes = java.nio.file.Files.readAllBytes(f.toPath());
                exchange.getResponseHeaders().set("Content-Type", contentType);
                exchange.sendResponseHeaders(200, bytes.length);
                exchange.getResponseBody().write(bytes);
                exchange.getResponseBody().close();
            } else {
                sendResponse(exchange, 404, "{\"error\":\"File not found\"}");
            }
        }
    }

    // ─── HELPERS ──────────────────────────────────────────────────────────────
    static void setCORSHeaders(HttpExchange e) {
        e.getResponseHeaders().set("Access-Control-Allow-Origin",  "*");
        e.getResponseHeaders().set("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS");
        e.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        e.getResponseHeaders().set("Content-Type", "application/json");
    }

    static String readBody(HttpExchange e) throws IOException {
        return new String(e.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    static void sendResponse(HttpExchange e, int code, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        e.sendResponseHeaders(code, bytes.length);
        e.getResponseBody().write(bytes);
        e.getResponseBody().close();
    }
}
