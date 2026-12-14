# 11. ATM

- **时间预算**：设计+编码约 25 分钟（大题：校验链+出钞规划是核心，其余只讲）（核心代码 123 行）
- **Pattern / 关键词**：Chain of Responsibility / 贪心出钞
- **核心 Java 源码**：[`src/Atm.java`](../src/Atm.java)

> **这题的灵魂**：取款顺序不能乱：验卡 PIN → 校验链 → 先规划出钞 → 最后同时扣款扣钞；组不出整额就整笔失败

## 澄清问题

- 取款要校验什么：余额、限额、卡状态？
- 出钞面额有哪些？组不出整额怎么办？
- 要不要支持存款/查询/转账？
- 每日限额按什么周期算？

**默认假设（问不到就按这个走）**：只写取款；校验 = 余额 + 单笔限额；面额 100/50/20/10 元贪心；组不出整额整笔拒绝。

## 核心 API

- `Map withdraw(Card card, String pin, long amountCents)`
- `Map plan(long amountCents)（CashDispenser）`
- `void validate(Account account, long amountCents)（WithdrawalValidator）`
- `boolean canWithdraw(long amountCents)（Account）`

## 精简类设计

- Card — 银行卡实体：number / pin / accountId + verifyPin()
- Account — id / balanceCents + canWithdraw() / debit()
- CashDispenser — 面额库存 + plan/commit 两段式
- WithdrawalValidator — 校验链接口
- BalanceValidator / LimitValidator — 链上两环
- AtmService — 编排取款流程

## UML 类图

完整 UML 类图 · 带连接线（类 10 个：实线框真写 7 · 虚线框只讲 3）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% Card：真写
    class Card {
        number
        pin
        accountId
        verifyPin(pin)
    }
    cssClass "Card" write
    %% Account：真写
    class Account {
        id
        balanceCents
        canWithdraw(amount)
        debit(amount)
    }
    cssClass "Account" write
    %% CashDispenser：真写
    class CashDispenser {
        plan()
        commit()
        load()
    }
    cssClass "CashDispenser" write
    %% WithdrawalValidator：真写
    class WithdrawalValidator {
        <<interface>>
        validate(account, amount)
    }
    cssClass "WithdrawalValidator" write
    %% BalanceValidator：真写
    class BalanceValidator {
        validate()
    }
    cssClass "BalanceValidator" write
    %% LimitValidator：真写
    class LimitValidator {
        validate()
    }
    cssClass "LimitValidator" write
    %% AtmService：真写
    class AtmService {
        withdraw(card, pin, amount)
        loadCash(denom, count)
    }
    cssClass "AtmService" write
    %% DailyLimitValidator：只讲不写
    class DailyLimitValidator {
        validate()
    }
    cssClass "DailyLimitValidator" talk
    %% TransactionLog：只讲不写
    class TransactionLog {
        append()
        reconcile()
    }
    cssClass "TransactionLog" talk
    %% CardReader：只讲不写
    class CardReader {
        readCard()
        eject()
        retain()
    }
    cssClass "CardReader" talk
    AtmService "1" *-- "0..*" Account : 组合，账户表
    AtmService "1" *-- "1" CashDispenser : 组合，出钞器
    AtmService "1" *-- "1..*" WithdrawalValidator : 组合，校验链有序列表
    WithdrawalValidator "1" <|.. "1" BalanceValidator : 实现，实现校验接口
    WithdrawalValidator "1" <|.. "1" LimitValidator : 实现，实现校验接口
    WithdrawalValidator "1" <|.. "1" DailyLimitValidator : 实现，实现校验接口（只讲）
    AtmService "1" ..> "1" TransactionLog : 依赖，每笔取款先落流水（只讲）
    CardReader "1" ..> "1" AtmService : 依赖，读卡触发取款（只讲）
    WithdrawalValidator "1" ..> "1" Account : 依赖，校验账户与金额
    Card "1" --> "1" Account : 关联，卡绑定账户
    AtmService "1" ..> "1" Card : 依赖，取款入参验 PIN
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `Card` | class | 真写 | 实体 | number \| pin \| accountId \| verifyPin(pin) | PIN 属于卡 |
| `Account` | class | 真写 | 实体 | id \| balanceCents \| canWithdraw(amount) \| debit(amount) | 银行账户（简化在 ATM 侧） |
| `CashDispenser` | class | 真写 | 出钞器 | plan() \| commit() \| load() | 两段式出钞：先规划后扣库存 |
| `WithdrawalValidator` | interface | 真写 | Chain 环节 | validate(account, amount) | 一条取款校验 |
| `BalanceValidator` | class | 真写 | Chain 实现 | validate() | 余额充足校验 |
| `LimitValidator` | class | 真写 | Chain 实现 | validate() | 单笔限额校验 |
| `AtmService` | class | 真写 | 服务/编排 | withdraw(card, pin, amount) \| loadCash(denom, count) | 五步编排：验 PIN→校验链→规划→扣款扣钞 |
| `DailyLimitValidator` | class | 只讲不写 | 只讲：Chain 实现 | validate() | 当日累计限额，需读当日流水 |
| `TransactionLog` | class | 只讲不写 | 只讲：流水/对账 | append() \| reconcile() | PENDING→SUCCESS 流水，断电靠它冲正 |
| `CardReader` | class | 只讲不写 | 只讲：硬件抽象 | readCard() \| eject() \| retain() | 读卡与吞卡，硬件层只讲不写 |

### UML 连接线关系清单

- AtmService ◆—— Account（1→0..*）：组合，账户表
- AtmService ◆—— CashDispenser（1→1）：组合，出钞器
- AtmService ◆—— WithdrawalValidator（1→1..*）：组合，校验链有序列表
- BalanceValidator ——▷ WithdrawalValidator（1→1）：实现，实现校验接口
- LimitValidator ——▷ WithdrawalValidator（1→1）：实现，实现校验接口
- DailyLimitValidator ——▷ WithdrawalValidator（1→1）：实现，实现校验接口（只讲）
- AtmService - - -> TransactionLog（1→1）：依赖，每笔取款先落流水（只讲）
- CardReader - - -> AtmService（1→1）：依赖，读卡触发取款（只讲）
- WithdrawalValidator - - -> Account（1→1）：依赖，校验账户与金额
- Card —— Account（1→1）：关联，卡绑定账户
- AtmService - - -> Card（1→1）：依赖，取款入参验 PIN

## 核心 Java 代码（123 行）

源文件：[`src/Atm.java`](../src/Atm.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
// 银行卡是核心实体：PIN 属于卡，不属于账户
class Card {
    final String number;
    final String pin;
    final String accountId;
    Card(String number, String pin, String accountId) {
        this.number = number;
        this.pin = pin;
        this.accountId = accountId;
    }
    // 校验 PIN
    boolean verifyPin(String inputPin) {
        return pin.equals(inputPin);
    }
}
class Account {
    final String id;
    long balanceCents;
    Account(String id, long balanceCents) {
        this.id = id;
        this.balanceCents = balanceCents;
    }
    // 余额是否够取这笔
    boolean canWithdraw(long amountCents) {
        return amountCents > 0 && balanceCents >= amountCents;
    }
    // 扣款（调用前必须先 canWithdraw）
    void debit(long amountCents) {
        balanceCents -= amountCents;
    }
}
// 出钞器：按面额贪心组钞，组不出整额就失败（不部分出钞）
class CashDispenser {
    private final TreeMap<Integer, Integer> cassettes = new TreeMap<>(Comparator.reverseOrder());
    // 装入某面额的钞票（面额单位：分）
    void load(int denomination, int count) {
        cassettes.merge(denomination, count, Integer::sum);
    }
    // 规划出钞组合，不修改库存；无解返回 null
    Map<Integer, Integer> plan(long amountCents) {
        Map<Integer, Integer> result = new LinkedHashMap<>();
        long remaining = amountCents;
        for (Map.Entry<Integer, Integer> e : cassettes.entrySet()) {
            int use = (int) Math.min(e.getValue(), remaining / e.getKey());
            if (use > 0) {
                result.put(e.getKey(), use);
                remaining -= (long) use * e.getKey();
            }
        }
        return remaining == 0 ? result : null;
    }
    // 按规划真正扣减库存
    void commit(Map<Integer, Integer> plan) {
        for (Map.Entry<Integer, Integer> e : plan.entrySet()) {
            cassettes.merge(e.getKey(), -e.getValue(), Integer::sum);
        }
    }
}
// 校验链的一环：通过就放行，失败抛异常
interface WithdrawalValidator {
    void validate(Account account, long amountCents);
}
class BalanceValidator implements WithdrawalValidator {
    // 余额必须够
    public void validate(Account account, long amountCents) {
        if (!account.canWithdraw(amountCents)) {
            throw new IllegalStateException("insufficient funds");
        }
    }
}
class LimitValidator implements WithdrawalValidator {
    static final long DAILY_LIMIT = 50000; // 每日上限 500 元
    // 单笔不得超过每日限额（简化：不记当日累计）
    public void validate(Account account, long amountCents) {
        if (amountCents > DAILY_LIMIT) {
            throw new IllegalStateException("over daily limit");
        }
    }
}
class AtmService {
    private final Map<String, Account> accounts = new HashMap<>();
    private final CashDispenser dispenser = new CashDispenser();
    private final List<WithdrawalValidator> chain = List.of(new BalanceValidator(), new LimitValidator());
    void addAccount(Account a) {
        accounts.put(a.id, a);
    }
    // 给出钞器装钞
    void loadCash(int denomination, int count) {
        dispenser.load(denomination, count);
    }
    // 取款：验卡 PIN -> 跑校验链 -> 规划出钞 -> 扣款扣钞
    Map<Integer, Integer> withdraw(Card card, String pin, long amountCents) {
        Account a = accounts.get(card.accountId);
        if (a == null || !card.verifyPin(pin)) {
            throw new IllegalArgumentException("bad card or pin");
        }
        for (WithdrawalValidator v : chain) {
            v.validate(a, amountCents);
        }
        Map<Integer, Integer> plan = dispenser.plan(amountCents);
        if (plan == null) {
            throw new IllegalStateException("cannot dispense amount");
        }
        a.debit(amountCents);
        dispenser.commit(plan);
        return plan;
    }
}
public class Atm {
    // smoke: 取 180 元 = 100x1 + 50x1 + 20x1 + 10x1
    public static void main(String[] args) {
        AtmService atm = new AtmService();
        atm.addAccount(new Account("acc-1", 100000));
        atm.loadCash(10000, 2);
        atm.loadCash(5000, 2);
        atm.loadCash(2000, 2);
        atm.loadCash(1000, 2);
        Card card = new Card("6222-0001", "1234", "acc-1");
        Map<Integer, Integer> notes = atm.withdraw(card, "1234", 18000);
        System.out.println(notes);
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- Card.verifyPin + Account.canWithdraw
- CashDispenser.plan 贪心规划（不改库存）
- 两条 Validator + 链的遍历
- withdraw 的五步编排顺序

### 只讲不写（口头扩展，标准答案见下）

- 每日累计限额（要记当日已取总额）
- 贪心失败但存在组合时用 DP 找零（面额非标准时）
- 存款、查询、转账与跨行手续费
- 吞卡、断电时扣款未出钞的对账与冲正

## 只讲不写 · 面试标准答案

### 1. 每日累计限额（要记当日已取总额）

**Talk track（30–60 秒，照着说）**：“A per-transaction limit is not a daily limit. To enforce the daily cap I need today's withdrawn total per account, which means reading the transaction log or maintaining a daily counter keyed by account and date. The validator then checks amount plus today's total against the cap. The counter must update in the same atomic step as the withdrawal, otherwise parallel withdrawals at two ATMs can each pass the check and jointly exceed the limit.”

关键签名（被要求写，先落这几行）：

```java
class DailyLimitValidator implements WithdrawalValidator {
    public void validate(Account a, long amountCents) { /* 当日累计+本次<=上限 */ }
}
```

- **核心不变量 / 并发 / 一致性**：当日累计与扣款原子更新；跨天自动重置（按日期 key）；校验链顺序：先余额后限额或反之要明确且一致。
- **扩展路径（被追问时先写哪几行）**：先写 Map<String, Long> withdrawnToday（key=accountId+日期），validate 查累计，withdraw 成功后 merge 累加。
- **与核心代码的接点**：接点：DailyLimitValidator 加入 AtmService.chain；withdraw 扣款后同步更新当日累计。

### 2. 贪心失败但存在组合时用 DP 找零（面额非标准时）

**Talk track（30–60 秒，照着说）**：“Greedy works when denominations are canonical and inventory is plentiful. With limited cassettes it can fail even when a combination exists: taking one big note can strand the remainder. The fix is a bounded knapsack DP over denominations and amount, tracking which notes form each reachable amount, then reconstructing the plan. Amounts here are small multiples of the smallest note, so the DP table is tiny and this is very writable if asked.”

关键签名（被要求写，先落这几行）：

```java
Map<Integer,Integer> planDp(long amountCents);
// dp[amount] = 用到的面额组合，逐面额有界背包
```

- **核心不变量 / 并发 / 一致性**：plan 阶段只读库存不扣减（两段式不变）；DP 必须尊重每档库存上限；无解返回 null 且零副作用。
- **扩展路径（被追问时先写哪几行）**：先写 dp 数组：dp[0]=空组合，逐面额逐张数扩展可达金额并记前驱，最后回溯组 plan。
- **与核心代码的接点**：接点：替换 CashDispenser.plan 的贪心实现，commit 与 AtmService 编排不变。

### 3. 存款、查询、转账与跨行手续费

**Talk track（30–60 秒，照着说）**：“Deposit, balance inquiry, and transfer reuse the same skeleton: authenticate, validate, then mutate. Deposit adds a cash-accepting path with note validation and a pending state until counted. Transfer is two account mutations that must be atomic, debit and credit together, with a fee rule if it is interbank. I would keep each operation as its own service method sharing the PIN check, rather than growing withdraw into a switch.”

关键签名（被要求写，先落这几行）：

```java
long balance(String accountId, String pin);
void deposit(String accountId, String pin, long amountCents);
void transfer(String fromId, String pin, String toId, long amountCents);
```

- **核心不变量 / 并发 / 一致性**：转账借贷原子（同事务）；存款先验钞后入账；手续费规则明确且在确认前展示；所有操作先验 PIN。
- **扩展路径（被追问时先写哪几行）**：先写 balance/deposit 复用验 PIN 段；transfer 在 synchronized/事务内先查余额再一扣一加，手续费单独记账。
- **与核心代码的接点**：接点：AtmService 新增三个方法与 withdraw 并列；Account.balanceCents 为唯一余额事实源。

### 4. 吞卡、断电时扣款未出钞的对账与冲正

**Talk track（30–60 秒，照着说）**：“The dangerous failure is debit without dispense: power dies after the account is charged but before notes come out. The defense is a transaction log: write a pending record before mutating anything, mark it success after dispensing, and let reconciliation reverse any record stuck in pending. Card retention is similar: after repeated wrong PINs the machine keeps the card and logs it, because returning it would enable guessing attacks.”

关键签名（被要求写，先落这几行）：

```java
String beginTx(String accountId, long amountCents); // 落 PENDING 流水
void completeTx(String txId);
int reconcile(); // 冲正超时 PENDING
```

- **核心不变量 / 并发 / 一致性**：先落流水再动钱；PENDING 超时必冲正；吞卡必留日志且卡不可再用；对账结果可审计。
- **扩展路径（被追问时先写哪几行）**：先写 TransactionLog.append 返回 txId，withdraw 开头 beginTx、出钞成功 completeTx；reconcile 扫 PENDING 超时单退回余额。
- **与核心代码的接点**：接点：AtmService.withdraw 五步编排前后插入流水两步；CardReader.retain 在 PIN 错误超限时调用。

## Dry run

账户余额 1000 元，钞箱 100×2/50×2/20×2/10×2。withdraw(Card 6222-0001, PIN, 180 元) → verifyPin 通过 → 校验链通过 → plan = {100:1, 50:1, 20:1, 10:1} → debit 扣款 + commit 扣钞，返回该组合。输出 {10000=1, 5000=1, 2000=1, 1000=1}（分）。

## Follow-up 速答（文字 + 示例代码）

### Q：为什么出钞要 plan/commit 两段式？

A：先规划确认能组出整额，再统一扣库存。如果边规划边扣，中途发现组不出，库存已经被改乱了。两段式让失败零副作用，这是本题的原子性落点。

```java
// plan/commit 两段式：先规划确认能组整额，再统一扣库存
Map<Integer, Integer> plan = dispenser.plan(amountCents);
if (plan == null) {
    throw new IllegalStateException("cannot dispense amount");
}
a.debit(amountCents);
dispenser.commit(plan);
// plan 失败零副作用：余额和库存都没动
```

### Q：贪心出钞一定有解吗？

A：标准面额（每档是下档整数倍）下贪心最优且张数最少；遇到非标准面额或库存受限，贪心可能无解但 DP 有解——面试时说清适用条件比硬套 DP 更重要。

```java
// 贪心适用条件：标准面额才最优；库存受限时贪心可能无解
// 例：库存 {50x1, 20x3} 取 60，贪心先拿 50 后剩 10 组不出
// DP 有界背包能找到 20x3；面试说清适用条件比硬套 DP 重要
Map<Integer, Integer> plan = dispenser.planDp(6000);
// planDp 逐面额扩展可达金额并记前驱，最后回溯组合
```

### Q：校验为什么做成链？

A：校验项会不断增加（限额、黑名单、卡状态），链让每条校验独立成类、顺序可调、增删不改主流程。AtmService 只负责按序编排。

```java
// 校验链：每条校验独立成类，顺序可调、增删不改主流程
private final List<WithdrawalValidator> chain = List.of(
    new BalanceValidator(),
    new LimitValidator(),
    new DailyLimitValidator());
for (WithdrawalValidator v : chain) {
    v.validate(a, amountCents);
}
```

### Q：扣了款但机器断电没出钞？

A：靠交易流水号 + 对账冲正：每笔取款先落一条 PENDING 流水，出钞成功才置 SUCCESS，异常由日终对账冲正。这属于只讲不写，但必须答得出。

```java
// 扣款未出钞：流水 PENDING -> SUCCESS，异常靠对账冲正
String txId = log.beginTx(accountId, amountCents);
a.debit(amountCents);
dispenser.commit(plan);
log.completeTx(txId);
// 断电后 reconcile() 扫超时 PENDING，退回余额并标记 REVERSED
```

## 翻车点

- 边规划边扣钞，失败时库存已乱
- 先扣款后规划出钞，组不出时钱已扣
- 没有 Card 类，PIN 存在 Account 上（PIN 属于卡不属于账户）
- 校验全挤在 withdraw 一个方法里
