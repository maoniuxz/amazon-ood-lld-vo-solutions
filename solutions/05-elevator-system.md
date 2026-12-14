# 05. Elevator System

- **时间预算**：设计+编码约 25 分钟（核心代码 115 行）
- **Pattern / 关键词**：状态机 / 调度
- **核心 Java 源码**：[`src/Elevator.java`](../src/Elevator.java)

> **这题的灵魂**：SCAN 思想：同方向顺路接人，走完当前方向再换向；Request 携带起终点与方向，costTo 用它估代价选梯

## 澄清问题

- 几部电梯、几层楼？
- 请求分外呼（大厅）和内选（轿厢）吗？
- 调度目标是等时最短还是能耗最低？
- 要不要处理超载/故障？

**默认假设（问不到就按这个走）**：多梯多层；外呼内选统一成 Request（起终点）；等时优先；超载只讲不写。

## 核心 API

- `ElevatorCar hallCall(Request req)（Controller）`
- `void addRequest(Request req)（Car）`
- `void step() / stepAll()`
- `boolean shouldStopAt(int floor)（Car）`

## 精简类设计

- Direction — UP / DOWN / IDLE
- Request — 一次乘梯请求：fromFloor / toFloor + direction()
- ElevatorCar — 当前层 + 方向 + 两个 TreeSet 请求集 + shouldStopAt() / costTo(req)
- ElevatorController — 多梯派单

## UML 类图

完整 UML 类图 · 带连接线（类 7 个：实线框真写 4 · 虚线框只讲 3）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% Direction：真写
    class Direction {
        <<enumeration>>
        UP
        DOWN
        IDLE
    }
    cssClass "Direction" write
    %% Request：真写
    class Request {
        fromFloor
        toFloor
        direction()
    }
    cssClass "Request" write
    %% ElevatorCar：真写
    class ElevatorCar {
        floor
        dir
        upStops
        downStops
        addRequest(req)
        shouldStopAt(floor)
        step()
        costTo(req)
    }
    cssClass "ElevatorCar" write
    %% ElevatorController：真写
    class ElevatorController {
        hallCall(req)
        stepAll()
    }
    cssClass "ElevatorController" write
    %% HallPanel：只讲不写
    class HallPanel {
        pressUp()
        pressDown()
    }
    cssClass "HallPanel" talk
    %% CarPanel：只讲不写
    class CarPanel {
        pressFloor(n)
    }
    cssClass "CarPanel" talk
    %% LoadSensor：只讲不写
    class LoadSensor {
        <<interface>>
        isOverloaded()
    }
    cssClass "LoadSensor" talk
    ElevatorController "1" *-- "1..*" ElevatorCar : 组合，持全部电梯
    ElevatorCar "1" --> "1" Direction : 关联，当前运行方向
    HallPanel "1" ..> "1" ElevatorController : 依赖，外呼事件触发派单（只讲）
    CarPanel "1" ..> "1" ElevatorCar : 依赖，内选直接加请求（只讲）
    ElevatorCar "1" ..> "1" LoadSensor : 依赖，停靠前查超载（只讲）
    HallPanel "1" ..> "1" Direction : 依赖，外呼带方向（只讲）
    ElevatorController "1" ..> "1" Direction : 依赖，派单看运行方向
    ElevatorController "1" ..> "1" Request : 依赖，派单入参
    ElevatorCar "1" ..> "0..*" Request : 依赖，接请求登记停靠层
    Request "1" ..> "1" Direction : 依赖，direction（） 推出方向
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `Direction` | enum | 真写 | 运行方向 | UP \| DOWN \| IDLE | SCAN 换向判断的基础 |
| `Request` | class | 真写 | 实体 | fromFloor \| toFloor \| direction() | 一次乘梯请求，方向由起终点推出 |
| `ElevatorCar` | class | 真写 | 状态机 | floor \| dir \| upStops / downStops \| addRequest(req) \| shouldStopAt(floor) \| step() \| costTo(req) | 单部电梯，双 TreeSet 实现 SCAN |
| `ElevatorController` | class | 真写 | 调度器 | hallCall(req) \| stepAll() | 多梯派单：距离+顺路加权 |
| `HallPanel` | class | 只讲不写 | 只讲：外呼面板 | pressUp() \| pressDown() | 大厅方向按钮，事件源 |
| `CarPanel` | class | 只讲不写 | 只讲：轿厢面板 | pressFloor(n) | 轿厢内选层按钮，事件源 |
| `LoadSensor` | interface | 只讲不写 | 只讲：超载感知 | isOverloaded() | 超载时跳过停靠，安全相关 |

### UML 连接线关系清单

- ElevatorController ◆—— ElevatorCar（1→1..*）：组合，持全部电梯
- ElevatorCar —— Direction（1→1）：关联，当前运行方向
- HallPanel - - -> ElevatorController（1→1）：依赖，外呼事件触发派单（只讲）
- CarPanel - - -> ElevatorCar（1→1）：依赖，内选直接加请求（只讲）
- ElevatorCar - - -> LoadSensor（1→1）：依赖，停靠前查超载（只讲）
- HallPanel - - -> Direction（1→1）：依赖，外呼带方向（只讲）
- ElevatorController - - -> Direction（1→1）：依赖，派单看运行方向
- ElevatorController - - -> Request（1→1）：依赖，派单入参
- ElevatorCar - - -> Request（1→0..*）：依赖，接请求登记停靠层
- Request - - -> Direction（1→1）：依赖，direction() 推出方向

## 核心 Java 代码（115 行）

源文件：[`src/Elevator.java`](../src/Elevator.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;

enum Direction { UP, DOWN, IDLE }
// 一次乘梯请求：从哪层到哪层，方向由起终点推出
// 只传两个 int 会丢掉「这是谁的请求、往哪走」，派单时讲不清
class Request {
    final int fromFloor;
    final int toFloor;
    Request(int fromFloor, int toFloor) {
        this.fromFloor = fromFloor;
        this.toFloor = toFloor;
    }
    Direction direction() {
        if (toFloor > fromFloor) {
            return Direction.UP;
        }
        if (toFloor < fromFloor) {
            return Direction.DOWN;
        }
        return Direction.IDLE;
    }
}

class ElevatorCar {
    final int id;
    int floor = 1;
    Direction dir = Direction.IDLE;
    // SCAN: 两个方向各一个有序请求集
    final TreeSet<Integer> upStops = new TreeSet<>();
    final TreeSet<Integer> downStops = new TreeSet<>();
    ElevatorCar(int id) {
        this.id = id;
    }
    // 接一个请求：上客层和下客层都登记为停靠点
    void addRequest(Request req) {
        addStop(req.fromFloor);
        addStop(req.toFloor);
    }
    private void addStop(int target) {
        if (target > floor) {
            upStops.add(target);
        } else if (target < floor) {
            downStops.add(target);
        }
    }
    // 当前层是否需要停靠（到达时开门判断）
    boolean shouldStopAt(int f) {
        return upStops.contains(f) || downStops.contains(f);
    }
    // 走一层：先走当前方向，走空再换向（SCAN 核心）
    void step() {
        if (dir == Direction.IDLE) {
            dir = !upStops.isEmpty() ? Direction.UP
                : !downStops.isEmpty() ? Direction.DOWN : Direction.IDLE;
            if (dir == Direction.IDLE) {
                return;
            }
        }
        floor += dir == Direction.UP ? 1 : -1;
        if (shouldStopAt(floor)) {
            upStops.remove(floor);
            downStops.remove(floor);
        }
        if (dir == Direction.UP && upStops.isEmpty()) {
            dir = downStops.isEmpty() ? Direction.IDLE : Direction.DOWN;
        } else if (dir == Direction.DOWN && downStops.isEmpty()) {
            dir = upStops.isEmpty() ? Direction.IDLE : Direction.UP;
        }
    }
    // 粗略代价：距离 + 方向是否顺路，调度器用它选梯
    int costTo(Request req) {
        int dist = Math.abs(floor - req.fromFloor);
        if (dir == Direction.IDLE) {
            return dist;
        }
        boolean sameWay = dir == req.direction();
        return sameWay ? dist : dist + 20;
    }
}

class ElevatorController {
    private final List<ElevatorCar> cars = new ArrayList<>();
    void addCar(ElevatorCar car) {
        cars.add(car);
    }
    ElevatorCar hallCall(Request req) {
        ElevatorCar best = null;
        for (ElevatorCar c : cars) {
            if (best == null || c.costTo(req) < best.costTo(req)) {
                best = c;
            }
        }
        best.addRequest(req);
        return best;
    }
    void stepAll() {
        for (ElevatorCar c : cars) {
            c.step();
        }
    }
}

public class Elevator {
    // smoke: 1 楼呼叫去 5 楼，推进 4 步到达
    public static void main(String[] args) {
        ElevatorController ctl = new ElevatorController();
        ElevatorCar car = new ElevatorCar(1);
        ctl.addCar(car);
        ctl.hallCall(new Request(1, 5));
        for (int i = 0; i < 4; i++) {
            ctl.stepAll();
        }
        System.out.println("floor=" + car.floor + " dir=" + car.dir);
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- Request 类 + ElevatorCar 的 upStops/downStops 双 TreeSet
- step()：走当前方向、走空换向，shouldStopAt 判停靠
- Controller 用 costTo(req) 顺路加权选梯

### 只讲不写（口头扩展，标准答案见下）

- 真实的按钮事件模型（外呼方向键、内选楼层键）
- 高峰模式（早高峰全梯上行待命）
- 超载跳过、故障梯摘除与请求转移
- 用事件驱动/真实时钟替代 step() 步进

## 只讲不写 · 面试标准答案

### 1. 真实的按钮事件模型（外呼方向键、内选楼层键）

**Talk track（30–60 秒，照着说）**：“In a real building there are two kinds of requests. A hall call carries a direction, up or down, because the passenger wants to travel that way, while a car call is just a destination floor. I would model them as separate events: hall panels send floor plus direction to the controller, car panels add a stop directly to their own car. Keeping the direction is what lets dispatch avoid sending a car that will pass the floor going the wrong way.”

关键签名（被要求写，先落这几行）：

```java
void hallCall(Request req); // 外呼方向由 req.direction() 给出
void carCall(int carId, int floor);
```

- **核心不变量 / 并发 / 一致性**：外呼带方向、内选只有目标层；同层上/下两个外呼是两个独立请求，不能合并；请求被服务后才清除对应方向灯。
- **扩展路径（被追问时先写哪几行）**：先写 HallPanel.pressUp/pressDown 转发 controller.hallCall(floor, dir)，CarPanel.pressFloor 转发 car.addRequest(new Request(floor, floor))。
- **与核心代码的接点**：接点：本版 hallCall 已收 Request 对象；真实系统再拆 HallRequest/CarRequest 两个子类。

### 2. 高峰模式（早高峰全梯上行待命）

**Talk track（30–60 秒，照着说）**：“Peak mode is a dispatch policy change, not a car change. In morning up-peak, most traffic starts at the lobby, so idle cars return to the lobby and wait there instead of staying where they finished. I would implement it as a strategy on the controller: when a car becomes idle, the policy decides its parking floor. The SCAN logic inside each car stays exactly the same.”

关键签名（被要求写，先落这几行）：

```java
interface ParkingPolicy { int parkFloor(ElevatorCar car); }
void setPeakMode(boolean morningUpPeak);
```

- **核心不变量 / 并发 / 一致性**：高峰模式只影响空闲梯停靠位置，不影响已分配请求；切换模式不能丢请求；至少留一梯服务非大厅楼层防饥饿。
- **扩展路径（被追问时先写哪几行）**：先写 ParkingPolicy 接口 + LobbyParking 实现，controller 在 car 变 IDLE 时调 car.addRequest(new Request(car.floor, policy.parkFloor(car)))。
- **与核心代码的接点**：接点：ElevatorController.stepAll 后检查空闲梯并派停靠层；ElevatorCar 本身不动。

### 3. 超载跳过、故障梯摘除与请求转移

**Talk track（30–60 秒，照着说）**：“Safety comes first: if the load sensor says overloaded, the car skips hall pickups and only serves destinations of passengers already inside. If a car faults, the controller removes it from dispatch and reassigns its pending hall calls to other cars, while passengers inside get taken to the nearest floor and released. The key invariant is that no accepted request is ever silently dropped; it is either served or visibly transferred.”

关键签名（被要求写，先落这几行）：

```java
boolean isOverloaded();
void markOutOfService(int carId);
```

- **核心不变量 / 并发 / 一致性**：超载不接外呼但送达车内乘客；故障梯的未服务外呼必须转移、不能丢；故障梯不再接受新派单。
- **扩展路径（被追问时先写哪几行）**：先写 markOutOfService：从 cars 列表摘除 → 把其 upStops/downStops 逐个 hallCall 重新派单；step 前查 isOverloaded 跳过外呼层。
- **与核心代码的接点**：接点：ElevatorController 持有故障标记并在 hallCall 选梯时跳过；ElevatorCar.step 停靠前查 LoadSensor。

### 4. 用事件驱动/真实时钟替代 step() 步进

**Talk track（30–60 秒，照着说）**：“Step is a test harness, not the real design. In production each car runs on events and timers: a motor timer moves it floor by floor, arrival events trigger door logic, and button presses enqueue requests. What does not change is the decision logic: which stop is next, when to reverse, which car gets a hall call. I deliberately separated that logic from the driving mechanism so it is testable without real time.”

关键签名（被要求写，先落这几行）：

```java
void onFloorArrived(int carId, int floor);
void onTimerTick(int carId);
```

- **核心不变量 / 并发 / 一致性**：调度决策（选梯/换向/下一停靠）与驱动方式解耦；事件处理串行化到每梯一个队列，防并发改请求集；定时器只是触发 step 的一种方式。
- **扩展路径（被追问时先写哪几行）**：先写：ScheduledExecutorService 每秒调 controller.stepAll() 即等价真实时钟；再把 step 拆成 onFloorArrived 事件回调。
- **与核心代码的接点**：接点：替换 main 里的手动 stepAll 循环；ElevatorCar.step/addRequest 逻辑原样保留。

## Dry run

电梯在 1 楼 IDLE。hallCall(Request 1→5) → addRequest 登记停靠层 5 进 upStops；step ×4：1→2→3→4→5，到 5 层 shouldStopAt 为 true 清除停靠，方向回 IDLE。输出 floor=5 dir=IDLE。

## Follow-up 速答（文字 + 示例代码）

### Q：为什么用两个 TreeSet 而不是一个队列？

A：SCAN 要的是「当前方向上最近的未服务楼层」，有序集合天然给出下一个停靠点；队列是 FIFO，会让电梯来回折返。

```java
// 两个 TreeSet 实现 SCAN：当前方向上最近的未服务楼层
private final TreeSet<Integer> upStops = new TreeSet<>();
private final TreeSet<Integer> downStops = new TreeSet<>();
Integer nextUpStop(int floor) {
    return upStops.ceiling(floor);
}
Integer nextDownStop(int floor) {
    return downStops.floor(floor);
}
```

### Q：派单为什么不只看距离？

A：一部正上行经过的电梯接下行呼叫要先送完上面再折返，实际等待比一部远处空闲梯更久，所以顺路要加权，本版用 +20 惩罚示意。

```java
// 派单代价：距离 + 不顺路惩罚，不只看距离
int costTo(Request req) {
    int distance = Math.abs(floor - req.fromFloor);
    boolean passingWrongWay = dir != Direction.IDLE && dir != req.direction();
    return distance + (passingWrongWay ? 20 : 0);
}
```

### Q：电梯到层后同层又有反向请求？

A：到层开门时把该层从两个集合都检查一遍；真实系统区分上行/下行按钮，本版把请求合并成目标层是简化，要主动说明。

```java
// 到层开门：该层从两个集合都检查并清除
void arriveAt(int target) {
    floor = target;
    upStops.remove(target);
    downStops.remove(target);
}
// 真实系统区分上/下外呼灯，本版合并成目标层是简化
```

### Q：step() 步进和真实系统差在哪？

A：真实系统是事件+定时器驱动，step 只是为了在面试里可演示、可测试。调度逻辑（选梯、换向）与驱动方式无关。

```java
// step 步进换真实时钟：定时器驱动，调度逻辑不变
ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();
timer.scheduleAtFixedRate(() -> controller.stepAll(), 0, 1, TimeUnit.SECONDS);
// 测试时仍可手动调 stepAll()，不用真等
```

## 翻车点

- 用 FIFO 队列接请求，电梯折返跑
- 派单只看距离不看方向
- 把开门/关门/超载等细节全写进去挤掉调度核心
