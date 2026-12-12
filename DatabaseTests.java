import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

// Integration tests for the JDBC layer (plain Java like ShopTests, no JUnit needed).
// They use a real MySQL database, so db.properties must be set up first.
// Every test row uses an id starting with "T-" and is deleted again, so your own data is not touched.
public class DatabaseTests {

    interface Check {
        void run() throws Exception;
    }

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        try {
            cleanUp();
        } catch (RuntimeException e) {
            System.out.println("Cannot run database tests: " + e.getMessage());
            System.exit(1);
        }

        test("Connection: the database answers a simple query", () -> {
            try (Connection c = Database.getConnection();
                 PreparedStatement ps = c.prepareStatement("SELECT 1");
                 ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next() && rs.getInt(1) == 1);
            }
        });

        test("Products: all three categories are saved and loaded back with the same values", () -> {
            ProductRepository repo = new JdbcProductRepository();
            repo.save(new PhysicalProduct("T-P1", "Test Mouse", 1450.50, 0.25, 7));
            repo.save(new DigitalProduct("T-D1", "Test eBook", 1200, 18.5));
            repo.save(new SubscriptionProduct("T-S1", "Test Plan", 450, SubscriptionProduct.BillingCycle.YEARLY));

            Catalogue catalogue = new Catalogue(repo);
            PhysicalProduct p = (PhysicalProduct) catalogue.find("T-P1");
            assertEquals(1450.50, p.getPrice());
            assertEquals(7, p.getStock());
            assertEquals(0.25, p.getWeightKg());
            assertEquals(18.5, ((DigitalProduct) catalogue.find("T-D1")).getFileSizeMb());
            Product s = catalogue.find("T-S1");
            assertEquals(4590.0, s.getPrice());   // 450 x 12 months, 15% yearly discount
            assertEquals("Subscription", s.getCategory());
        });

        test("Products: saving a duplicate id is rejected by the database", () -> {
            Catalogue catalogue = new Catalogue(new JdbcProductRepository());
            // not in memory -> goes to the database -> primary key violation
            assertThrows(DataAccessException.class,
                    () -> new JdbcProductRepository().save(new DigitalProduct("T-D1", "Again", 10, 1)));
            assertTrue(catalogue.find("T-D1") != null);
        });

        test("Customers: saved customers are reloaded and numbering continues after them", () -> {
            CustomerRepository repo = new JdbcCustomerRepository();
            repo.save(new Customer("T-CUS-1", "Test Buyer", "t-buyer@example.com", "0712345678"));
            CustomerRegistry registry = new CustomerRegistry(repo);
            assertTrue(registry.findByEmail("T-BUYER@example.com").isPresent());
            assertTrue(registry.findById("T-CUS-1").isPresent());
            assertThrows(IllegalArgumentException.class,
                    () -> registry.register("Dup", "t-buyer@example.com", "0700000000"));
        });

        test("Checkout: order, items and stock reduction are saved together and reload correctly", () -> {
            Fixture f = new Fixture();
            f.customer.getCart().add(f.catalogue.find("T-P1"), 2);
            f.customer.getCart().add(f.catalogue.find("T-D1"), 1);
            Order order = f.orders.checkout(f.customer, new ExpressDelivery(),
                    new MpesaPayment("0712345678"), new BulkDiscount());

            assertEquals(5, ((PhysicalProduct) f.catalogue.find("T-P1")).getStock());   // memory
            assertEquals(5, storedStock("T-P1"));                                      // database

            // A brand new "session": everything is loaded from MySQL again
            Fixture again = new Fixture();
            assertEquals(1, again.customer.getOrderHistory().size());
            Order loaded = again.customer.getOrderHistory().get(0);
            assertEquals(order.getId(), loaded.getId());
            assertEquals(order.total(), loaded.total());
            assertEquals(2, loaded.getItems().size());
            assertEquals("M-Pesa", loaded.getPaymentMethod().getName());
            assertEquals(order.getPaymentRef(), loaded.getPaymentRef());
            assertEquals("Express delivery", loaded.getDelivery().getName());
            assertEquals(Order.Status.PAID, loaded.getStatus());
            assertTrue(ReceiptGenerator.receipt(loaded).contains(order.getId()));
        });

        test("Status: a status change is saved, and going backwards is refused", () -> {
            Fixture f = new Fixture();
            Order order = f.customer.getOrderHistory().get(0);
            f.orders.updateStatus(order, Order.Status.SHIPPED);
            assertEquals(Order.Status.SHIPPED, new Fixture().customer.getOrderHistory().get(0).getStatus());
            assertThrows(IllegalStateException.class, () -> f.orders.updateStatus(order, Order.Status.PAID));
        });

        test("Transaction: if stock is short in the database, NOTHING is saved (rollback)", () -> {
            Fixture f = new Fixture();
            int ordersBefore = storedOrderCount();
            int stockBefore = storedStock("T-P1");
            // Another user/process buys the remaining stock behind this app's back
            execute("UPDATE products SET stock = 0 WHERE id = 'T-P1'");
            f.customer.getCart().add(f.catalogue.find("T-P1"), 1);   // memory still believes stock is available
            assertThrows(OrderException.class, () -> f.orders.checkout(f.customer, new StandardDelivery(),
                    new MpesaPayment("0712345678"), null));
            assertEquals(ordersBefore, storedOrderCount());
            assertEquals(0, storedStock("T-P1"));
            assertEquals(stockBefore, ((PhysicalProduct) f.catalogue.find("T-P1")).getStock()); // memory untouched
            assertTrue(!f.customer.getCart().isEmpty());                                         // cart kept
        });

        try {
            cleanUp();
        } catch (RuntimeException e) {
            System.out.println("Clean-up failed: " + e.getMessage());
        }
        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    // A fresh "application start": everything is read from the database
    private static class Fixture {
        final Catalogue catalogue = new Catalogue(new JdbcProductRepository());
        final CustomerRegistry registry = new CustomerRegistry(new JdbcCustomerRepository());
        final OrderService orders = new OrderService(new JdbcOrderRepository(), registry, catalogue);
        final Customer customer = registry.findById("T-CUS-1").orElseThrow();
    }

    private static int storedStock(String productId) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT stock FROM products WHERE id = ?")) {
            ps.setString(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static int storedOrderCount() throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM orders WHERE customer_id LIKE 'T-%'");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static void execute(String sql) throws SQLException {
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.executeUpdate();
        }
    }

    private static void cleanUp() {
        try {
            execute("DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE customer_id LIKE 'T-%')");
            execute("DELETE FROM orders WHERE customer_id LIKE 'T-%'");
            execute("DELETE FROM customers WHERE id LIKE 'T-%'");
            execute("DELETE FROM products WHERE id LIKE 'T-%'");
        } catch (SQLException e) {
            throw new DataAccessException(e.getMessage(), e);
        }
    }

    private static void test(String name, Check check) {
        try {
            check.run();
            passed++;
            System.out.println("PASS  " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("FAIL  " + name + "  ->  " + t);
        }
    }

    private static void assertTrue(boolean condition) {
        if (!condition) {
            throw new AssertionError("condition was false");
        }
    }

    private static void assertEquals(Object expected, Object actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError("expected " + expected + " but got " + actual);
        }
    }

    private static void assertEquals(double expected, double actual) {
        if (Math.abs(expected - actual) > 0.001) {
            throw new AssertionError("expected " + expected + " but got " + actual);
        }
    }

    private static void assertThrows(Class<? extends Throwable> type, Check check) {
        try {
            check.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                return;
            }
            throw new AssertionError("expected " + type.getSimpleName() + " but got " + t);
        }
        throw new AssertionError("expected " + type.getSimpleName() + " but nothing was thrown");
    }
}
