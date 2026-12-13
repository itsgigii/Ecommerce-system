import java.util.List;

// Database-backed version of StoreApp: same domain classes and the same checkout, but the catalogue,
// customers and orders are loaded from and saved to MySQL, so they are still there on the next run.
public class StoreAppDb {

    public static void main(String[] args) {
        try {
            run();
        } catch (DataAccessException e) {
            System.err.println("Database problem: " + e.getMessage());
            if (e.getCause() != null) {
                System.err.println("Cause: " + e.getCause().getMessage());
            }
            System.err.println("Check that MySQL is running, db.properties is filled in, "
                    + "and database/01 and 02 were run.");
        }
    }

    private static void run() {
        // Catalogue is loaded from the database; the first run (empty table) saves the starter products
        Catalogue catalogue = new Catalogue(new JdbcProductRepository());
        if (catalogue.isEmpty()) {
            seedCatalogue(catalogue);
        }
        heading("PRODUCT CATALOGUE (loaded from MySQL)");
        System.out.println(catalogue.display());

        // Customers and saved orders are loaded too
        CustomerRegistry registry = new CustomerRegistry(new JdbcCustomerRepository());
        OrderService orders = new OrderService(new JdbcOrderRepository(), registry, catalogue);
        System.out.println("Orders already stored in the database: " + orders.getOrders().size());

        heading("CUSTOMER REGISTRATION");
        Customer mumbi = registry.findByEmail("mumbi@example.com")
                .orElseGet(() -> registry.register("Mumbi Otieno", "mumbi@example.com", "0712345678"));
        Customer brian = registry.findByEmail("brian@example.com")
                .orElseGet(() -> registry.register("Brian Wanjala", "brian@example.com", "0722000111"));
        System.out.println(mumbi.getId() + "  " + mumbi.getName() + "  (" + mumbi.getOrderHistory().size() + " earlier orders)");
        System.out.println(brian.getId() + "  " + brian.getName() + "  (" + brian.getOrderHistory().size() + " earlier orders)");

        heading("ORDER 1: Mumbi pays with M-Pesa (mixed cart, bulk discount, express delivery)");
        ShoppingCart cart = mumbi.getCart();
        cart.add(catalogue.find("P-101"), 2);
        cart.add(catalogue.find("P-102"), 1);
        cart.add(catalogue.find("D-201"), 1);
        cart.add(catalogue.find("S-301"), 1);
        System.out.println(cart.display());
        System.out.println();
        try {
            Order first = orders.checkout(mumbi, new ExpressDelivery(),
                    new MpesaPayment("0712345678"), new BulkDiscount());
            System.out.println(ReceiptGenerator.receipt(first));

            // Status changes are saved as well
            orders.updateStatus(first, Order.Status.SHIPPED);
            System.out.println("Order " + first.getId() + " is now " + first.getStatus() + " (saved)");

            heading("ORDER 2: Brian pays by card (digital only, so no delivery fee)");
            brian.getCart().add(catalogue.find("D-202"), 1);
            brian.getCart().add(catalogue.find("S-302"), 1);
            Order second = orders.checkout(brian, new StandardDelivery(),
                    new CardPayment("Brian Wanjala", "4111 1111 1111 1111", "12/30"),
                    new SeasonalDiscount("December Festive Sale", 0.10));
            System.out.println(ReceiptGenerator.receipt(second));

            heading("ORDER 3: Brian buys a chair, standard delivery, no discount");
            brian.getCart().add(catalogue.find("P-103"), 1);
            Order third = orders.checkout(brian, new StandardDelivery(), new MpesaPayment("0722000111"), null);
            System.out.println(ReceiptGenerator.orderSummary(third));
        } catch (OrderException e) {
            System.out.println("Order not completed: " + e.getMessage());
            System.out.println("(The demo stock is limited. Run database/03_reset_data.sql to start over.)");
        }

        heading("FAILED PAYMENT HANDLING");
        mumbi.getCart().clear();
        mumbi.getCart().add(catalogue.find("P-102"), 1);
        try {
            orders.checkout(mumbi, new StandardDelivery(), new MpesaPayment("12345"), null);
        } catch (OrderException e) {
            System.out.println("Payment failed: " + e.getMessage());
            System.out.println("Cart kept for retry:");
            System.out.println(mumbi.getCart().display());
        }

        heading("ORDER HISTORY (from MySQL)");
        for (Order order : orders.getOrders()) {
            System.out.printf("%-9s %-14s %-9s %14s%n", order.getId(), order.getCustomer().getName(),
                    order.getStatus(), Money.format(order.total()));
        }
        System.out.println();
        System.out.println("Orders in the database: " + orders.getOrders().size());
    }

    private static void seedCatalogue(Catalogue catalogue) {
        List<Product> starter = List.of(
                new PhysicalProduct("P-101", "Wireless Mouse", 1_450, 0.2, 40),
                new PhysicalProduct("P-102", "Bluetooth Speaker", 4_200, 0.8, 15),
                new PhysicalProduct("P-103", "Ergonomic Office Chair", 18_900, 9.5, 4),
                new DigitalProduct("D-201", "Java Masterclass eBook", 1_200, 18.5),
                new DigitalProduct("D-202", "Stock Photo Bundle", 2_500, 640),
                new SubscriptionProduct("S-301", "Cloud Storage 100GB", 450, SubscriptionProduct.BillingCycle.YEARLY),
                new SubscriptionProduct("S-302", "Streaming Plus", 800, SubscriptionProduct.BillingCycle.MONTHLY));
        for (Product product : starter) {
            catalogue.add(product);
        }
        System.out.println("Empty database: saved " + starter.size() + " starter products.");
    }

    private static void heading(String text) {
        System.out.println();
        System.out.println(">>> " + text);
        System.out.println();
    }
}
