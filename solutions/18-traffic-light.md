# 18. Traffic Light

- **时间预算**：设计+编码约 18 分钟（核心代码 84 行）
- **Pattern / 关键词**：State / 安全不变量
- **核心 Java 源码**：[`src/TrafficLight.java`](../src/TrafficLight.java)

> **这题的灵魂**：安全不变量压倒一切：Phase 枚举统一驱动两盏灯，applyPhase 一次设定两灯，永不同时非红

## 澄清问题

- 几个方向？要不要左转灯和行人灯？
- 绿灯时长固定还是按车流量调？
- 黄灯几秒？切换时要不要全红缓冲？
- 故障时怎么办？

**默认假设（问不到就按这个走）**：双方向（NS/EW）；固定时长绿 5 秒黄 2 秒（演示值）；全红缓冲只讲不写；故障闪烁只讲。

## 核心 API

- `void tick()（Intersection）`
- `boolean isSafe()（Intersection）`
- `void switchTo(LightColor next, int seconds)（SignalLight）`

## 精简类设计

- LightColor — GREEN / YELLOW / RED
- Phase — 相位枚举：时长 + next() / isNorthSouth() / activeColor()
- SignalLight — 一个方向的灯：color + secondsLeft + isRed()
- Intersection — 相位机 + applyPhase 一次设两灯 + isSafe 自检

## UML 类图

完整 UML 类图 · 带连接线（类 7 个：实线框真写 4 · 虚线框只讲 3）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% LightColor：真写
    class LightColor {
        <<enumeration>>
        GREEN
        YELLOW
        RED
    }
    cssClass "LightColor" write
    %% Phase：真写
    class Phase {
        NS_GREEN
        NS_YELLOW
        EW_GREEN
        EW_YELLOW
        next()
        activeColor()
    }
    cssClass "Phase" write
    %% SignalLight：真写
    class SignalLight {
        directionName
        color
        secondsLeft
        switchTo(color, seconds)
        isRed()
    }
    cssClass "SignalLight" write
    %% Intersection：真写
    class Intersection {
        ns
        ew
        phase
        tick()
        applyPhase(p)
        isSafe()
    }
    cssClass "Intersection" write
    %% SensorLoop：只讲不写
    class SensorLoop {
        <<interface>>
        vehicleCount(direction)
    }
    cssClass "SensorLoop" talk
    %% PedestrianPhase：只讲不写
    class PedestrianPhase {
        duration
    }
    cssClass "PedestrianPhase" talk
    %% FailSafeMode：只讲不写
    class FailSafeMode {
        flashYellow()
    }
    cssClass "FailSafeMode" talk
    Intersection "1" *-- "2" SignalLight : 组合，NS 与 EW 两盏灯
    SignalLight "1" --> "1" LightColor : 关联，灯当前颜色
    Intersection "1" ..> "1" SensorLoop : 依赖，读车流调时长（只讲）
    Intersection "1" ..> "1" FailSafeMode : 依赖，异常时进降级（只讲）
    PedestrianPhase "1" ..> "1" Intersection : 依赖，插入行人相位（只讲）
    FailSafeMode "1" ..> "2" SignalLight : 依赖，故障时两灯黄闪（只讲）
    Intersection "1" --> "1" Phase : 关联，当前相位
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `LightColor` | enum | 真写 | 灯色状态 | GREEN \| YELLOW \| RED | 单灯三色转移 |
| `Phase` | class | 真写 | 状态枚举 | NS_GREEN(5) \| NS_YELLOW(2) \| EW_GREEN(5) \| EW_YELLOW(2) \| next() \| activeColor() | 相位自带时长和下一相位 |
| `SignalLight` | class | 真写 | 状态载体 | directionName \| color \| secondsLeft \| switchTo(color, seconds) \| isRed() | 一个方向的信号灯 |
| `Intersection` | class | 真写 | 相位机/控制器 | ns / ew \| phase \| tick() \| applyPhase(p) \| isSafe() | 全局相位驱动两灯，保安全不变量 |
| `SensorLoop` | interface | 只讲不写 | 只讲：车流感应 | vehicleCount(direction) | 地感线圈输入，动态调绿灯时长 |
| `PedestrianPhase` | class | 只讲不写 | 只讲：行人相位 | duration | 行人相位插入相位表的一项 |
| `FailSafeMode` | class | 只讲不写 | 只讲：故障降级 | flashYellow() | 故障时全路口黄闪并告警 |

### UML 连接线关系清单

- Intersection ◆—— SignalLight（1→2）：组合，NS 与 EW 两盏灯
- SignalLight —— LightColor（1→1）：关联，灯当前颜色
- Intersection - - -> SensorLoop（1→1）：依赖，读车流调时长（只讲）
- Intersection - - -> FailSafeMode（1→1）：依赖，异常时进降级（只讲）
- PedestrianPhase - - -> Intersection（1→1）：依赖，插入行人相位（只讲）
- FailSafeMode - - -> SignalLight（1→2）：依赖，故障时两灯黄闪（只讲）
- Intersection —— Phase（1→1）：关联，当前相位

## 核心 Java 代码（84 行）

源文件：[`src/TrafficLight.java`](../src/TrafficLight.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
enum LightColor { GREEN, YELLOW, RED }
// 相位是枚举而不是 int 0-3：每个相位自带时长和下一相位
enum Phase {
    NS_GREEN(5), NS_YELLOW(2), EW_GREEN(5), EW_YELLOW(2);
    final int durationSeconds;
    Phase(int durationSeconds) {
        this.durationSeconds = durationSeconds;
    }
    // 下一相位（循环）
    Phase next() {
        Phase[] all = values();
        return all[(ordinal() + 1) % all.length];
    }
    // 这个相位是不是南北向在走
    boolean isNorthSouth() {
        return this == NS_GREEN || this == NS_YELLOW;
    }
    // 这个相位通行方向的颜色
    LightColor activeColor() {
        return this == NS_GREEN || this == EW_GREEN ? LightColor.GREEN : LightColor.YELLOW;
    }
}
// 一个方向的信号灯
class SignalLight {
    final String directionName;
    LightColor color = LightColor.RED;
    int secondsLeft = 0;
    SignalLight(String directionName) {
        this.directionName = directionName;
    }
    // 切到指定颜色并设定持续秒数
    void switchTo(LightColor next, int seconds) {
        color = next;
        secondsLeft = seconds;
    }
    // 是否红灯
    boolean isRed() {
        return color == LightColor.RED;
    }
}
// 路口控制器：核心不变量是两个方向不能同时非红
class Intersection {
    final SignalLight ns = new SignalLight("NS");
    final SignalLight ew = new SignalLight("EW");
    private Phase phase = Phase.NS_GREEN;
    Intersection() {
        applyPhase(phase);
    }
    // 推进 1 秒：当前相位倒计时结束就切下一相位
    void tick() {
        SignalLight active = phase.isNorthSouth() ? ns : ew;
        active.secondsLeft--;
        if (active.secondsLeft > 0) {
            return;
        }
        phase = phase.next();
        applyPhase(phase);
    }
    // 一次设定两盏灯：通行方向给颜色，另一方向必红
    // 两盏灯在同一方法里赋值，中间态不存在，安全不变量才守得住
    private void applyPhase(Phase p) {
        SignalLight active = p.isNorthSouth() ? ns : ew;
        SignalLight waiting = p.isNorthSouth() ? ew : ns;
        active.switchTo(p.activeColor(), p.durationSeconds);
        waiting.switchTo(LightColor.RED, 0);
    }
    // 安全自检：任一时刻最多一个方向非红
    boolean isSafe() {
        return ns.isRed() || ew.isRed();
    }
}
public class TrafficLight {
    // smoke: 推进 7 秒后 NS 应变红、EW 变绿，且始终安全
    public static void main(String[] args) {
        Intersection x = new Intersection();
        boolean safe = true;
        for (int i = 0; i < 7; i++) {
            x.tick();
            safe = safe && x.isSafe();
        }
        System.out.println("NS=" + x.ns.color + " EW=" + x.ew.color + " safe=" + safe);
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- Phase 枚举（时长/下一相位/通行方向）
- Intersection.tick + applyPhase 一次设定两盏灯
- isSafe 不变量自检

### 只讲不写（口头扩展，标准答案见下）

- 全红缓冲相位（换向前两边都红 1-2 秒）
- 车流量感应：地感线圈输入调绿灯时长
- 行人相位与左转相位插入相位表
- 故障降级：全路口黄闪 + 告警

## 只讲不写 · 面试标准答案

### 1. 全红缓冲相位（换向前两边都红 1-2 秒）

**Talk track（30–60 秒，照着说）**：“Real intersections insert an all-red clearance interval between conflicting greens, so vehicles already in the box can clear before cross traffic starts. In the phase machine that is just extra phases: north-south green, yellow, all-red, then east-west green, yellow, all-red. The safety invariant gets stronger, not weaker, because the new phases have both directions red by construction.”

关键签名（被要求写，先落这几行）：

```java
private Phase phase = Phase.NS_GREEN; // 全红缓冲需加 NS_ALL_RED/EW_ALL_RED 相位
// 0=NS绿 1=NS黄 2=全红 3=EW绿 4=EW黄 5=全红
```

- **核心不变量 / 并发 / 一致性**：任一相位至多一个方向非红；换向前必经全红缓冲；相位顺序固定循环不能跳步。
- **扩展路径（被追问时先写哪几行）**：先写：Phase 枚举加 NS_ALL_RED/EW_ALL_RED 两个相位（1-2 秒），applyPhase 对全红相位两灯都设 RED。
- **与核心代码的接点**：接点：Phase 枚举扩展 + applyPhase 处理全红；SignalLight 与 tick 不变，isSafe 仍成立。

### 2. 车流量感应：地感线圈输入调绿灯时长

**Talk track（30–60 秒，照着说）**：“Fixed timing wastes green on empty approaches. With inductive loop sensors counting vehicles per direction, the controller extends green while cars keep arriving, up to a maximum, and cuts it short when the approach is empty. The phase order never changes; only durations adapt. I would bound every adaptation with minimum and maximum greens so pedestrians and the cross street are never starved.”

关键签名（被要求写，先落这几行）：

```java
int vehicleCount(String direction);
int greenSeconds(String direction); // 按车流在 [min,max] 内调整
```

- **核心不变量 / 并发 / 一致性**：相位顺序不变只调时长；绿灯时长有上下限防饥饿；传感器故障回退固定配时。
- **扩展路径（被追问时先写哪几行）**：先写 greenSeconds：base + vehicleCount*perCar 后 clamp 到 [10,60]；applyPhase 设绿灯时调用它替代 Phase 固定时长。
- **与核心代码的接点**：接点：Intersection 构造注入 SensorLoop；applyPhase 里 switchTo(GREEN, greenSeconds(dir))。

### 3. 行人相位与左转相位插入相位表

**Talk track（30–60 秒，照着说）**：“Pedestrian and protected left-turn movements are additional phases in the same table: a pedestrian phase holds all vehicle lights red while walk signals run, and a left-turn phase gives one direction a green arrow before through traffic. Because the phase machine owns the global order, inserting a phase is adding a row and proving the safety invariant still holds for that row, not rewiring per-light logic.”

关键签名（被要求写，先落这几行）：

```java
void requestPedestrianPhase();
// 相位表加一行：全红 + 行人绿，时长按路口宽度定
```

- **核心不变量 / 并发 / 一致性**：行人相位期间所有车行灯红；左转相位与对向直行不冲突；新增相位后 isSafe 对每一相位仍成立。
- **扩展路径（被追问时先写哪几行）**：先写：pedestrianRequested 标记，tick 切相位时若标记为真先插入行人相位并清标记。
- **与核心代码的接点**：接点：Intersection 相位表加行人/左转相位；SignalLight 不变，行人灯可复用 SignalLight 建模。

### 4. 故障降级：全路口黄闪 + 告警

**Talk track（30–60 秒，照着说）**：“When anything faults, a sensor dies, a lamp fails, or the controller restarts, the safe default is flashing yellow in all directions, treating the intersection as a four-way stop, plus an alert to maintenance. Power recovery also starts from all-red or flashing yellow, never directly into a green, until the phase machine is confirmed reset. Every abnormal path converges on the safest state; that sentence is the design.”

关键签名（被要求写，先落这几行）：

```java
void enterFailSafe();
// 两灯黄闪 + 告警；恢复后从全红相位重启
```

- **核心不变量 / 并发 / 一致性**：任何异常路径都回到最安全状态（黄闪/全红）；恢复不直接给绿；故障必告警留痕。
- **扩展路径（被追问时先写哪几行）**：先写 enterFailSafe：ns/ew 切 YELLOW 并设 flashing 标记、发告警；tick 开头若 failSafe 只闪烁不推进相位。
- **与核心代码的接点**：接点：Intersection.tick 异常分支调 enterFailSafe；SignalLight 加 flashing 标记。

## Dry run

初始 NS_GREEN，NS 绿 5 秒。tick ×5 → 相位切 NS_YELLOW（2 秒）；再 tick ×2 → EW_GREEN，NS 红、EW 绿。全程 isSafe() 恒为 true：任一时刻最多一个方向非红。输出 NS=RED EW=GREEN safe=true。

## Follow-up 速答（文字 + 示例代码）

### Q：为什么用一个相位机而不是每盏灯自己的状态机？

A：安全约束是跨灯的（不能同时绿），各自独立的状态机很难证明不冲突。相位机把全局顺序收在一处，每个相位里两盏灯的颜色是定死的，不变量天然成立。

```java
// 相位机统一驱动两灯：每相位两灯颜色定死，不变量天然成立
private void applyPhase(Phase p) { // 本版相位推进
    phase = phase.next();
    switch (phase) {
        case 0 -> ns.switchTo(LightColor.GREEN, 5);
        case 1 -> ns.switchTo(LightColor.YELLOW, 2);
        case 2 -> { ns.switchTo(LightColor.RED, 0); ew.switchTo(LightColor.GREEN, 5); }
        case 3 -> ew.switchTo(LightColor.YELLOW, 2);
    }
}
```

### Q：State 模式体现在哪？

A：单灯的颜色转移 GREEN→YELLOW→RED 是状态机；本版用枚举+相位表实现，没有为每盏灯建状态类——规模小的时候这是对的取舍，被追问时说清「状态类版本」的样子即可。

```java
// State 体现在单灯颜色转移；规模小用枚举+相位表即可
void switchTo(LightColor next, int seconds) {
    color = next;
    secondsLeft = seconds;
}
// 状态类版本：GreenState/YellowState/RedState 各管自己的转移
// 本版取舍：跨灯安全约束在相位机，单灯不需状态类
```

### Q：绿灯时长想按车流调整？

A：tick 里读感应器输入，动态改下一相位的绿灯秒数即可，相位顺序不变。策略化（固定/感应/高峰）可以再抽 Strategy。

```java
// 按车流调绿灯时长：相位顺序不变，只改秒数
int greenSeconds(String direction) {
    int cars = sensorLoop.vehicleCount(direction);
    int seconds = 10 + cars * 2;
    return Math.max(10, Math.min(60, seconds));
}
// applyPhase 设绿时：ns.switchTo(LightColor.GREEN, greenSeconds("NS"));
```

### Q：断电恢复后是什么状态？

A：安全默认：全红或黄闪，确认相位机重置到初始相位再放行。任何异常路径都回到「全红最安全」。

```java
// 断电恢复安全默认：全红起步，确认相位机重置再放行
void resetToSafe() {
    phase = Phase.NS_GREEN;
    ns.switchTo(LightColor.RED, 2);
    ew.switchTo(LightColor.RED, 2);
}
// 任何异常路径都回到全红/黄闪，绝不直接给绿
```

## 翻车点

- 两盏灯各写一个状态机，无法保证不同时绿
- 相位用 int 0-3 魔数 + switch，换向时另一盏灯靠额外 if 补红
- 没有黄灯相位，绿直接跳红
- 不写 isSafe 这类不变量自检意识
