import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.UUID;

// Payment method 2: card (checks the card number with the Luhn algorithm and the expiry date)
public class CardPayment implements PaymentMethod {

    private final String holder;
    private final String cardNumber;
    private final String expiry;

    public CardPayment(String holder, String cardNumber, String expiry) {
        this.holder = holder;
        this.cardNumber = cardNumber == null ? "" : cardNumber.replaceAll("\\s", "");
        this.expiry = expiry;
    }

    @Override
    public String pay(double amount, Customer customer) {
        if (holder == null || holder.isBlank()) {
            throw new OrderException("Card holder name is required");
        }
        if (!cardNumber.matches("\\d{16}") || !passesLuhn(cardNumber)) {
            throw new OrderException("Card number is not valid");
        }
        if (isExpired()) {
            throw new OrderException("Card has expired or the expiry date is invalid");
        }
        return "CD" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    @Override
    public String getName() {
        return "Card";
    }

    private boolean isExpired() {
        try {
            YearMonth exp = YearMonth.parse(expiry, DateTimeFormatter.ofPattern("MM/yy"));
            return exp.isBefore(YearMonth.now());
        } catch (DateTimeParseException | NullPointerException e) {
            return true;
        }
    }

    private boolean passesLuhn(String digits) {
        int sum = 0;
        boolean doubleIt = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (doubleIt) {
                d *= 2;
                if (d > 9) {
                    d -= 9;
                }
            }
            sum += d;
            doubleIt = !doubleIt;
        }
        return sum % 10 == 0;
    }
}