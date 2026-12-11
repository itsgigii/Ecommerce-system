// Working demonstration of product registration and order processing.
// Demonstration of two payment methods (M-Pesa in orders 1 and 3, card in order 2).
public class StoreApp {

    public static void main(String[] args) {
        //Add different product categories to the catalogue
        Catalogue catalogue = new Catalogue();
        catalogue.add(new PhysicalProduct("P-101", "Wireless Mouse", 1_450, 0.2, 40));
        catalogue.add(new PhysicalProduct("P-102", "Bluetooth Speaker", 4_200, 0.8, 15));
        catalogue.add(new PhysicalProduct("P-103", "Ergonomic Office Chair", 18_900, 9.5, 4));
        catalogue.add(new DigitalProduct("D-201", "Java Masterclass eBook", 1_200, 18.5));
        catalogue.add(new DigitalProduct("D-202", "Stock Photo Bundle", 2_500, 640));
        catalogue.add(new SubscriptionProduct("S-301", "Cloud Storage 100GB", 450,
                SubscriptionProduct.BillingCycle.YEARLY));
        catalogue.add(new SubscriptionProduct("S-302", "Streaming Plus", 800,
                SubscriptionProduct.BillingCycle.MONTHLY));

        //Display product details and prices
        heading("PRODUCT CATALOGUE");
        System.out.println(catalogue.display());

        // Registering customers
        CustomerRegistry registry = new CustomerRegistry();
        Customer mumbi = registry.register("Mumbi Otieno", "mumbi@example.com", "0712345678");
        Customer brian = registry.register("Brian Wanjala", "brian@example.com", "0722000111");

        heading("CUSTOMER REGISTRATION");
        System.out.println("Registered: " + mumbi.getId() + "  " + mumbi.getName() + "  " + mumbi.getEmail());
        System.out.println("Registered: " + brian.getId() + "  " + brian.getName() + "  " + brian.getEmail());

        OrderService orders = new OrderService();

        //cart, discount, payment, delivery and receipt
        heading("ORDER 1: Mumbi pays with M-Pesa (mixed cart, bulk discount, express delivery)");
        ShoppingCart cart = mumbi.getCart();
        cart.add(catalogue.find("P-101"), 2);
        cart.add(catalogue.find("P-102"), 1);
        cart.add(catalogue.find("D-201"), 1);
        cart.add(catalogue.find("S-301"), 1);
        System.out.println(cart.display());
        System.out.println();
        Order first = orders.checkout(mumbi, new ExpressDelivery(),
                new MpesaPayment("0712345678"), new BulkDiscount());
        System.out.println(ReceiptGenerator.receipt(first));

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

        heading("FAILED PAYMENT HANDLING");
        mumbi.getCart().add(catalogue.find("P-102"), 1);
        try {
            orders.checkout(mumbi, new StandardDelivery(), new MpesaPayment("12345"), null);
        } catch (OrderException e) {
            System.out.println("Payment failed: " + e.getMessage());
            System.out.println("Cart kept for retry:");
            System.out.println(mumbi.getCart().display());
        }

        System.out.println();
        System.out.println("Orders placed: " + orders.getOrders().size());
    }

    private static void heading(String text) {
        System.out.println();
        System.out.println(">>> " + text);
        System.out.println();
    }
}