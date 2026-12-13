import java.util.LinkedHashMap;
import java.util.Map;

// Requirement 2: adding different product categories to the catalogue
// Works in memory only (no-argument constructor) or backed by a database (pass a ProductRepository).
public class Catalogue {

    private final Map<String, Product> products = new LinkedHashMap<>();
    private final ProductRepository repository; // null = memory only

    public Catalogue() {
        this(null);
    }

    // With a repository, the saved products are loaded straight away and every new product is saved
    public Catalogue(ProductRepository repository) {
        this.repository = repository;
        if (repository != null) {
            for (Product product : repository.findAll()) {
                products.put(product.getId(), product);
            }
        }
    }

    public void add(Product product) {
        if (products.containsKey(product.getId())) {
            throw new IllegalArgumentException("Product id already exists: " + product.getId());
        }
        if (repository != null) {
            repository.save(product);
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

    public boolean isEmpty() {
        return products.isEmpty();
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
