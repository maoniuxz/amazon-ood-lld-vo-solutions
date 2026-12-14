# 15. Blackjack

- **时间预算**：设计+编码约 22 分钟（核心代码 115 行）
- **Pattern / 关键词**：规则建模
- **核心 Java 源码**：[`src/Blackjack.java`](../src/Blackjack.java)

> **这题的灵魂**：A 的 11/1 双值处理是全题核心：Hand.value 先按 11 算，爆牌逐个降级；determineWinner 单独定胜负

## 澄清问题

- 几副牌？要不要洗牌和切牌？
- 庄家软 17（A+6）停还是补？
- 要不要下注、双倍、分牌？
- 几个玩家对一个庄家？

**默认假设（问不到就按这个走）**：牌序可注入（测试用固定牌序）；庄家硬软 17 一律停；下注/分牌只讲不写；单玩家。

## 核心 API

- `int value()（Hand）`
- `boolean isBust() / isBlackjack()（Hand）`
- `Card deal()（Deck）`
- `String playRound(Deck deck, int playerStandAt)`

## 精简类设计

- Suit / Card — rank 1-13，isAce() + baseValue 人头算 10、A 算 11
- Hand — cards + value() 的 A 降级逻辑
- Deck — 注入牌序 + isEmpty()，发完明确报错
- BlackjackGame — 一局流程编排 + determineWinner()

## UML 类图

完整 UML 类图 · 带连接线（类 7 个：实线框真写 5 · 虚线框只讲 2）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% Suit：真写
    class Suit {
        <<enumeration>>
        SPADES
        HEARTS
        DIAMONDS
        CLUBS
    }
    cssClass "Suit" write
    %% Card：真写
    class Card {
        suit
        rank
        isAce()
        baseValue()
    }
    cssClass "Card" write
    %% Hand：真写
    class Hand {
        cards
        value()
        isBust()
        isBlackjack()
    }
    cssClass "Hand" write
    %% Deck：真写
    class Deck {
        cards
        deal()
        isEmpty()
    }
    cssClass "Deck" write
    %% BlackjackGame：真写
    class BlackjackGame {
        playRound(deck, standAt)
        determineWinner(player, dealer)
    }
    cssClass "BlackjackGame" write
    %% Player：只讲不写
    class Player {
        id
        chips
        bet
    }
    cssClass "Player" talk
    %% BettingRound：只讲不写
    class BettingRound {
        placeBet()
        settle()
    }
    cssClass "BettingRound" talk
    Deck "1" *-- "52" Card : 组合，一副牌 52 张
    Hand "1" o-- "2..*" Card : 聚合，一手牌引用多张牌
    BlackjackGame "1" ..> "1" Deck : 依赖，从注入的牌序发牌
    BlackjackGame "1" *-- "2" Hand : 组合，玩家手 + 庄家手（局内）
    BettingRound "1" ..> "1" Player : 依赖，结算时改筹码（只讲）
    Card "1" --> "1" Suit : 关联，牌的花色
    Player "1" o-- "1..*" Hand : 聚合，玩家手牌（只讲）
    BettingRound "1" ..> "1" BlackjackGame : 依赖，下注结算编排（只讲）
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `Suit` | enum | 真写 | 花色 | SPADES \| HEARTS \| DIAMONDS \| CLUBS | 仅标识用 |
| `Card` | class | 真写 | 实体 | suit \| rank \| isAce() \| baseValue() | 一张牌，A 的 baseValue 先算 11 |
| `Hand` | class | 真写 | 规则核心 | cards \| value() \| isBust() \| isBlackjack() | 点数计算：A 先 11 爆牌逐个降级 |
| `Deck` | class | 真写 | 牌源 | cards \| deal() \| isEmpty() | 注入固定牌序（可测性），标准组牌洗牌只讲 |
| `BlackjackGame` | class | 真写 | 服务/编排 | playRound(deck, standAt) \| determineWinner(player, dealer) | 玩家停手线→庄家补 17→比大小 |
| `Player` | class | 只讲不写 | 只讲：玩家实体 | id \| chips \| bet | 下注与筹码在玩家侧，本版未建模 |
| `BettingRound` | class | 只讲不写 | 只讲：下注环节 | placeBet() \| settle() | 下注、双倍、分牌的扩展点 |

### UML 连接线关系清单

- Deck ◆—— Card（1→52）：组合，一副牌 52 张
- Hand ◇—— Card（1→2..*）：聚合，一手牌引用多张牌
- BlackjackGame - - -> Deck（1→1）：依赖，从注入的牌序发牌
- BlackjackGame ◆—— Hand（1→2）：组合，玩家手 + 庄家手（局内）
- BettingRound - - -> Player（1→1）：依赖，结算时改筹码（只讲）
- Card —— Suit（1→1）：关联，牌的花色
- Player ◇—— Hand（1→1..*）：聚合，玩家手牌（只讲）
- BettingRound - - -> BlackjackGame（1→1）：依赖，下注结算编排（只讲）

## 核心 Java 代码（115 行）

源文件：[`src/Blackjack.java`](../src/Blackjack.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
enum Suit { SPADES, HEARTS, DIAMONDS, CLUBS }
class Card {
    final Suit suit;
    final int rank; // 1=A, 11=J, 12=Q, 13=K
    Card(Suit suit, int rank) {
        this.suit = suit;
        this.rank = rank;
    }
    // 是否是 A
    boolean isAce() {
        return rank == 1;
    }
    // 基础点数：人头牌算 10，A 先算 11 由 Hand 降级
    int baseValue() {
        return isAce() ? 11 : Math.min(rank, 10);
    }
}
class Hand {
    final List<Card> cards = new ArrayList<>();
    // 发一张牌
    void add(Card c) {
        cards.add(c);
    }
    // 点数：有 A 且爆牌时把 A 从 11 降为 1，直到不爆或没有 A
    int value() {
        int sum = 0;
        int aces = 0;
        for (Card c : cards) {
            sum += c.baseValue();
            if (c.isAce()) {
                aces++;
            }
        }
        while (sum > 21 && aces > 0) {
            sum -= 10;
            aces--;
        }
        return sum;
    }
    // 是否爆牌
    boolean isBust() {
        return value() > 21;
    }
    // 是否天牌 Blackjack
    boolean isBlackjack() {
        return cards.size() == 2 && value() == 21;
    }
}
class Deck {
    private final Deque<Card> cards = new ArrayDeque<>();
    // 注入固定牌序（标准 52 张的组牌+洗牌只讲不写，见 follow-up）
    Deck(List<Card> fixed) {
        cards.addAll(fixed);
    }
    // 是否发完
    boolean isEmpty() {
        return cards.isEmpty();
    }
    // 发一张牌，牌发完明确报错而不是返回 null 让上层 NPE
    Card deal() {
        if (isEmpty()) {
            throw new IllegalStateException("deck empty");
        }
        return cards.pollFirst();
    }
}
class BlackjackGame {
    // 打一局：玩家先打到 standAt 点停手，庄家补到 17，返回结果文字
    String playRound(Deck deck, int playerStandAt) {
        Hand player = new Hand();
        Hand dealer = new Hand();
        player.add(deck.deal());
        dealer.add(deck.deal());
        player.add(deck.deal());
        dealer.add(deck.deal());
        if (player.isBlackjack()) {
            return "player blackjack";
        }
        while (player.value() < playerStandAt && !player.isBust()) {
            player.add(deck.deal());
        }
        if (player.isBust()) {
            return "player bust " + player.value();
        }
        while (dealer.value() < 17) {
            dealer.add(deck.deal());
        }
        return determineWinner(player, dealer);
    }
    // 比大小定胜负（庄家已补完牌）
    private String determineWinner(Hand player, Hand dealer) {
        if (dealer.isBust()) {
            return "dealer bust, player wins " + player.value();
        }
        if (player.value() > dealer.value()) {
            return "player wins " + player.value() + " vs " + dealer.value();
        }
        if (player.value() < dealer.value()) {
            return "dealer wins " + dealer.value() + " vs " + player.value();
        }
        return "push " + player.value();
    }
}
public class Blackjack {
    // smoke: 玩家 10+8=18 停手，庄家 10+6=16 补到 21，庄家赢
    public static void main(String[] args) {
        List<Card> fixed = List.of(
            new Card(Suit.SPADES, 10), new Card(Suit.HEARTS, 10),
            new Card(Suit.DIAMONDS, 8), new Card(Suit.CLUBS, 6),
            new Card(Suit.SPADES, 5));
        BlackjackGame game = new BlackjackGame();
        System.out.println(game.playRound(new Deck(fixed), 18));
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- Hand.value 的 A 降级循环
- Deck 注入固定牌序（标准组牌+洗牌只讲不写）
- playRound：玩家停手线 → 庄家补 17 → determineWinner 比大小

### 只讲不写（口头扩展，标准答案见下）

- 软 17 规则开关（庄家 A+6 是否补牌）
- 下注、保险、双倍（Double）、分牌（Split）的状态扩展
- 多副牌靴 + 洗牌阈值 + 算牌检测只提一句
- 多玩家座位轮转

## 只讲不写 · 面试标准答案

### 1. 软 17 规则开关（庄家 A+6 是否补牌）

**Talk track（30–60 秒，照着说）**：“Soft seventeen, ace plus six, is a house rule that varies by casino: some dealers stand, some hit. To support both, Hand needs to expose whether its value is soft, meaning an ace is currently counted as eleven. The dealer's loop then becomes hit while value is below seventeen, or value equals seventeen and soft and the rule says hit. It is a one-line policy change once isSoft exists, which is why I would add that query to Hand.”

关键签名（被要求写，先落这几行）：

```java
boolean isSoft();
// 庄家补牌条件：value()<17 || (hitSoft17 && value()==17 && isSoft())
```

- **核心不变量 / 并发 / 一致性**：软点数判定与 value() 同源（A 按 11 且不爆）；规则开关只影响庄家补牌条件；玩家停手线不受影响。
- **扩展路径（被追问时先写哪几行）**：先写 Hand.isSoft：含 A 且按 11 算不爆返回 true；playRound 庄家循环条件加 hitSoft17 开关。
- **与核心代码的接点**：接点：BlackjackGame.playRound 的庄家补牌 while 条件；Hand 新增 isSoft 查询。

### 2. 下注、保险、双倍（Double）、分牌（Split）的状态扩展

**Talk track（30–60 秒，照着说）**：“Betting features turn the round into a small state machine per player: place bet, optionally insurance when the dealer shows an ace, then hit, stand, double down for exactly one more card, or split a pair into two hands. Each action is legal only in certain states, which is the same lesson as the vending machine. Settlement then compares each hand against the dealer and pays out by the bet attached to that hand.”

关键签名（被要求写，先落这几行）：

```java
void placeBet(String playerId, long amountCents);
void doubleDown(String playerId);
void split(String playerId);
```

- **核心不变量 / 并发 / 一致性**：每个动作有合法状态窗口（Double/Split 只在首两张）；分牌后两手独立结算；下注金额随手走不能串账。
- **扩展路径（被追问时先写哪几行）**：先写 Player（id/chips/bet）与 BettingRound.placeBet/settle 骨架；split 把 Hand 列表化，每手独立停手线。
- **与核心代码的接点**：接点：BlackjackGame.playRound 前接 placeBet、后接 settle；Hand 本身不改，Game 编排改循环。

### 3. 多副牌靴 + 洗牌阈值 + 算牌检测只提一句

**Talk track（30–60 秒，照着说）**：“Casinos deal from a shoe of several decks and reshuffle after a penetration threshold, so the remaining composition is not fully predictable. Modeling that is easy: Deck holds multiple decks and exposes cards remaining, and the game reshuffles below a threshold. Card counting detection is a surveillance concern, not game logic; I would name it and move on rather than design it in a coding round.”

关键签名（被要求写，先落这几行）：

```java
class Shoe extends Deck { int cardsRemaining(); boolean needsShuffle(); }
```

- **核心不变量 / 并发 / 一致性**：牌靴剩余低于阈值才洗牌且只在局间洗；发牌顺序随机性与可测注入并存（测试注入固定序）；算牌检测不进游戏逻辑。
- **扩展路径（被追问时先写哪几行）**：先写 Shoe 构造时装入 N 副牌并洗牌，needsShuffle 返回 remaining < threshold；playRound 开头检查并重洗。
- **与核心代码的接点**：接点：Deck 注入点不变，生产传 Shoe、测试传固定牌序 Deck；BlackjackGame 不感知区别。

### 4. 多玩家座位轮转

**Talk track（30–60 秒，照着说）**：“Multiple players add seat order: cards are dealt in rotation, each player acts in turn until they stand or bust, then the dealer plays once against all remaining hands. The state to track is whose turn it is and each hand's status. The clean model is a list of player hands plus a current-seat index, with the round advancing seat by seat; Hand and Deck stay exactly as they are.”

关键签名（被要求写，先落这几行）：

```java
class Seat { Player player; Hand hand; boolean done; }
void playRound(Deck deck, List<Seat> seats);
```

- **核心不变量 / 并发 / 一致性**：行动顺序严格按座位轮转；爆牌/停手后跳过该座；庄家最后统一结算所有未爆手牌。
- **扩展路径（被追问时先写哪几行）**：先写 Seat 列表与轮转循环：for seat in seats 玩家补牌到停手线，再庄家补 17，最后逐座比大小。
- **与核心代码的接点**：接点：BlackjackGame.playRound 签名从单玩家停手线改为 List<Seat>；Hand/Deck 复用不变。

## Dry run

固定牌序：玩家 10、8 = 18 停手；庄家 10、6 = 16 必须补牌，补到 5 = 21；determineWinner 判 dealer wins 21 vs 18——正好演示庄家补牌规则。

## Follow-up 速答（文字 + 示例代码）

### Q：A 的点数为什么用「先 11 后降级」？

A：每张 A 独立可选 1 或 11，组合枚举没必要：全按 11 算，若爆牌就逐张降 10，直到不爆或 A 用完，得到的就是最优合法点数（或最小爆值）。

```java
// A 先算 11、爆牌逐个降级：得到最优合法点数
int value() {
    int sum = cards.stream().mapToInt(Card::baseValue).sum();
    int aces = (int) cards.stream().filter(Card::isAce).count();
    while (sum > 21 && aces > 0) {
        sum -= 10;
        aces--;
    }
    return sum;
}
```

### Q：软 17 怎么处理？

A：Hand.value 已能算出软 17（A+6=17 且含可用 A）。庄家规则若要求软 17 补牌，需要 Hand 额外暴露 isSoft()，playRound 的补牌条件改成 value<17 或 (value==17 且 isSoft)。

```java
// 软 17：Hand 暴露 isSoft，庄家补牌条件加规则开关
boolean isSoft() {
    int sum = 0;
    int aces = 0;
    for (Card c : cards) {
        sum += c.baseValue();
        if (c.isAce()) {
            aces++;
        }
    }
    return aces > 0 && sum <= 21;
}
// 补牌条件：dealer.value() < 17 || (hitSoft17 && dealer.value() == 17 && dealer.isSoft())
```

### Q：怎么测这种带随机性的游戏？

A：Deck 支持注入固定牌序，测试就能确定性复现每一局——和 Rate Limiter 注入 Clock 是同一种可测试性套路，面试时点出来。

```java
// 注入固定牌序测随机游戏：确定性复现每一局
Deck deck = new Deck(List.of(
    new Card(Suit.SPADES, 1),
    new Card(Suit.HEARTS, 13),
    new Card(Suit.CLUBS, 10),
    new Card(Suit.DIAMONDS, 7)));
String result = new BlackjackGame().playRound(deck, 17);
// 同 Rate Limiter 注入 Clock：把随机/时间变成可控输入
```

### Q：分牌 Split 怎么扩展？

A：玩家一手变两手：Hand 列表化，每手独立停手线，最后逐手与庄家比。Game 的编排改成循环，Hand 本身不用动。

```java
// Split 分牌：玩家一手变两手，逐手与庄家比
List<Card> pair = player.cards; // 两张同点数牌
List<Hand> playerHands = new ArrayList<>();
Hand first = new Hand();
Hand second = new Hand();
first.add(pair.get(0));
second.add(pair.get(1));
playerHands.add(first);
playerHands.add(second);
// Game 编排改循环逐手停手结算，Hand 本身不用动
```

## 翻车点

- A 只按 1 或只按 11 算，点数出错
- 用随机洗牌写测试，dry run 没法复现
- 把下注/分牌全写进去，核心点数逻辑潦草
