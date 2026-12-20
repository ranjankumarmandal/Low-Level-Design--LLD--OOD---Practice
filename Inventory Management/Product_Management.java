
import java.util.*;

class Product {

    private final String productId;
    private final String productName;
    private final double price;
    private int quantity;

    public Product(String productId, String productName,
                   double price, int quantity) {

        if (productId == null || productId.isBlank()) {
            throw new IllegalArgumentException("Invalid product ID");
        }

        if (productName == null || productName.isBlank()) {
            throw new IllegalArgumentException("Invalid product name");
        }

        if (price < 0 || quantity < 0) {
            throw new IllegalArgumentException("Invalid price or quantity");
        }

        this.productId = productId;
        this.productName = productName;
        this.price = price;
        this.quantity = quantity;
    }

    public String getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public double getPrice() {
        return price;
    }

    public int getQuantity() {
        return quantity;
    }

    public void addStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Invalid quantity");
        }

        this.quantity = Math.addExact(this.quantity, quantity);
    }

    public void reduceStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Invalid quantity");
        }

        if (this.quantity < quantity) {
            throw new IllegalStateException("Insufficient stock");
        }

        this.quantity -= quantity;
    }

    @Override
    public String toString() {
        return "Product{" +
                "productId='" + productId + '\'' +
                ", productName='" + productName + '\'' +
                ", price=" + price +
                ", quantity=" + quantity +
                '}';
    }
}

class InventoryManager {

    private final Map<String, Product> products;

    public InventoryManager() {
        this.products = new HashMap<>();
    }

    public void addProduct(Product product) {
        if (products.containsKey(product.getProductId())) {
            throw new IllegalArgumentException("Product already exists");
        }

        products.put(product.getProductId(), product);
    }

    public Product getProduct(String productId) {
        Product product = products.get(productId);

        if (product == null) {
            throw new NoSuchElementException("Product not found");
        }

        return product;
    }

    public void addStock(String productId, int quantity) {
        Product product = getProduct(productId);
        product.addStock(quantity);
    }

    public boolean checkAvailability(String productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Invalid quantity");
        }

        Product product = getProduct(productId);
        return product.getQuantity() >= quantity;
    }

    public void sellProduct(String productId, int quantity) {
        Product product = getProduct(productId);

        if (!checkAvailability(productId, quantity)) {
            throw new IllegalStateException("Insufficient stock");
        }

        product.reduceStock(quantity);

        double totalAmount = product.getPrice() * quantity;

        System.out.println("Sale successful");
        System.out.println("Product: " + product.getProductName());
        System.out.println("Quantity sold: " + quantity);
        System.out.println("Total amount: " + totalAmount);
        System.out.println("Remaining stock: " + product.getQuantity());
    }

    public void displayInventory() {
        for (Product product : products.values()) {
            System.out.println(product);
        }
    }
}

public class Main {

    public static void main(String[] args) {

        InventoryManager inventoryManager = new InventoryManager();

        Product laptop = new Product("P101", "Laptop", 50000, 10);
        Product mobile = new Product("P102", "Mobile", 20000, 20);

        inventoryManager.addProduct(laptop);
        inventoryManager.addProduct(mobile);

        inventoryManager.displayInventory();

        System.out.println(
                "Laptop available: " +
                        inventoryManager.checkAvailability("P101", 5)
        );

        inventoryManager.sellProduct("P101", 3);

        inventoryManager.addStock("P101", 5);

        inventoryManager.displayInventory();

        try {
            inventoryManager.sellProduct("P101", 100);
        } catch (IllegalStateException e) {
            System.out.println("Sale failed: " + e.getMessage());
        }
    }
}