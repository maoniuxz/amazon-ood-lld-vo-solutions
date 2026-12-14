# 03. Movie Ticket Booking

- **时间预算**：设计+编码约 22 分钟（核心代码 105 行）
- **Pattern / 关键词**：状态机 / 原子 claim
- **核心 Java 源码**：[`src/MovieTicket.java`](../src/MovieTicket.java)

> **这题的灵魂**：座位三态 AVAILABLE → HELD → BOOKED；Seat 用 isAvailable/holdExpired/isHeldBy 回答状态问题，锁座全有或全无

## 澄清问题

- 锁座后给多久支付时间？
- 选座是用户点选还是系统分配？
- 一张订单最多选几个座？
- 锁座过期是主动释放还是惰性判断？

**默认假设（问不到就按这个走）**：锁座 10 分钟；用户点选座位；惰性过期（判断时比时间）；不做退款。

## 核心 API

- `boolean hold(Show show, List seatIds, String user, long now)`
- `boolean confirm(Show show, List seatIds, String user, long now)`
- `boolean isAvailable(long now)（Seat）`

## 精简类设计

- SeatStatus — AVAILABLE / HELD / BOOKED
- Movie — 电影目录实体：title / duration
- Seat — id / status / heldBy / holdUntil + isAvailable() / holdExpired() / isHeldBy()
- Show — 一场放映：Movie + 座位表
- BookingService — hold / confirm，synchronized 保原子

## UML 类图

完整 UML 类图 · 带连接线（类 8 个：实线框真写 5 · 虚线框只讲 3）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% SeatStatus：真写
    class SeatStatus {
        <<enumeration>>
        AVAILABLE
        HELD
        BOOKED
    }
    cssClass "SeatStatus" write
    %% Movie：真写
    class Movie {
        title
        durationMinutes
    }
    cssClass "Movie" write
    %% Seat：真写
    class Seat {
        id
        status
        heldBy
        holdUntilMillis
        isAvailable(now)
        holdExpired(now)
        isHeldBy(user, now)
    }
    cssClass "Seat" write
    %% Show：真写
    class Show {
        movie
        seats
        seat(id)
    }
    cssClass "Show" write
    %% BookingService：真写
    class BookingService {
        hold()
        confirm()
    }
    cssClass "BookingService" write
    %% PaymentGateway：只讲不写
    class PaymentGateway {
        <<interface>>
        pay()
        refund()
    }
    cssClass "PaymentGateway" talk
    %% HoldExpiryJob：只讲不写
    class HoldExpiryJob {
        releaseExpired()
    }
    cssClass "HoldExpiryJob" talk
    %% Cinema：只讲不写
    class Cinema {
        screens
        shows
    }
    cssClass "Cinema" talk
    Show "1" *-- "1..*" Seat : 组合，一场放映持有全部座位
    Seat "1" --> "1" SeatStatus : 关联，座位当前状态
    BookingService "1" ..> "1" Show : 依赖，在指定场次上锁座/确认
    BookingService "1" ..> "1" PaymentGateway : 依赖，确认前调支付（只讲）
    HoldExpiryJob "1" ..> "1" BookingService : 依赖，定时触发回收（只讲）
    Cinema "1" *-- "1..*" Show : 组合，影院持有场次（只讲）
    BookingService "1" ..> "1..*" Seat : 依赖，锁座校验座位状态
    Cinema "1" ..> "1..*" Show : 依赖，影院排场次（只讲）
    Show "1" --> "1" Movie : 关联，放映的电影
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `SeatStatus` | enum | 真写 | 座位状态 | AVAILABLE \| HELD \| BOOKED | 三态是本题灵魂，HELD 必须带过期 |
| `Movie` | class | 真写 | 实体 | title \| durationMinutes | 电影目录数据，Show 是它的一场 |
| `Seat` | class | 真写 | 实体 | id \| status \| heldBy \| holdUntilMillis \| isAvailable(now) \| holdExpired(now) \| isHeldBy(user, now) | 一个座位及其锁座信息 |
| `Show` | class | 真写 | 聚合根 | movie \| seats \| seat(id) | 一场放映，持有全部座位 |
| `BookingService` | class | 真写 | 服务/原子 claim | hold() \| confirm() | 锁座全有或全无，synchronized 保原子 |
| `PaymentGateway` | interface | 只讲不写 | 只讲：支付 | pay() \| refund() | confirm 前的支付环节，失败释放锁座 |
| `HoldExpiryJob` | class | 只讲不写 | 只讲：定时回收 | releaseExpired() | 主动回收过期锁座（本版用惰性过期替代） |
| `Cinema` | class | 只讲不写 | 只讲：层级建模 | screens \| shows | 影院-影厅-场次完整层级 |

### UML 连接线关系清单

- Show ◆—— Seat（1→1..*）：组合，一场放映持有全部座位
- Seat —— SeatStatus（1→1）：关联，座位当前状态
- BookingService - - -> Show（1→1）：依赖，在指定场次上锁座/确认
- BookingService - - -> PaymentGateway（1→1）：依赖，确认前调支付（只讲）
- HoldExpiryJob - - -> BookingService（1→1）：依赖，定时触发回收（只讲）
- Cinema ◆—— Show（1→1..*）：组合，影院持有场次（只讲）
- BookingService - - -> Seat（1→1..*）：依赖，锁座校验座位状态
- Cinema - - -> Show（1→1..*）：依赖，影院排场次（只讲）
- Show —— Movie（1→1）：关联，放映的电影

## 核心 Java 代码（105 行）

源文件：[`src/MovieTicket.java`](../src/MovieTicket.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
// 座位状态：锁座是这题的灵魂，必须有 HELD 中间态
enum SeatStatus { AVAILABLE, HELD, BOOKED }
// 电影是目录实体；Show 是它的一场放映，两者不要混
class Movie {
    final String title;
    final int durationMinutes;
    Movie(String title, int durationMinutes) {
        this.title = title;
        this.durationMinutes = durationMinutes;
    }
}

class Seat {
    final String id;
    SeatStatus status = SeatStatus.AVAILABLE;
    String heldBy;
    long holdUntilMillis;
    Seat(String id) {
        this.id = id;
    }
    // 锁座是否已过期（惰性过期：判断时才看，不开定时器）
    boolean holdExpired(long now) {
        return status == SeatStatus.HELD && holdUntilMillis <= now;
    }
    // 现在能不能被锁：空闲，或上一个锁已过期
    boolean isAvailable(long now) {
        return status == SeatStatus.AVAILABLE || holdExpired(now);
    }
    // 是否正被某用户有效持有（confirm 的前置条件）
    boolean isHeldBy(String user, long now) {
        return status == SeatStatus.HELD
            && user.equals(heldBy)
            && !holdExpired(now);
    }
    // 锁给某用户，带过期时间
    void holdFor(String user, long now, long ttlMillis) {
        status = SeatStatus.HELD;
        heldBy = user;
        holdUntilMillis = now + ttlMillis;
    }
    // 支付成功后确认成已售
    void book() {
        status = SeatStatus.BOOKED;
        heldBy = null;
    }
}

class Show {
    final Movie movie;
    final Map<String, Seat> seats = new LinkedHashMap<>();
    Show(Movie movie, int seatCount) {
        this.movie = movie;
        for (int i = 1; i <= seatCount; i++) {
            seats.put("S" + i, new Seat("S" + i));
        }
    }
    // 按编号取座位，不存在返回 null
    Seat seat(String seatId) {
        return seats.get(seatId);
    }
}

class BookingService {
    static final long HOLD_TTL = 10L * 60 * 1000;
    // 锁座：全部座位可用才一起锁，任一冲突整单失败（原子性）
    synchronized boolean hold(Show show, List<String> seatIds, String user, long now) {
        for (String id : seatIds) {
            Seat s = show.seat(id);
            if (s == null || !s.isAvailable(now)) {
                return false;
            }
        }
        for (String id : seatIds) {
            show.seat(id).holdFor(user, now, HOLD_TTL);
        }
        return true;
    }
    // 支付成功后确认：必须是本人持有且未过期
    synchronized boolean confirm(Show show, List<String> seatIds, String user, long now) {
        for (String id : seatIds) {
            Seat s = show.seat(id);
            if (s == null || !s.isHeldBy(user, now)) {
                return false;
            }
        }
        for (String id : seatIds) {
            show.seat(id).book();
        }
        return true;
    }
}

public class MovieTicket {
    // smoke: 锁座 -> 另一人抢同座失败 -> 本人确认成功
    public static void main(String[] args) {
        Show show = new Show(new Movie("Dune 3", 155), 5);
        BookingService svc = new BookingService();
        long now = 1000L;
        System.out.println(svc.hold(show, List.of("S1", "S2"), "alice", now));
        System.out.println(svc.hold(show, List.of("S2"), "bob", now));
        System.out.println(svc.confirm(show, List.of("S1", "S2"), "alice", now + 1000));
        System.out.println(show.seat("S1").status);
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- Seat 三态 + isAvailable/holdExpired/isHeldBy 三个判断 helper
- hold 的两遍扫描：先全校验再全占用
- confirm 的持有人+未过期校验

### 只讲不写（口头扩展，标准答案见下）

- 定时任务主动回收过期锁座
- 支付失败/取消时释放锁座
- 影院/影厅/多场次的完整层级建模
- 高并发下用 Redis 分布式锁或 DB 行锁替代 synchronized

## 只讲不写 · 面试标准答案

### 1. 定时任务主动回收过期锁座

**Talk track（30–60 秒，照着说）**：“Lazy expiry already makes correctness work: an expired hold is treated as available. A background job is only about freshness of the seat map, so users do not see seats as held when they are actually free. The job periodically scans held seats past their deadline and flips them back to available, using the same lock as hold and confirm, so it can never release a seat that was just confirmed.”

关键签名（被要求写，先落这几行）：

```java
int releaseExpired(Show show, long nowMillis);
// 返回回收的座位数
```

- **核心不变量 / 并发 / 一致性**：回收与 hold/confirm 互斥；只回收 HELD 且已过期的，BOOKED 永不动；回收是优化不是正确性依赖（惰性判断兜底）。
- **扩展路径（被追问时先写哪几行）**：先写 releaseExpired：遍历 show.seats，status==HELD 且 holdUntil<=now 的置 AVAILABLE 并清 heldBy，整段 synchronized。
- **与核心代码的接点**：接点：HoldExpiryJob 定时对每场 Show 调 BookingService.releaseExpired；hold 的惰性过期逻辑保留。

### 2. 支付失败/取消时释放锁座

**Talk track（30–60 秒，照着说）**：“Payment sits between hold and confirm. If payment fails or the user cancels, I explicitly release the hold instead of waiting for expiry, so the seats return to the pool immediately. The release must check ownership, only the holder can release, and it must be idempotent, because payment callbacks can arrive twice. If payment succeeds but confirm fails, that is a refund path, not a silent retry.”

关键签名（被要求写，先落这几行）：

```java
boolean release(Show show, List<String> seatIds, String user);
boolean payAndConfirm(Show show, List<String> seatIds, String user, long now);
```

- **核心不变量 / 并发 / 一致性**：只有持有人能释放；release 幂等（重复调用无副作用）；支付成功与 BOOKED 之间不能出现「扣款无票」无补偿状态。
- **扩展路径（被追问时先写哪几行）**：先写 release：校验每座 HELD 且 heldBy==user 后置 AVAILABLE；payAndConfirm 里 pay 失败调 release、成功调 confirm。
- **与核心代码的接点**：接点：BookingService 构造注入 PaymentGateway；confirm 前插入 pay，失败分支调 release。

### 3. 影院/影厅/多场次的完整层级建模

**Talk track（30–60 秒，照着说）**：“The full hierarchy is Cinema contains screens, each screen has shows, and each show owns its seat map, because the same physical seat is a different inventory item for every showtime. That last point is the modeling key: seat state belongs to the show, not to the auditorium layout. The layout, rows and seat types, can be shared as a template that each show copies when it is created.”

关键签名（被要求写，先落这几行）：

```java
class Cinema { List<Screen> screens; }
class Screen { List<Show> shows; SeatLayout layout; }
```

- **核心不变量 / 并发 / 一致性**：座位状态挂在 Show 上而非影厅；同一影厅不同场次互不影响；布局模板只读、场次座位是副本。
- **扩展路径（被追问时先写哪几行）**：先写 Cinema/Screen 两个容器类和 addShow，再让 Show 构造时按 layout 生成 seats（本版按数量生成是其简化）。
- **与核心代码的接点**：接点：BookingService 的 hold/confirm 签名不变，仍以 Show 为单位；上层按影院/场次查到 Show 再传入。

### 4. 高并发下用 Redis 分布式锁或 DB 行锁替代 synchronized

**Talk track（30–60 秒，照着说）**：“Synchronized only serializes one JVM. Under real concurrency the atomic unit is still check-all-seats then claim-all-seats, but the mechanism becomes either a database transaction with row locks on the seat rows, or a Redis lock per show with a short TTL. I prefer the database version because the seat state already lives there: select for update, re-check status and expiry inside the transaction, then update. The all-or-nothing invariant is identical.”

关键签名（被要求写，先落这几行）：

```java
boolean holdInTx(String showId, List<String> seatIds, String user);
// SELECT ... FOR UPDATE 后在事务内校验并更新
```

- **核心不变量 / 并发 / 一致性**：校验与占用同一事务/同一锁；锁粒度到场次或座位行，不能全局锁；锁必须带超时防死锁占座。
- **扩展路径（被追问时先写哪几行）**：先写事务骨架：begin → 按 seatId 排序加行锁（防死锁）→ 复用本版两遍校验 → update HELD → commit。
- **与核心代码的接点**：接点：替换 BookingService.hold/confirm 的 synchronized 实现，Seat 状态字段与 TTL 语义不变。

## Dry run

alice hold [S1,S2] → 两座 isAvailable 为 true，一起变 HELD（10 分钟）；bob hold [S2] → S2 未过期 isAvailable 为 false，返回 false；alice confirm [S1,S2] → isHeldBy(alice) 为 true，两座变 BOOKED。输出 true / false / true / BOOKED。

## Follow-up 速答（文字 + 示例代码）

### Q：为什么 hold 要两遍扫描，一遍不行吗？

A：一遍扫到第二个座冲突时第一个已经被锁了，订单处于半成功状态。先全校验再全占用是「全有或全无」的标准写法。

```java
// 两遍扫描：先全校验、再全占用，保证全有或全无（hold 的核心结构）
for (String id : seatIds) {
    Seat s = show.seat(id);
    if (s == null || !s.isAvailable(now)) {
        return false;
    }
}
for (String id : seatIds) {
    show.seat(id).holdFor(user, now, HOLD_TTL);
}
```

### Q：锁座过期怎么处理？

A：本版惰性过期：hold 时若 HELD 已过期视同 AVAILABLE。优点是不需要后台线程；缺点是座位状态不实时，生产可加定时回收 + 惰性判断双保险。

```java
// 惰性过期：HELD 已过期视同 AVAILABLE，不需要后台线程
boolean isAvailable(Seat s, long now) { // 本版已是 Seat.isAvailable(now) 方法
    if (s.status == SeatStatus.AVAILABLE) {
        return true;
    }
    return s.status == SeatStatus.HELD && s.holdUntilMillis <= now;
}
```

### Q：两个人同时锁同一个座？

A：hold/confirm 都 synchronized，进临界区后重新校验状态。分布式下换 DB 条件更新或分布式锁，口径一致：校验和占用必须原子。

```java
// 并发锁座：hold/confirm 都 synchronized，进锁后重新校验状态
synchronized boolean hold(Show show, List<String> seatIds, String user, long now) {
    for (String id : seatIds) {
        Seat s = show.seat(id);
        if (!s.isAvailable(now)) {
            return false;
        }
    }
    // 校验通过后再统一占用（见两遍扫描）
    return true;
}
```

### Q：怎么防黄牛批量锁座？

A：单用户锁座数上限、锁座次数限流、支付超时拉黑名单，属于风控层，在 BookingService 入口拦截。

```java
// 防黄牛：入口限流——单用户同时锁座数上限（字段加在 BookingService 上）
private final Map<String, Integer> heldCountByUser = new HashMap<>();
void checkHoldLimit(String user, int seatCount) {
    int current = heldCountByUser.getOrDefault(user, 0);
    if (current + seatCount > 8) {
        throw new IllegalStateException("hold limit exceeded");
    }
}
```

## 翻车点

- 没有 HELD 中间态，下单直接 BOOKED
- 锁座不设过期，座位被永久占死
- 一遍扫描边查边锁，出现半单
