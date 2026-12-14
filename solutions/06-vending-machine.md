# 06. Vending Machine

- **时间预算**：设计+编码约 20 分钟（核心代码 110 行）
- **Pattern / 关键词**：State
- **核心 Java 源码**：[`src/Vending.java`](../src/Vending.java)

> **这题的灵魂**：合法操作取决于状态：没投币不能选货。Product 是实体，canDispense/calculateChange 把出货判断收在一处

## 澄清问题

- 收哪些面额？要不要找零、找零用什么硬币组合？
- 商品按格口编号还是分类？
- 投币后能不能退款？
- 要不要支持刷卡/扫码？

**默认假设（问不到就按这个走）**：只收硬币、余额制；格口编号选货；可退款；支付渠道只讲不写。

## 核心 API

- `void insertCoin(int cents)`
- `void select(String code)`
- `int refund()`
- `boolean canDispense(Product p)（VendingMachine）`

## 精简类设计

- MachineState — 状态接口
- IdleState / HasMoneyState — 两个状态实现
- Product — 商品实体：code / name / price / stock + isInStock()
- VendingMachine — 上下文：state / balance / inventory + canDispense() / calculateChange()

## UML 类图

完整 UML 类图 · 带连接线（类 7 个：实线框真写 5 · 虚线框只讲 2）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% MachineState：真写
    class MachineState {
        <<interface>>
        insertCoin()
        select()
    }
    cssClass "MachineState" write
    %% IdleState：真写
    class IdleState {
        insertCoin()
        select()
    }
    cssClass "IdleState" write
    %% HasMoneyState：真写
    class HasMoneyState {
        insertCoin()
        select()
    }
    cssClass "HasMoneyState" write
    %% Product：真写
    class Product {
        code
        name
        priceCents
        stock
        isInStock()
    }
    cssClass "Product" write
    %% VendingMachine：真写
    class VendingMachine {
        state
        balance
        inventory
        canDispense(p)
        calculateChange(p)
    }
    cssClass "VendingMachine" write
    %% CoinChanger：只讲不写
    class CoinChanger {
        planChange(amount)
    }
    cssClass "CoinChanger" talk
    %% CardPaymentState：只讲不写
    class CardPaymentState {
        insertCoin()
        select()
    }
    cssClass "CardPaymentState" talk
    VendingMachine "1" *-- "1" MachineState : 组合，持有当前状态对象
    MachineState "1" <|.. "1" IdleState : 实现，实现状态接口
    MachineState "1" <|.. "1" HasMoneyState : 实现，实现状态接口
    MachineState "1" <|.. "1" CardPaymentState : 实现，实现状态接口（只讲）
    VendingMachine "1" *-- "1..*" Product : 组合，全部格口商品
    HasMoneyState "1" ..> "1" CoinChanger : 依赖，出货前规划找零（只讲）
    HasMoneyState "1" ..> "1" VendingMachine : 依赖，操作上下文余额库存
    IdleState "1" ..> "1" VendingMachine : 依赖，投币改上下文状态
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `MachineState` | interface | 真写 | State | insertCoin() \| select() | 状态接口：每个状态定义自己的合法动作 |
| `IdleState` | class | 真写 | State 实现 | insertCoin() \| select() | 空闲态：只能投币，选货抛错 |
| `HasMoneyState` | class | 真写 | State 实现 | insertCoin() \| select() | 已投币态：可出货、找零、回空闲 |
| `Product` | class | 真写 | 实体 | code \| name \| priceCents \| stock \| isInStock() | 格口编码是商品自己的字段 |
| `VendingMachine` | class | 真写 | Context | state \| balance \| inventory \| canDispense(p) \| calculateChange(p) | 状态上下文，动作全部转发给当前状态 |
| `CoinChanger` | class | 只讲不写 | 只讲：找零规划 | planChange(amount) | 用硬币库存规划找零组合，找不开拒交易 |
| `CardPaymentState` | class | 只讲不写 | 只讲：State 实现 | insertCoin() \| select() | 刷卡/扫码支付新增一个状态类即可 |

### UML 连接线关系清单

- VendingMachine ◆—— MachineState（1→1）：组合，持有当前状态对象
- IdleState ——▷ MachineState（1→1）：实现，实现状态接口
- HasMoneyState ——▷ MachineState（1→1）：实现，实现状态接口
- CardPaymentState ——▷ MachineState（1→1）：实现，实现状态接口（只讲）
- VendingMachine ◆—— Product（1→1..*）：组合，全部格口商品
- HasMoneyState - - -> CoinChanger（1→1）：依赖，出货前规划找零（只讲）
- HasMoneyState - - -> VendingMachine（1→1）：依赖，操作上下文余额库存
- IdleState - - -> VendingMachine（1→1）：依赖，投币改上下文状态

## 核心 Java 代码（110 行）

源文件：[`src/Vending.java`](../src/Vending.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
// 状态接口：投币/选货/退款的合法性由当前状态决定
interface MachineState {
    void insertCoin(VendingMachine m, int cents);
    void select(VendingMachine m, String code);
}

class IdleState implements MachineState {
    // 空闲态投币 -> 进入已投币态
    public void insertCoin(VendingMachine m, int cents) {
        m.balance += cents;
        m.state = new HasMoneyState();
    }
    // 没投币不能选货
    public void select(VendingMachine m, String code) {
        throw new IllegalStateException("insert coin first");
    }
}

class HasMoneyState implements MachineState {
    // 已投币可继续投币
    public void insertCoin(VendingMachine m, int cents) {
        m.balance += cents;
    }
    // 选货：先 canDispense 全量校验，再出货找零回空闲态
    public void select(VendingMachine m, String code) {
        Product product = m.findProduct(code);
        if (!m.canDispense(product)) {
            boolean soldOut = product == null || !product.isInStock();
            throw new IllegalStateException(soldOut ? "sold out: " + code : "insufficient balance");
        }
        product.dispenseOne();
        m.lastChange = m.calculateChange(product);
        m.balance = 0;
        m.state = new IdleState();
        System.out.println("dispensed " + product.name + " change=" + m.lastChange);
    }
}
// 商品是核心实体：格口编码是它自己的字段，不是 Map 的外挂 key
class Product {
    final String code;
    final String name;
    final int priceCents;
    int stock;
    Product(String code, String name, int priceCents, int stock) {
        this.code = code;
        this.name = name;
        this.priceCents = priceCents;
        this.stock = stock;
    }
    // 是否有货
    boolean isInStock() {
        return stock > 0;
    }
    // 出一瓶（调用前必须先 canDispense）
    void dispenseOne() {
        stock--;
    }
}

class VendingMachine {
    MachineState state = new IdleState();
    int balance = 0;
    int lastChange = 0;
    final Map<String, Product> inventory = new HashMap<>();
    // 上架商品
    void addProduct(Product product) {
        inventory.put(product.code, product);
    }
    // 按格口编码找商品，不存在返回 null
    Product findProduct(String code) {
        return inventory.get(code);
    }
    // 核心判断：商品存在、有货、余额够，才能出货
    boolean canDispense(Product product) {
        return product != null
            && product.isInStock()
            && balance >= product.priceCents;
    }
    // 找零金额：余额减售价（硬币组合规划只讲不写）
    int calculateChange(Product product) {
        return balance - product.priceCents;
    }
    // 投币，转发给当前状态
    void insertCoin(int cents) {
        state.insertCoin(this, cents);
    }
    // 选货，转发给当前状态
    void select(String code) {
        state.select(this, code);
    }
    // 退款：退回余额并回到空闲态
    int refund() {
        int amount = balance;
        balance = 0;
        state = new IdleState();
        return amount;
    }
}

public class Vending {
    // smoke: 投 100 分买 70 分可乐，找零 30
    public static void main(String[] args) {
        VendingMachine vm = new VendingMachine();
        vm.addProduct(new Product("A1", "Cola", 70, 2));
        vm.insertCoin(100);
        vm.select("A1");
        System.out.println("stock=" + vm.findProduct("A1").stock);
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- MachineState 接口 + 两个状态类
- Product 实体 + canDispense 全量校验后出货
- refund 回到 IdleState

### 只讲不写（口头扩展，标准答案见下）

- 找零的硬币组合规划（机器里硬币库存不足时拒收大额）
- 刷卡/扫码：新增支付状态，不改已有状态
- 缺货补货告警与销售统计
- 卡货故障的退款补偿流程

## 只讲不写 · 面试标准答案

### 1. 找零的硬币组合规划（机器里硬币库存不足时拒收大额）

**Talk track（30–60 秒，照着说）**：“Change-making is a planning problem: before dispensing, I check whether the coin inventory can form the exact change, using a greedy pass over denominations or a small DP when denominations are non-standard. If it cannot, the machine refuses the sale and asks for exact payment instead of swallowing money. Only after the plan succeeds do I dispense, deduct stock, and pay out the planned coins as one atomic step.”

关键签名（被要求写，先落这几行）：

```java
Optional<Map<Integer,Integer>> planChange(int amountCents);
void commitChange(Map<Integer,Integer> plan);
```

- **核心不变量 / 并发 / 一致性**：出货前先规划找零，规划不出整单拒绝；出货、扣库存、找零三者原子；硬币库存扣减与规划一致不能超扣。
- **扩展路径（被追问时先写哪几行）**：先写 planChange：面额从大到小贪心取 min(需要, 库存)，余数归零才返回计划；HasMoneyState.select 先 plan 再 commit。
- **与核心代码的接点**：接点：HasMoneyState.select 在出货前调 CoinChanger.planChange(balance - price)；VendingMachine 持有 CoinChanger。

### 2. 刷卡/扫码：新增支付状态，不改已有状态

**Talk track（30–60 秒，照着说）**：“Card or QR payment is exactly what the State pattern is for: I add a CardPaymentState that implements the same MachineState interface. In that state, insertCoin is rejected, select triggers an authorization call, and success dispenses while failure returns to idle with no charge. IdleState and HasMoneyState do not change at all, which is the payoff of putting state-specific legality inside state classes.”

关键签名（被要求写，先落这几行）：

```java
class CardPaymentState implements MachineState {
    public void select(VendingMachine m, String code) { /* 授权后出货 */ }
}
```

- **核心不变量 / 并发 / 一致性**：每个状态只允许自己的合法动作；支付授权失败不扣款不出货；状态转移只发生在状态类内部或 Context 的明确入口。
- **扩展路径（被追问时先写哪几行）**：先写 CardPaymentState 骨架：insertCoin 抛错，select 调 payment.authorize(price)，成功出货并回 IdleState。
- **与核心代码的接点**：接点：VendingMachine 新增 startCardPayment() 把 state 切到 CardPaymentState；MachineState 接口不变。

### 3. 缺货补货告警与销售统计

**Talk track（30–60 秒，照着说）**：“Operations need visibility: when an item's stock drops to a threshold after a sale, the machine emits a low-stock alert, and every successful sale appends a record for sales statistics. I would keep this out of the state classes: the machine publishes a sale event, and separate listeners handle alerting and reporting. That way the vending logic does not grow reporting code, and alerts can be tested by listening for events.”

关键签名（被要求写，先落这几行）：

```java
void onSale(String code, int priceCents, int stockLeft);
void onLowStock(String code, int stockLeft);
```

- **核心不变量 / 并发 / 一致性**：告警/统计是旁路观察者，不能影响出货成败；统计以成功出货为准记账；低水位告警防重复刷屏（跨过阈值才发一次）。
- **扩展路径（被追问时先写哪几行）**：先写 SaleListener 接口，VendingMachine 出货成功后遍历 listeners.onSale；stock<=threshold 时再发 onLowStock。
- **与核心代码的接点**：接点：HasMoneyState.select 出货后经 VendingMachine.notifySale(code) 广播；状态类不直接依赖告警实现。

### 4. 卡货故障的退款补偿流程

**Talk track（30–60 秒，照着说）**：“If the motor fails and the item does not drop, the customer has paid but received nothing, so the machine must compensate: refund the full balance, restore the stock count, and mark that slot out of service until serviced. Detection can be a drop sensor or a timeout. The invariant I would state out loud is that money and goods move together: either both happen, or the customer is made whole automatically.”

关键签名（被要求写，先落这几行）：

```java
void onDispenseFailed(String code);
int refundAll();
```

- **核心不变量 / 并发 / 一致性**：卡货必全额退款且恢复库存；故障格口下线不再售卖；退款与状态回 Idle 原子完成，不能卡在 HasMoneyState。
- **扩展路径（被追问时先写哪几行）**：先写 onDispenseFailed：stock++、refundAll 返回 balance 并清零、slot 标记故障、state 回 IdleState。
- **与核心代码的接点**：接点：HasMoneyState.select 出货后查传感器结果，失败走 onDispenseFailed；Product 加 boolean faulty。

## Dry run

初始 Idle。insertCoin(100) → 切 HasMoney，余额 100；select(A1 可乐 70 分) → canDispense 为 true，库存 2→1，出货，calculateChange = 30，余额清零，状态回 Idle。输出 dispensed Cola change=30、stock=1。

## Follow-up 速答（文字 + 示例代码）

### Q：为什么不用一个大 switch 判断状态？

A：小规模 switch 也能过，但每加一种状态/支付方式就要改所有方法。State 把「这个状态下什么合法」收拢到状态类里，扩展时只加新类——面试里两种都行，但要说出取舍。

```java
// State 模式：合法动作收拢在状态类里，Context 只转发
class VendingMachine {
    MachineState state = new IdleState();
    void insertCoin(int cents) {
        state.insertCoin(this, cents);
    }
    void select(String code) {
        state.select(this, code);
    }
}
```

### Q：余额不足选了贵商品怎么办？

A：本版抛异常且不扣款、状态不变，用户可继续投币或退款。关键是不变量：出货、扣款、找零必须同时发生或都不发生。

```java
// 余额不足：抛错且不扣款、状态不变（HasMoneyState.select 内）
Product product = m.findProduct(code);
if (!m.canDispense(product)) {
    throw new IllegalStateException("sold out");
}
if (product != null && m.balance < product.priceCents) {
    throw new IllegalStateException("insufficient balance");
}
// 校验全过后才出货、扣款、找零，三者同时发生
```

### Q：找零找不开怎么办？

A：出货前先用硬币库存规划找零组合，规划不出就拒绝本次交易并提示投精确金额；本版用余额数字找零是简化，面试要主动点破。

```java
// 找零先规划：规划不出就拒绝交易，不吞币
Optional<Map<Integer, Integer>> plan = coinChanger.planChange(changeCents);
if (plan.isEmpty()) {
    throw new IllegalStateException("exact change only");
}
coinChanger.commitChange(plan.get());
```

### Q：商品售罄时投了币？

A：select 时校验库存，售罄抛错但保留余额，用户可以改选或退款，不能直接吞币。

```java
// 售罄投币：select 校验库存，售罄保留余额可改选或退款
void select(VendingMachine m, String code) {
    Product product = m.findProduct(code);
    if (!m.canDispense(product)) {
        throw new IllegalStateException("sold out: " + code);
    }
    // 余额不清空，用户可改选其他商品或调 refund()
}
```

## 翻车点

- 全程 if/else 判断状态，不提 State 或取舍
- 先扣款后出货，异常时钱货两失
- 把找零硬币规划写满，核心状态机反而潦草
