
import java.util.concurrent.TimeUnit;

class TokenBucket {

    private final long capacity;
    private final long refillTokens;
    private final long refillIntervalNanos;

    private long availableTokens;
    private long lastRefillTime;

    public TokenBucket(long capacity, long refillTokens, long refillInterval, TimeUnit unit) {
        if (capacity <= 0 || refillTokens <= 0 || refillInterval <= 0) {
            throw new IllegalArgumentException("All values must be positive");
        }

        this.capacity = capacity;
        this.refillTokens = refillTokens;
        this.refillIntervalNanos = unit.toNanos(refillInterval);
        this.availableTokens = capacity;
        this.lastRefillTime = System.nanoTime();
    }

    public synchronized boolean allowRequest(long tokens) {
        if (tokens <= 0 || tokens > capacity) {
            return false;
        }

        refill();

        if (availableTokens >= tokens) {
            availableTokens -= tokens;
            return true;
        }

        return false;
    }

    private void refill() {
        long currentTime = System.nanoTime();
        long elapsedTime = currentTime - lastRefillTime;

        long intervalsElapsed = elapsedTime / refillIntervalNanos;

        if (intervalsElapsed > 0) {
            long tokensToAdd;

            if (intervalsElapsed > capacity / refillTokens) {
                tokensToAdd = capacity;
            } else {
                tokensToAdd = intervalsElapsed * refillTokens;
            }

            availableTokens = Math.min(capacity, availableTokens + tokensToAdd);

            lastRefillTime += intervalsElapsed * refillIntervalNanos;
        }
    }

    public synchronized long getAvailableTokens() {
        refill();
        return availableTokens;
    }
}

class TokenBucketTest {

    public static void main(String[] args) throws InterruptedException {

        TokenBucket bucket = new TokenBucket(
                10,
                2,
                1,
                TimeUnit.SECONDS
        );

        System.out.println("Initial Tokens: " + bucket.getAvailableTokens());

        System.out.println("Request 1 (3 tokens): " + bucket.allowRequest(3));
        System.out.println("Request 2 (4 tokens): " + bucket.allowRequest(4));
        System.out.println("Request 3 (5 tokens): " + bucket.allowRequest(5));

        System.out.println("Available Tokens: " + bucket.getAvailableTokens());

        Thread.sleep(2000);

        System.out.println("Available Tokens after 2 seconds: "
                + bucket.getAvailableTokens());

        System.out.println("Request 4 (5 tokens): " + bucket.allowRequest(5));

        System.out.println("Remaining Tokens: " + bucket.getAvailableTokens());
    }
}