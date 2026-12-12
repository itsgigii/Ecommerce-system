import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

// Plain JDBC implementation for "orders" and "order_items".
// The strategy objects (payment, delivery) are stored as short codes and rebuilt on load.
public class JdbcOrderRepository implements OrderRepository {

    @Override
    public void saveCheckout(Order order) {
        try (Connection conn = Database.getConnection()) {
            conn.setAutoCommit(false); // start the transaction
            try {
                insertOrder(conn, order);
                insertItems(conn, order);
                reduceStock(conn, order);
                conn.commit();
            } catch (SQLException e) {
                rollbackQuietly(conn);
                throw new DataAccessException("Could not save order " + order.getId(), e);
            } catch (RuntimeException e) { // e.g. OrderException for insufficient stock
                rollbackQuietly(conn);
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error while saving order " + order.getId(), e);
        }
    }

    private void insertOrder(Connection conn, Order order) throws SQLException {
        String sql = "INSERT INTO orders (id, customer_id, subtotal, discount, discount_label, delivery_type, "
                + "delivery_fee, payment_type, payment_ref, status, total, placed_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, order.getId());
            ps.setString(2, order.getCustomer().getId());
            ps.setBigDecimal(3, Database.toDecimal(order.getSubtotal()));
            ps.setBigDecimal(4, Database.toDecimal(order.getDiscount()));
            ps.setString(5, order.getDiscountLabel());
            if (order.getDelivery() == null) {
                ps.setNull(6, Types.VARCHAR);
            } else {
                ps.setString(6, deliveryCode(order.getDelivery()));
            }
            ps.setBigDecimal(7, Database.toDecimal(order.getDeliveryFee()));
            ps.setString(8, paymentCode(order.getPaymentMethod()));
            ps.setString(9, order.getPaymentRef());
            ps.setString(10, order.getStatus().name());
            ps.setBigDecimal(11, Database.toDecimal(order.total()));
            ps.setTimestamp(12, Timestamp.valueOf(order.getPlacedAt()));
            ps.executeUpdate();
        }
    }

    private void insertItems(Connection conn, Order order) throws SQLException {
        String sql = "INSERT INTO order_items (order_id, product_id, quantity, unit_price, line_total) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (CartItem item : order.getItems()) {
                ps.setString(1, order.getId());
                ps.setString(2, item.getProduct().getId());
                ps.setInt(3, item.getQuantity());
                ps.setBigDecimal(4, Database.toDecimal(item.getProduct().getPrice()));
                ps.setBigDecimal(5, Database.toDecimal(item.lineTotal()));
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    // The WHERE stock >= ? guard makes the check and the update one atomic step,
    // so two customers can never buy the last item at the same time.
    private void reduceStock(Connection conn, Order order) throws SQLException {
        String sql = "UPDATE products SET stock = stock - ? WHERE id = ? AND stock >= ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (CartItem item : order.getItems()) {
                if (item.getProduct() instanceof PhysicalProduct) {
                    ps.setInt(1, item.getQuantity());
                    ps.setString(2, item.getProduct().getId());
                    ps.setInt(3, item.getQuantity());
                    if (ps.executeUpdate() == 0) {
                        throw new OrderException("Not enough stock for " + item.getProduct().getName());
                    }
                }
            }
        }
    }

    @Override
    public void updateStatus(String orderId, Order.Status status) {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE orders SET status = ? WHERE id = ?")) {
            ps.setString(1, status.name());
            ps.setString(2, orderId);
            if (ps.executeUpdate() == 0) {
                throw new DataAccessException("No saved order with id " + orderId);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not update status of order " + orderId, e);
        }
    }

    @Override
    public List<Order> findAll(Function<String, Customer> customerLookup, Function<String, Product> productLookup) {
        String ordersSql = "SELECT id, customer_id, subtotal, discount, discount_label, delivery_type, delivery_fee, "
                + "payment_type, payment_ref, status, placed_at FROM orders "
                + "ORDER BY CAST(SUBSTRING(id, 5) AS UNSIGNED)";
        String itemsSql = "SELECT order_id, product_id, quantity FROM order_items ORDER BY id";
        List<Order> orders = new ArrayList<>();
        try (Connection conn = Database.getConnection()) {
            Map<String, List<CartItem>> itemsByOrder = new HashMap<>();
            try (PreparedStatement ps = conn.prepareStatement(itemsSql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    itemsByOrder.computeIfAbsent(rs.getString("order_id"), k -> new ArrayList<>())
                            .add(new CartItem(productLookup.apply(rs.getString("product_id")), rs.getInt("quantity")));
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(ordersSql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String id = rs.getString("id");
                    String deliveryType = rs.getString("delivery_type");
                    orders.add(new Order(id,
                            customerLookup.apply(rs.getString("customer_id")),
                            itemsByOrder.getOrDefault(id, new ArrayList<>()),
                            rs.getBigDecimal("subtotal").doubleValue(),
                            rs.getBigDecimal("discount").doubleValue(),
                            rs.getString("discount_label"),
                            deliveryType == null ? null : deliveryFrom(deliveryType),
                            rs.getBigDecimal("delivery_fee").doubleValue(),
                            new RecordedPayment(paymentName(rs.getString("payment_type"))),
                            rs.getString("payment_ref"),
                            rs.getTimestamp("placed_at").toLocalDateTime(),
                            Order.Status.valueOf(rs.getString("status"))));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load orders", e);
        }
        return orders;
    }

    @Override
    public int lastOrderNumber() {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(id, 5) AS UNSIGNED)), 0) FROM orders";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the last order number", e);
        }
    }

    // ---- code <-> object mapping. A new payment or delivery class needs one line here and in the ENUM. ----

    private static String paymentCode(PaymentMethod method) {
        return switch (method.getName()) {
            case "M-Pesa" -> "MPESA";
            case "Card" -> "CARD";
            default -> throw new IllegalArgumentException("No database mapping for payment method " + method.getName());
        };
    }

    private static String paymentName(String code) {
        return switch (code) {
            case "MPESA" -> "M-Pesa";
            case "CARD" -> "Card";
            default -> throw new IllegalStateException("Unknown payment type in database: " + code);
        };
    }

    private static String deliveryCode(DeliveryMethod method) {
        if (method instanceof StandardDelivery) {
            return "STANDARD";
        }
        if (method instanceof ExpressDelivery) {
            return "EXPRESS";
        }
        throw new IllegalArgumentException("No database mapping for delivery method " + method.getName());
    }

    private static DeliveryMethod deliveryFrom(String code) {
        return switch (code) {
            case "STANDARD" -> new StandardDelivery();
            case "EXPRESS" -> new ExpressDelivery();
            default -> throw new IllegalStateException("Unknown delivery type in database: " + code);
        };
    }

    private static void rollbackQuietly(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException ignored) {
            // the original error is the one worth reporting
        }
    }
}
