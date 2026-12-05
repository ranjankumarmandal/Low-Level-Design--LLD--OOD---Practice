
import java.util.*;

enum TransactionType {
    EARN,
    REDEEM
}

class RewardTransaction {
    private final String transactionId;
    private final String customerId;
    private final String referenceId;
    private final TransactionType type;
    private final int points;
    private final long timestamp;

    public RewardTransaction(
            String transactionId,
            String customerId,
            String referenceId,
            TransactionType type,
            int points) {
        this.transactionId = transactionId;
        this.customerId = customerId;
        this.referenceId = referenceId;
        this.type = type;
        this.points = points;
        this.timestamp = System.currentTimeMillis();
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getReferenceId() {
        return referenceId;
    }

    public TransactionType getType() {
        return type;
    }

    public int getPoints() {
        return points;
    }

    public long getTimestamp() {
        return timestamp;
    }
}

class RewardAccount {
    private final String customerId;
    private int balance;
    private final List<RewardTransaction> transactions;

    public RewardAccount(String customerId) {
        this.customerId = customerId;
        this.balance = 0;
        this.transactions = new ArrayList<>();
    }

    public synchronized void addPoints(int points) {
        if (points <= 0) {
            throw new IllegalArgumentException("Points must be positive");
        }
        balance = Math.addExact(balance, points);
    }

    public synchronized void deductPoints(int points) {
        if (points <= 0) {
            throw new IllegalArgumentException("Points must be positive");
        }

        if (balance < points) {
            throw new IllegalArgumentException("Insufficient reward points");
        }

        balance -= points;
    }

    public synchronized void addTransaction(RewardTransaction transaction) {
        transactions.add(transaction);
    }

    public synchronized int getBalance() {
        return balance;
    }

    public String getCustomerId() {
        return customerId;
    }

    public synchronized List<RewardTransaction> getTransactions() {
        return Collections.unmodifiableList(new ArrayList<>(transactions));
    }
}

interface RewardRule {
    int calculatePoints(double amount);
}

class OnePointPerDollarRule implements RewardRule {

    @Override
    public int calculatePoints(double amount) {
        if (!Double.isFinite(amount) || amount < 0) {
            throw new IllegalArgumentException("Invalid purchase amount");
        }

        if (amount >= Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Purchase amount too large");
        }

        return (int) amount;
    }
}

class RewardService {
    private final Map<String, RewardAccount> accounts;
    private final Set<String> processedPurchaseIds;
    private final RewardRule rewardRule;

    public RewardService(RewardRule rewardRule) {
        this.rewardRule = Objects.requireNonNull(rewardRule);
        this.accounts = new HashMap<>();
        this.processedPurchaseIds = new HashSet<>();
    }

    private RewardAccount getOrCreateAccount(String customerId) {
        if (customerId == null || customerId.trim().isEmpty()) {
            throw new IllegalArgumentException("Invalid customer ID");
        }

        return accounts.computeIfAbsent(
                customerId,
                RewardAccount::new
        );
    }

    public synchronized int earnPoints(
            String customerId,
            String purchaseId,
            double amount) {

        if (purchaseId == null || purchaseId.trim().isEmpty()) {
            throw new IllegalArgumentException("Invalid purchase ID");
        }

        if (processedPurchaseIds.contains(purchaseId)) {
            throw new IllegalArgumentException(
                    "Points already awarded for this purchase"
            );
        }

        int points = rewardRule.calculatePoints(amount);

        RewardAccount account = getOrCreateAccount(customerId);

        if (points == 0) {
            processedPurchaseIds.add(purchaseId);
            return 0;
        }

        RewardTransaction transaction = new RewardTransaction(
                UUID.randomUUID().toString(),
                customerId,
                purchaseId,
                TransactionType.EARN,
                points
        );

        account.addPoints(points);
        account.addTransaction(transaction);
        processedPurchaseIds.add(purchaseId);

        return points;
    }

    public synchronized void redeemPoints(String customerId, int points) {

        if (points <= 0) {
            throw new IllegalArgumentException(
                    "Redemption points must be positive"
            );
        }

        RewardAccount account = getOrCreateAccount(customerId);

        account.deductPoints(points);

        RewardTransaction transaction = new RewardTransaction(
                UUID.randomUUID().toString(),
                customerId,
                null,
                TransactionType.REDEEM,
                points
        );

        account.addTransaction(transaction);
    }

    public int getBalance(String customerId) {
        RewardAccount account = getOrCreateAccount(customerId);
        return account.getBalance();
    }

    public List<RewardTransaction> getTransactionHistory(
            String customerId) {

        RewardAccount account = getOrCreateAccount(customerId);
        return account.getTransactions();
    }
}

public class Main {

    public static void main(String[] args) {

        RewardRule rewardRule = new OnePointPerDollarRule();

        RewardService rewardService = new RewardService(rewardRule);

        String customerId = "C101";

        int earnedPoints = rewardService.earnPoints(
                customerId,
                "P101",
                150.75
        );

        System.out.println("Points earned: " + earnedPoints);
        System.out.println(
                "Balance: " + rewardService.getBalance(customerId)
        );

        rewardService.earnPoints(
                customerId,
                "P102",
                250.50
        );

        System.out.println(
                "Balance after second purchase: "
                        + rewardService.getBalance(customerId)
        );

        rewardService.redeemPoints(customerId, 100);

        System.out.println(
                "Balance after redemption: "
                        + rewardService.getBalance(customerId)
        );

        try {
            rewardService.earnPoints(customerId, "P101", 150.75);
        } catch (IllegalArgumentException e) {
            System.out.println("Duplicate purchase: " + e.getMessage());
        }

        System.out.println("Transaction History:");

        for (RewardTransaction transaction :
                rewardService.getTransactionHistory(customerId)) {

            System.out.println(
                    transaction.getType()
                            + " | Points: "
                            + transaction.getPoints()
                            + " | Reference: "
                            + transaction.getReferenceId()
            );
        }
    }
}