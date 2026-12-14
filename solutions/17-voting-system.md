# 17. Voting System

- **时间预算**：设计+编码约 18 分钟（核心代码 89 行）
- **Pattern / 关键词**：集合不变量
- **核心 Java 源码**：[`src/Voting.java`](../src/Voting.java)

> **这题的灵魂**：一人一票是核心不变量：Voter 是实体，hasVoted/isOpen 守住校验，计票与防重同一临界区

## 澄清问题

- 一人一票还是可多选/排序投票？
- 选民要不要注册和身份校验？
- 结果实时可见还是关闭后公布？
- 并列怎么处理？

**默认假设（问不到就按这个走）**：一人一票单选；选民用 id 字符串示意；实时可查；并列取先达者（口头说明）。

## 核心 API

- `void castVote(Voter voter, String candidateId)`
- `int votesOf(String candidateId)`
- `Candidate winner()`
- `void close()`
- `boolean hasVoted(Voter voter)（Election）`

## 精简类设计

- ElectionStatus — OPEN / CLOSED
- Candidate — id / name
- Voter — 选民实体：id / name
- Election — 候选人表 + tally 计票 + votedVoterIds 防重集 + hasVoted() / isOpen()

## UML 类图

完整 UML 类图 · 带连接线（类 6 个：实线框真写 4 · 虚线框只讲 2）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% ElectionStatus：真写
    class ElectionStatus {
        <<enumeration>>
        OPEN
        CLOSED
    }
    cssClass "ElectionStatus" write
    %% Candidate：真写
    class Candidate {
        id
        name
    }
    cssClass "Candidate" write
    %% Voter：真写
    class Voter {
        id
        name
    }
    cssClass "Voter" write
    %% Election：真写
    class Election {
        candidates
        tally
        votedVoterIds
        castVote(voter, candidateId)
        hasVoted(voter)
        winner()
    }
    cssClass "Election" write
    %% VoterRegistry：只讲不写
    class VoterRegistry {
        isEligible(voterId)
    }
    cssClass "VoterRegistry" talk
    %% Ballot：只讲不写
    class Ballot {
        voterToken
        candidateId
    }
    cssClass "Ballot" talk
    Election "1" *-- "1..*" Candidate : 组合，候选人表
    Election "1" --> "1" ElectionStatus : 关联，选举当前状态
    Election "1" ..> "1" VoterRegistry : 依赖，投票前查资格（只讲）
    Election "1" *-- "0..*" Ballot : 组合，选票（只讲）
    Ballot "1" --> "1" Candidate : 关联，选票指向候选人（只讲）
    VoterRegistry "1" ..> "1" Election : 依赖，资格校验供选举调用（只讲）
    Election "1" ..> "0..*" Voter : 依赖，投票入参，hasVoted 防重
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `ElectionStatus` | enum | 真写 | 选举状态 | OPEN \| CLOSED | 守住投票窗口 |
| `Candidate` | class | 真写 | 实体 | id \| name | 候选人 |
| `Voter` | class | 真写 | 实体 | id \| name | 一人一票挂在选民身份上 |
| `Election` | class | 真写 | 服务/不变量 | candidates \| tally \| votedVoterIds \| castVote(voter, candidateId) \| hasVoted(voter) \| winner() | 一人一票：防重集与计票同临界区 |
| `VoterRegistry` | class | 只讲不写 | 只讲：选民名册 | isEligible(voterId) | 资格校验与名册管理 |
| `Ballot` | class | 只讲不写 | 只讲：选票记录 | voterToken \| candidateId | 匿名化后凭证与内容分开存 |

### UML 连接线关系清单

- Election ◆—— Candidate（1→1..*）：组合，候选人表
- Election —— ElectionStatus（1→1）：关联，选举当前状态
- Election - - -> VoterRegistry（1→1）：依赖，投票前查资格（只讲）
- Election ◆—— Ballot（1→0..*）：组合，选票（只讲）
- Ballot —— Candidate（1→1）：关联，选票指向候选人（只讲）
- VoterRegistry - - -> Election（1→1）：依赖，资格校验供选举调用（只讲）
- Election - - -> Voter（1→0..*）：依赖，投票入参，hasVoted 防重

## 核心 Java 代码（89 行）

源文件：[`src/Voting.java`](../src/Voting.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
enum ElectionStatus { OPEN, CLOSED }
class Candidate {
    final String id;
    final String name;
    Candidate(String id, String name) {
        this.id = id;
        this.name = name;
    }
}
// 选民是实体：一人一票的不变量挂在 Voter 身份上
class Voter {
    final String id;
    final String name;
    Voter(String id, String name) {
        this.id = id;
        this.name = name;
    }
}
class Election {
    private final Map<String, Candidate> candidates = new HashMap<>();
    private final Map<String, Integer> tally = new HashMap<>();
    private final Set<String> votedVoterIds = new HashSet<>();
    ElectionStatus status = ElectionStatus.OPEN;
    // 注册候选人
    void addCandidate(Candidate c) {
        candidates.put(c.id, c);
        tally.put(c.id, 0);
    }
    // 是否还在投票期
    boolean isOpen() {
        return status == ElectionStatus.OPEN;
    }
    // 某选民是否已经投过
    boolean hasVoted(Voter voter) {
        return votedVoterIds.contains(voter.id);
    }
    // 投票：一人一票是核心不变量，校验与计票同一临界区
    synchronized void castVote(Voter voter, String candidateId) {
        if (!isOpen()) {
            throw new IllegalStateException("election closed");
        }
        if (!candidates.containsKey(candidateId)) {
            throw new IllegalArgumentException("unknown candidate");
        }
        if (hasVoted(voter)) {
            throw new IllegalStateException("already voted");
        }
        votedVoterIds.add(voter.id);
        tally.merge(candidateId, 1, Integer::sum);
    }
    // 关闭投票
    void close() {
        status = ElectionStatus.CLOSED;
    }
    // 当前得票（开放期间也可查实时计数）
    int votesOf(String candidateId) {
        return tally.getOrDefault(candidateId, 0);
    }
    // 赢家：票数最高者，并列时返回先达到者（简化口径，面试时说明）
    Candidate winner() {
        Candidate best = null;
        for (Candidate c : candidates.values()) {
            if (best == null || votesOf(c.id) > votesOf(best.id)) {
                best = c;
            }
        }
        return best;
    }
}
public class Voting {
    // smoke: 3 票投 A、1 票投 B，重复投票被拒，A 获胜
    public static void main(String[] args) {
        Election e = new Election();
        e.addCandidate(new Candidate("A", "Alice"));
        e.addCandidate(new Candidate("B", "Bob"));
        e.castVote(new Voter("v1", "Voter 1"), "A");
        e.castVote(new Voter("v2", "Voter 2"), "A");
        e.castVote(new Voter("v3", "Voter 3"), "B");
        e.castVote(new Voter("v4", "Voter 4"), "A");
        try {
            e.castVote(new Voter("v1", "Voter 1"), "B");
        } catch (IllegalStateException ex) {
            System.out.println("dup rejected");
        }
        e.close();
        System.out.println("winner=" + e.winner().id + " votes=" + e.votesOf("A"));
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- castVote 的四步校验（isOpen/候选人存在/hasVoted/计票）
- winner 的最大值扫描，返回 Candidate
- close 改状态

### 只讲不写（口头扩展，标准答案见下）

- 排序投票（IRV 计票轮次淘汰）
- 选民名册与资格校验、匿名与可审计的矛盾
- 分布式计票：分片计数 + 汇总，防重复票用选民 id 幂等键
- 大规模选举的结果分页与实时推送

## 只讲不写 · 面试标准答案

### 1. 排序投票（IRV 计票轮次淘汰）

**Talk track（30–60 秒，照着说）**：“Ranked-choice voting changes the ballot and the count, not the integrity rules. Each ballot is an ordered list of candidates; counting runs in rounds, each round tallying first choices among candidates still alive, eliminating the lowest, and transferring those ballots to their next choice until someone has a majority. One-person-one-vote still applies per ballot, so the duplicate check is unchanged; only tally becomes a loop over rounds.”

关键签名（被要求写，先落这几行）：

```java
void castRankedVote(String voterId, List<String> ranking);
String winnerIrv();
```

- **核心不变量 / 并发 / 一致性**：一人一票不变（防重集）；每轮淘汰最低者并转移选票；过半数即胜出，票数守恒（转移不丢票）。
- **扩展路径（被追问时先写哪几行）**：先写：存 List<List<String>> ballots，winnerIrv 循环：统计存活候选人首选票 → 过半返回 → 淘汰最低者重复。
- **与核心代码的接点**：接点：Election 新增 ballots 列表与 castRankedVote 复用 votedVoterIds 防重；winner() 保留简单多数版。

### 2. 选民名册与资格校验、匿名与可审计的矛盾

**Talk track（30–60 秒，照着说）**：“Eligibility and anonymity pull in opposite directions: we must verify a voter is registered and has not voted, but the ballot itself must not be linkable to the voter. Real systems split the two records: the registry marks that a credential was used, while ballots are stored with no voter identity, ideally shuffled or encrypted. Auditability then comes from recounting anonymous ballots and reconciling counts, not from tracing individual votes.”

关键签名（被要求写，先落这几行）：

```java
boolean isEligible(String voterId);
void markVoted(String voterId);
void storeAnonymousBallot(String candidateId);
```

- **核心不变量 / 并发 / 一致性**：资格凭证与选票内容分开存、无关联键；已投标记与选票入箱原子；总票数与已投人数可对账。
- **扩展路径（被追问时先写哪几行）**：先写 VoterRegistry.isEligible/markVoted，castVote 改为：查资格 → markVoted → storeAnonymousBallot(candidateId) 不带 voterId。
- **与核心代码的接点**：接点：Election.castVote 内部拆两步；votedVoterIds 迁到 VoterRegistry，tally 只由匿名选票聚合。

### 3. 分布式计票：分片计数 + 汇总，防重复票用选民 id 幂等键

**Talk track（30–60 秒，照着说）**：“At scale, counting shards by candidate or region and aggregates, which is easy because counts add. The hard part is duplicate prevention across nodes: the voter id becomes an idempotency key, claimed atomically in a shared store with a conditional insert, so the same voter submitted twice, even to different nodes, counts once. Sharding the tally without centralizing the duplicate check would let double votes slip through different shards.”

关键签名（被要求写，先落这几行）：

```java
boolean claimVoter(String voterId); // 条件插入，成功才计票
Map<String,Integer> aggregate(List<Map<String,Integer>> shards);
```

- **核心不变量 / 并发 / 一致性**：防重必须全局原子（幂等键条件插入）；分片计数可加总；claim 成功与计票之间失败要有补偿/对账。
- **扩展路径（被追问时先写哪几行）**：先写 claimVoter 用 Set.add 的原子语义模拟条件插入（分布式版换 DB 唯一键），castVote 先 claim 再 tally.merge。
- **与核心代码的接点**：接点：Election.castVote 的 votedVoterIds.add 升级为 claimVoter；tally 按分片拆分后 aggregate 汇总。

### 4. 大规模选举的结果分页与实时推送

**Talk track（30–60 秒，照着说）**：“Results at scale are a read problem: a leaderboard endpoint with pagination over candidates, plus pushed updates as counts change. I would serve counts from the aggregated tally, cache the ranking briefly, and push deltas over a websocket or server-sent events with throttling, because exact real-time per vote is wasteful. The invariant is that displayed totals are eventually consistent with the ballot box and labeled with an as-of time.”

关键签名（被要求写，先落这几行）：

```java
List<Candidate> leaderboard(int page, int size);
void subscribeResults(Consumer<Map<String,Integer>> listener);
```

- **核心不变量 / 并发 / 一致性**：结果展示可最终一致但要标时间戳；分页排序稳定（票数相同按 id 兜底）；推送限流防广播风暴。
- **扩展路径（被追问时先写哪几行）**：先写 leaderboard：tally 按票数降序、id 升序排序后 subList 分页；subscribeResults 存监听器列表，castVote 后节流通知。
- **与核心代码的接点**：接点：Election 新增 leaderboard/subscribeResults 只读方法；castVote 成功后触发推送。

## Dry run

候选人 A、B。v1、v2 投 A，v3 投 B，v4 投 A → A=3；v1 再投 B → hasVoted(v1) 为 true，抛 already voted；close 后 winner = A（3 票）。输出 dup rejected、winner=A votes=3。

## Follow-up 速答（文字 + 示例代码）

### Q：防重复投票为什么用 Set 而不是给 Voter 加 boolean？

A：本版 Voter 是实体但不存已投标记，「谁投过」放在 Election 侧的 votedVoterIds 集合、hasVoted() 查询。关键不在形式，在于校验和计票要在同一临界区，不能查完释放再计票。

```java
// 防重复用 Set 放在 Election 侧，校验与计票同一临界区
synchronized void castVote(Voter voter, String candidateId) {
    if (status != ElectionStatus.OPEN || !candidates.containsKey(candidateId)) {
        throw new IllegalStateException("closed or unknown candidate");
    }
    if (hasVoted(voter)) {
        throw new IllegalStateException("already voted");
    }
    tally.merge(candidateId, 1, Integer::sum);
}
```

### Q：并发投票会不会丢票？

A：castVote synchronized，tally.merge 在锁内。大流量时可按 candidateId 分片计数再汇总，但防重集仍要全局一致。

```java
// 并发投票不丢票：synchronized 保 tally.merge 在锁内
synchronized void castVote(Voter voter, String candidateId) {
    if (!candidates.containsKey(candidateId)) {
        throw new IllegalArgumentException("unknown candidate");
    }
    if (!hasVoted(voter)) { votedVoterIds.add(voter.id);
        tally.merge(candidateId, 1, Integer::sum);
    }
}
// 大流量按 candidateId 分片计数再汇总，防重集仍全局一致
```

### Q：并列第一怎么办？

A：业务规则问题：加赛、抽签或并列当选。本版取扫描先达者只是占位，面试时主动说清并列策略要跟面试官确认，不要假装处理了。

```java
// 并列第一：业务规则要确认，代码先显式检出并列
List<String> leaders = new ArrayList<>();
int bestVotes = -1;
for (Map.Entry<String, Integer> e : tally.entrySet()) {
    if (e.getValue() > bestVotes) {
        bestVotes = e.getValue();
        leaders.clear();
        leaders.add(e.getKey());
    } else if (e.getValue() == bestVotes) {
        leaders.add(e.getKey());
    }
}
// leaders.size()>1 即并列：加赛/抽签/并列当选由业务定
```

### Q：选票要匿名又要防重复，矛盾吗？

A：真实系统把「资格凭证」和「选票内容」分开存：凭证侧记已投，选票侧不记来源。本版是教学简化，点出这个分离是加分回答。

```java
// 匿名与防重复分离：凭证侧记已投，选票侧不记来源
void castAnonymous(String voterId, String candidateId) {
    if (!registry.isEligible(voterId)) {
        throw new IllegalStateException("not eligible");
    }
    registry.markVoted(voterId);
    ballotBox.add(new Ballot(candidateId));
}
// Ballot 只存 candidateId，无 voterId 关联键
```

## 翻车点

- 只计票不防重复投票
- 选民只剩 voterId 字符串，一人一票挂不住身份
- 校验和计票不在同一临界区
- 关闭后还能投票，没状态守卫
