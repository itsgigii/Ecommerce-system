import java.util.LinkedHashMap;
import java.util.Map;

// Requirement 2: adding different product categories to the catalogue
public class Catalogue {

    private final Map<String, Product> products = new LinkedHashMap<>();

    public void add(Product product) {
        if (products.containsKey(product.getId())) {
            throw new IllegalArgumentException("Product id already exists: " + product.getId());
        }
        products.put(product.getId(), product);
    }

    public Product find(String id) {
        Product product = products.get(id);
        if (product == null) {
            throw new IllegalArgumentException("No product with id " + id);
        }
        return product;
    }

    public String display() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-7s %-26s %14s  %-12s  %s%n", "ID", "NAME", "PRICE", "CATEGORY", "FULFILMENT"));
        for (Product p : products.values()) {
            sb.append(p.describe()).append("  ").append(p.fulfilmentNote()).append(System.lineSeparator());
        }
        return sb.toString();
    }
}

