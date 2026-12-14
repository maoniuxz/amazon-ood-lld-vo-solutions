# 21. Airport Boarding

- **时间预算**：设计+编码约 18 分钟（核心代码 93 行）
- **Pattern / 关键词**：优先队列
- **核心 Java 源码**：[`src/Boarding.java`](../src/Boarding.java)

> **这题的灵魂**：登机顺序 = 组别优先、同组先值机先登：BOARDING_ORDER 比较器单独命名，规则变更只改一处

## 澄清问题

- 登机组别怎么划分？同组内按什么排？
- 每批叫多少人？
- 特殊乘客（婴儿、轮椅）怎么优先？
- 关闸时间后还能登机吗？

**默认假设（问不到就按这个走）**：四组（头等/商务/优经/经济）；同组按值机序号；批量叫号；关闸即 NO_SHOW。

## 核心 API

- `void checkIn(Passenger p)`
- `List boardNext(int n)`
- `void closeGate()`

## 精简类设计

- BoardingGroup — 枚举顺序即优先级
- PassengerStatus — CHECKED_IN / BOARDED / NO_SHOW
- Flight — 航班实体：number / gate
- Passenger — group + seat + checkInSeq + status
- BoardingService — Flight + PriorityQueue(BOARDING_ORDER) + 状态表

## UML 类图

完整 UML 类图 · 带连接线（类 7 个：实线框真写 5 · 虚线框只讲 2）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% BoardingGroup：真写
    class BoardingGroup {
        <<enumeration>>
        FIRST_CLASS
        BUSINESS
        ECONOMY_PREMIUM
        ECONOMY
    }
    cssClass "BoardingGroup" write
    %% PassengerStatus：真写
    class PassengerStatus {
        <<enumeration>>
        CHECKED_IN
        BOARDED
        NO_SHOW
    }
    cssClass "PassengerStatus" write
    %% Flight：真写
    class Flight {
        number
        gate
    }
    cssClass "Flight" write
    %% Passenger：真写
    class Passenger {
        id
        name
        group
        seat
        checkInSeq
        status
    }
    cssClass "Passenger" write
    %% BoardingService：真写
    class BoardingService {
        flight
        queue
        BOARDING_ORDER
        checkIn(p)
        boardNext(n)
        closeGate()
    }
    cssClass "BoardingService" write
    %% NotificationService：只讲不写
    class NotificationService {
        <<interface>>
        notifyBoarding(group)
    }
    cssClass "NotificationService" talk
    %% OverbookingHandler：只讲不写
    class OverbookingHandler {
        seekVolunteers()
    }
    cssClass "OverbookingHandler" talk
    BoardingService "1" *-- "0..*" Passenger : 组合，优先队列持有待登机乘客
    Passenger "1" --> "1" BoardingGroup : 关联，乘客组别
    Passenger "1" --> "1" PassengerStatus : 关联，乘客状态
    BoardingService "1" ..> "1" NotificationService : 依赖，叫号时广播（只讲）
    BoardingService "1" ..> "1" OverbookingHandler : 依赖，超售时触发（只讲）
    OverbookingHandler "1" ..> "0..*" Passenger : 依赖，征集志愿者（只讲）
    NotificationService "1" ..> "1" BoardingGroup : 依赖，按组广播叫号（只讲）
    BoardingService "1" --> "1" Flight : 关联，服务哪个航班
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `BoardingGroup` | enum | 真写 | 登机组别 | FIRST_CLASS \| BUSINESS \| ECONOMY_PREMIUM \| ECONOMY | 枚举顺序即优先级 |
| `PassengerStatus` | enum | 真写 | 乘客状态 | CHECKED_IN \| BOARDED \| NO_SHOW | 关闸后剩余转 NO_SHOW |
| `Flight` | class | 真写 | 实体 | number \| gate | 登机队列属于某个航班 |
| `Passenger` | class | 真写 | 实体 | id \| name \| group \| seat \| checkInSeq \| status | 一名乘客 |
| `BoardingService` | class | 真写 | 服务 | flight \| queue \| BOARDING_ORDER \| checkIn(p) \| boardNext(n) \| closeGate() | 优先队列驱动叫号登机 |
| `NotificationService` | interface | 只讲不写 | 只讲：通知 | notifyBoarding(group) | 按组广播登机通知 |
| `OverbookingHandler` | class | 只讲不写 | 只讲：超售处理 | seekVolunteers() | 反向用优先级征集志愿者 |

### UML 连接线关系清单

- BoardingService ◆—— Passenger（1→0..*）：组合，优先队列持有待登机乘客
- Passenger —— BoardingGroup（1→1）：关联，乘客组别
- Passenger —— PassengerStatus（1→1）：关联，乘客状态
- BoardingService - - -> NotificationService（1→1）：依赖，叫号时广播（只讲）
- BoardingService - - -> OverbookingHandler（1→1）：依赖，超售时触发（只讲）
- OverbookingHandler - - -> Passenger（1→0..*）：依赖，征集志愿者（只讲）
- NotificationService - - -> BoardingGroup（1→1）：依赖，按组广播叫号（只讲）
- BoardingService —— Flight（1→1）：关联，服务哪个航班

## 核心 Java 代码（93 行）

源文件：[`src/Boarding.java`](../src/Boarding.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
// 登机组别：数字越小越先登机
enum BoardingGroup { FIRST_CLASS, BUSINESS, ECONOMY_PREMIUM, ECONOMY }
enum PassengerStatus { CHECKED_IN, BOARDED, NO_SHOW }
// 航班是实体：登机队列属于某个航班的某个登机口
class Flight {
    final String number;
    final String gate;
    Flight(String number, String gate) {
        this.number = number;
        this.gate = gate;
    }
}
class Passenger {
    final String id;
    final String name;
    final BoardingGroup group;
    final String seat;
    final int checkInSeq; // 同组内按值机顺序
    PassengerStatus status = PassengerStatus.CHECKED_IN;
    Passenger(String id, String name, BoardingGroup group, String seat, int checkInSeq) {
        this.id = id;
        this.name = name;
        this.group = group;
        this.seat = seat;
        this.checkInSeq = checkInSeq;
    }
    // 是否已登机
    boolean isBoarded() {
        return status == PassengerStatus.BOARDED;
    }
}
class BoardingService {
    // 登机顺序规则单独命名：先组别，后值机顺序
    // 规则变更（特殊乘客优先）只改这个比较器
    static final Comparator<Passenger> BOARDING_ORDER =
        Comparator.comparing((Passenger p) -> p.group)
            .thenComparingInt(p -> p.checkInSeq);
    private final Flight flight;
    private final PriorityQueue<Passenger> queue = new PriorityQueue<>(BOARDING_ORDER);
    private final Map<String, Passenger> byId = new HashMap<>();
    private boolean gateClosed = false;
    BoardingService(Flight flight) {
        this.flight = flight;
    }
    // 值机：入队等待登机
    synchronized void checkIn(Passenger p) {
        if (gateClosed) {
            throw new IllegalStateException("gate closed");
        }
        byId.put(p.id, p);
        queue.add(p);
    }
    // 叫下一批：按登机顺序取出 n 人并标记已登机
    synchronized List<Passenger> boardNext(int n) {
        List<Passenger> batch = new ArrayList<>();
        while (!queue.isEmpty() && batch.size() < n) {
            Passenger p = queue.poll();
            p.status = PassengerStatus.BOARDED;
            batch.add(p);
        }
        return batch;
    }
    // 关闸：队列里剩下的人标记为误机
    synchronized void closeGate() {
        gateClosed = true;
        Passenger p;
        while ((p = queue.poll()) != null) {
            p.status = PassengerStatus.NO_SHOW;
        }
    }
    // 查某乘客状态
    PassengerStatus statusOf(String passengerId) {
        Passenger p = byId.get(passengerId);
        if (p == null) {
            throw new IllegalArgumentException("unknown passenger: " + passengerId);
        }
        return p.status;
    }
}
public class Boarding {
    // smoke: 经济舱先值机，但第一批叫到的应是头等舱
    public static void main(String[] args) {
        BoardingService svc = new BoardingService(new Flight("UA123", "A7"));
        svc.checkIn(new Passenger("p1", "Eco Eve", BoardingGroup.ECONOMY, "28C", 1));
        svc.checkIn(new Passenger("p2", "First Fred", BoardingGroup.FIRST_CLASS, "1A", 2));
        svc.checkIn(new Passenger("p3", "Biz Beth", BoardingGroup.BUSINESS, "5B", 3));
        List<Passenger> first = svc.boardNext(2);
        System.out.println(first.get(0).name + ", " + first.get(1).name);
        svc.closeGate();
        System.out.println("p1=" + svc.statusOf("p1"));
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- BOARDING_ORDER 比较器：先 group 后 checkInSeq
- boardNext 批量出队 + 标记 BOARDED
- closeGate 把剩余标记 NO_SHOW

### 只讲不写（口头扩展，标准答案见下）

- 特殊需求乘客（轮椅/婴儿）插入最高优先
- 超售时的志愿者征集与补偿（和登机顺序反着用）
- 多登机口并行与广播通知
- 改签乘客的重新入队

## 只讲不写 · 面试标准答案

### 1. 特殊需求乘客（轮椅/婴儿）插入最高优先

**Talk track（30–60 秒，照着说）**：“Passengers needing assistance, wheelchair users or families with infants, board before everyone, ahead of first class. I would model that as a flag on the passenger and put it first in the comparator, before group and check-in sequence. Putting the rule in the comparator rather than special-casing boardNext keeps all ordering policy in one place, and adding another priority tier later is one more comparator layer.”

关键签名（被要求写，先落这几行）：

```java
boolean needsAssistance;
// 比较器：needsAssistance -> group -> checkInSeq
```

- **核心不变量 / 并发 / 一致性**：特殊需求永远最先；排序规则全在比较器一处；同层内顺序确定（checkInSeq 兜底）。
- **扩展路径（被追问时先写哪几行）**：先写：Passenger 加 needsAssistance 字段，queue 比较器最前面加 comparing(p -> !p.needsAssistance)。
- **与核心代码的接点**：接点：BoardingService.queue 的 Comparator 改造；checkIn/boardNext 不变。

### 2. 超售时的志愿者征集与补偿（和登机顺序反着用）

**Talk track（30–60 秒，照着说）**：“Overbooking flips the priority logic: to find volunteers to give up seats, you approach the lowest-priority passengers first, economy, late check-in, cheapest fare, offering escalating compensation. The same ordering data drives it in reverse, which is a nice reuse to point out. Volunteers are rebooked and compensated; only if nobody volunteers do you involuntarily deny boarding, by the same reverse order with regulatory compensation.”

关键签名（被要求写，先落这几行）：

```java
List<Passenger> seekVolunteers(int seatsNeeded);
// 反向优先级：组别低、值机晚、票价低先谈
```

- **核心不变量 / 并发 / 一致性**：志愿者优先于强制拒载；征集顺序与登机顺序反向复用同一比较器；补偿与改签原子完成不能只拿钱没票。
- **扩展路径（被追问时先写哪几行）**：先写 seekVolunteers：byId 中未登机乘客按比较器逆序排序，取前 seatsNeeded 名谈补偿并标记改签。
- **与核心代码的接点**：接点：BoardingService 新增 seekVolunteers 复用 queue 比较器 reversed；closeGate 前处理超售。

### 3. 多登机口并行与广播通知

**Talk track（30–60 秒，照着说）**：“Parallel gates mean boarding calls must reach the right passengers: each gate boards its own flight, and notifications go by group to that flight's passengers only. I would keep one BoardingService per flight, which the current design already is, and have boardNext trigger a notification to the called group. The concurrency concern is per-flight, so synchronized per service instance is enough; there is no cross-flight shared state to protect.”

关键签名（被要求写，先落这几行）：

```java
void notifyBoarding(String flightId, BoardingGroup group);
// 一航班一个 BoardingService 实例，互不共享状态
```

- **核心不变量 / 并发 / 一致性**：通知按航班+组别精准广播不串航班；每航班状态隔离；叫号与通知顺序一致（先叫后播）。
- **扩展路径（被追问时先写哪几行）**：先写：boardNext 取批后按 batch 的 group 调 notificationService.notifyBoarding(flightId, group)；BoardingService 加 flightId 字段。
- **与核心代码的接点**：接点：BoardingService 构造注入 NotificationService 与 flightId；多航班由上层 Map<flightId, BoardingService> 管理。

### 4. 改签乘客的重新入队

**Talk track（30–60 秒，照着说）**：“A rebooked passenger joining a new flight keeps their original group but gets a new check-in sequence on that flight, so they do not jump ahead of passengers who checked in earlier there. If they were already marked no-show on the old flight, that status stays with the old flight's record. The modeling point is that boarding state belongs to the passenger-flight pair, not to the passenger alone.”

关键签名（被要求写，先落这几行）：

```java
void rebookTo(BoardingService newFlight, Passenger p, int newCheckInSeq);
// 新航班新序号，组别保留，旧航班 NO_SHOW 记录保留
```

- **核心不变量 / 并发 / 一致性**：改签在新航班按新序号排队不插队；旧航班状态记录不被覆盖；同一乘客同时只在一个航班队列中。
- **扩展路径（被追问时先写哪几行）**：先写 rebookTo：new Passenger(p.id, p.name, p.group, newCheckInSeq) 后 newFlight.checkIn(...)，旧航班 byId 记录保留。
- **与核心代码的接点**：接点：上层协调两个 BoardingService 实例；checkIn 入口不变。

## Dry run

航班 UA123 登机口 A7。值机顺序：经济舱 Eve 先值机（seq 1）、头等 Fred（seq 2）、商务 Beth（seq 3）。boardNext(2) → 先 Fred 后 Beth（组别压过值机顺序）；closeGate 后 Eve 变 NO_SHOW。输出 First Fred, Biz Beth 与 p1=NO_SHOW。

## Follow-up 速答（文字 + 示例代码）

### Q：为什么用 PriorityQueue 而不是每次排序？

A：乘客是陆续值机、陆续登机的流式过程，优先队列入队 O(log n)、出队 O(log n)；每次全排序是 O(n log n) 还要反复做。规则变化只改比较器一处。

```java
// PriorityQueue 流式叫号：入队/出队 O(log n)，不反复全排序
private final PriorityQueue<Passenger> queue = new PriorityQueue<>(
    Comparator.comparing((Passenger p) -> p.group)
        .thenComparingInt(p -> p.checkInSeq));
synchronized void checkIn(Passenger p) {
    byId.put(p.id, p);
    queue.add(p);
}
```

### Q：同组同序号冲突？

A：checkInSeq 由值机系统全局递增发放，天然不重复；真冲突时再加 passengerId 字典序兜底，保证比较器全序、队列行为确定。

```java
// 同组冲突兜底：比较器最后加 passengerId 保证全序
Comparator<Passenger> boardingOrder = BOARDING_ORDER
// 兜底版: Comparator
    .comparing((Passenger p) -> p.group)
    .thenComparingInt(p -> p.checkInSeq)
    .thenComparing(p -> p.id);
// checkInSeq 全局递增天然不重复，id 兜底让队列行为确定
```

### Q：轮椅乘客要最先登机怎么加？

A：给 Passenger 加 needsAssistance 标记，比较器最前面先比这一项——规则分层写在比较器里，不要在 boardNext 里写特殊 if。

```java
// 轮椅乘客最先：比较器最前面先比 needsAssistance
Comparator<Passenger> withAssistance = Comparator
    .comparing((Passenger p) -> !p.needsAssistance)
    .thenComparing(p -> p.group)
    .thenComparingInt(p -> p.checkInSeq);
// 规则分层写在比较器里，不在 boardNext 写特殊 if
```

### Q：超售要请人下机按什么顺序？

A：反向用同一套优先级：组别低、值机晚、票价低的先谈志愿补偿。能说出复用关系即可，不用写。

```java
// 超售请人下机：反向用同一套优先级谈志愿补偿
List<Passenger> volunteerOrder = new ArrayList<>(byId.values());
volunteerOrder.sort(BOARDING_ORDER.reversed());
for (Passenger p : volunteerOrder) {
    if (p.status == PassengerStatus.CHECKED_IN) {
        offerCompensation(p);
    }
}
// 组别低、值机晚的先谈；无人志愿才强制拒载
```

## 翻车点

- 用值机顺序当登机顺序，组别没生效
- 出队后忘了改状态，关闸统计全错
- 特殊乘客用一堆 if 硬编码，不进比较器
