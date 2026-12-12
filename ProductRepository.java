import java.util.List;

// Persistence contract for products. The app depends on this interface, not on JDBC.
public interface ProductRepository {

    void save(Product product);

    List<Product> findAll();
}
