# 19. Coffee Maker

- **时间预算**：设计+编码约 18 分钟（核心代码 83 行）
- **Pattern / 关键词**：先查后扣
- **核心 Java 源码**：[`src/CoffeeMaker.java`](../src/CoffeeMaker.java)

> **这题的灵魂**：库存的「全成全败」：先 canMake 全量检查（missingIngredients 说清缺什么），再 deduct 统一扣减

## 澄清问题

- 饮品配方固定还是可自定义（糖/奶量）？
- 原料有哪些、计量单位？
- 库存不足时整杯拒绝还是降级？
- 要不要支付和排队？

**默认假设（问不到就按这个走）**：固定菜单配方；库存不足整杯拒绝；支付只讲不写。

## 核心 API

- `String brew(String drinkName)`
- `boolean canMake(Recipe recipe)（Inventory）`
- `List missingIngredients(Recipe recipe)（Inventory）`
- `void refill(String ingredient, int amount)`

## 精简类设计

- Recipe — name / ingredients 用量表 / price
- Inventory — stock + canMake / missingIngredients / deduct / refill
- CoffeeMakerService — 菜单 + brew 编排

## UML 类图

完整 UML 类图 · 带连接线（类 5 个：实线框真写 3 · 虚线框只讲 2）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% Recipe：真写
    class Recipe {
        name
        ingredients
        priceCents
    }
    cssClass "Recipe" write
    %% Inventory：真写
    class Inventory {
        stock
        canMake(recipe)
        missingIngredients(recipe)
        deduct(recipe)
        refill()
    }
    cssClass "Inventory" write
    %% CoffeeMakerService：真写
    class CoffeeMakerService {
        addRecipe()
        brew()
        refill()
    }
    cssClass "CoffeeMakerService" write
    %% PaymentModule：只讲不写
    class PaymentModule {
        <<interface>>
        charge(amount)
    }
    cssClass "PaymentModule" talk
    %% BatchStock：只讲不写
    class BatchStock {
        amount
        expiresAt
    }
    cssClass "BatchStock" talk
    CoffeeMakerService "1" *-- "1..*" Recipe : 组合，菜单
    CoffeeMakerService "1" *-- "1" Inventory : 组合，库存
    Inventory "1" *-- "0..*" BatchStock : 组合，批次（只讲）
    CoffeeMakerService "1" ..> "1" PaymentModule : 依赖，制作前收费（只讲）
    CoffeeMakerService "1" ..> "0..*" BatchStock : 依赖，扣减查批次过期（只讲）
    PaymentModule "1" ..> "1" Recipe : 依赖，按配方价格收费（只讲）
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `Recipe` | class | 真写 | 配方 | name \| ingredients \| priceCents | 一杯饮品的原料用量表 |
| `Inventory` | class | 真写 | 库存 | stock \| canMake(recipe) \| missingIngredients(recipe) \| deduct(recipe) \| refill(...) | 先全量检查再统一扣减 |
| `CoffeeMakerService` | class | 真写 | 服务/编排 | addRecipe() \| brew() \| refill() | 菜单 + 制作编排 |
| `PaymentModule` | interface | 只讲不写 | 只讲：支付 | charge(amount) | 出杯前支付，本版未接 |
| `BatchStock` | class | 只讲不写 | 只讲：批次库存 | amount \| expiresAt | 按批次记过期，扣减先到期先用 |

### UML 连接线关系清单

- CoffeeMakerService ◆—— Recipe（1→1..*）：组合，菜单
- CoffeeMakerService ◆—— Inventory（1→1）：组合，库存
- Inventory ◆—— BatchStock（1→0..*）：组合，批次（只讲）
- CoffeeMakerService - - -> PaymentModule（1→1）：依赖，制作前收费（只讲）
- CoffeeMakerService - - -> BatchStock（1→0..*）：依赖，扣减查批次过期（只讲）
- PaymentModule - - -> Recipe（1→1）：依赖，按配方价格收费（只讲）

## 核心 Java 代码（83 行）

源文件：[`src/CoffeeMaker.java`](../src/CoffeeMaker.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
// 配方：一杯饮品需要哪些原料各多少
class Recipe {
    final String name;
    final Map<String, Integer> ingredients; // 原料 -> 用量(ml/g)
    final long priceCents;
    Recipe(String name, Map<String, Integer> ingredients, long priceCents) {
        this.name = name;
        this.ingredients = ingredients;
        this.priceCents = priceCents;
    }
}
// 原料库存：检查和扣减必须成对出现，先全量检查再统一扣减
class Inventory {
    private final Map<String, Integer> stock = new HashMap<>();
    // 补货
    void refill(String ingredient, int amount) {
        stock.merge(ingredient, amount, Integer::sum);
    }
    // 是否够做一份配方
    boolean canMake(Recipe recipe) {
        return missingIngredients(recipe).isEmpty();
    }
    // 缺哪些原料（canMake 的依据，报错时也能告诉用户缺什么）
    List<String> missingIngredients(Recipe recipe) {
        List<String> missing = new ArrayList<>();
        for (Map.Entry<String, Integer> e : recipe.ingredients.entrySet()) {
            if (stock.getOrDefault(e.getKey(), 0) < e.getValue()) {
                missing.add(e.getKey());
            }
        }
        return missing;
    }
    // 扣减一份配方的原料（调用前必须先 canMake）
    void deduct(Recipe recipe) {
        for (Map.Entry<String, Integer> e : recipe.ingredients.entrySet()) {
            stock.merge(e.getKey(), -e.getValue(), Integer::sum);
        }
    }
    // 查某原料余量
    int level(String ingredient) {
        return stock.getOrDefault(ingredient, 0);
    }
}
class CoffeeMakerService {
    private final Inventory inventory = new Inventory();
    private final Map<String, Recipe> menu = new HashMap<>();
    void addRecipe(Recipe r) {
        menu.put(r.name, r);
    }
    // 补货转发
    void refill(String ingredient, int amount) {
        inventory.refill(ingredient, amount);
    }
    // 做一杯：查配方 -> 查库存 -> 扣减 -> 出杯，全成全败
    synchronized String brew(String drinkName) {
        Recipe r = menu.get(drinkName);
        if (r == null) {
            throw new IllegalArgumentException("unknown drink");
        }
        if (!inventory.canMake(r)) {
            throw new IllegalStateException(
                "insufficient ingredients for " + drinkName + ": " + inventory.missingIngredients(r));
        }
        inventory.deduct(r);
        return "brewed " + drinkName;
    }
    // 查库存转发
    int level(String ingredient) {
        return inventory.level(ingredient);
    }
}
public class CoffeeMaker {
    // smoke: 100ml 牛奶做一杯拿铁（用 60ml）后剩 40ml
    public static void main(String[] args) {
        CoffeeMakerService maker = new CoffeeMakerService();
        maker.addRecipe(new Recipe("latte", Map.of("milk", 60, "coffee", 30), 450));
        maker.refill("milk", 100);
        maker.refill("coffee", 100);
        System.out.println(maker.brew("latte"));
        System.out.println("milkLeft=" + maker.level("milk"));
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- Recipe 的用量表建模
- Inventory.canMake/missingIngredients 全量检查 + deduct
- brew 的查配方→查库存→扣减顺序

### 只讲不写（口头扩展，标准答案见下）

- 自定义配方（用户调糖奶）= Recipe 运行时组装
- 库存低水位告警与自动订货
- 多杯排队与并行出杯的工位模型
- 清洗/除垢维护模式作为机器状态

## 只讲不写 · 面试标准答案

### 1. 自定义配方（用户调糖奶）= Recipe 运行时组装

**Talk track（30–60 秒，照着说）**：“Customization means the recipe is assembled at order time: start from the base recipe, apply the customer's adjustments to sugar and milk, and brew from that copy. The critical detail is copying, never mutating the shared menu recipe, because the next customer would inherit the previous one's sugar level. Inventory deduction then runs against the customized ingredient map with the same check-then-deduct atomicity.”

关键签名（被要求写，先落这几行）：

```java
Recipe customize(Recipe base, Map<String,Integer> adjustments);
String brewCustom(String drinkName, Map<String,Integer> adjustments);
```

- **核心不变量 / 并发 / 一致性**：自定义只改副本不改菜单共享 Recipe；调整后用量不能为负；扣减仍先全量检查再统一扣。
- **扩展路径（被追问时先写哪几行）**：先写 customize：new HashMap<>(base.ingredients) 后 merge 调整量并 clamp>=0，返回 new Recipe；brewCustom 用它走原 brew 流程。
- **与核心代码的接点**：接点：CoffeeMakerService.brew 抽出 brewRecipe(Recipe) 内核，brew 与 brewCustom 共用。

### 2. 库存低水位告警与自动订货

**Talk track（30–60 秒，照着说）**：“After each brew, ingredients that cross a low-water threshold emit an alert, and below a reorder point the system can place a restock order automatically. I would trigger on crossing the threshold, not on every brew below it, to avoid alert spam, and make auto-ordering idempotent so repeated checks do not order twice. This is an observer on inventory changes; brewing logic itself does not change.”

关键签名（被要求写，先落这几行）：

```java
void onLowStock(String ingredient, int level);
void maybeReorder(String ingredient);
```

- **核心不变量 / 并发 / 一致性**：告警在跨过阈值时发一次不刷屏；自动订货幂等防重复下单；告警失败不影响出杯。
- **扩展路径（被追问时先写哪几行）**：先写：brew 扣减后遍历 ingredients，level<=threshold 且之前高于阈值才 onLowStock；maybeReorder 用已下单标记防重。
- **与核心代码的接点**：接点：CoffeeMakerService.brew 成功后检查 inventory.level；Inventory 保持纯库存职责。

### 3. 多杯排队与并行出杯的工位模型

**Talk track（30–60 秒，照着说）**：“One machine brewing sequentially becomes a queue: orders wait, a worker takes the next, and with multiple brew heads, several workers pull from the same queue. The shared resource is inventory, so check-and-deduct must stay atomic across workers, which the synchronized brew already gives. Order status, queued, brewing, ready, is tracked per order so customers can be notified when theirs is done.”

关键签名（被要求写，先落这几行）：

```java
String submitOrder(String drinkName);
OrderStatus orderStatus(String orderId);
// 多工位：多个 worker 从同一 BlockingQueue 取单
```

- **核心不变量 / 并发 / 一致性**：库存检查+扣减跨工位原子；订单状态单向推进不回退；队列满时明确拒绝而非无限积压。
- **扩展路径（被追问时先写哪几行）**：先写 BlockingQueue<String> orderQueue + submitOrder 入队返回单号，worker 线程 take 后调 brew 并更新状态。
- **与核心代码的接点**：接点：CoffeeMakerService.brew 保持 synchronized 内核；外层加队列与工位线程池。

### 4. 清洗/除垢维护模式作为机器状态

**Talk track（30–60 秒，照着说）**：“Maintenance is a machine state, like the vending machine states: in cleaning mode, brewing is rejected, cleaning cycles run, and only after completion does the machine return to service. Modeling it as an explicit state prevents the classic bug of brewing during descaling because some flag was checked in one path but not another. Entry can be manual or triggered by brew count since last cleaning.”

关键签名（被要求写，先落这几行）：

```java
enum MachineMode { READY, BREWING, CLEANING, OUT_OF_SERVICE }
void startCleaning();
void finishCleaning();
```

- **核心不变量 / 并发 / 一致性**：CLEANING 态拒绝一切 brew；维护计数（杯数）达阈值强制提醒/锁定；状态转移只经明确入口。
- **扩展路径（被追问时先写哪几行）**：先写 mode 字段，brew 开头 if (mode != READY) 抛错；startCleaning/finishCleaning 切状态，brew 成功后计数++。
- **与核心代码的接点**：接点：CoffeeMakerService 加 mode 守卫在 brew 入口；与 Vending Machine 的 State 思路同构。

## Dry run

菜单 latte = 奶 60 + 咖啡 30。补货奶 100、咖啡 100 后 brew(latte) → canMake 通过（missingIngredients 为空），扣减后奶剩 40。输出 brewed latte、milkLeft=40。

## Follow-up 速答（文字 + 示例代码）

### Q：为什么 canMake 和 deduct 要分开？

A：做到一半发现奶不够，咖啡粉已经扣了——状态就脏了。先全量检查再统一扣减保证整杯原子性，和 ATM 先 plan 后 commit 完全同构，能点出共性是加分项。

```java
// canMake 与 deduct 分开：先全量检查再统一扣减，整杯原子（本版 canMake 委托 missingIngredients）
boolean canMake(Recipe recipe) {
    for (Map.Entry<String, Integer> e : recipe.ingredients.entrySet()) {
        if (stock.getOrDefault(e.getKey(), 0) < e.getValue()) {
            return false;
        }
    }
    return true;
}
void deduct(Recipe recipe) {
    for (Map.Entry<String, Integer> e : recipe.ingredients.entrySet()) {
        stock.merge(e.getKey(), -e.getValue(), Integer::sum);
    }
}
```

### Q：两台机器共用一个库存？

A：库存搬到共享存储，canMake+deduct 要放进同一事务或加锁；单机 synchronized 的口径平移成分布式锁/乐观锁。

```java
// 两台机器共用库存：canMake+deduct 同一临界区/事务
synchronized String brew(String drinkName) {
    Recipe recipe = menu.get(drinkName);
    if (!inventory.canMake(recipe)) {
        throw new IllegalStateException("insufficient ingredients");
    }
    inventory.deduct(recipe);
    return "brewed " + drinkName;
}
// 分布式版把临界区换成 DB 事务或乐观锁，口径平移
```

### Q：配方想让用户改糖量？

A：brew 时按基础 Recipe 拷贝一份再应用调整项，不要改菜单上的共享 Recipe 对象——共享可变对象是常见 bug 源。

```java
// 用户改糖量：拷贝基础配方再调整，不改菜单共享对象
Recipe customize(Recipe base, int extraSugar) {
    Map<String, Integer> adjusted = new HashMap<>(base.ingredients);
    adjusted.merge("sugar", extraSugar, Integer::sum);
    return new Recipe(base.name, adjusted, base.priceCents);
}
// 直接改 base.ingredients 会让下一位客人继承上一位的糖量
```

### Q：原料过期怎么处理？

A：库存按批次存（量 + 到期日），canMake 时只算未过期批次，扣减按先到期先用（FIFO）。只讲不写。

```java
// 原料过期：按批次存量+到期日，扣减先到期先用（FIFO）
class BatchStock {
    int amount;
    long expiresAtMillis;
    BatchStock(int amount, long expiresAtMillis) {
        this.amount = amount;
        this.expiresAtMillis = expiresAtMillis;
    }
}
// canMake 只算未过期批次，deduct 按 expiresAt 升序扣
```

## 翻车点

- 边检查边扣减，失败时库存已扣一半
- Recipe 被多处共享还直接改它的用量表
- 把支付/排队写满，库存原子性没讲清
