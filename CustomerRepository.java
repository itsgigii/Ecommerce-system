import java.util.List;

// Persistence contract for customers
public interface CustomerRepository {

    void save(Customer customer);

    List<Customer> findAll();
}
