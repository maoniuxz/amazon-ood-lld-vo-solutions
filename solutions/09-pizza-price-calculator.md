# 09. Pizza Price Calculator

- **时间预算**：设计+编码约 18 分钟（核心代码 97 行）
- **Pattern / 关键词**：RuleEngine / Decorator（备选）
- **核心 Java 源码**：[`src/Pizza.java`](../src/Pizza.java)

> **这题的灵魂**：主推 RuleEngine：Topping 是带价实体，券也是规则（CouponRule 拿小计打折），规则顺序即语义

## 澄清问题

- 价格由什么决定：尺寸、配料、饼边、促销？
- 折扣是固定金额还是百分比？能不能叠加？
- 价格单位用分还是元？要不要税？
- 新规则多久加一次、谁来加？

**默认假设（问不到就按这个走）**：尺寸+配料+饼边+一张百分比券；金额用分（long）；税只讲不写。

## 核心 API

- `void addRule(PriceRule rule)`
- `long totalCents(PizzaOrder order)`
- `long applyCents(PizzaOrder order, long subtotalSoFar)（PriceRule）`

## 精简类设计

- PizzaSize — SMALL / MEDIUM / LARGE
- Topping — 配料实体：name / priceCents（每种配料自己的价）
- PizzaOrder — size / toppings / stuffedCrust / couponCode
- PriceRule — 规则接口，签名带 subtotalSoFar
- SizeRule / ToppingRule / CrustRule / CouponRule — 四条规则，券注册最后
- PizzaPriceCalculator — 顺序跑规则，逐条传小计

## UML 类图

完整 UML 类图 · 带连接线（类 11 个：实线框真写 9 · 虚线框只讲 2）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% PizzaSize：真写
    class PizzaSize {
        <<enumeration>>
        SMALL
        MEDIUM
        LARGE
    }
    cssClass "PizzaSize" write
    %% Topping：真写
    class Topping {
        name
        priceCents
    }
    cssClass "Topping" write
    %% PizzaOrder：真写
    class PizzaOrder {
        size
        toppings
        stuffedCrust
        couponCode
        addTopping(t)
    }
    cssClass "PizzaOrder" write
    %% PriceRule：真写
    class PriceRule {
        <<interface>>
        applyCents(order, subtotalSoFar)
    }
    cssClass "PriceRule" write
    %% SizeRule：真写
    class SizeRule {
        applyCents()
    }
    cssClass "SizeRule" write
    %% ToppingRule：真写
    class ToppingRule {
        applyCents()
    }
    cssClass "ToppingRule" write
    %% CouponRule：真写
    class CouponRule {
        applyCents(order, subtotal)
    }
    cssClass "CouponRule" write
    %% CrustRule：真写
    class CrustRule {
        applyCents()
    }
    cssClass "CrustRule" write
    %% PizzaPriceCalculator：真写
    class PizzaPriceCalculator {
        rules
        addRule(rule)
        totalCents(order)
    }
    cssClass "PizzaPriceCalculator" write
    %% DecoratorPizza：只讲不写
    class DecoratorPizza {
        <<interface>>
        priceCents()
    }
    cssClass "DecoratorPizza" talk
    %% TaxRule：只讲不写
    class TaxRule {
        applyCents(order, subtotal)
    }
    cssClass "TaxRule" talk
    PizzaPriceCalculator "1" *-- "1..*" PriceRule : 组合，规则列表即执行顺序
    PriceRule "1" <|.. "1" SizeRule : 实现，实现规则接口
    PriceRule "1" <|.. "1" ToppingRule : 实现，实现规则接口
    PriceRule "1" <|.. "1" CrustRule : 实现，实现规则接口
    PriceRule "1" ..> "1" PizzaOrder : 依赖，规则只读订单上下文
    PizzaOrder "1" --> "1" PizzaSize : 关联，订单尺寸
    PizzaPriceCalculator "1" ..> "1" PizzaOrder : 依赖，对订单算总价
    DecoratorPizza "1" ..> "1" PizzaOrder : 依赖，备选方案读订单（只讲）
    PriceRule "1" <|.. "1" CouponRule : 实现，实现规则接口
    PizzaOrder "1" *-- "0..*" Topping : 组合，订单的配料
    PriceRule "1" <|.. "1" TaxRule : 实现，实现规则接口（只讲）
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `PizzaSize` | enum | 真写 | 尺寸 | SMALL \| MEDIUM \| LARGE | 基础价的决定因素 |
| `Topping` | class | 真写 | 实体 | name \| priceCents | 配料自带价格 |
| `PizzaOrder` | class | 真写 | 上下文 | size \| toppings \| stuffedCrust \| couponCode \| addTopping(t) | 规则读取的全部输入 |
| `PriceRule` | interface | 真写 | RuleEngine 规则 | applyCents(order, subtotalSoFar) | 一条计价规则，返回贡献金额 |
| `SizeRule` | class | 真写 | 规则实现 | applyCents() | 尺寸基础价 |
| `ToppingRule` | class | 真写 | 规则实现 | applyCents() | 配料按份计价 |
| `CouponRule` | class | 真写 | Rule 实现 | applyCents(order, subtotal) | 百分比券，注册在最后 |
| `CrustRule` | class | 真写 | 规则实现 | applyCents() | 芝心饼边加价 |
| `PizzaPriceCalculator` | class | 真写 | 规则引擎 | rules \| addRule(rule) \| totalCents(order) | 顺序执行规则求和，券最后按小计打折 |
| `DecoratorPizza` | interface | 只讲不写 | 只讲：备选方案 | priceCents() | Decorator 口径：层层包裹加价，处理不了依赖小计的券 |
| `TaxRule` | class | 只讲不写 | 只讲：Rule 实现 | applyCents(order, subtotal) | 税费作为新规则加入 |

### UML 连接线关系清单

- PizzaPriceCalculator ◆—— PriceRule（1→1..*）：组合，规则列表即执行顺序
- SizeRule ——▷ PriceRule（1→1）：实现，实现规则接口
- ToppingRule ——▷ PriceRule（1→1）：实现，实现规则接口
- CrustRule ——▷ PriceRule（1→1）：实现，实现规则接口
- PriceRule - - -> PizzaOrder（1→1）：依赖，规则只读订单上下文
- PizzaOrder —— PizzaSize（1→1）：关联，订单尺寸
- PizzaPriceCalculator - - -> PizzaOrder（1→1）：依赖，对订单算总价
- DecoratorPizza - - -> PizzaOrder（1→1）：依赖，备选方案读订单（只讲）
- CouponRule ——▷ PriceRule（1→1）：实现，实现规则接口
- PizzaOrder ◆—— Topping（1→0..*）：组合，订单的配料
- TaxRule ——▷ PriceRule（1→1）：实现，实现规则接口（只讲）

## 核心 Java 代码（97 行）

源文件：[`src/Pizza.java`](../src/Pizza.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
// 口径：VO 主推 RuleEngine（规则列表），Decorator 只作为备选口头提
enum PizzaSize { SMALL, MEDIUM, LARGE }
// 配料是实体：每种配料有自己的价格，不是统一价的字符串
class Topping {
    final String name;
    final long priceCents;
    Topping(String name, long priceCents) {
        this.name = name;
        this.priceCents = priceCents;
    }
}
class PizzaOrder {
    final PizzaSize size;
    final List<Topping> toppings = new ArrayList<>();
    boolean stuffedCrust;
    String couponCode; // null = 无券
    PizzaOrder(PizzaSize size) {
        this.size = size;
    }
    // 加一份配料
    void addTopping(Topping topping) {
        toppings.add(topping);
    }
}
// 一条计价规则：拿到订单和当前小计，返回本规则贡献（可为负）
// 券规则依赖小计，所以签名必须带 subtotalSoFar，顺序因此重要
interface PriceRule {
    long applyCents(PizzaOrder order, long subtotalSoFar);
}
class SizeRule implements PriceRule {
    // 尺寸基础价
    public long applyCents(PizzaOrder order, long subtotalSoFar) {
        return switch (order.size) {
            case SMALL -> 800;
            case MEDIUM -> 1100;
            case LARGE -> 1400;
        };
    }
}
class ToppingRule implements PriceRule {
    // 每份配料按自己的价格累加
    public long applyCents(PizzaOrder order, long subtotalSoFar) {
        long sum = 0;
        for (Topping t : order.toppings) {
            sum += t.priceCents;
        }
        return sum;
    }
}
class CrustRule implements PriceRule {
    // 芝心饼边加 300 分
    public long applyCents(PizzaOrder order, long subtotalSoFar) {
        return order.stuffedCrust ? 300 : 0;
    }
}
// 百分比券也是一条规则，注册在最后，按当前小计打折
class CouponRule implements PriceRule {
    // SAVE10 = 九折，贡献为负的小计 10%
    public long applyCents(PizzaOrder order, long subtotalSoFar) {
        if (!"SAVE10".equals(order.couponCode)) {
            return 0;
        }
        return -subtotalSoFar * 10 / 100;
    }
}
class PizzaPriceCalculator {
    private final List<PriceRule> rules = new ArrayList<>();
    // 注册一条规则，顺序即执行顺序
    void addRule(PriceRule rule) {
        rules.add(rule);
    }
    // 依次跑完所有规则：每条规则看到的是跑到它为止的小计
    long totalCents(PizzaOrder order) {
        long subtotal = 0;
        for (PriceRule rule : rules) {
            subtotal += rule.applyCents(order, subtotal);
        }
        return subtotal;
    }
}
public class Pizza {
    // smoke: 大披萨 + 2 配料 + 芝心边 + 九折券
    public static void main(String[] args) {
        PizzaPriceCalculator calc = new PizzaPriceCalculator();
        calc.addRule(new SizeRule());
        calc.addRule(new ToppingRule());
        calc.addRule(new CrustRule());
        calc.addRule(new CouponRule());
        PizzaOrder order = new PizzaOrder(PizzaSize.LARGE);
        order.addTopping(new Topping("pepperoni", 150));
        order.addTopping(new Topping("mushroom", 150));
        order.stuffedCrust = true;
        order.couponCode = "SAVE10";
        System.out.println("total=" + calc.totalCents(order));
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- PriceRule 接口（带小计参数）+ 四条规则
- 计算器顺序跑规则，每条看到当前小计
- CouponRule 放最后按小计打折，不写死在计算器里

### 只讲不写（口头扩展，标准答案见下）

- 为什么不用 Decorator 做主方案（见 follow-up）
- 规则冲突与优先级（券互斥）
- 税费、小费、配送费作为新规则加入
- 规则配置化（从配置/DB 读规则列表）

## 只讲不写 · 面试标准答案

### 1. 为什么不用 Decorator 做主方案（见 follow-up）

**Talk track（30–60 秒，照着说）**：“Decorator works when each layer adds an independent amount, like toppings. It breaks down for rules that need global context: a percentage coupon needs the subtotal, a buy-one-get-one needs the item count, and tax needs the post-discount total. A rule list gives every rule the whole order and an explicit execution order, so those cases are natural. I would still mention Decorator as the alternative and explain exactly where it stops scaling.”

关键签名（被要求写，先落这几行）：

```java
interface PriceRule { long applyCents(PizzaOrder order); }
// 对比：interface DecoratorPizza { long priceCents(); } 每层只知自己
```

- **核心不变量 / 并发 / 一致性**：依赖小计的规则（券/税）必须在加价规则之后执行；规则只读订单不改订单；总价用 long 分计算。
- **扩展路径（被追问时先写哪几行）**：本版 applyCents 已带 subtotalSoFar 参数，CouponRule 注册最后即可；规则再复杂时可演进成两阶段引擎。
- **与核心代码的接点**：接点：PizzaPriceCalculator.totalCents 现为规则求和后处理 SAVE10；规则化后券变成两阶段的第二阶段规则。

### 2. 规则冲突与优先级（券互斥）

**Talk track（30–60 秒，照着说）**：“Rule governance is where pricing systems get messy. I would give each rule a priority and a group: within a mutually exclusive group, like coupons, only the best or first matching rule applies, while additive groups like toppings all apply. The engine sorts by priority, tracks which exclusive groups already fired, and skips the rest. That keeps conflict resolution in one place instead of scattered ifs inside every rule.”

关键签名（被要求写，先落这几行）：

```java
int priority();
String exclusiveGroup(); // null = 可叠加
```

- **核心不变量 / 并发 / 一致性**：互斥组内最多一条规则生效；执行顺序由 priority 决定而非注册偶然顺序；跳过规则要有日志可解释总价。
- **扩展路径（被追问时先写哪几行）**：先写：PriceRule 加 priority/group 两方法，totalCents 排序后用 Set<String> firedGroups 跳过已触发的互斥组。
- **与核心代码的接点**：接点：PizzaPriceCalculator.addRule 注册时收集元数据；totalCents 循环加互斥判断，现有三条规则 group=null 不受影响。

### 3. 税费、小费、配送费作为新规则加入

**Talk track（30–60 秒，照着说）**：“Tax, tip, and delivery fee are each just another rule, but order matters: delivery fee is usually added after discounts, tax is computed on the post-discount subtotal, and tip is often a percentage the customer picks. In a two-phase engine, additive rules run first, then percentage rules read the subtotal. Adding any of them is one new class plus registration, with zero changes to size, topping, or crust rules.”

关键签名（被要求写，先落这几行）：

```java
class TaxRule implements PriceRule { public long applyCents(PizzaOrder o) { /* 税率×小计 */ } }
class DeliveryFeeRule implements PriceRule { public long applyCents(PizzaOrder o) { return 299; } }
```

- **核心不变量 / 并发 / 一致性**：税基是折后小计不是原价；配送费不参与打折；百分比规则需要小计输入（两阶段引擎）。
- **扩展路径（被追问时先写哪几行）**：先写 DeliveryFeeRule 返回固定 299 并注册在券之后；TaxRule 等两阶段引擎就绪后读 subtotal 算税。
- **与核心代码的接点**：接点：calc.addRule(new DeliveryFeeRule()) 一行接入；PizzaOrder 加 tipPercent 字段供小费规则读取。

### 4. 规则配置化（从配置/DB 读规则列表）

**Talk track（30–60 秒，照着说）**：“Hard-coding rules means a deploy for every promotion. I would move rule parameters, like topping price or coupon percent, into configuration, and let the engine build the rule list from config at startup or on refresh. The rule classes stay as the vocabulary, config decides which are active and with what numbers. The guardrail is validation: a bad config must fail loudly at load time, never silently misprice orders.”

关键签名（被要求写，先落这几行）：

```java
List<PriceRule> loadRules(RuleConfig config);
void reloadRules(RuleConfig config);
```

- **核心不变量 / 并发 / 一致性**：配置加载失败保留旧规则继续服务；规则参数有范围校验（折扣不能超 100%）；切换规则集对进行中订单不生效（下单时固化总价）。
- **扩展路径（被追问时先写哪几行）**：先写 loadRules：读 config 的 toppingPrice/couponPercent 构造对应规则并 addRule；reload 时整体替换 rules 列表引用。
- **与核心代码的接点**：接点：PizzaPriceCalculator 构造时注入 RuleConfig 构建 rules；totalCents 不变。

## Dry run

LARGE 基础 1400 + 配料 pepperoni 150 + mushroom 150 + 芝心边 300，小计 2000；CouponRule 最后执行，贡献 -2000×10% = -200 → 1800 分。输出 total=1800。

## Follow-up 速答（文字 + 示例代码）

### Q：为什么主推 RuleEngine 而不是 Decorator？

A：Decorator 适合「每层独立加价」的场景，但百分比券要拿小计、买赠规则要看全局，装饰链里每一层只知道自己那层。规则列表能统一拿到整个订单上下文，还能控制顺序——这是完整版里定下的争议口径，面试时要主动讲这段取舍。

```java
// RuleEngine vs Decorator：百分比券要拿小计，规则列表天然能给
long totalCents(PizzaOrder order) {
    long subtotal = 0;
    for (PriceRule rule : rules) {
        subtotal += rule.applyCents(order, subtotal);
    }
    // 券是 CouponRule，注册在最后，拿 subtotal 打折
        calc.addRule(new CouponRule());
    }
    return subtotal;
}
```

### Q：新加一条「周二第二份半价」规则？

A：写一个新 PriceRule 实现读订单数量和星期，注册进列表即可，已有规则零改动。注意注册顺序要放在百分比券之前。

```java
// 新规则「周二第二份半价」：新 PriceRule 实现，注册即可
class TuesdayHalfPriceRule implements PriceRule {
    public long applyCents(PizzaOrder order, long subtotalSoFar) {
        boolean tuesday = LocalDate.now().getDayOfWeek() == DayOfWeek.TUESDAY;
        return tuesday && order.quantity >= 2 ? -order.unitPriceCents / 2 : 0;
    }
}
// 需给 PizzaOrder 加 quantity/unitPriceCents 字段；注册在百分比券之前
```

### Q：两张券能不能叠加？

A：业务决定。本版只认一张券（字段是单个 couponCode）；要叠加就改成券列表 + 互斥分组校验，属于规则治理，只讲不写。

```java
// 两张券叠加：couponCode 改券列表 + 互斥组校验
List<String> couponCodes = new ArrayList<>();
Set<String> usedGroups = new HashSet<>();
for (String code : couponCodes) {
    String group = couponGroupOf(code);
    if (!usedGroups.add(group)) {
        continue;
    }
    subtotal = applyCoupon(subtotal, code);
}
```

### Q：金额为什么用 long 分不用 double？

A：浮点算钱会出精度问题是常识坑；用最小货币单位的整数，展示层再格式化。

```java
// 金额用 long 分不用 double：整数运算无精度问题
long subtotal = 1400 + 2 * 150L + 300;
long discounted = subtotal * 90 / 100;
System.out.println("total cents=" + discounted);
// 展示层再格式化：String.format("%.2f", discounted / 100.0)
```

## 翻车点

- 硬编码 if-else 算价，加规则就改主流程
- 券逻辑写死在计算器里而不是一条规则（和 RuleEngine 口径自相矛盾）
- 配料只剩字符串统一价，贵配料没法表达
- 金额用 double
