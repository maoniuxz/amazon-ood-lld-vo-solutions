# 10. Food Delivery

- **时间预算**：设计+编码约 22 分钟（核心代码 115 行）
- **Pattern / 关键词**：状态机
- **核心 Java 源码**：[`src/FoodDelivery.java`](../src/FoodDelivery.java)

> **这题的灵魂**：订单状态机只许沿合法路径走（canTransitionTo 守卫）；Order 绑定 Restaurant，派单选离餐厅最近的空闲骑手

## 澄清问题

- 要建模哪些角色：顾客、餐厅、骑手、平台？
- 订单状态有哪些、能不能取消？
- 派单规则：最近、评分还是顺路拼单？
- 支付在哪一步？

**默认假设（问不到就按这个走）**：只写平台侧核心：订单+骑手；状态六态；派单按曼哈顿距离最近；支付只讲不写。

## 核心 API

- `Order placeOrder(String customerId, Restaurant restaurant, long totalCents)`
- `void advance(String orderId, OrderStatus next)`
- `String assignDriver(String orderId)`
- `boolean canTransitionTo(OrderStatus next)（Order）`

## 精简类设计

- OrderStatus — 六态枚举
- Restaurant — 餐厅实体：id / 坐标
- Order — id / customerId / restaurant / totalCents / status + canTransitionTo()
- Driver — id / 坐标 / available + distanceTo(restaurant)
- DeliveryService — 下单 / 状态守卫 / 派单

## UML 类图

完整 UML 类图 · 带连接线（类 7 个：实线框真写 5 · 虚线框只讲 2）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% OrderStatus：真写
    class OrderStatus {
        <<enumeration>>
        PLACED
        CANCELLED
    }
    cssClass "OrderStatus" write
    %% Restaurant：真写
    class Restaurant {
        id
        x
        y
    }
    cssClass "Restaurant" write
    %% Order：真写
    class Order {
        id
        customerId
        restaurant
        status
        canTransitionTo(next)
    }
    cssClass "Order" write
    %% Driver：真写
    class Driver {
        id
        x
        y
        available
        distanceTo(restaurant)
    }
    cssClass "Driver" write
    %% DeliveryService：真写
    class DeliveryService {
        placeOrder(cust, restaurant, total)
        advance(id, next)
        assignDriver(id)
    }
    cssClass "DeliveryService" write
    %% PaymentService：只讲不写
    class PaymentService {
        <<interface>>
        pay()
        refund()
    }
    cssClass "PaymentService" talk
    %% DispatchQueue：只讲不写
    class DispatchQueue {
        enqueue()
        poll()
    }
    cssClass "DispatchQueue" talk
    DeliveryService "1" *-- "0..*" Order : 组合，全部订单
    DeliveryService "1" *-- "0..*" Driver : 组合，骑手池
    Order "1" --> "1" OrderStatus : 关联，订单当前状态
    Order "1" --> "1" Driver : 关联，driverId 指向被派骑手
    DeliveryService "1" ..> "1" PaymentService : 依赖，下单时收费（只讲）
    DeliveryService "1" ..> "1" DispatchQueue : 依赖，无骑手时入队（只讲）
    Restaurant "1" ..> "0..*" Order : 依赖，接单/拒单（只讲）
    DeliveryService "1" ..> "1..*" Restaurant : 依赖，下单绑定商家
    Order "1" --> "1" Restaurant : 关联，订单所属餐厅
    Driver "1" ..> "1" Restaurant : 依赖，distanceTo 算到店距离
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `OrderStatus` | enum | 真写 | 订单状态 | PLACED → … → DELIVERED \| CANCELLED | 六态，转移由守卫表控制 |
| `Restaurant` | class | 真写 | 实体 | id \| x / y | 订单绑定餐厅，派单算到店距离 |
| `Order` | class | 真写 | 实体 | id \| customerId \| restaurant \| status \| canTransitionTo(next) | 一笔订单 |
| `Driver` | class | 真写 | 实体 | id \| x / y \| available \| distanceTo(restaurant) | 骑手及其空闲标记 |
| `DeliveryService` | class | 真写 | 服务/状态机守卫 | placeOrder(cust, restaurant, total) \| advance(id, next) \| assignDriver(id) | 下单、状态推进、最近骑手派单 |
| `PaymentService` | interface | 只讲不写 | 只讲：支付 | pay() \| refund() | 下单支付与取消退款 |
| `DispatchQueue` | class | 只讲不写 | 只讲：待派队列 | enqueue() \| poll() | 无空闲骑手时订单排队等再派 |

### UML 连接线关系清单

- DeliveryService ◆—— Order（1→0..*）：组合，全部订单
- DeliveryService ◆—— Driver（1→0..*）：组合，骑手池
- Order —— OrderStatus（1→1）：关联，订单当前状态
- Order —— Driver（1→1）：关联，driverId 指向被派骑手
- DeliveryService - - -> PaymentService（1→1）：依赖，下单时收费（只讲）
- DeliveryService - - -> DispatchQueue（1→1）：依赖，无骑手时入队（只讲）
- Restaurant - - -> Order（1→0..*）：依赖，接单/拒单（只讲）
- DeliveryService - - -> Restaurant（1→1..*）：依赖，下单绑定商家
- Order —— Restaurant（1→1）：关联，订单所属餐厅
- Driver - - -> Restaurant（1→1）：依赖，distanceTo 算到店距离

## 核心 Java 代码（115 行）

源文件：[`src/FoodDelivery.java`](../src/FoodDelivery.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
// 订单状态机：只允许沿箭头走，终态不可再变
enum OrderStatus { PLACED, CONFIRMED, PREPARING, PICKED_UP, DELIVERED, CANCELLED }
class Restaurant {
    final String id;
    final int x;
    final int y;
    Restaurant(String id, int x, int y) {
        this.id = id;
        this.x = x;
        this.y = y;
    }
}
class Driver {
    final String id;
    final int x;
    final int y;
    boolean available = true;
    Driver(String id, int x, int y) {
        this.id = id;
        this.x = x;
        this.y = y;
    }
    // 是否空闲可派
    boolean isAvailable() {
        return available;
    }
    // 到餐厅的曼哈顿距离
    int distanceTo(Restaurant restaurant) {
        return Math.abs(x - restaurant.x) + Math.abs(y - restaurant.y);
    }
}
class Order {
    final String id;
    final String customerId;
    final Restaurant restaurant;
    final long totalCents;
    OrderStatus status = OrderStatus.PLACED;
    String driverId;
    Order(String id, String customerId, Restaurant restaurant, long totalCents) {
        this.id = id;
        this.customerId = customerId;
        this.restaurant = restaurant;
        this.totalCents = totalCents;
    }
    // 状态转移守卫表：当前状态能不能跳到 next
    boolean canTransitionTo(OrderStatus next) {
        return switch (status) {
            case PLACED -> next == OrderStatus.CONFIRMED || next == OrderStatus.CANCELLED;
            case CONFIRMED -> next == OrderStatus.PREPARING || next == OrderStatus.CANCELLED;
            case PREPARING -> next == OrderStatus.PICKED_UP;
            case PICKED_UP -> next == OrderStatus.DELIVERED;
            default -> false;
        };
    }
}
class DeliveryService {
    private final Map<String, Order> orders = new HashMap<>();
    private final List<Driver> drivers = new ArrayList<>();
    private int nextId = 1;
    void addDriver(Driver d) {
        drivers.add(d);
    }
    // 下单：订单绑定餐厅，派单时才知道去哪取餐
    Order placeOrder(String customerId, Restaurant restaurant, long totalCents) {
        Order o = new Order("O" + (nextId++), customerId, restaurant, totalCents);
        orders.put(o.id, o);
        return o;
    }
    // 推进状态：非法跳转直接抛错
    void advance(String orderId, OrderStatus next) {
        Order o = orders.get(orderId);
        if (!o.canTransitionTo(next)) {
            throw new IllegalStateException("bad transition " + o.status + " -> " + next);
        }
        o.status = next;
    }
    // 派单：选离餐厅最近的空闲骑手并原子占用
    synchronized String assignDriver(String orderId) {
        Order o = orders.get(orderId);
        Driver best = findNearestDriver(o.restaurant);
        if (best == null) {
            throw new IllegalStateException("no driver available");
        }
        best.available = false;
        o.driverId = best.id;
        return best.id;
    }
    // 在空闲骑手里找离餐厅最近的
    private Driver findNearestDriver(Restaurant restaurant) {
        Driver best = null;
        for (Driver d : drivers) {
            if (!d.isAvailable()) {
                continue;
            }
            if (best == null || d.distanceTo(restaurant) < best.distanceTo(restaurant)) {
                best = d;
            }
        }
        return best;
    }
}
public class FoodDelivery {
    // smoke: 下单 -> 确认 -> 派离餐厅最近的骑手
    public static void main(String[] args) {
        DeliveryService svc = new DeliveryService();
        svc.addDriver(new Driver("d-far", 10, 10));
        svc.addDriver(new Driver("d-near", 1, 2));
        Restaurant restaurant = new Restaurant("r1", 0, 0);
        Order o = svc.placeOrder("cust-1", restaurant, 2599);
        svc.advance(o.id, OrderStatus.CONFIRMED);
        System.out.println("driver=" + svc.assignDriver(o.id));
        System.out.println("status=" + o.status);
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- OrderStatus + Order.canTransitionTo 守卫表
- assignDriver 的 findNearestDriver 最近空闲选择 + 占用
- placeOrder 绑定餐厅

### 只讲不写（口头扩展，标准答案见下）

- 餐厅接单/拒单与超时自动取消
- 拼单（一骑手多单）和批量派单的匹配算法
- 实时位置推送与 ETA 计算
- 支付、退款与订单取消的补偿

## 只讲不写 · 面试标准答案

### 1. 餐厅接单/拒单与超时自动取消

**Talk track（30–60 秒，照着说）**：“After placing an order, the restaurant must accept it within a time window. I would add an accept deadline on the order: the restaurant calls accept or reject, and a periodic job cancels orders still unaccepted past the deadline, refunding the customer and freeing any reserved driver. Reject and timeout converge on the same cancelled path, so compensation logic lives in one place instead of three.”

关键签名（被要求写，先落这几行）：

```java
void restaurantAccept(String orderId);
void restaurantReject(String orderId);
int cancelUnaccepted(long nowMillis);
```

- **核心不变量 / 并发 / 一致性**：未接单订单不能派骑手；超时/拒单都走同一取消+退款路径；取消后骑手预留必须释放。
- **扩展路径（被追问时先写哪几行）**：先写：Order 加 acceptDeadline，advance 守卫加 PLACED→CONFIRMED 只允许餐厅触发；cancelUnaccepted 扫 PLACED 且过期订单转 CANCELLED。
- **与核心代码的接点**：接点：DeliveryService.advance 的状态守卫表加接单转移；placeOrder 时记 acceptDeadline。

### 2. 拼单（一骑手多单）和批量派单的匹配算法

**Talk track（30–60 秒，照着说）**：“One-order-one-driver is the simple version. Batching lets a driver carry several orders along a route, which turns dispatch into a matching problem: score every driver-order pair by detour and deadline risk, then assign greedily or with Hungarian matching for optimality. I would start greedy because it is explainable and fast, and only reach for optimal matching when order density makes greedy visibly wasteful.”

关键签名（被要求写，先落这几行）：

```java
Map<String,String> batchAssign(List<Order> pending, List<Driver> idle);
int score(Driver d, Order o); // 越小越好：绕路+超时风险
```

- **核心不变量 / 并发 / 一致性**：一个骑手拼单有上限（餐箱/时效）；已承诺的 ETA 不能被新拼单破坏；批量分配要原子，防两批抢同一骑手。
- **扩展路径（被追问时先写哪几行）**：先写 score = 距离 + 超时惩罚，batchAssign 对 pending 逐单选 score 最小的空闲骑手（贪心版）。
- **与核心代码的接点**：接点：替换 DeliveryService.assignDriver 的最近骑手逻辑；Order/Driver 字段不变，Driver.available 改为容量计数。

### 3. 实时位置推送与 ETA 计算

**Talk track（30–60 秒，照着说）**：“Live tracking is a read path, not part of the order state machine. Drivers publish location updates to a location service, customers subscribe to their order's driver, and ETA is recomputed from remaining distance and average speed, or a maps API in production. I would throttle updates, every few seconds or fifty meters, because raw GPS streams are expensive and jittery, and I would never let tracking failures block order progress.”

关键签名（被要求写，先落这几行）：

```java
void updateLocation(String driverId, double lat, double lng);
long etaMinutes(String orderId);
```

- **核心不变量 / 并发 / 一致性**：位置推送是旁路，失败不影响订单状态；ETA 随位置更新单调收敛不乱跳；只有订单相关方能看骑手位置（隐私）。
- **扩展路径（被追问时先写哪几行）**：先写 Map<String, Location> driverLocations + updateLocation 存最新点，etaMinutes 用曼哈顿距离/速度估算。
- **与核心代码的接点**：接点：DeliveryService 旁挂 LocationService；assignDriver 后客户凭 orderId 查 driverId 再订阅位置。

### 4. 支付、退款与订单取消的补偿

**Talk track（30–60 秒，照着说）**：“Money and order state must move together. Payment is captured at placement; if the order cancels before pickup, refund in full; after pickup, cancellation is usually not allowed or only partially refunded because food and driver time are spent. The refund call must be idempotent with the order id as the key, since payment callbacks retry. I would state the rule by state, which is why the state machine and payment policy are designed together.”

关键签名（被要求写，先落这几行）：

```java
void pay(String orderId, long totalCents);
void refund(String orderId, long amountCents); // 幂等键=orderId
```

- **核心不变量 / 并发 / 一致性**：取消退款比例由订单状态决定；退款幂等（orderId 做幂等键）；先改状态再退款或同事务，防重复退。
- **扩展路径（被追问时先写哪几行）**：先写 cancelOrder：按 status 算 refundAmount（PLACED/CONFIRMED 全退，PICKED_UP 不退），advance 到 CANCELLED 后调 refund。
- **与核心代码的接点**：接点：DeliveryService.placeOrder 后调 PaymentService.pay；advance 到 CANCELLED 的分支接 refund。

## Dry run

下单 O1（PLACED，餐厅在原点）→ advance(CONFIRMED)；骑手 d-far 在 (10,10) 距餐厅 20、d-near 在 (1,2) 距餐厅 3，assignDriver 选 d-near 并标记忙碌。输出 driver=d-near status=CONFIRMED。

## Follow-up 速答（文字 + 示例代码）

### Q：为什么状态转移要集中写一张守卫表？

A：非法跳转（如 DELIVERED 后又 CANCELLED）散落在各处 if 里迟早漏。本版守卫表放在 Order.canTransitionTo，advance 只调它一处校验，所有入口都过这道门，是状态机题的标准答法。

```java
// 状态守卫表集中校验：非法跳转一处拦截
private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED = Map.of(
    OrderStatus.PLACED, Set.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
    OrderStatus.CONFIRMED, Set.of(OrderStatus.PREPARING, OrderStatus.CANCELLED),
    OrderStatus.PREPARING, Set.of(OrderStatus.PICKED_UP),
    OrderStatus.PICKED_UP, Set.of(OrderStatus.DELIVERED));
void advance(String orderId, OrderStatus next) {
    Order o = orders.get(orderId);
    if (!ALLOWED.getOrDefault(o.status, Set.of()).contains(next)) {
        throw new IllegalStateException("illegal: " + o.status + " -> " + next);
    }
    o.status = next;
}
```

### Q：没有空闲骑手时订单怎么办？

A：本版抛异常示意；生产里订单进待派队列，骑手变空闲时触发再派，并给用户展示等待状态——只讲不写，但要说得出队列这个词。

```java
// 无空闲骑手：订单进待派队列，骑手空闲时再派
private final Deque<String> dispatchQueue = new ArrayDeque<>();
String assignOrQueue(String orderId) {
    try {
        return assignDriver(orderId);
    } catch (IllegalStateException noDriver) {
        dispatchQueue.addLast(orderId);
        return null;
    }
}
// 骑手送达变空闲时：while (!dispatchQueue.isEmpty()) assignDriver(dispatchQueue.pollFirst());
```

### Q：派单只看距离公平吗？

A：不看评分/接单率/顺路程度是简化。进阶可做加权分数或匈牙利匹配批量派单，面试时提一句方向即可。

```java
// 派单加权分数：距离 + 接单率/评分，不只看距离
int score(Driver d, Order o) {
    int distance = d.distanceTo(o.restaurant);
    int ratingPenalty = (5 - d.rating) * 2; // 需给 Driver 加 rating 字段
    return distance + ratingPenalty;
}
// assignDriver 改为选 score 最小的空闲骑手；批量最优用匈牙利匹配
```

### Q：订单超时未支付？

A：PLACED 态加过期时间，定时任务扫超时单自动 CANCELLED 并释放骑手预留——和 Movie Ticket 的锁座过期是同一套路。

```java
// 支付超时自动取消：Order 需加 payDeadlineMillis 字段（同锁座过期套路）
int cancelUnpaid(long nowMillis) {
    int cancelled = 0;
    for (Order o : orders.values()) {
        if (o.status == OrderStatus.PLACED && o.payDeadlineMillis < nowMillis) {
            advance(o.id, OrderStatus.CANCELLED);
            cancelled++;
        }
    }
    return cancelled;
}
```

## 翻车点

- 状态随便跳，没有守卫
- 没有 Restaurant 类，派单距离只能算到原点
- 派单选中骑手却忘了标记忙碌，下单又派给他
- 把顾客/餐厅/骑手/支付全写一遍，核心状态机潦草
