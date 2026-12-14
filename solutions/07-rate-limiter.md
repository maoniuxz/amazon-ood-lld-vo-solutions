# 07. Rate Limiter

- **时间预算**：设计+编码约 20 分钟（核心代码 115 行）
- **Pattern / 关键词**：Strategy / DI/Clock 注入
- **核心 Java 源码**：[`src/RateLimiter.java`](../src/RateLimiter.java)

> **这题的灵魂**：算法可换（Strategy）+ 时间可测（Clock 注入，FakeClock 真写）；令牌桶状态是 Bucket 对象，惰性补充不开后台线程

## 澄清问题

- 按什么维度限流：用户、IP 还是 API key？
- 限额是多少、窗口多长？超限是拒绝还是排队？
- 单机还是分布式？
- 要不要支持突发流量？

**默认假设（问不到就按这个走）**：按 clientId 限流；超限直接拒绝；单机版；令牌桶允许突发到容量上限。

## 核心 API

- `boolean allow(String clientId)`
- `TokenBucket(int capacity, double refillPerSec, Clock clock)`
- `SlidingWindowLog(int limit, long windowMillis, Clock clock)`

## 精简类设计

- Clock + SystemClock + FakeClock — 时间抽象（假时钟真写，测试拨时间）
- RateLimitStrategy — 策略接口
- Bucket — 单 key 令牌状态：tokens / lastRefill + refill() / tryConsume()
- TokenBucket — 惰性补充 + 扣减
- SlidingWindowLog — 时间戳队列 + evictExpired()
- RateLimiterService — 对外门面

## UML 类图

完整 UML 类图 · 带连接线（类 9 个：实线框真写 8 · 虚线框只讲 1）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% Clock：真写
    class Clock {
        <<interface>>
        nowMillis()
    }
    cssClass "Clock" write
    %% SystemClock：真写
    class SystemClock {
        nowMillis()
    }
    cssClass "SystemClock" write
    %% FakeClock：真写
    class FakeClock {
        now
        nowMillis()
        advanceMillis(ms)
    }
    cssClass "FakeClock" write
    %% RateLimitStrategy：真写
    class RateLimitStrategy {
        <<interface>>
        allow(key)
    }
    cssClass "RateLimitStrategy" write
    %% TokenBucket：真写
    class TokenBucket {
        buckets
        allow(key)
    }
    cssClass "TokenBucket" write
    %% Bucket：真写
    class Bucket {
        tokens
        lastRefillMillis
        refill(now, cap, rate)
        tryConsume()
    }
    cssClass "Bucket" write
    %% SlidingWindowLog：真写
    class SlidingWindowLog {
        hits
        allow(key)
        evictExpired(q, now)
    }
    cssClass "SlidingWindowLog" write
    %% RateLimiterService：真写
    class RateLimiterService {
        allow(clientId)
    }
    cssClass "RateLimiterService" write
    %% RedisRateLimiter：只讲不写
    class RedisRateLimiter {
        allow()
    }
    cssClass "RedisRateLimiter" talk
    RateLimiterService "1" o-- "1" RateLimitStrategy : 聚合，构造注入策略
    RateLimitStrategy "1" <|.. "1" TokenBucket : 实现，实现策略接口
    RateLimitStrategy "1" <|.. "1" SlidingWindowLog : 实现，实现策略接口
    RateLimitStrategy "1" <|.. "1" RedisRateLimiter : 实现，实现策略接口（只讲）
    TokenBucket "1" ..> "1" Clock : 依赖，惰性补充要读当前时间
    Clock "1" <|.. "1" SystemClock : 实现，实现时钟接口
    Clock "1" <|.. "1" FakeClock : 实现，实现时钟接口
    SlidingWindowLog "1" ..> "1" Clock : 依赖，清理过期时间戳
    RedisRateLimiter "1" ..> "1" Clock : 依赖，Lua 内读时间补充（只讲）
    TokenBucket "1" *-- "0..*" Bucket : 组合，每 key 一个桶状态
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `Clock` | interface | 真写 | DI 注入点 | nowMillis() | 时间抽象，测试可注入假时钟 |
| `SystemClock` | class | 真写 | Clock 实现 | nowMillis() | 生产实现，转发系统时间 |
| `FakeClock` | class | 真写 | Clock 实现 | now \| nowMillis() \| advanceMillis(ms) | 手动拨时间的假时钟 |
| `RateLimitStrategy` | interface | 真写 | Strategy | allow(key) | 限流算法接口 |
| `TokenBucket` | class | 真写 | Strategy 实现 | buckets \| allow(key) | 令牌桶：按时间差惰性补令牌 |
| `Bucket` | class | 真写 | 实体 | tokens \| lastRefillMillis \| refill(now, cap, rate) \| tryConsume() | 单 key 令牌状态，不用 double[] |
| `SlidingWindowLog` | class | 真写 | Strategy 实现 | hits \| allow(key) \| evictExpired(q, now) | 滑动窗口日志：时间戳队列 |
| `RateLimiterService` | class | 真写 | 门面 | allow(clientId) | 对外只暴露一个判断方法 |
| `RedisRateLimiter` | class | 只讲不写 | 只讲：分布式实现 | allow() 走 Lua 脚本 | 多实例计数搬 Redis 保证原子（只讲） |

### UML 连接线关系清单

- RateLimiterService ◇—— RateLimitStrategy（1→1）：聚合，构造注入策略
- TokenBucket ——▷ RateLimitStrategy（1→1）：实现，实现策略接口
- SlidingWindowLog ——▷ RateLimitStrategy（1→1）：实现，实现策略接口
- RedisRateLimiter ——▷ RateLimitStrategy（1→1）：实现，实现策略接口（只讲）
- TokenBucket - - -> Clock（1→1）：依赖，惰性补充要读当前时间
- SystemClock ——▷ Clock（1→1）：实现，实现时钟接口
- FakeClock ——▷ Clock（1→1）：实现，实现时钟接口
- SlidingWindowLog - - -> Clock（1→1）：依赖，清理过期时间戳
- RedisRateLimiter - - -> Clock（1→1）：依赖，Lua 内读时间补充（只讲）
- TokenBucket ◆—— Bucket（1→0..*）：组合，每 key 一个桶状态

## 核心 Java 代码（115 行）

源文件：[`src/RateLimiter.java`](../src/RateLimiter.java)，可独立编译运行（带 `main`）。

```java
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
```

## 写什么 vs 只讲什么

### 白板上真写

- Strategy 接口 + Bucket.refill/tryConsume 惰性补充
- SlidingWindowLog 的 evictExpired 过期清理
- Clock 接口 + FakeClock（DI 的落点）

### 只讲不写（口头扩展，标准答案见下）

- 分布式：Redis + Lua 脚本保证多实例计数原子
- 多维度组合限流（用户 × 接口）
- 限流配置热更新与分级（免费/付费额度）
- 拒绝时返回 Retry-After、接入网关层

## 只讲不写 · 面试标准答案

### 1. 分布式：Redis + Lua 脚本保证多实例计数原子

**Talk track（30–60 秒，照着说）**：“Once there are multiple instances, local synchronized counters are useless because each node only sees its own traffic. I would move the counter to Redis and run the whole read-check-write as one Lua script, which Redis executes atomically. For a token bucket the script refills based on elapsed time, then either consumes a token or rejects. The algorithm is identical to the in-memory version; only the atomicity mechanism changes.”

关键签名（被要求写，先落这几行）：

```java
boolean allow(String key);
// Redis Lua: refill -> if tokens>=1 then tokens-=1 return 1 else return 0
```

- **核心不变量 / 并发 / 一致性**：读-算-写必须原子（Lua 单脚本）；多实例共享同一计数；Redis 故障时要明确 fail-open 还是 fail-closed，不能默认放行不限流。
- **扩展路径（被追问时先写哪几行）**：先写 Lua 骨架三行：HMGET tokens/ts → 按时间差 refill → 判断并 HSET 回写；Java 侧只调 eval。
- **与核心代码的接点**：接点：新增 RedisRateLimiter implements RateLimitStrategy，构造 RateLimiterService 时替换 TokenBucket 注入。

### 2. 多维度组合限流（用户 × 接口）

**Talk track（30–60 秒，照着说）**：“Real limits are multi-dimensional: per user, per API, sometimes per IP. I would compose strategies: the service holds a list of limiters, each with its own key extractor, and a request must pass all of them. The subtlety is ordering and accounting: if the second limiter rejects, the first one already consumed a token, so either check all first and then commit, or accept slight over-counting and say so explicitly.”

关键签名（被要求写，先落这几行）：

```java
boolean allowAll(String userId, String api);
String keyOf(String userId, String api);
```

- **核心不变量 / 并发 / 一致性**：多维限流是 AND 语义，任一拒绝即拒绝；先全校验后扣减避免误扣；每维 key 命名空间隔离防串扰。
- **扩展路径（被追问时先写哪几行）**：先写 List<RateLimitStrategy> + 对应 key 列表，allowAll 先逐个 peek/校验再统一消费（或注明接受近似）。
- **与核心代码的接点**：接点：RateLimiterService 从单个 strategy 改为组合列表；allow(clientId) 升级为 allow(userId, api)。

### 3. 限流配置热更新与分级（免费/付费额度）

**Talk track（30–60 秒，照着说）**：“Limits change without redeploys, so configuration lives outside the code: a config store maps tier to capacity and refill rate, and the limiter reads it or receives push updates. Free and paid users simply resolve to different bucket parameters by tier lookup before the allow check. The invariant is that changing config must not reset existing buckets to full, otherwise every config push becomes a free burst for everyone.”

关键签名（被要求写，先落这几行）：

```java
RateLimitConfig configFor(String clientId);
void onConfigChanged(RateLimitConfig config);
```

- **核心不变量 / 并发 / 一致性**：热更新不重置已有令牌计数；分级只改参数不改算法；配置读取失败用上次有效值兜底。
- **扩展路径（被追问时先写哪几行）**：先写 configFor 按 tier 返回 (capacity, refill)；TokenBucket 参数改 volatile 可更新，allow 时读最新参数但保留 tokens 存量。
- **与核心代码的接点**：接点：RateLimiterService.allow 前先 configFor(clientId) 选桶参数；TokenBucket 构造参数改为可更新字段。

### 4. 拒绝时返回 Retry-After、接入网关层

**Talk track（30–60 秒，照着说）**：“A rejection should tell the client when to retry. The strategy can compute retry-after from the refill rate: missing tokens divided by refill per second. I would surface that in the result instead of a bare boolean, and put the limiter in the API gateway so every service is protected uniformly and abusive traffic is dropped before it reaches business logic. Authentication identity from the gateway also gives a trustworthy rate-limit key.”

关键签名（被要求写，先落这几行）：

```java
record Decision(boolean allowed, long retryAfterMillis) {}
Decision check(String clientId);
```

- **核心不变量 / 并发 / 一致性**：Retry-After 必须与真实补充速率一致不能乱报；网关层 key 用已认证身份而非客户端自报；拒绝响应不泄露他人额度信息。
- **扩展路径（被追问时先写哪几行）**：先写 Decision 记录类，TokenBucket.allow 改为返回 Decision，拒绝时 retryAfter = ceil((1-tokens)/refillPerSec*1000)。
- **与核心代码的接点**：接点：RateLimitStrategy.allow 返回值升级为 Decision；RateLimiterService 透传给网关层组装 429 响应。

## Dry run

FakeClock 停在 0。令牌桶容量 2、每秒补 1：allow(a) → true（剩 1）；allow(a) → true（剩 0）；allow(a) → false；advanceMillis(1000) 后 refill 补 1 个 → allow(a) true。滑动窗口限额 1：client-b 第一次 true、第二次 false。输出 true/true/false/true/true/false。

## Follow-up 速答（文字 + 示例代码）

### Q：令牌桶为什么不用定时器补充？

A：惰性补充在每次请求时按时间差算增量，效果等价且没有后台线程和锁竞争；公式：tokens = min(capacity, tokens + elapsed × rate)。

```java
// 令牌桶惰性补充：请求时按时间差算增量，无后台线程
long now = clock.nowMillis();
Bucket bucket = buckets.computeIfAbsent(key, k -> new Bucket(capacity, now));
double elapsedSec = (now - bucket.lastRefillMillis) / 1000.0;
bucket.tokens = Math.min(capacity, bucket.tokens + elapsedSec * refillPerSec);
bucket.lastRefillMillis = now;
if (bucket.tokens >= 1.0) {
    bucket.tokens -= 1.0;
    return true;
}
return false;
```

### Q：固定窗口有什么问题？

A：窗口边界突刺：两个相邻窗口交界处可打出 2 倍限额。滑动窗口日志精确但费内存，滑动窗口计数器是折中，面试常追问这三者的取舍。

```java
// 滑动窗口日志：清理过期时间戳后看窗口内计数（精确但费内存）
Deque<Long> hits = this.hits.computeIfAbsent(key, k -> new ArrayDeque<>());
long cutoff = clock.nowMillis() - windowMillis;
while (!hits.isEmpty() && hits.peekFirst() <= cutoff) {
    hits.pollFirst();
}
if (hits.size() >= limit) {
    return false;
}
hits.addLast(clock.nowMillis());
return true;
```

### Q：分布式下 synchronized 还有用吗？

A：没用。计数要搬到 Redis，用 Lua 把「读-算-写」做成原子操作，或用令牌桶预分配到各实例并接受近似。

```java
// 分布式：计数搬 Redis，Lua 把读-算-写做成原子操作
class RedisRateLimiter implements RateLimitStrategy {
    public boolean allow(String key) {
        Long result = redis.eval(TOKEN_BUCKET_LUA, key, capacity, refillPerSec);
        return result != null && result == 1L;
    }
}
// synchronized 只保单 JVM，多实例必须靠 Redis 原子脚本
```

### Q：Clock 注入有什么好处？

A：测试不用真等窗口过期，注入假时钟拨时间即可；这也是面试官看你可测试性意识的点，主动提。

```java
// Clock 注入：本版 FakeClock 已真写，测试拨时间不用真等
class FakeClock implements Clock {
    private long now;
    public long nowMillis() {
        return now;
    }
    void advanceMillis(long millis) {
        now += millis;
    }
}
```

## 翻车点

- 开后台线程补令牌，还忘了停
- 只写一种算法，不提 Strategy 和窗口突刺
- 时间直接调 System.currentTimeMillis 写死，没法测
