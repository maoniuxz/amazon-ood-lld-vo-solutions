# 14. Restaurant Reservation

- **时间预算**：设计+编码约 20 分钟（核心代码 101 行）
- **Pattern / 关键词**：区间重叠 / best-fit
- **核心 Java 源码**：[`src/Restaurant.java`](../src/Restaurant.java)

> **这题的灵魂**：和 Hotel 同一套路：DiningTable.canSeat + best-fit 选最小够坐的桌 + 时段重叠判断

## 澄清问题

- 一桌固定用餐时长还是按时段订？
- 大桌能不能拼小桌、拆桌？
- 订满时要不要候补名单？
- 要不要收订金防 no-show？

**默认假设（问不到就按这个走）**：每单固定占 2 小时；不拼桌；无候补（只讲）；不收订金。

## 核心 API

- `TableReservation reserve(String guest, int partySize, int startHour)`
- `void cancel(String reservationId)`
- `boolean canSeat(int partySize)（DiningTable）`

## 精简类设计

- DiningTable — id / capacity + canSeat()
- TableReservation — tableId / partySize / startHour + endHour() / overlaps() / isActive()
- RestaurantService — findBestTable best-fit + 时段冲突检查

## UML 类图

完整 UML 类图 · 带连接线（类 5 个：实线框真写 3 · 虚线框只讲 2）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% DiningTable：真写
    class DiningTable {
        id
        capacity
        canSeat(partySize)
    }
    cssClass "DiningTable" write
    %% TableReservation：真写
    class TableReservation {
        id
        tableId
        partySize
        startHour
        endHour()
        overlaps(hour)
        isActive()
    }
    cssClass "TableReservation" write
    %% RestaurantService：真写
    class RestaurantService {
        reserve(guest, party, hour)
        findBestTable(party, hour)
        cancel(id)
    }
    cssClass "RestaurantService" write
    %% Waitlist：只讲不写
    class Waitlist {
        enqueue()
        pollFitting(partySize)
    }
    cssClass "Waitlist" talk
    %% DepositPolicy：只讲不写
    class DepositPolicy {
        required(partySize)
    }
    cssClass "DepositPolicy" talk
    RestaurantService "1" *-- "1..*" DiningTable : 组合，全部桌子
    RestaurantService "1" *-- "0..*" TableReservation : 组合，全部预订
    TableReservation "1" --> "1" DiningTable : 关联，预订指向一张桌
    RestaurantService "1" ..> "1" Waitlist : 依赖，无桌时入候补（只讲）
    DepositPolicy "1" ..> "1" RestaurantService : 依赖，订金规则供服务调用（只讲）
    Waitlist "1" ..> "0..*" TableReservation : 依赖，递补生成预订（只讲）
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `DiningTable` | class | 真写 | 实体 | id \| capacity \| canSeat(partySize) | 一张桌子 |
| `TableReservation` | class | 真写 | 实体 | id \| tableId \| partySize \| startHour \| endHour() \| overlaps(hour) \| isActive() | 一笔订桌，固定占 2 小时 |
| `RestaurantService` | class | 真写 | 服务 | reserve(guest, party, hour) \| findBestTable(party, hour) \| cancel(id) | best-fit 选桌 + 时段冲突检查 |
| `Waitlist` | class | 只讲不写 | 只讲：候补名单 | enqueue() \| pollFitting(partySize) | 订满排队，取消时自动递补 |
| `DepositPolicy` | class | 只讲不写 | 只讲：订金策略 | required(partySize) | 大桌/高峰收订金防 no-show |

### UML 连接线关系清单

- RestaurantService ◆—— DiningTable（1→1..*）：组合，全部桌子
- RestaurantService ◆—— TableReservation（1→0..*）：组合，全部预订
- TableReservation —— DiningTable（1→1）：关联，预订指向一张桌
- RestaurantService - - -> Waitlist（1→1）：依赖，无桌时入候补（只讲）
- DepositPolicy - - -> RestaurantService（1→1）：依赖，订金规则供服务调用（只讲）
- Waitlist - - -> TableReservation（1→0..*）：依赖，递补生成预订（只讲）

## 核心 Java 代码（101 行）

源文件：[`src/Restaurant.java`](../src/Restaurant.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
class DiningTable {
    final int id;
    final int capacity;
    DiningTable(int id, int capacity) {
        this.id = id;
        this.capacity = capacity;
    }
    // 这张桌坐不坐得下这一行人
    boolean canSeat(int partySize) {
        return capacity >= partySize;
    }
}
class TableReservation {
    static final int DURATION_HOURS = 2; // 每单占用 2 小时
    final String id;
    final int tableId;
    final String guest;
    final int partySize;
    final int startHour; // 简化：整点时段
    boolean cancelled = false;
    TableReservation(String id, int tableId, String guest, int partySize, int startHour) {
        this.id = id;
        this.tableId = tableId;
        this.guest = guest;
        this.partySize = partySize;
        this.startHour = startHour;
    }
    // 占用结束时刻（不含）
    int endHour() {
        return startHour + DURATION_HOURS;
    }
    // 是否仍有效
    boolean isActive() {
        return !cancelled;
    }
    // 时段重叠：[start, end) 半开区间
    boolean overlaps(int hour) {
        return hour < endHour() && hour + DURATION_HOURS > startHour;
    }
}
class RestaurantService {
    private final List<DiningTable> tables = new ArrayList<>();
    private final Map<String, TableReservation> reservations = new HashMap<>();
    private int nextId = 1;
    void addTable(DiningTable t) {
        tables.add(t);
    }
    // 订桌：best-fit 选最小够坐且时段无冲突的桌
    synchronized TableReservation reserve(String guest, int partySize, int startHour) {
        DiningTable best = findBestTable(partySize, startHour);
        if (best == null) {
            throw new IllegalStateException("no table available");
        }
        TableReservation r = new TableReservation("T" + (nextId++), best.id, guest, partySize, startHour);
        reservations.put(r.id, r);
        return r;
    }
    // best-fit 扫描：canSeat 且 isFree 里选容量最小的
    private DiningTable findBestTable(int partySize, int startHour) {
        DiningTable best = null;
        for (DiningTable t : tables) {
            if (!t.canSeat(partySize) || !isFree(t.id, startHour)) {
                continue;
            }
            if (best == null || t.capacity < best.capacity) {
                best = t;
            }
        }
        return best;
    }
    // 某桌在某时段是否被占
    private boolean isFree(int tableId, int hour) {
        for (TableReservation r : reservations.values()) {
            if (r.tableId == tableId && r.isActive() && r.overlaps(hour)) {
                return false;
            }
        }
        return true;
    }
    // 取消预订
    void cancel(String reservationId) {
        TableReservation r = reservations.get(reservationId);
        if (r == null) {
            throw new IllegalArgumentException("unknown reservation");
        }
        r.cancelled = true;
    }
}
public class Restaurant {
    // smoke: 2 人订 18 点拿到 2 人小桌，4 人拿到 4 人桌
    public static void main(String[] args) {
        RestaurantService svc = new RestaurantService();
        svc.addTable(new DiningTable(1, 2));
        svc.addTable(new DiningTable(2, 4));
        svc.addTable(new DiningTable(3, 8));
        System.out.println("party2->table" + svc.reserve("alice", 2, 18).tableId);
        System.out.println("party4->table" + svc.reserve("bob", 4, 18).tableId);
        System.out.println("party3->table" + svc.reserve("carol", 3, 18).tableId);
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- DiningTable.canSeat + overlaps 的 2 小时窗口判断
- reserve 的 findBestTable best-fit + isFree 过滤
- cancel 改标记

### 只讲不写（口头扩展，标准答案见下）

- 候补名单：取消时按人数匹配队首自动递补
- 拼桌/拆桌的组合选择
- no-show 订金与超时释放（订后 15 分钟未到店）
- 与 Hotel 的区间模型复用：可抽公共 Interval 工具

## 只讲不写 · 面试标准答案

### 1. 候补名单：取消时按人数匹配队首自动递补

**Talk track（30–60 秒，照着说）**：“When no table fits, the request joins a waitlist with party size and time slot instead of just failing. The key moment is cancellation: before the table returns to the pool, I scan the waitlist for the first party that fits that table and slot, book it for them, and notify. Scanning for first-fit rather than strict head-of-line avoids a party of eight blocking a freed two-top forever.”

关键签名（被要求写，先落这几行）：

```java
int joinWaitlist(String guest, int partySize, int startHour);
void promoteFromWaitlist(DiningTable freed, int startHour);
```

- **核心不变量 / 并发 / 一致性**：取消先递补候补再释放回池；递补必须同时满足容量与时段；被递补者有确认时限，超时转下一位。
- **扩展路径（被追问时先写哪几行）**：先写 waitlist 列表存请求，cancel 末尾遍历找 partySize<=table.capacity 且时段匹配的第一位，调 reserve 落单并移除。
- **与核心代码的接点**：接点：RestaurantService.reserve 无桌分支改为入队（或新增 joinWaitlist）；cancel 释放后接 promoteFromWaitlist。

### 2. 拼桌/拆桌的组合选择

**Talk track（30–60 秒，照着说）**：“Combining tables turns best-fit into a subset-sum flavored search: choose a set of free tables whose total capacity covers the party with minimal waste, ideally physically adjacent. With restaurant-scale table counts, a greedy pass over sorted free tables is usually enough, and I would say so rather than over-engineer. Splitting is the reverse: a large table can serve two small parties only if the restaurant allows shared seating, which is a policy flag.”

关键签名（被要求写，先落这几行）：

```java
List<DiningTable> combineTables(int partySize, int startHour);
// 贪心：空桌按容量排序，逐个加入直到总容量够
```

- **核心不变量 / 并发 / 一致性**：拼桌总容量>=人数且浪费最小化；被拼的每张桌时段都空闲；拼桌预订取消要整组释放不能漏桌。
- **扩展路径（被追问时先写哪几行）**：先写 combineTables：筛时段空闲桌按 capacity 排序，累加直到够人数返回组合；reserve 落单时对组合逐桌建预订并共享 groupId。
- **与核心代码的接点**：接点：RestaurantService.reserve 找单桌失败后走 combineTables；TableReservation 加 groupId 关联同组预订。

### 3. no-show 订金与超时释放（订后 15 分钟未到店）

**Talk track（30–60 秒，照着说）**：“No-shows waste peak tables, so large parties or peak slots require a deposit, and every reservation has a grace period, say fifteen minutes after the slot start. If the party has not checked in, the reservation auto-cancels, the table returns to the pool or the waitlist, and the deposit is kept or partially refunded by policy. The check-in action is what separates a real arrival from a ghost booking.”

关键签名（被要求写，先落这几行）：

```java
long depositCents(int partySize, int startHour);
void checkIn(String reservationId);
int releaseNoShows(int currentHour, int graceMinutes);
```

- **核心不变量 / 并发 / 一致性**：超时未到店自动释放不等人处理；订金规则按人数/时段统一计算；释放后优先递补候补名单。
- **扩展路径（被追问时先写哪几行）**：先写：TableReservation 加 checkedIn 标记，releaseNoShows 扫 startHour 已过宽限且未 checkIn 的置 cancelled 并触发递补。
- **与核心代码的接点**：接点：RestaurantService 新增 checkIn/releaseNoShows；reserve 时按 DepositPolicy 收订金。

### 4. 与 Hotel 的区间模型复用：可抽公共 Interval 工具

**Talk track（30–60 秒，照着说）**：“Restaurant and hotel reservations share the same skeleton: a resource, a half-open time interval, and an overlap check. I would extract an Interval value object with an overlaps method and reuse it in both, with hours here and dates there, or unify on instants. Naming that reuse in the interview signals you see structure across problems, but I would not refactor live unless asked; I would point at the seam.”

关键签名（被要求写，先落这几行）：

```java
record Interval(long start, long end) {
    boolean overlaps(Interval other) { return start < other.end && other.start < end; }
}
```

- **核心不变量 / 并发 / 一致性**：区间统一半开 [start,end) 语义；overlaps 公式只有一份实现；资源+区间+best-fit 骨架两题共用。
- **扩展路径（被追问时先写哪几行）**：先写 Interval 记录类与 overlaps，TableReservation.overlaps 改为委托 new Interval(startHour, startHour+2).overlaps(...)。
- **与核心代码的接点**：接点：TableReservation 与 Hotel 的 Reservation 都可委托 Interval；RestaurantService.isFree 调用点不变。

## Dry run

桌：2 人桌 #1、4 人桌 #2、8 人桌 #3。18 点：2 人 canSeat 命中全部，best-fit 订到 #1；4 人订到 #2；3 人订到 #3（#2 同时段已占）。输出 party2->table1 party4->table2 party3->table3。

## Follow-up 速答（文字 + 示例代码）

### Q：为什么 best-fit 而不是先来先占大桌？

A：大桌是稀缺资源，小团体占掉后大团体无桌。best-fit 的代价是 O(n) 扫描，桌子数量级下无所谓——和 Locker 是同一条原则，面试时可以点出共性。

```java
// best-fit 选桌：容量够用里最小的，不让小团体占大桌
DiningTable best = null;
for (DiningTable t : tables) {
    if (t.canSeat(partySize) && isFree(t.id, startHour)) {
        if (best == null || t.capacity < best.capacity) {
            best = t;
        }
    }
}
```

### Q：用餐时长不固定怎么办？

A：把固定 2 小时改成 reservation 自带 duration 或 endHour，overlaps 公式不变。粒度从整点改 LocalDateTime 也一样，模型不用动。

```java
// 用餐时长不固定：reservation 自带 endHour，overlaps 公式不变
class TableReservation {
    final int startHour;
    final int endHour;
    boolean overlaps(int hour, int durationHours) {
        return startHour < hour + durationHours && hour < endHour;
    }
}
// 粒度改 LocalDateTime 同理，模型不动
```

### Q：候补怎么实现？

A：订满时把请求放等待队列（带人数和时段），cancel 触发时扫队列找第一个人数能坐下且时段匹配的递补并通知。

```java
// 候补递补：需新增 WaitlistEntry/waitlist/notifyGuest；cancel 时扫队列递补
void promoteFromWaitlist(DiningTable freed, int startHour) {
    for (WaitlistEntry e : waitlist) {
        if (e.partySize <= freed.capacity && e.startHour == startHour) {
            waitlist.remove(e);
            reserve(e.guest, e.partySize, e.startHour);
            notifyGuest(e.guest);
            return;
        }
    }
}
```

### Q：这题和 Hotel Reservation 有什么区别？

A：骨架相同（资源 + 区间 + best-fit），差异在粒度（小时 vs 天）和资源属性（容量 vs 房型）。能说出这种复用关系是加分项。

```java
// 与 Hotel 同骨架：资源 + 半开区间 + best-fit，差异在粒度
boolean overlaps(int hour) {
    return hour < endHour() && startHour < hour + DURATION_HOURS;
}
// Hotel 版把 hour 换 LocalDate、capacity 换 RoomType，公式同构
```

## 翻车点

- 给小团体分大桌不提 best-fit
- 时段重叠判断漏掉「占用时长」只比开始时间
- 和 Hotel 写成完全两套逻辑，不提共性
