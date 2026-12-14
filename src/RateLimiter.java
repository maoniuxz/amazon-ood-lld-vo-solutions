import java.util.*;
interface Clock {
    long nowMillis();
}
class SystemClock implements Clock {
    public long nowMillis() {
        return System.currentTimeMillis();
    }
}
// 假时钟：真写出来，dry run 和测试都能手动推进时间
class FakeClock implements Clock {
    private long now = 0L;
    public long nowMillis() {
        return now;
    }
    void advanceMillis(long millis) {
        now += millis;
    }
}
interface RateLimitStrategy {
    boolean allow(String key);
}
// 单个 key 的令牌桶状态：不要用 double[] 冒充对象
class Bucket {
    double tokens;
    long lastRefillMillis;
    Bucket(int capacity, long now) {
        tokens = capacity;
        lastRefillMillis = now;
    }
    // 惰性补充：按流逝时间补令牌，上限为容量
    void refill(long now, int capacity, double refillPerSec) {
        double elapsedSec = (now - lastRefillMillis) / 1000.0;
        tokens = Math.min(capacity, tokens + elapsedSec * refillPerSec);
        lastRefillMillis = now;
    }
    // 尝试扣一个令牌
    boolean tryConsume() {
        if (tokens < 1.0) {
            return false;
        }
        tokens -= 1.0;
        return true;
    }
}
class TokenBucket implements RateLimitStrategy {
    private final int capacity;
    private final double refillPerSec;
    private final Clock clock;
    private final Map<String, Bucket> buckets = new HashMap<>();
    TokenBucket(int capacity, double refillPerSec, Clock clock) {
        this.capacity = capacity;
        this.refillPerSec = refillPerSec;
        this.clock = clock;
    }
    // 先补充再扣减，两步在同一锁内
    public synchronized boolean allow(String key) {
        long now = clock.nowMillis();
        Bucket bucket = buckets.computeIfAbsent(key, k -> new Bucket(capacity, now));
        bucket.refill(now, capacity, refillPerSec);
        return bucket.tryConsume();
    }
}
class SlidingWindowLog implements RateLimitStrategy {
    private final int limit;
    private final long windowMillis;
    private final Clock clock;
    private final Map<String, Deque<Long>> hits = new HashMap<>();
    SlidingWindowLog(int limit, long windowMillis, Clock clock) {
        this.limit = limit;
        this.windowMillis = windowMillis;
        this.clock = clock;
    }
    // 清掉窗口外的时间戳，窗口内未满则放行并记录
    public synchronized boolean allow(String key) {
        long now = clock.nowMillis();
        Deque<Long> q = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        evictExpired(q, now);
        if (q.size() >= limit) {
            return false;
        }
        q.addLast(now);
        return true;
    }
    // 淘汰窗口外的时间戳
    private void evictExpired(Deque<Long> q, long now) {
        while (!q.isEmpty() && q.peekFirst() <= now - windowMillis) {
            q.pollFirst();
        }
    }
}
class RateLimiterService {
    private final RateLimitStrategy strategy;
    RateLimiterService(RateLimitStrategy strategy) {
        this.strategy = strategy;
    }
    boolean allow(String clientId) {
        return strategy.allow(clientId);
    }
}
public class RateLimiter {
    // smoke: 容量 2 每秒补 1，第三次拒绝，推进 1 秒后放行
    public static void main(String[] args) {
        FakeClock clock = new FakeClock();
        RateLimiterService svc = new RateLimiterService(new TokenBucket(2, 1.0, clock));
        System.out.println(svc.allow("client-a"));
        System.out.println(svc.allow("client-a"));
        System.out.println(svc.allow("client-a"));
        clock.advanceMillis(1000);
        System.out.println(svc.allow("client-a"));
        RateLimiterService win = new RateLimiterService(new SlidingWindowLog(1, 60000, clock));
        System.out.println(win.allow("client-b"));
        System.out.println(win.allow("client-b"));
    }
}
