import java.util.List;

//Testing cases demonstrating inheritance, interfaces and polymorphism
//Composition and receipts are also tested. Plain Java, so no JUnit download is needed.
public class ShopTests {

    interface Check {
        void run() throws Exception;
    }

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        test("Inheritance: each product type extends Product with its own category", () -> {
            Product physical = new PhysicalProduct("P1", "Mouse", 1000, 0.2, 10);
            Product digital = new DigitalProduct("D1", "eBook", 500, 10);
            Product sub = new SubscriptionProduct("S1", "Storage", 450, SubscriptionProduct.BillingCycle.MONTHLY);
            assertEquals("Physical", physical.getCategory());
            assertEquals("Digital", digital.getCategory());
            assertEquals("Subscription", sub.getCategory());
            assertTrue(physical.requiresShipping());
            assertTrue(!digital.requiresShipping() && !sub.requiresShipping());
        });

        test("Polymorphism: getPrice() behaves differently per subclass", () -> {
            List<Product> products = List.of(
                    new PhysicalProduct("P1", "Mouse", 1000, 0.2, 10),
                    new DigitalProduct("D1", "eBook", 500, 10),
                    new SubscriptionProduct("S1", "Storage", 450, SubscriptionProduct.BillingCycle.YEARLY));
            double[] expected = {1000, 500, 4590};
            for (int i = 0; i < products.size(); i++) {
                assertEquals(expected[i], products.get(i).getPrice());
            }
        });

        test("Interface: both PaymentMethod implementations approve a valid payment", () -> {
            Customer c = customer();
            List<PaymentMethod> methods = List.of(
                    new MpesaPayment("0712345678"),
                    new CardPayment("Test User", "4111111111111111", "12/30"));
            for (PaymentMethod m : methods) {
                assertTrue(m.pay(1000, c) != null);
            }
        });

        test("Interface: invalid M-Pesa number, bad card and expired card are declined", () -> {
            Customer c = customer();
            assertThrows(OrderException.class, () -> new MpesaPayment("12345").pay(500, c));
            assertThrows(OrderException.class,
                    () -> new CardPayment("Test User", "4111111111111112", "12/30").pay(500, c));
            assertThrows(OrderException.class,
                    () -> new CardPayment("Test User", "4111111111111111", "01/20").pay(500, c));
        });

        test("Interface: DeliveryMethod costs differ by implementation", () -> {
            List<CartItem> items = List.of(new CartItem(new PhysicalProduct("P1", "Box", 100, 2, 5), 1));
            assertEquals(370, new StandardDelivery().cost(items));
            assertEquals(800, new ExpressDelivery().cost(items));
        });

        test("Interface: DiscountPolicy rules (bulk threshold and seasonal rate)", () -> {
            ShoppingCart small = new ShoppingCart();
            small.add(new PhysicalProduct("P1", "Pen", 1000, 0.1, 50), 4);
            assertEquals(0, new BulkDiscount().calculate(small));

            ShoppingCart big = new ShoppingCart();
            big.add(new PhysicalProduct("P1", "Pen", 1000, 0.1, 50), 5);
            assertEquals(350, new BulkDiscount().calculate(big));
            assertEquals(500, new SeasonalDiscount("Sale", 0.10).calculate(big));
        });

        test("Checkout: reduces stock, clears cart, marks order PAID, totals correctly", () -> {
            Customer c = customer();
            PhysicalProduct p = new PhysicalProduct("P1", "Mouse", 1000, 0.5, 10);
            c.getCart().add(p, 3);
            Order order = new OrderService().checkout(c, new StandardDelivery(),
                    new MpesaPayment("0712345678"), null);
            assertEquals(7, p.getStock());
            assertTrue(c.getCart().isEmpty());
            assertEquals(Order.Status.PAID.name(), order.getStatus().name());
            assertEquals(3000 + 250 + 60 * 1.5, order.total());
        });

        test("Checkout: discount policy is applied to the order total", () -> {
            Customer c = customer();
            c.getCart().add(new PhysicalProduct("P1", "Pen", 1000, 0.1, 50), 5);
            Order order = new OrderService().checkout(c, new StandardDelivery(),
                    new MpesaPayment("0712345678"), new BulkDiscount());
            assertEquals(350, order.getDiscount());
            assertEquals(5000 - 350 + 250 + 60 * 0.5, order.total());
        });

        test("Checkout: digital-only order has no delivery fee", () -> {
            Customer c = customer();
            c.getCart().add(new DigitalProduct("D1", "eBook", 500, 10), 1);
            Order order = new OrderService().checkout(c, new ExpressDelivery(),
                    new CardPayment("Test User", "4111111111111111", "12/30"), null);
            assertEquals(0, order.getDeliveryFee());
            assertEquals(500, order.total());
        });

        test("Checkout: not enough stock is refused", () -> {
            Customer c = customer();
            c.getCart().add(new PhysicalProduct("P1", "Chair", 9000, 9, 2), 3);
            assertThrows(OrderException.class, () -> new OrderService().checkout(
                    c, new StandardDelivery(), new MpesaPayment("0712345678"), null));
        });

        test("Checkout: failed payment keeps cart and stock untouched", () -> {
            Customer c = customer();
            PhysicalProduct p = new PhysicalProduct("P1", "Mouse", 1000, 0.5, 10);
            c.getCart().add(p, 2);
            assertThrows(OrderException.class, () -> new OrderService().checkout(
                    c, new StandardDelivery(), new MpesaPayment("bad"), null));
            assertEquals(10, p.getStock());
            assertTrue(!c.getCart().isEmpty());
        });

        test("Composition: a customer owns a cart and keeps the orders placed", () -> {
            Customer c = customer();
            c.getCart().add(new DigitalProduct("D1", "eBook", 500, 10), 1);
            Order order = new OrderService().checkout(c, null, new MpesaPayment("0712345678"), null);
            assertEquals(1, c.getOrderHistory().size());
            assertTrue(order.getItems().size() == 1 && order.getPaymentMethod().getName().equals("M-Pesa"));
        });

        test("Receipt: shows the order id, payment method and total", () -> {
            Customer c = customer();
            c.getCart().add(new DigitalProduct("D1", "eBook", 500, 10), 1);
            Order order = new OrderService().checkout(c, null,
                    new CardPayment("Test User", "4111111111111111", "12/30"), null);
            String receipt = ReceiptGenerator.receipt(order);
            assertTrue(receipt.contains(order.getId()) && receipt.contains("Card") && receipt.contains("KES 500.00"));
        });

        test("Registry: duplicate email is refused", () -> {
            CustomerRegistry registry = new CustomerRegistry();
            registry.register("A", "a@example.com", "0700000000");
            assertThrows(IllegalArgumentException.class,
                    () -> registry.register("B", "A@example.com", "0700000001"));
        });

        System.out.println();
        System.out.println("Passed: " + passed + "  Failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static Customer customer() {
        return new Customer("CUS-T", "Test User", "test@example.com", "0712345678");
    }

    private static void test(String name, Check check) {
        try {
            check.run();
            passed++;
            System.out.println("PASS  " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("FAIL  " + name + "  -> " + t);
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

