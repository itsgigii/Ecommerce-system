import java.time.format.DateTimeFormatter;

//Generating order summaries and receipts
public class ReceiptGenerator {

    private static final String LINE = "-".repeat(62);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private ReceiptGenerator() {
    }

    public static String orderSummary(Order order) {
        StringBuilder sb = new StringBuilder();
        sb.append("ORDER SUMMARY  ").append(order.getId()).append(System.lineSeparator());
        sb.append("Customer : ").append(order.getCustomer().getName()).append(System.lineSeparator());
        sb.append("Status   : ").append(order.getStatus()).append(System.lineSeparator());
        sb.append(LINE).append(System.lineSeparator());
        appendItems(sb, order);
        appendTotals(sb, order);
        return sb.toString();
    }

    public static String receipt(Order order) {
        StringBuilder sb = new StringBuilder();
        sb.append("=".repeat(62)).append(System.lineSeparator());
        sb.append(center("SAVANNA MART - OFFICIAL RECEIPT")).append(System.lineSeparator());
        sb.append("=".repeat(62)).append(System.lineSeparator());
        sb.append("Receipt for : ").append(order.getId()).append(System.lineSeparator());
        sb.append("Date        : ").append(order.getPlacedAt().format(STAMP)).append(System.lineSeparator());
        sb.append("Customer    : ").append(order.getCustomer().getName())
                .append(" <").append(order.getCustomer().getEmail()).append(">").append(System.lineSeparator());
        sb.append(LINE).append(System.lineSeparator());
        appendItems(sb, order);
        appendTotals(sb, order);
        sb.append(LINE).append(System.lineSeparator());
        sb.append("Paid with   : ").append(order.getPaymentMethod().getName())
                .append("  [ref ").append(order.getPaymentRef()).append("]").append(System.lineSeparator());
        if (order.getDelivery() == null) {
            sb.append("Delivery    : Instant digital delivery").append(System.lineSeparator());
        } else {
            sb.append("Delivery    : ").append(order.getDelivery().getName())
                    .append(" (about ").append(order.getDelivery().estimatedDays()).append(" day(s))")
                    .append(System.lineSeparator());
        }
        for (CartItem item : order.getItems()) {
            if (item.getProduct() instanceof DigitalProduct d) {
                sb.append("Download    : ").append(d.getName()).append(" -> ").append(d.downloadLink())
                        .append(System.lineSeparator());
            }
        }
        sb.append("=".repeat(62)).append(System.lineSeparator());
        sb.append(center("Asante for shopping with us!")).append(System.lineSeparator());
        return sb.toString();
    }

    private static void appendItems(StringBuilder sb, Order order) {
        for (CartItem item : order.getItems()) {
            sb.append(String.format("%-30s x%-3d %22s%n",
                    item.getProduct().getName(), item.getQuantity(), Money.format(item.lineTotal())));
        }
        sb.append(LINE).append(System.lineSeparator());
    }

    private static void appendTotals(StringBuilder sb, Order order) {
        sb.append(String.format("%-44s %17s%n", "Subtotal", Money.format(order.getSubtotal())));
        if (order.getDiscount() > 0) {
            sb.append(String.format("%-44s %17s%n", "Discount: " + trim(order.getDiscountLabel(), 34),
                    "-" + Money.format(order.getDiscount())));
        }
        sb.append(String.format("%-44s %17s%n", "Delivery", Money.format(order.getDeliveryFee())));
        sb.append(String.format("%-44s %17s%n", "TOTAL", Money.format(order.total())));
    }

    private static String trim(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 3) + "...";
    }

    private static String center(String text) {
        int pad = Math.max(0, (62 - text.length()) / 2);
        return " ".repeat(pad) + text;
    }
}
