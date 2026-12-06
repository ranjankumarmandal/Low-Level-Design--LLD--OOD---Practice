
import java.util.*;

class User {
    private final String id;
    private final String name;

    public User(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof User)) return false;
        User user = (User) obj;
        return id.equals(user.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return name + "(" + id + ")";
    }
}

class Expense {
    private final String id;
    private final User paidBy;
    private final long amountInCents;
    private final List<User> participants;

    public Expense(String id, User paidBy, long amountInCents, List<User> participants) {
        if (amountInCents <= 0) {
            throw new IllegalArgumentException("Expense amount must be positive");
        }

        if (participants == null || participants.isEmpty()) {
            throw new IllegalArgumentException("Participants cannot be empty");
        }

        this.id = id;
        this.paidBy = paidBy;
        this.amountInCents = amountInCents;
        this.participants = new ArrayList<>(participants);
    }

    public String getId() {
        return id;
    }

    public User getPaidBy() {
        return paidBy;
    }

    public long getAmountInCents() {
        return amountInCents;
    }

    public List<User> getParticipants() {
        return Collections.unmodifiableList(participants);
    }
}

class ExpenseManager {
    private final Map<String, User> users = new HashMap<>();
    private final Map<String, Expense> expenses = new HashMap<>();

    private final Map<User, Map<User, Long>> balances = new HashMap<>();

    public void registerUser(User user) {
        if (users.containsKey(user.getId())) {
            throw new IllegalArgumentException("User already registered");
        }

        users.put(user.getId(), user);
        balances.put(user, new HashMap<>());
    }

    public void addExpense(Expense expense) {
        User paidBy = expense.getPaidBy();

        validateRegisteredUser(paidBy);

        if (expenses.containsKey(expense.getId())) {
            throw new IllegalArgumentException("Expense already exists");
        }

        List<User> participants = expense.getParticipants();
        Set<User> uniqueParticipants = new HashSet<>(participants);

        if (uniqueParticipants.size() != participants.size()) {
            throw new IllegalArgumentException("Duplicate participants");
        }

        for (User participant : participants) {
            validateRegisteredUser(participant);
        }

        long totalAmount = expense.getAmountInCents();
        long baseShare = totalAmount / participants.size();
        long remainder = totalAmount % participants.size();

        for (int i = 0; i < participants.size(); i++) {
            User participant = participants.get(i);

            long share = baseShare + (i < remainder ? 1 : 0);

            if (participant.equals(paidBy)) {
                continue;
            }

            addBalance(participant, paidBy, share);
        }

        expenses.put(expense.getId(), expense);
    }

    public void makePayment(User payer, User receiver, long amountInCents) {
        validateRegisteredUser(payer);
        validateRegisteredUser(receiver);

        if (payer.equals(receiver)) {
            throw new IllegalArgumentException("Payer and receiver cannot be same");
        }

        if (amountInCents <= 0) {
            throw new IllegalArgumentException("Payment amount must be positive");
        }

        long existingDebt = getBalance(payer, receiver);

        if (existingDebt <= 0) {
            throw new IllegalArgumentException("No outstanding debt");
        }

        if (amountInCents > existingDebt) {
            throw new IllegalArgumentException("Payment exceeds outstanding debt");
        }

        addBalance(payer, receiver, -amountInCents);
    }

    private void addBalance(User debtor, User creditor, long amount) {
        Map<User, Long> debtorBalances = balances.get(debtor);
        Map<User, Long> creditorBalances = balances.get(creditor);

        long currentDebt = debtorBalances.getOrDefault(creditor, 0L);

        long updatedDebt = Math.addExact(currentDebt, amount);

        if (updatedDebt > 0) {
            debtorBalances.put(creditor, updatedDebt);
            creditorBalances.put(debtor, -updatedDebt);
        } else if (updatedDebt < 0) {
            debtorBalances.remove(creditor);
            creditorBalances.put(debtor, 0L);
            creditorBalances.remove(debtor);
            balances.get(creditor).put(debtor, -updatedDebt);
        } else {
            debtorBalances.remove(creditor);
            creditorBalances.remove(debtor);
        }
    }

    public long getBalance(User debtor, User creditor) {
        validateRegisteredUser(debtor);
        validateRegisteredUser(creditor);

        return balances.get(debtor).getOrDefault(creditor, 0L);
    }

    public void showBalances() {
        boolean hasBalance = false;

        System.out.println("\nOutstanding Balances:");

        for (Map.Entry<User, Map<User, Long>> entry : balances.entrySet()) {
            User debtor = entry.getKey();

            for (Map.Entry<User, Long> debt : entry.getValue().entrySet()) {
                if (debt.getValue() > 0) {
                    hasBalance = true;

                    System.out.printf(
                            "%s owes %s: Rs. %.2f%n",
                            debtor.getName(),
                            debt.getKey().getName(),
                            debt.getValue() / 100.0
                    );
                }
            }
        }

        if (!hasBalance) {
            System.out.println("No outstanding balances.");
        }
    }

    private void validateRegisteredUser(User user) {
        if (user == null || !users.containsKey(user.getId())) {
            throw new IllegalArgumentException("User is not registered");
        }
    }
}

public class Main {
    public static void main(String[] args) {

        ExpenseManager manager = new ExpenseManager();

        User alice = new User("1", "Alice");
        User bob = new User("2", "Bob");
        User charlie = new User("3", "Charlie");

        manager.registerUser(alice);
        manager.registerUser(bob);
        manager.registerUser(charlie);

        Expense expense1 = new Expense(
                "E1",
                alice,
                30000,
                Arrays.asList(alice, bob, charlie)
        );

        manager.addExpense(expense1);

        manager.showBalances();

        manager.makePayment(bob, alice, 5000);

        manager.showBalances();

        Expense expense2 = new Expense(
                "E2",
                bob,
                12000,
                Arrays.asList(alice, bob, charlie)
        );

        manager.addExpense(expense2);

        manager.showBalances();

        manager.makePayment(charlie, alice, 5000);

        manager.showBalances();
    }
}