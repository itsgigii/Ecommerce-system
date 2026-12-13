import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// Plain JDBC implementation for the "customers" table
public class JdbcCustomerRepository implements CustomerRepository {

    @Override
    public void save(Customer customer) {
        String sql = "INSERT INTO customers (id, name, email, phone) VALUES (?, ?, ?, ?)";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, customer.getId());
            ps.setString(2, customer.getName());
            ps.setString(3, customer.getEmail());
            ps.setString(4, customer.getPhone());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save customer " + customer.getEmail(), e);
        }
    }

    @Override
    public List<Customer> findAll() {
        List<Customer> customers = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT id, name, email, phone FROM customers ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                customers.add(new Customer(rs.getString("id"), rs.getString("name"),
                        rs.getString("email"), rs.getString("phone")));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load customers", e);
        }
        return customers;
    }
}
