import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

// Plain JDBC implementation. One "products" table holds all three categories; the category
// column says which subclass to rebuild and decides which optional columns are filled.
public class JdbcProductRepository implements ProductRepository {

    private static final String INSERT =
            "INSERT INTO products (id, name, category, base_price, weight_kg, stock, file_size_mb, billing_cycle) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SELECT_ALL =
            "SELECT id, name, category, base_price, weight_kg, stock, file_size_mb, billing_cycle "
                    + "FROM products ORDER BY FIELD(category, 'PHYSICAL', 'DIGITAL', 'SUBSCRIPTION'), id";

    @Override
    public void save(Product product) {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, product.getId());
            ps.setString(2, product.getName());
            ps.setBigDecimal(4, Database.toDecimal(product.getBasePrice()));
            if (product instanceof PhysicalProduct p) {
                ps.setString(3, "PHYSICAL");
                ps.setBigDecimal(5, BigDecimal.valueOf(p.getWeightKg()));
                ps.setInt(6, p.getStock());
                ps.setNull(7, Types.DECIMAL);
                ps.setNull(8, Types.VARCHAR);
            } else if (product instanceof DigitalProduct d) {
                ps.setString(3, "DIGITAL");
                ps.setNull(5, Types.DECIMAL);
                ps.setNull(6, Types.INTEGER);
                ps.setBigDecimal(7, BigDecimal.valueOf(d.getFileSizeMb()));
                ps.setNull(8, Types.VARCHAR);
            } else if (product instanceof SubscriptionProduct s) {
                ps.setString(3, "SUBSCRIPTION");
                ps.setNull(5, Types.DECIMAL);
                ps.setNull(6, Types.INTEGER);
                ps.setNull(7, Types.DECIMAL);
                ps.setString(8, s.getCycle().name());
            } else {
                throw new IllegalArgumentException("No database mapping for " + product.getClass().getSimpleName());
            }
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save product " + product.getId(), e);
        }
    }

    @Override
    public List<Product> findAll() {
        List<Product> products = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                products.add(toProduct(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load products", e);
        }
        return products;
    }

    private Product toProduct(ResultSet rs) throws SQLException {
        String id = rs.getString("id");
        String name = rs.getString("name");
        double price = rs.getBigDecimal("base_price").doubleValue();
        String category = rs.getString("category");
        return switch (category) {
            case "PHYSICAL" -> new PhysicalProduct(id, name, price,
                    rs.getBigDecimal("weight_kg").doubleValue(), rs.getInt("stock"));
            case "DIGITAL" -> new DigitalProduct(id, name, price, rs.getBigDecimal("file_size_mb").doubleValue());
            case "SUBSCRIPTION" -> new SubscriptionProduct(id, name, price,
                    SubscriptionProduct.BillingCycle.valueOf(rs.getString("billing_cycle")));
            default -> throw new IllegalStateException("Unknown product category in database: " + category);
        };
    }
}
