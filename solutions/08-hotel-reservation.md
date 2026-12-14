# 08. Hotel Reservation

- **时间预算**：设计+编码约 25 分钟（大题，只写核心三方法）（核心代码 122 行）
- **Pattern / 关键词**：区间重叠 / 状态/枚举
- **核心 Java 源码**：[`src/Hotel.java`](../src/Hotel.java)

> **这题的灵魂**：可用性 = 房型匹配 ∧ 日期区间不重叠；Guest 是实体，总价由 calculatePriceCents 统一算

## 澄清问题

- 按房型订还是按具体房间订？
- 搜索要支持什么条件：房型、价格、人数？
- 取消政策和退款要不要建模？
- 超售（overbooking）要不要支持？

**默认假设（问不到就按这个走）**：按房型搜、按房间号订；只按房型筛选；取消只改状态不算退款；不支持超售。

## 核心 API

- `List search(RoomType type, LocalDate in, LocalDate out)`
- `Reservation book(int roomNumber, Guest guest, LocalDate in, LocalDate out)`
- `void cancel(String reservationId)`
- `long calculatePriceCents(Room room, LocalDate in, LocalDate out)`

## 精简类设计

- RoomType / ReservationStatus — 枚举
- Room — number / type / pricePerNight
- Guest — 住客实体：id / name
- Reservation — 区间 + overlaps() / isActive()
- HotelService — search / book / cancel + calculatePriceCents()

## UML 类图

完整 UML 类图 · 带连接线（类 8 个：实线框真写 6 · 虚线框只讲 2）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% RoomType：真写
    class RoomType {
        <<enumeration>>
        SINGLE
        DOUBLE
        SUITE
    }
    cssClass "RoomType" write
    %% ReservationStatus：真写
    class ReservationStatus {
        <<enumeration>>
        CONFIRMED
        CANCELLED
    }
    cssClass "ReservationStatus" write
    %% Room：真写
    class Room {
        number
        type
        pricePerNight
    }
    cssClass "Room" write
    %% Guest：真写
    class Guest {
        id
        name
    }
    cssClass "Guest" write
    %% Reservation：真写
    class Reservation {
        id
        roomNumber
        guest
        checkIn
        checkOut
        overlaps(in, out)
        isActive()
    }
    cssClass "Reservation" write
    %% HotelService：真写
    class HotelService {
        search(type, in, out)
        book(room, guest, in, out)
        calculatePriceCents(room, in, out)
        cancel(id)
    }
    cssClass "HotelService" write
    %% RateCalendar：只讲不写
    class RateCalendar {
        priceOf(roomType, date)
    }
    cssClass "RateCalendar" talk
    %% PaymentService：只讲不写
    class PaymentService {
        <<interface>>
        charge()
        refundByPolicy()
    }
    cssClass "PaymentService" talk
    HotelService "1" *-- "1..*" Room : 组合，全部房间
    HotelService "1" *-- "0..*" Reservation : 组合，全部订单
    Reservation "1" --> "1" Room : 关联，订单指向一个房间号
    Reservation "1" --> "1" ReservationStatus : 关联，订单当前状态
    HotelService "1" ..> "1" RateCalendar : 依赖，算总价时查日价（只讲）
    HotelService "1" ..> "1" PaymentService : 依赖，下单收费/取消退款（只讲）
    Room "1" --> "1" RoomType : 关联，房间房型
    Reservation "1" --> "1" Guest : 关联，订单住客
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `RoomType` | enum | 真写 | 房型 | SINGLE \| DOUBLE \| SUITE | 搜索的第一过滤条件 |
| `ReservationStatus` | enum | 真写 | 订单状态 | CONFIRMED \| CANCELLED | 取消改状态不删记录 |
| `Room` | class | 真写 | 实体 | number \| type \| pricePerNight | 一个房间 |
| `Guest` | class | 真写 | 实体 | id \| name | 订单住客 |
| `Reservation` | class | 真写 | 实体 | id \| roomNumber \| guest \| checkIn / checkOut \| overlaps(in, out) \| isActive() | 一笔预订，overlaps 是半开区间判断 |
| `HotelService` | class | 真写 | 服务 | search(type, in, out) \| book(room, guest, in, out) \| calculatePriceCents(room, in, out) \| cancel(id) | 可用性判断与落单，book 加锁保原子 |
| `RateCalendar` | class | 只讲不写 | 只讲：价格日历 | priceOf(roomType, date) | 每天价格不同时总价逐日求和 |
| `PaymentService` | interface | 只讲不写 | 只讲：支付/退款 | charge() \| refundByPolicy() | 预付与按取消政策退款 |

### UML 连接线关系清单

- HotelService ◆—— Room（1→1..*）：组合，全部房间
- HotelService ◆—— Reservation（1→0..*）：组合，全部订单
- Reservation —— Room（1→1）：关联，订单指向一个房间号
- Reservation —— ReservationStatus（1→1）：关联，订单当前状态
- HotelService - - -> RateCalendar（1→1）：依赖，算总价时查日价（只讲）
- HotelService - - -> PaymentService（1→1）：依赖，下单收费/取消退款（只讲）
- Room —— RoomType（1→1）：关联，房间房型
- Reservation —— Guest（1→1）：关联，订单住客

## 核心 Java 代码（122 行）

源文件：[`src/Hotel.java`](../src/Hotel.java)，可独立编译运行（带 `main`）。

```java
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
enum RoomType { SINGLE, DOUBLE, SUITE }
class Room {
    final int number;
    final RoomType type;
    final long pricePerNight;
    Room(int number, RoomType type, long pricePerNight) {
        this.number = number;
        this.type = type;
        this.pricePerNight = pricePerNight;
    }
}
// 住客是核心实体：订单挂 Guest 对象，不只是一个名字字符串
class Guest {
    final String id;
    final String name;
    Guest(String id, String name) {
        this.id = id;
        this.name = name;
    }
}
enum ReservationStatus { CONFIRMED, CANCELLED }
class Reservation {
    final String id;
    final int roomNumber;
    final Guest guest;
    final LocalDate checkIn;
    final LocalDate checkOut;
    ReservationStatus status = ReservationStatus.CONFIRMED;
    Reservation(String id, int roomNumber, Guest guest, LocalDate in, LocalDate out) {
        this.id = id;
        this.roomNumber = roomNumber;
        this.guest = guest;
        this.checkIn = in;
        this.checkOut = out;
    }
    // 区间重叠判断：[in, out) 半开区间，退房日可再入住
    boolean overlaps(LocalDate in, LocalDate out) {
        return in.isBefore(checkOut) && out.isAfter(checkIn);
    }
    // 是否仍有效（未取消）
    boolean isActive() {
        return status == ReservationStatus.CONFIRMED;
    }
}
class HotelService {
    private final List<Room> rooms = new ArrayList<>();
    private final Map<String, Reservation> reservations = new HashMap<>();
    private int nextId = 1;
    void addRoom(Room room) {
        rooms.add(room);
    }
    // 搜索：房型匹配且日期区间内没有已确认订单
    List<Room> search(RoomType type, LocalDate in, LocalDate out) {
        List<Room> result = new ArrayList<>();
        for (Room r : rooms) {
            if (r.type == type && isFree(r.number, in, out)) {
                result.add(r);
            }
        }
        return result;
    }
    // 判断某房间在区间内是否被占
    private boolean isFree(int roomNumber, LocalDate in, LocalDate out) {
        for (Reservation res : reservations.values()) {
            if (res.roomNumber != roomNumber) {
                continue;
            }
            if (res.isActive() && res.overlaps(in, out)) {
                return false;
            }
        }
        return true;
    }
    // 日期区间是否合法
    private boolean isValidRange(LocalDate in, LocalDate out) {
        return in != null && out != null && out.isAfter(in);
    }
    // 总价：晚数 × 每晚价（价格日历只讲不写）
    long calculatePriceCents(Room room, LocalDate in, LocalDate out) {
        long nights = ChronoUnit.DAYS.between(in, out);
        return nights * room.pricePerNight;
    }
    // 预订：先校验可用再落单，两步在同一锁内
    synchronized Reservation book(int roomNumber, Guest guest, LocalDate in, LocalDate out) {
        if (!isValidRange(in, out)) {
            throw new IllegalArgumentException("checkOut must be after checkIn");
        }
        if (!isFree(roomNumber, in, out)) {
            throw new IllegalStateException("room not available");
        }
        Reservation res = new Reservation("R" + (nextId++), roomNumber, guest, in, out);
        reservations.put(res.id, res);
        return res;
    }
    // 取消：改状态而不是删记录，方便审计和退款
    synchronized void cancel(String reservationId) {
        Reservation res = reservations.get(reservationId);
        if (res == null) {
            throw new IllegalArgumentException("unknown reservation");
        }
        res.status = ReservationStatus.CANCELLED;
    }
}
public class Hotel {
    // smoke: 订 2 晚总价 40000，重叠搜索 0 间，取消后 1 间
    public static void main(String[] args) {
        HotelService hotel = new HotelService();
        Room room = new Room(101, RoomType.DOUBLE, 20000);
        hotel.addRoom(room);
        LocalDate in = LocalDate.of(2026, 12, 20);
        LocalDate out = LocalDate.of(2026, 12, 22);
        Reservation r = hotel.book(101, new Guest("g1", "Zed"), in, out);
        System.out.println("booked=" + r.id);
        System.out.println("total=" + hotel.calculatePriceCents(room, in, out));
        System.out.println("searchOverlap=" + hotel.search(RoomType.DOUBLE, in, out).size());
        hotel.cancel(r.id);
        System.out.println("afterCancel=" + hotel.search(RoomType.DOUBLE, in, out).size());
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- Reservation.overlaps 的半开区间判断
- search = 房型过滤 + isFree
- book 的校验+落单（synchronized）、calculatePriceCents 算总价、cancel 改状态

### 只讲不写（口头扩展，标准答案见下）

- 价格日历（每天价格不同）和总价计算
- 取消政策与退款比例、no-show 处理
- 超售策略与到店无房的补偿流程
- 分布式下用 DB 排斥约束防同房同区间双订

## 只讲不写 · 面试标准答案

### 1. 价格日历（每天价格不同）和总价计算

**Talk track（30–60 秒，照着说）**：“Real hotel prices vary by date, so the room only carries a base price and a RateCalendar maps room type plus date to that night's price. Total price is the sum over each night in the half-open interval from check-in to check-out, which matches the overlap semantics. I would compute the total at booking time and store it on the reservation, so later price changes never rewrite what the guest already agreed to pay.”

关键签名（被要求写，先落这几行）：

```java
long priceOf(RoomType type, LocalDate date);
long totalCents(RoomType type, LocalDate in, LocalDate out);
```

- **核心不变量 / 并发 / 一致性**：总价按晚逐日求和（半开区间不含退房日）；下单时固化总价存订单；日历缺价时回退基准价不能算 0。
- **扩展路径（被追问时先写哪几行）**：先写 totalCents：for (LocalDate d = in; d.isBefore(out); d = d.plusDays(1)) 累加 priceOf；book 时写入 Reservation.totalCents。
- **与核心代码的接点**：接点：HotelService 构造注入 RateCalendar；book 落单前算总价，search 可附带展示总价。

### 2. 取消政策与退款比例、no-show 处理

**Talk track（30–60 秒，照着说）**：“Cancellation policy is a function of how far ahead the guest cancels: full refund before a cutoff, partial after, none for no-show. I would encode it as a policy object consulted by cancel, which computes the refund from the stored total and days remaining, then marks the reservation cancelled and releases the room. No-show is handled by a job after check-in date passes, charging the first night and freeing the remaining nights.”

关键签名（被要求写，先落这几行）：

```java
long refundCents(Reservation r, LocalDate today);
void markNoShows(LocalDate today);
```

- **核心不变量 / 并发 / 一致性**：退款比例由政策统一计算不散落 if；取消先算退款再改状态；no-show 释放后续夜晚不能整单占死。
- **扩展路径（被追问时先写哪几行）**：先写 refundCents 三档：提前>=7天全退、>=2天退50%、否则0；cancel 里调它再置 CANCELLED。
- **与核心代码的接点**：接点：HotelService.cancel 内接 PaymentService.refundByPolicy；Reservation 需存 totalCents 供退款计算。

### 3. 超售策略与到店无房的补偿流程

**Talk track（30–60 秒，照着说）**：“Hotels deliberately overbook because some guests cancel or no-show. I would model an overbook allowance per room type: booking is allowed while confirmed reservations are below rooms plus allowance. If a guest arrives and truly no room exists, the compensation flow walks them to a partner hotel at our cost plus a voucher. The key is that overbooking is a controlled policy with a cap, not accidental double-booking from a race.”

关键签名（被要求写，先落这几行）：

```java
boolean canBook(RoomType type, LocalDate in, LocalDate out);
// confirmed < rooms + overbookAllowance 才放行
```

- **核心不变量 / 并发 / 一致性**：超售有上限（allowance）且按房型计；超售与并发双订是两回事，后者仍靠原子 book 防；到店无房必须有补偿路径。
- **扩展路径（被追问时先写哪几行）**：先写 canBook：统计该房型区间内 CONFIRMED 数，与房间数+allowance 比较；book 校验从 isFree 改为 canBook。
- **与核心代码的接点**：接点：HotelService.book/search 的可用性判断替换为 canBook；具体分房推迟到入住时 assignRoom。

### 4. 分布式下用 DB 排斥约束防同房同区间双订

**Talk track（30–60 秒，照着说）**：“Synchronized book only works in one process. In production the guarantee belongs in the database: an exclusion constraint that rejects two confirmed reservations for the same room with overlapping date ranges, for example a Postgres GiST exclusion constraint. The application still checks availability for a friendly error, but the constraint is the final arbiter under concurrency, and a constraint violation maps to the same room-unavailable response.”

关键签名（被要求写，先落这几行）：

```java
Reservation bookInDb(int roomNumber, String guest, LocalDate in, LocalDate out);
// EXCLUDE USING gist (room WITH =, daterange WITH &&) WHERE status='CONFIRMED'
```

- **核心不变量 / 并发 / 一致性**：同房同区间最多一笔 CONFIRMED 由 DB 约束兜底；应用层检查只是优化体验；约束冲突要转成业务错误而非 500。
- **扩展路径（被追问时先写哪几行）**：先写建表约束语句，再写 book 捕获约束冲突异常转 IllegalStateException("room unavailable")。
- **与核心代码的接点**：接点：替换 HotelService.book 的 synchronized 临界区实现，overlaps 半开区间语义与 daterange [) 对齐。

## Dry run

101 房（DOUBLE，20000 分/晚）Guest Zed 订 12/20–12/22 成功（R1），calculatePriceCents = 2 晚 × 20000 = 40000；search(DOUBLE, 12/20–12/22) → 0 间（被 R1 占用）；cancel(R1) 后再搜 → 1 间。注意订 12/22–12/24 不冲突，因为区间半开。输出 booked=R1 total=40000 searchOverlap=0 afterCancel=1。

## Follow-up 速答（文字 + 示例代码）

### Q：区间重叠的判断式为什么是这样？

A：两个区间 [a,b) 与 [c,d) 重叠 ⇔ a < d 且 c < b。半开区间让「22 号退房、22 号入住」不算冲突，和酒店业务语义一致，这是本题最高频的追问。

```java
// 半开区间重叠：[in,out) 与 [otherIn,otherOut) 重叠判定
boolean overlaps(LocalDate in, LocalDate out) {
    return checkIn.isBefore(out) && in.isBefore(checkOut);
}
// 22 号退房、22 号入住：checkOut == in，不算冲突
```

### Q：book 为什么要 synchronized，search 不用？

A：search 只是读快照，短暂不一致可接受；book 是「查可用 + 落单」的复合动作，不原子就会双订。生产环境靠 DB 事务/排斥约束。

```java
// book 加锁保原子，search 只读快照不用锁
synchronized Reservation book(int roomNumber, Guest guest, LocalDate in, LocalDate out) {
    if (!isFree(roomNumber, in, out)) {
        throw new IllegalStateException("room unavailable");
    }
    Reservation r = new Reservation("R" + (nextId++), roomNumber, guest, in, out);
    reservations.put(r.id, r);
    return r;
}
```

### Q：取消为什么不直接删记录？

A：删了就没法审计、退款和统计取消率。改状态是预订类系统的通用做法，搜索时过滤 CANCELLED 即可。

```java
// 取消改状态不删记录：保留审计与退款依据
synchronized void cancel(String reservationId) {
    Reservation r = reservations.get(reservationId);
    r.status = ReservationStatus.CANCELLED;
}
// search/isFree 时过滤 CANCELLED，房间自动恢复可用
```

### Q：房价每天不同怎么算总价？

A：本版 calculatePriceCents = 晚数 × pricePerNight；每天价格不同时另建 RateCalendar（roomType × date → price），总价改逐日求和，主动说明这个简化。

```java
// 价格日历：总价逐日求和（RateCalendar 只讲版骨架）
long totalCents(RoomType type, LocalDate in, LocalDate out) {
    long total = 0;
    for (LocalDate d = in; d.isBefore(out); d = d.plusDays(1)) {
        total += rateCalendar.priceOf(type, d);
    }
    return total;
}
```

## 翻车点

- 区间判断写成闭区间，退房日不能再订
- search 和 book 用两套不同的可用性逻辑
- 取消直接删记录
- 一上来画十几张表，核心三方法没写完
