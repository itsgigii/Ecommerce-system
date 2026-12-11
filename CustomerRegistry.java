import java.util.LinkedHashMap;
import java.util.Map;

// Requirement 1: registering customers
public class CustomerRegistry {

    private final Map<String, Customer> byEmail = new LinkedHashMap<>();
    private int nextId = 1;

    public Customer register(String name, String email, String phone) {
        String key = email.toLowerCase();
        if (byEmail.containsKey(key)) {
            throw new IllegalArgumentException("A customer with " + email + " is already registered");
        }
        Customer customer = new Customer(String.format("CUS-%03d", nextId++), name, email, phone);
        byEmail.put(key, customer);
        return customer;
    }
}
