// Digital products: no shipping and no stock limit, the customer gets a download link
public class DigitalProduct extends Product {

    private final double fileSizeMb;

    public DigitalProduct(String id, String name, double price, double fileSizeMb) {
        super(id, name, price);
        this.fileSizeMb = fileSizeMb;
    }

    public double getFileSizeMb() {
        return fileSizeMb;
    }

    public String downloadLink() {
        return "https://downloads.example.com/" + getId().toLowerCase();
    }

    @Override
    public String getCategory() {
        return "Digital";
    }

    @Override
    public boolean requiresShipping() {
        return false;
    }

    @Override
    public String fulfilmentNote() {
        return "Instant download (" + fileSizeMb + " MB)";
    }
}
