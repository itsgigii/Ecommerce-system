import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

// Requirement 1: registering customers
// Works in memory only (no-argument constructor) or backed by a database (pass a CustomerRepository).
public class CustomerRegistry {

    private final Map<String, Customer> byEmail = new LinkedHashMap<>();
    private final CustomerRepository repository; // null = memory only
    private int nextId = 1;

    public CustomerRegistry() {
        this(null);
    }

    // With a repository, saved customers are loaded and numbering continues after the highest saved id
    public CustomerRegistry(CustomerRepository repository) {
        this.repository = repository;
        if (repository != null) {
            for (Customer customer : repository.findAll()) {
                byEmail.put(customer.getEmail().toLowerCase(), customer);
                nextId = Math.max(nextId, numberOf(customer.getId()) + 1);
            }
        }
    }

    public Customer register(String name, String email, String phone) {
        String key = email.toLowerCase();
        if (byEmail.containsKey(key)) {
            throw new IllegalArgumentException("A customer with " + email + " is already registered");
        }
        Customer customer = new Customer(String.format("CUS-%03d", nextId), name, email, phone);
        if (repository != null) {
            repository.save(customer);
        }
        byEmail.put(key, customer);
        nextId++;
        return customer;
    }

    public Optional<Customer> findByEmail(String email) {
        return Optional.ofNullable(byEmail.get(email.toLowerCase()));
    }

    public Optional<Customer> findById(String id) {
        return byEmail.values().stream().filter(c -> c.getId().equals(id)).findFirst();
    }

    private static int numberOf(String id) {
        try {
            return Integer.parseInt(id.substring(id.indexOf('-') + 1));
        } catch (RuntimeException e) {
            return 0;
        }
    }
}
