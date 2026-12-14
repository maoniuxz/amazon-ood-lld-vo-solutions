# 02. Parking Lot

- **时间预算**：设计+编码约 22 分钟（核心代码 115 行）
- **Pattern / 关键词**：Strategy / 状态/枚举
- **核心 Java 源码**：[`src/Parking.java`](../src/Parking.java)

> **这题的灵魂**：车是实体（Vehicle），车位用 canFit(vehicle) 判断能不能停；计费抽成 Strategy 且按票据里的车算费

## 澄清问题

- 有哪几种车型和车位？大车能不能停小车位？
- 计费方式：按小时、阶梯还是封顶？不足一小时怎么算？
- 多层停车场要不要建模 Level？
- 出场要不要校验车牌/票据？

**默认假设（问不到就按这个走）**：三档车型/车位，大位可停小车（best-fit 优先最小够用）；按小时向上取整；单层；凭车牌出场。

## 核心 API

- `Ticket park(Vehicle vehicle, long now)`
- `long leave(String plate, long now)`
- `void addSpot(ParkingSpot spot)`
- `boolean canFit(Vehicle v)（ParkingSpot）`

## 精简类设计

- VehicleType — 枚举，ordinal 表容纳关系
- Vehicle — 车实体：plate / type（不建 Motorcycle/Car 子类，差异只有尺寸和费率）
- ParkingSpot — 车位：id / size / ticket（null=空）+ canFit()
- Ticket — 入场凭证，持有 Vehicle
- FeeStrategy + FlatHourlyFee — 计费策略，入参 Vehicle
- ParkingLot — 车位池 + findSpot 分配

## UML 类图

完整 UML 类图 · 带连接线（类 10 个：实线框真写 7 · 虚线框只讲 3）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% VehicleType：真写
    class VehicleType {
        <<enumeration>>
        ordinal()
    }
    cssClass "VehicleType" write
    %% Vehicle：真写
    class Vehicle {
        plate
        type
    }
    cssClass "Vehicle" write
    %% ParkingSpot：真写
    class ParkingSpot {
        id
        size
        ticket
        canFit(v)
        isFree()
    }
    cssClass "ParkingSpot" write
    %% Ticket：真写
    class Ticket {
        vehicle
        spotId
        entryMillis
    }
    cssClass "Ticket" write
    %% FeeStrategy：真写
    class FeeStrategy {
        <<interface>>
        feeCents(vehicle, minutes)
    }
    cssClass "FeeStrategy" write
    %% FlatHourlyFee：真写
    class FlatHourlyFee {
        feeCents()
    }
    cssClass "FlatHourlyFee" write
    %% ParkingLot：真写
    class ParkingLot {
        park(vehicle, now)
        leave(plate, now)
        findSpot(vehicle)
    }
    cssClass "ParkingLot" write
    %% Level：只讲不写
    class Level {
        spots
        freeCount
    }
    cssClass "Level" talk
    %% TieredFee：只讲不写
    class TieredFee {
        feeCents()
    }
    cssClass "TieredFee" talk
    %% DisplayBoard：只讲不写
    class DisplayBoard {
        showFreeCounts()
    }
    cssClass "DisplayBoard" talk
    ParkingLot "1" *-- "1..*" ParkingSpot : 组合，持有全部车位
    ParkingLot "1" *-- "0..*" Ticket : 组合，持有在停票据
    ParkingLot "1" o-- "1" FeeStrategy : 聚合，leave 时委托计费
    FeeStrategy "1" <|.. "1" FlatHourlyFee : 实现，实现策略接口
    FeeStrategy "1" <|.. "1" TieredFee : 实现，实现策略接口（只讲）
    ParkingLot "1" *-- "1..*" Level : 组合，多层扩展（只讲）
    Level "1" *-- "1..*" ParkingSpot : 组合，每层持有自己的车位（只讲）
    ParkingSpot "1" --> "1" VehicleType : 关联，车位容纳车型等级
    DisplayBoard "1" ..> "1..*" Level : 依赖，读每层余位计数（只讲）
    ParkingSpot "1" --> "0..1" Vehicle : 关联，停放的车
    Vehicle "1" --> "1" VehicleType : 关联，车型
    Ticket "1" --> "1" Vehicle : 关联，票据对应的车
    Ticket "1" --> "1" ParkingSpot : 关联，spotId 指向车位
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `VehicleType` | enum | 真写 | 车型等级 | ordinal() 表容纳关系 | 大位可停小车靠 ordinal 比较 |
| `Vehicle` | class | 真写 | 实体 | plate \| type | 车实体，不建车型子类 |
| `ParkingSpot` | class | 真写 | 实体 | id \| size \| ticket \| canFit(v) \| isFree() | 一个车位，ticket 为 null 表示空闲 |
| `Ticket` | class | 真写 | 实体 | vehicle \| spotId \| entryMillis | 入场凭证，出场按 vehicle 算费 |
| `FeeStrategy` | interface | 真写 | Strategy | feeCents(vehicle, minutes) | 计费规则接口，换规则只换实现 |
| `FlatHourlyFee` | class | 真写 | Strategy 实现 | feeCents() | 按小时向上取整的示例实现 |
| `ParkingLot` | class | 真写 | 服务 | park(vehicle, now) \| leave(plate, now) \| findSpot(vehicle) | 车位池 + 在停票据表 |
| `Level` | class | 只讲不写 | 只讲：楼层 | spots \| freeCount | 多层时 ParkingLot 持有多个 Level |
| `TieredFee` | class | 只讲不写 | 只讲：Strategy 实现 | feeCents() | 阶梯计费/每日封顶，新增实现即可 |
| `DisplayBoard` | class | 只讲不写 | 只讲：展示 | showFreeCounts() | 每层余位显示，读计数不扫全表 |

### UML 连接线关系清单

- ParkingLot ◆—— ParkingSpot（1→1..*）：组合，持有全部车位
- ParkingLot ◆—— Ticket（1→0..*）：组合，持有在停票据
- ParkingLot ◇—— FeeStrategy（1→1）：聚合，leave 时委托计费
- FlatHourlyFee ——▷ FeeStrategy（1→1）：实现，实现策略接口
- TieredFee ——▷ FeeStrategy（1→1）：实现，实现策略接口（只讲）
- ParkingLot ◆—— Level（1→1..*）：组合，多层扩展（只讲）
- Level ◆—— ParkingSpot（1→1..*）：组合，每层持有自己的车位（只讲）
- ParkingSpot —— VehicleType（1→1）：关联，车位容纳车型等级
- DisplayBoard - - -> Level（1→1..*）：依赖，读每层余位计数（只讲）
- ParkingSpot —— Vehicle（1→0..1）：关联，停放的车
- Vehicle —— VehicleType（1→1）：关联，车型
- Ticket —— Vehicle（1→1）：关联，票据对应的车
- Ticket —— ParkingSpot（1→1）：关联，spotId 指向车位

## 核心 Java 代码（115 行）

源文件：[`src/Parking.java`](../src/Parking.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
enum VehicleType { MOTORCYCLE, CAR, TRUCK }
// 车是核心实体：车牌 + 车型。不建 Motorcycle/Car 子类——差异只有尺寸和费率，枚举足够
class Vehicle {
    final String plate;
    final VehicleType type;
    Vehicle(String plate, VehicleType type) {
        this.plate = plate;
        this.type = type;
    }
}

class ParkingSpot {
    final int id;
    final VehicleType size;
    Ticket ticket; // null = 空闲
    ParkingSpot(int id, VehicleType size) {
        this.id = id;
        this.size = size;
    }
    boolean isFree() {
        return ticket == null;
    }
    // 核心判断：空闲且车位尺寸 >= 车型，才能停这辆车
    boolean canFit(Vehicle v) {
        return isFree() && size.ordinal() >= v.type.ordinal();
    }
}

class Ticket {
    final Vehicle vehicle;
    final int spotId;
    final long entryMillis;
    Ticket(Vehicle vehicle, int spotId, long entryMillis) {
        this.vehicle = vehicle;
        this.spotId = spotId;
        this.entryMillis = entryMillis;
    }
}
interface FeeStrategy {
    long feeCents(Vehicle vehicle, long minutes);
}

class FlatHourlyFee implements FeeStrategy {
    public long feeCents(Vehicle vehicle, long minutes) {
        long rate = switch (vehicle.type) {
            case MOTORCYCLE -> 100;
            case CAR -> 300;
            case TRUCK -> 500;
        };
        long hours = Math.max(1, (minutes + 59) / 60);
        return rate * hours;
    }
}

class ParkingLot {
    private final List<ParkingSpot> spots = new ArrayList<>();
    private final FeeStrategy feeStrategy;
    ParkingLot(FeeStrategy feeStrategy) {
        this.feeStrategy = feeStrategy;
    }
    void addSpot(ParkingSpot spot) {
        spots.add(spot);
    }
    // 停车：best-fit 选最小的能停下的空位，不占大车位
    synchronized Ticket park(Vehicle vehicle, long nowMillis) {
        ParkingSpot spot = findSpot(vehicle);
        if (spot == null) {
            throw new IllegalStateException("lot full for " + vehicle.type);
        }
        Ticket ticket = new Ticket(vehicle, spot.id, nowMillis);
        spot.ticket = ticket;
        return ticket;
    }
    // 分配策略：所有 canFit 的车位里选尺寸最小的
    private ParkingSpot findSpot(Vehicle vehicle) {
        ParkingSpot best = null;
        for (ParkingSpot s : spots) {
            if (!s.canFit(vehicle)) {
                continue;
            }
            if (best == null || s.size.ordinal() < best.size.ordinal()) {
                best = s;
            }
        }
        return best;
    }
    // 离场：按票据里的 Vehicle 算费并释放车位，返回费用（分）
    synchronized long leave(String plate, long nowMillis) {
        for (ParkingSpot s : spots) {
            if (s.ticket != null && plate.equals(s.ticket.vehicle.plate)) {
                Ticket ticket = s.ticket;
                long minutes = (nowMillis - ticket.entryMillis) / 60000;
                s.ticket = null;
                return feeStrategy.feeCents(ticket.vehicle, minutes);
            }
        }
        throw new IllegalArgumentException("not parked: " + plate);
    }
}

public class Parking {
    // smoke: CAR 停 2 小时收 600，TRUCK 停 1 小时收 500（费率跟着车走）
    public static void main(String[] args) {
        ParkingLot lot = new ParkingLot(new FlatHourlyFee());
        lot.addSpot(new ParkingSpot(1, VehicleType.CAR));
        lot.addSpot(new ParkingSpot(2, VehicleType.TRUCK));
        Ticket t = lot.park(new Vehicle("ABC-123", VehicleType.CAR), 0L);
        System.out.println("spot=" + t.spotId);
        System.out.println("fee=" + lot.leave("ABC-123",  2L * 3600 * 1000));
        Ticket truck = lot.park(new Vehicle("TRK-9", VehicleType.TRUCK), 0L);
        System.out.println("truckSpot=" + truck.spotId);
        System.out.println("truckFee=" + lot.leave("TRK-9",  3600L * 1000));
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- Vehicle / ParkingSpot.canFit / Ticket 三个核心类
- park 的 findSpot best-fit + leave 按车算费释放
- FeeStrategy 接口 + 一个实现

### 只讲不写（口头扩展，标准答案见下）

- 多层 Level 建模与每层余位显示
- 阶梯计费、每日封顶、月卡免费规则（都是新 Strategy）
- 车位预订与超时释放
- 入口并发抢位与车牌识别失败兜底

## 只讲不写 · 面试标准答案

### 1. 多层 Level 建模与每层余位显示

**Talk track（30–60 秒，照着说）**：“For multiple floors I would insert a Level between ParkingLot and ParkingSpot. Each level owns its spots and maintains free counts per vehicle type, updated on park and leave. The display board then just reads those counters, so showing availability is O(1) per type instead of scanning every spot. Parking first picks a level with a fitting free spot, then reuses exactly the same spot selection inside the level.”

关键签名（被要求写，先落这几行）：

```java
class Level { List<ParkingSpot> spots; EnumMap<VehicleType,Integer> freeCount; }
int freeCount(VehicleType type);
```

- **核心不变量 / 并发 / 一致性**：freeCount 必须与 spots 实际空位一致，增减只能发生在 park/leave 成功路径上；显示读计数、分配查实位，两者不混。
- **扩展路径（被追问时先写哪几行）**：先写 Level 类 + 计数增减两行，再把 ParkingLot.spots 换成 List<Level>，park 改为两层循环。
- **与核心代码的接点**：接点：ParkingLot.park/leave 内部下沉到 Level；对外 API（park/leave/addSpot）不变，addSpot 改为 addSpot(level, spot)。

### 2. 阶梯计费、每日封顶、月卡免费规则（都是新 Strategy）

**Talk track（30–60 秒，照着说）**：“Tiered pricing, a daily cap, or free monthly passes are all just new FeeStrategy implementations. The strategy receives the vehicle type and parked minutes and returns cents; a tiered version charges the first hours at one rate and the rest at another, then applies Math.min with the daily cap. ParkingLot never changes, which is exactly why I extracted the strategy in the first place.”

关键签名（被要求写，先落这几行）：

```java
class TieredFee implements FeeStrategy {
    public long feeCents(Vehicle vehicle, long minutes) { /* 阶梯+封顶 */ }
}
```

- **核心不变量 / 并发 / 一致性**：计费是纯函数（同输入同输出、无副作用）；金额用分（long）不用浮点；封顶在阶梯求和之后取 min。
- **扩展路径（被追问时先写哪几行）**：先写 TieredFee.feeCents 三行：算小时数 → 前 2 小时一档、其余一档 → return Math.min(total, dailyCap)。
- **与核心代码的接点**：接点：构造 ParkingLot 时注入 new TieredFee() 替换 FlatHourlyFee；leave 里委托调用不变。

### 3. 车位预订与超时释放

**Talk track（30–60 秒，照着说）**：“Reservations add a third spot state: free, reserved, occupied. A reservation holds a spot until a deadline; if the car does not arrive, a lazy check or a periodic job returns it to free. The important detail is that park must treat a reserved spot as unavailable to everyone except the reserver, and the claim of the reservation and the actual parking must be atomic, otherwise two drivers can be promised the same spot.”

关键签名（被要求写，先落这几行）：

```java
Ticket reserve(String plate, VehicleType type, long arriveByMillis);
void releaseExpiredReservations(long nowMillis);
```

- **核心不变量 / 并发 / 一致性**：预订占位与普通停车互斥；过期预订自动失效不等人来清；预订人到场 park 时消费掉自己的预订而非再抢一位。
- **扩展路径（被追问时先写哪几行）**：先写：ParkingSpot 加 reservedBy/reservedUntil 两字段，park 扫描时跳过未过期预订（本人除外），再写 releaseExpired 遍历清过期。
- **与核心代码的接点**：接点：ParkingLot 新增 reserve 方法复用找位逻辑；leave 不变；超时释放可惰性地在 park 入口先跑一遍。

### 4. 入口并发抢位与车牌识别失败兜底

**Talk track（30–60 秒，照着说）**：“At a busy entrance, two gates can call park at the same time, so the find-and-claim step stays synchronized, exactly like the locker claim; in production that becomes a conditional update on the spot row. For plate recognition failures, I would not block the gate: issue a ticket with a temporary id, let the car in, and reconcile at exit by ticket or by a manual plate entry, because availability at the gate matters more than perfect data.”

关键签名（被要求写，先落这几行）：

```java
synchronized Ticket park(String plate, VehicleType type, long nowMillis);
Ticket parkWithTempId(VehicleType type, long nowMillis);
```

- **核心不变量 / 并发 / 一致性**：一位一车由原子 claim 保证；识别失败不丢车（临时票可出场结算）；临时票与车牌事后可合并对账。
- **扩展路径（被追问时先写哪几行）**：先写 park 的 synchronized 找位+占用（本版已有），再加 parkWithTempId 生成 TMP- 前缀 plate 复用 park。
- **与核心代码的接点**：接点：入口闸机调 park/parkWithTempId；leave 按 plate 或临时 id 都能结算，active 表 key 不变。

## Dry run

车位：1 号 CAR 位、2 号 TRUCK 位。park(Vehicle ABC-123, CAR) → canFit 命中两格，best-fit 选 1 号位；leave(ABC-123, +2h) → 按票据里 CAR 费率 2×300=600 分，车位释放。再 park(TRK-9, TRUCK) → 只能进 2 号位，1 小时按 TRUCK 费率 500 分——证明费率跟着 Vehicle 走，不是写死的。输出 spot=1 fee=600 truckSpot=2 truckFee=500。

## Follow-up 速答（文字 + 示例代码）

### Q：计费规则改成前 2 小时免费、之后阶梯价？

A：只新增一个 FeeStrategy 实现即可，ParkingLot 不动——这正是把计费抽成 Strategy 的收益，面试时要把这句话说出来。

```java
// 前 2 小时免费 + 阶梯价：新增一个 FeeStrategy 实现，ParkingLot 不动
class TieredFee implements FeeStrategy {
    public long feeCents(Vehicle vehicle, long minutes) {
        long hours = Math.max(1, (minutes + 59) / 60);
        long billable = Math.max(0, hours - 2);
        return billable * 300;
    }
}
```

### Q：怎么快速知道还有没有 CAR 空位？

A：维护 EnumMap<VehicleType, Integer> 空闲计数，park/leave 时增减，查询 O(1)，不用每次扫全表。

```java
// 空闲计数：park/leave 时增减，查余位 O(1)（字段加在 ParkingLot 上）
private final EnumMap<VehicleType, Integer> freeCount = new EnumMap<>(VehicleType.class);
int freeSpots(VehicleType type) {
    return freeCount.getOrDefault(type, 0);
}
// park 成功后：freeCount.merge(spot.size, -1, Integer::sum);
// leave 释放后：freeCount.merge(spot.size, 1, Integer::sum);
```

### Q：同一辆车重复入场？

A：park 前扫 spots 查车牌是否已在场（isParked helper），已在场直接拒绝；重复 leave 找不到车会抛 not parked。

```java
// 重复入场拦截：park 开头先查车牌（需加 isParked helper 扫 spots）
if (isParked(vehicle.plate)) {
    throw new IllegalStateException("already parked: " + vehicle.plate);
}
// leave 按 plate 找车释放，重复 leave 会抛 not parked
```

### Q：多层怎么扩展？

A：ParkingLot 持 List<Level>，Level 持自己的 spots 和计数，park 先选层再选位，对外 API 不变。

```java
// 多层扩展：ParkingLot 持 List<Level>，Level 持自己的 spots
class Level {
    final List<ParkingSpot> spots = new ArrayList<>();
}
class MultiLevelLot {
    private final List<Level> levels = new ArrayList<>();
    // park 先选有空位的层，再在层内复用原来的找位逻辑
}
```

## 翻车点

- 没有 Vehicle 类，车只剩 plate 字符串 + 车型参数，leave 算费只能把车型写死
- 把费率写死在 leave() 里（计费必抽策略）
- 忘了车型容纳关系，小车位停大车
- 写 Level/显示屏等外围类挤掉核心时间
