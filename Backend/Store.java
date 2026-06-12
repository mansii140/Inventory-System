import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * Store.java — In-Memory Data Store
 * SQL nahi hai — sab data Java memory mein hai
 * 3 collections:
 *   - products  (id, name, category, price, stock, minStock)
 *   - sales     (id, productId, quantity, totalPrice, date)
 *   - (stats calculated from above)
 */
public class Store {

    // ─── DATA COLLECTIONS ─────────────────────────────────────────────────────
    private final List<Map<String, Object>> products = new ArrayList<>();
    private final List<Map<String, Object>> sales    = new ArrayList<>();

    private final AtomicInteger productIdCounter = new AtomicInteger(0);
    private final AtomicInteger saleIdCounter    = new AtomicInteger(0);

    // ─── INITIALIZE WITH SAMPLE DATA ──────────────────────────────────────────
    public void initialize() {
        // Sample products
        String[][] sampleProducts = {
            {"Apple iPhone 15",    "Electronics", "79999", "50",  "10"},
            {"Samsung TV 55\"",    "Electronics", "55000", "20",  "5" },
            {"Nike Shoes",         "Footwear",    "4999",  "100", "20"},
            {"Levi's Jeans",       "Clothing",    "2999",  "80",  "15"},
            {"Rice 5kg",           "Grocery",     "299",   "200", "50"},
            {"Laptop Dell",        "Electronics", "65000", "30",  "5" },
            {"Coffee Mug",         "Kitchen",     "399",   "150", "30"},
            {"Notebook A4",        "Stationery",  "99",    "300", "50"},
        };

        for (String[] p : sampleProducts) {
            Map<String, Object> product = new LinkedHashMap<>();
            product.put("id",       String.valueOf(productIdCounter.incrementAndGet()));
            product.put("name",     p[0]);
            product.put("category", p[1]);
            product.put("price",    Double.parseDouble(p[2]));
            product.put("stock",    Integer.parseInt(p[3]));
            product.put("minStock", Integer.parseInt(p[4]));
            products.add(product);
        }

        // Sample sales
        addSampleSale("1", 2);
        addSampleSale("3", 5);
        addSampleSale("5", 10);
        addSampleSale("7", 3);

        System.out.println("✓ Store initialized with " + products.size() + " products");
    }

    private void addSampleSale(String productId, int qty) {
        products.stream()
            .filter(p -> productId.equals(p.get("id")))
            .findFirst()
            .ifPresent(p -> {
                Map<String, Object> sale = new LinkedHashMap<>();
                sale.put("id",         String.valueOf(saleIdCounter.incrementAndGet()));
                sale.put("productId",  productId);
                sale.put("productName",p.get("name"));
                sale.put("quantity",   qty);
                sale.put("totalPrice", (double)p.get("price") * qty);
                sale.put("date",       LocalDate.now().toString());
                sales.add(sale);

                int currentStock = (int)p.get("stock");
                p.put("stock", currentStock - qty);
            });
    }

    // ─── PRODUCTS ─────────────────────────────────────────────────────────────

    // GET all products
    public String getAllProducts() {
        return toJsonArray(products);
    }

    // GET single product
    public String getProduct(String id) {
        return products.stream()
            .filter(p -> id.equals(p.get("id")))
            .findFirst()
            .map(this::toJsonObject)
            .orElse(null);
    }

    // SEARCH products
    public String searchProducts(String term) {
        String t = term.toLowerCase();
        List<Map<String, Object>> results = products.stream()
            .filter(p -> p.get("name").toString().toLowerCase().contains(t)
                      || p.get("category").toString().toLowerCase().contains(t))
            .collect(Collectors.toList());
        return toJsonArray(results);
    }

    // ADD product
    public String addProduct(String json) {
        Map<String, Object> data = parseJson(json);
        Map<String, Object> product = new LinkedHashMap<>();
        product.put("id",       String.valueOf(productIdCounter.incrementAndGet()));
        product.put("name",     data.get("name").toString());
        product.put("category", data.getOrDefault("category", "General").toString());
        product.put("price",    Double.parseDouble(data.get("price").toString()));
        product.put("stock",    Integer.parseInt(data.get("stock").toString()));
        product.put("minStock", Integer.parseInt(data.getOrDefault("minStock", "10").toString()));
        products.add(product);
        return toJsonObject(product);
    }

    // UPDATE product stock
    public String updateStock(String id, String json) {
        Map<String, Object> data = parseJson(json);
        for (Map<String, Object> p : products) {
            if (id.equals(p.get("id"))) {
                if (data.containsKey("stock"))
                    p.put("stock", Integer.parseInt(data.get("stock").toString()));
                if (data.containsKey("price"))
                    p.put("price", Double.parseDouble(data.get("price").toString()));
                if (data.containsKey("minStock"))
                    p.put("minStock", Integer.parseInt(data.get("minStock").toString()));
                return toJsonObject(p);
            }
        }
        return "{\"error\":\"Product not found\"}";
    }

    // DELETE product
    public boolean deleteProduct(String id) {
        return products.removeIf(p -> id.equals(p.get("id")));
    }

    // GET low stock products
    public String getLowStockProducts() {
        List<Map<String, Object>> low = products.stream()
            .filter(p -> (int)p.get("stock") <= (int)p.get("minStock"))
            .collect(Collectors.toList());
        return toJsonArray(low);
    }

    // ─── SALES ────────────────────────────────────────────────────────────────

    // GET all sales
    public String getAllSales() {
        return toJsonArray(sales);
    }

    // MAKE a sale
    public String makeSale(String json) {
        Map<String, Object> data = parseJson(json);
        String productId = data.get("productId").toString();
        int    quantity  = Integer.parseInt(data.get("quantity").toString());

        // Product dhundho
        Optional<Map<String, Object>> productOpt = products.stream()
            .filter(p -> productId.equals(p.get("id")))
            .findFirst();

        if (productOpt.isEmpty()) return "{\"error\":\"Product not found\"}";

        Map<String, Object> product = productOpt.get();
        int currentStock = (int) product.get("stock");

        if (currentStock < quantity)
            return "{\"error\":\"Insufficient stock! Available: " + currentStock + "\"}";

        // Stock kam karo
        product.put("stock", currentStock - quantity);

        // Sale record banao
        double totalPrice = (double) product.get("price") * quantity;
        Map<String, Object> sale = new LinkedHashMap<>();
        sale.put("id",          String.valueOf(saleIdCounter.incrementAndGet()));
        sale.put("productId",   productId);
        sale.put("productName", product.get("name"));
        sale.put("quantity",    quantity);
        sale.put("totalPrice",  totalPrice);
        sale.put("date",        LocalDate.now().toString());
        sales.add(sale);

        return toJsonObject(sale);
    }

    // ─── STATS ────────────────────────────────────────────────────────────────

    public String getStats() {
        int totalProducts = products.size();
        int totalStock    = products.stream().mapToInt(p -> (int)p.get("stock")).sum();
        long lowStock     = products.stream()
            .filter(p -> (int)p.get("stock") <= (int)p.get("minStock")).count();
        int totalSales    = sales.size();
        double totalRevenue = sales.stream()
            .mapToDouble(s -> (double)s.get("totalPrice")).sum();

        // Top selling product
        String topProduct = sales.stream()
            .collect(Collectors.groupingBy(
                s -> s.get("productName").toString(),
                Collectors.summingInt(s -> (int)s.get("quantity"))))
            .entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("None");

        return String.format(
            "{\"totalProducts\":%d,\"totalStock\":%d,\"lowStock\":%d," +
            "\"totalSales\":%d,\"totalRevenue\":%.2f,\"topProduct\":\"%s\"}",
            totalProducts, totalStock, lowStock, totalSales, totalRevenue,
            escape(topProduct));
    }

    // ─── JSON HELPERS ─────────────────────────────────────────────────────────

    private String toJsonObject(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> e : map.entrySet()) {
            if (!first) sb.append(",");
            sb.append("\"").append(e.getKey()).append("\":");
            Object v = e.getValue();
            if (v == null)             sb.append("null");
            else if (v instanceof String)  sb.append("\"").append(escape(v.toString())).append("\"");
            else if (v instanceof Boolean) sb.append(v);
            else                           sb.append(v);
            first = false;
        }
        return sb.append("}").toString();
    }

    private String toJsonArray(List<Map<String, Object>> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(toJsonObject(list.get(i)));
        }
        return sb.append("]").toString();
    }

    private String escape(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    Map<String, Object> parseJson(String json) {
        Map<String, Object> map = new LinkedHashMap<>();
        json = json.trim();
        if (json.startsWith("{")) json = json.substring(1);
        if (json.endsWith("}"))   json = json.substring(0, json.length() - 1);
        int i = 0;
        while (i < json.length()) {
            while (i < json.length() && (json.charAt(i) == ',' || json.charAt(i) == ' '
                    || json.charAt(i) == '\n' || json.charAt(i) == '\r')) i++;
            if (i >= json.length()) break;
            if (json.charAt(i) != '"') { i++; continue; }
            int keyEnd = json.indexOf('"', i + 1);
            String key = json.substring(i + 1, keyEnd);
            i = keyEnd + 1;
            while (i < json.length() && json.charAt(i) != ':') i++;
            i++;
            while (i < json.length() && json.charAt(i) == ' ') i++;
            if (i >= json.length()) break;
            char vc = json.charAt(i);
            String value;
            if (vc == '"') {
                StringBuilder sb = new StringBuilder();
                i++;
                while (i < json.length() && json.charAt(i) != '"') {
                    if (json.charAt(i) == '\\' && i + 1 < json.length()) {
                        i++;
                        char next = json.charAt(i);
                        if      (next == '"')  sb.append('"');
                        else if (next == '\\') sb.append('\\');
                        else if (next == 'n')  sb.append('\n');
                        else                   sb.append(next);
                    } else {
                        sb.append(json.charAt(i));
                    }
                    i++;
                }
                i++;
                value = sb.toString();
            } else {
                int end = i;
                while (end < json.length() && json.charAt(end) != ',' && json.charAt(end) != '}') end++;
                value = json.substring(i, end).trim();
                i = end;
            }
            map.put(key, value);
        }
        return map;
    }
}
