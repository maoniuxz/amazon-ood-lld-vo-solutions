# 22. Internal Stack Overflow（Bonus）

- **时间预算**：设计+编码约 20 分钟（核心代码 115 行）
- **Pattern / 关键词**：规则建模
- **核心 Java 源码**：[`src/StackOverflowQa.java`](../src/StackOverflowQa.java)

> **这题的灵魂**：声望是投票/采纳的副作用：规则集中在 Service 层常量里，hasVoted/canAccept 守住防重与采纳

## 澄清问题

- 声望规则有哪些：赞、踩、采纳各多少分？
- 一人能给同一答案投几票？能改票吗？
- 一题能采纳几个答案？谁能采纳？
- 要不要评论、标签、搜索？

**默认假设（问不到就按这个走）**：只写赞（+10）和采纳（+15）；一人一票不可改；一题采纳一个、由提问者操作（本版未校验操作者，口头说明）；评论搜索只讲不写。

## 核心 API

- `void ask(Question q)`
- `void answer(Answer a)`
- `void upvoteAnswer(String voterId, String answerId)`
- `void accept(String questionId, String answerId)`

## 精简类设计

- QaUser — id / name / reputation
- Tag — 标签实体：name
- Question — author / tags / score / acceptedAnswerId + addTag()
- Answer — author / questionId / score
- QaService — 内容表 + voteKeys 防重集 + hasVoted() / canAccept()

## UML 类图

完整 UML 类图 · 带连接线（类 8 个：实线框真写 5 · 虚线框只讲 3）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% QaUser：真写
    class QaUser {
        id
        name
        reputation
    }
    cssClass "QaUser" write
    %% Tag：真写
    class Tag {
        name
    }
    cssClass "Tag" write
    %% Question：真写
    class Question {
        id
        author
        title
        tags
        acceptedAnswerId
        addTag(tag)
    }
    cssClass "Question" write
    %% Answer：真写
    class Answer {
        id
        author
        questionId
        score
    }
    cssClass "Answer" write
    %% QaService：真写
    class QaService {
        questions
        answers
        voteKeys
        hasVoted(voter, target)
        upvoteAnswer()
        accept()
    }
    cssClass "QaService" write
    %% Comment：只讲不写
    class Comment {
        author
        targetId
        text
    }
    cssClass "Comment" talk
    %% TagIndex：只讲不写
    class TagIndex {
        addTag()
        byTag(tag)
    }
    cssClass "TagIndex" talk
    %% VoteFraudDetector：只讲不写
    class VoteFraudDetector {
        flagSuspicious(voterId)
    }
    cssClass "VoteFraudDetector" talk
    QaService "1" *-- "0..*" Question : 组合，问题表
    QaService "1" *-- "0..*" Answer : 组合，回答表
    Answer "1" --> "1" Question : 关联，回答指向所属问题
    Question "1" --> "1" QaUser : 关联，提问者
    Answer "1" --> "1" QaUser : 关联，回答者
    QaService "1" ..> "1" VoteFraudDetector : 依赖，投票时风控检查（只讲）
    Comment "1" --> "0..1" Question : 关联，评论挂在问题下（只讲）
    Comment "1" --> "0..1" Answer : 关联，评论挂在回答下（只讲）
    TagIndex "1" ..> "0..*" Question : 依赖，标签索引问题（只讲）
    QaService "1" ..> "0..*" QaUser : 依赖，增减作者声望
    Question "1" o-- "0..*" Tag : 聚合，问题标签
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `QaUser` | class | 真写 | 实体 | id \| name \| reputation | 用户，声望只是结果值 |
| `Tag` | class | 真写 | 实体 | name | 问题通过标签组织 |
| `Question` | class | 真写 | 实体 | id \| author \| title \| tags \| acceptedAnswerId \| addTag(tag) | 问题，一题最多一个采纳 |
| `Answer` | class | 真写 | 实体 | id \| author \| questionId \| score | 回答，必须挂在问题下 |
| `QaService` | class | 真写 | 服务/规则中心 | questions / answers \| voteKeys \| hasVoted(voter, target) \| upvoteAnswer(...) \| accept(...) | 声望规则集中在这一层 |
| `Comment` | class | 只讲不写 | 只讲：评论实体 | author \| targetId \| text | 评论挂问答之下，本版未建模 |
| `TagIndex` | class | 只讲不写 | 只讲：标签索引 | addTag() \| byTag(tag) | 标签与全文搜索 |
| `VoteFraudDetector` | class | 只讲不写 | 只讲：风控 | flagSuspicious(voterId) | 自赞与刷票检测 |

### UML 连接线关系清单

- QaService ◆—— Question（1→0..*）：组合，问题表
- QaService ◆—— Answer（1→0..*）：组合，回答表
- Answer —— Question（1→1）：关联，回答指向所属问题
- Question —— QaUser（1→1）：关联，提问者
- Answer —— QaUser（1→1）：关联，回答者
- QaService - - -> VoteFraudDetector（1→1）：依赖，投票时风控检查（只讲）
- Comment —— Question（1→0..1）：关联，评论挂在问题下（只讲）
- Comment —— Answer（1→0..1）：关联，评论挂在回答下（只讲）
- TagIndex - - -> Question（1→0..*）：依赖，标签索引问题（只讲）
- QaService - - -> QaUser（1→0..*）：依赖，增减作者声望
- Question ◇—— Tag（1→0..*）：聚合，问题标签

## 核心 Java 代码（115 行）

源文件：[`src/StackOverflowQa.java`](../src/StackOverflowQa.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
class QaUser {
    final String id;
    final String name;
    int reputation = 0;
    QaUser(String id, String name) {
        this.id = id;
        this.name = name;
    }
}
class Tag {
    final String name;
    Tag(String name) {
        this.name = name;
    }
}
class Question {
    final String id;
    final QaUser author;
    final String title;
    final Set<Tag> tags = new HashSet<>();
    int score = 0;
    String acceptedAnswerId; // null = 未采纳
    Question(String id, QaUser author, String title) {
        this.id = id;
        this.author = author;
        this.title = title;
    }
    // 给问题打标签
    void addTag(Tag tag) {
        tags.add(tag);
    }
    // 是否已有采纳答案
    boolean hasAcceptedAnswer() {
        return acceptedAnswerId != null;
    }
}
class Answer {
    final String id;
    final QaUser author;
    final String questionId;
    int score = 0;
    Answer(String id, QaUser author, String questionId) {
        this.id = id;
        this.author = author;
        this.questionId = questionId;
    }
}
class QaService {
    static final int UPVOTE_REPUTATION = 10;
    static final int ACCEPT_REPUTATION = 15;
    private final Map<String, Question> questions = new HashMap<>();
    private final Map<String, Answer> answers = new HashMap<>();
    private final Set<String> voteKeys = new HashSet<>(); // voterId:targetId 防重复投票
    // 提问
    void ask(Question q) {
        questions.put(q.id, q);
    }
    // 回答
    void answer(Answer a) {
        if (!questions.containsKey(a.questionId)) {
            throw new IllegalArgumentException("unknown question");
        }
        answers.put(a.id, a);
    }
    // 某人是否已对某目标投过票
    boolean hasVoted(String voterId, String targetId) {
        return voteKeys.contains(voterId + ":" + targetId);
    }
    // 给答案投票：+1 时作者 +10 声望，一人对同一目标只能投一次
    synchronized void upvoteAnswer(String voterId, String answerId) {
        Answer a = answers.get(answerId);
        if (a == null) {
            throw new IllegalArgumentException("unknown answer");
        }
        if (hasVoted(voterId, answerId)) {
            throw new IllegalStateException("already voted");
        }
        voteKeys.add(voterId + ":" + answerId);
        a.score++;
        a.author.reputation += UPVOTE_REPUTATION;
    }
    // 采纳前置条件：问答配对且未采纳过
    private boolean canAccept(Question q, Answer a, String questionId) {
        return q != null
            && a != null
            && a.questionId.equals(questionId)
            && !q.hasAcceptedAnswer();
    }
    // 采纳答案：被采纳作者 +15 声望，一题只能采纳一个
    synchronized void accept(String questionId, String answerId) {
        Question q = questions.get(questionId);
        Answer a = answers.get(answerId);
        if (!canAccept(q, a, questionId)) {
            throw new IllegalStateException("cannot accept this answer");
        }
        q.acceptedAnswerId = answerId;
        a.author.reputation += ACCEPT_REPUTATION;
    }
}
public class StackOverflowQa {
    // smoke: 回答被赞 1 次又被采纳，作者声望 = 10 + 15 = 25
    public static void main(String[] args) {
        QaService qa = new QaService();
        QaUser asker = new QaUser("u1", "Asker");
        QaUser expert = new QaUser("u2", "Expert");
        Question q = new Question("q1", asker, "How does GC work?");
        q.addTag(new Tag("java"));
        qa.ask(q);
        qa.answer(new Answer("a1", expert, "q1"));
        qa.upvoteAnswer("u3", "a1");
        qa.accept("q1", "a1");
        System.out.println("reputation=" + expert.reputation);
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- upvoteAnswer 的 hasVoted 防重 + 计分 + 声望联动
- accept 的 canAccept 一题一采纳守卫
- ask/answer 的基本落表，Question.addTag

### 只讲不写（口头扩展，标准答案见下）

- 踩票与声望下限保护（新人声望不负）
- 编辑、评论、标签与全文搜索
- 声望等级与权限（多少声望能编辑他人帖）
- 防刷票：自赞检测、投票异常风控

## 只讲不写 · 面试标准答案

### 1. 踩票与声望下限保护（新人声望不负）

**Talk track（30–60 秒，照着说）**：“Downvotes mirror upvotes with smaller reputation effects, typically minus two to the author and minus one to the voter to discourage frivolous downvoting. The guardrail is a floor: reputation never drops below a minimum, so new users are not driven negative by early mistakes. Vote state also becomes richer, a voter can switch from up to down, so the vote record must store the current direction, not just existence.”

关键签名（被要求写，先落这几行）：

```java
void downvoteAnswer(String voterId, String answerId);
// 声望下限：reputation = Math.max(1, reputation - 2)
```

- **核心不变量 / 并发 / 一致性**：声望有下限不为负；改票要先撤销旧票影响再加新票；防重 key 记录票型而非仅存在。
- **扩展路径（被追问时先写哪几行）**：先写：voteKeys 升级 Map<String, Integer> voteByKey 存 +1/-1，downvote 时按旧票型调整 score 与 reputation 并 clamp 下限。
- **与核心代码的接点**：接点：QaService.upvoteAnswer 旁新增 downvoteAnswer 共用 voteByKey；accept 声望逻辑不变。

### 2. 编辑、评论、标签与全文搜索

**Talk track（30–60 秒，照着说）**：“Comments attach to questions or answers, tags index questions for browsing, and full-text search indexes title and body. I would keep comments as their own entity with a target id, tags as an inverted index from tag to question ids maintained on ask and edit, and search as an external index updated asynchronously. None of these change the core ask-answer-vote-accept invariants; they are read and organization layers around it.”

关键签名（被要求写，先落这几行）：

```java
void addComment(String authorId, String targetId, String text);
List<Question> byTag(String tag);
List<Question> search(String keyword);
```

- **核心不变量 / 并发 / 一致性**：评论挂载目标必须存在；标签索引与问题标签同步更新；搜索索引最终一致不阻塞提问。
- **扩展路径（被追问时先写哪几行）**：先写 Comment 类 + addComment 校验 target 存在；TagIndex 用 Map<String, Set<String>>，ask 时登记标签。
- **与核心代码的接点**：接点：QaService.ask 时同步 TagIndex；新增 addComment/byTag/search 委托 CommentStore/TagIndex。

### 3. 声望等级与权限（多少声望能编辑他人帖）

**Talk track（30–60 秒，照着说）**：“Privileges unlock by reputation thresholds: commenting, voting down, editing others' posts, closing questions. I would centralize this as a permission check, can(user, action), driven by a threshold table, called at every mutating entry point. Keeping thresholds in one table means policy changes are one edit, and the check location, service layer before mutation, is consistent instead of scattered through entities.”

关键签名（被要求写，先落这几行）：

```java
boolean can(QaUser user, String action);
// 阈值表：comment>=50, downvote>=125, editOthers>=2000（示意）
```

- **核心不变量 / 并发 / 一致性**：所有写入口先过权限校验；阈值集中一表；本人操作自己内容不受声望门槛限制（或明确例外）。
- **扩展路径（被追问时先写哪几行）**：先写 can 方法查阈值 Map，upvoteAnswer/downvote/edit 入口加 if (!can(...)) 抛错。
- **与核心代码的接点**：接点：QaService 各写方法入口加 can 校验；QaUser.reputation 为判定输入。

### 4. 防刷票：自赞检测、投票异常风控

**Talk track（30–60 秒，照着说）**：“Vote fraud detection looks for patterns: voting for your own posts, sock-puppet accounts voting in rings, and bursts of votes in short windows. The synchronous guard is simple, reject self-votes at cast time. The rest is asynchronous analysis over the vote log, flagging suspicious clusters for review and reversal. I would separate the two: hard rules inline, statistical detection offline, so normal voting never pays the analysis cost.”

关键签名（被要求写，先落这几行）：

```java
void checkVote(String voterId, String targetId);
// 同步：自赞拒绝；异步：投票环/突发检测后冲正
```

- **核心不变量 / 并发 / 一致性**：自赞同步拒绝；风控冲正要能回滚声望与分数；正常投票路径不被离线分析阻塞。
- **扩展路径（被追问时先写哪几行）**：先写 upvoteAnswer 开头加自赞校验（voterId.equals(a.author.id) 抛错）；VoteFraudDetector 异步扫 voteKeys 找环。
- **与核心代码的接点**：接点：QaService.upvoteAnswer 入口接 checkVote；投票日志供 VoteFraudDetector 离线分析。

## Dry run

Expert 回答 q1（打了 java 标签）；u3 点赞 → Answer.score=1，Expert 声望 +10；提问者采纳 → canAccept 通过，再 +15。输出 reputation=25。

## Follow-up 速答（文字 + 示例代码）

### Q：声望规则为什么不写在 User 里？

A：声望变化是平台规则不是用户属性：规则改版（采纳从 +15 改 +20）只动 Service 一处。User 只存余额式的结果值，这和银行账户不负责算利息是同一个道理。

```java
// 声望规则在 Service 层：规则改版只动一处，User 只存结果值
synchronized void upvoteAnswer(String voterId, String answerId) {
    Answer a = answers.get(answerId);
    if (hasVoted(voterId, answerId)) { voteKeys.add(voterId + ":" + answerId);
        throw new IllegalStateException("already voted");
    }
    a.score++;
    a.author.reputation += UPVOTE_REPUTATION;
}
// 采纳 +ACCEPT_REPUTATION 同理在 accept 里，QaUser 不负责算规则
```

### Q：防重复投票的 key 怎么设计？

A：voterId + targetId 组合键进 Set，add 返回 false 即已投过。踩票/改票要扩展成 Map<key, VoteType> 记录当前票型，本版只赞所以 Set 够用。

```java
// 防重复投票 key：voterId + targetId 组合键进 Set
private final Set<String> voteKeys = new HashSet<>();
boolean tryVote(String voterId, String targetId) {
    return voteKeys.add(voterId + ":" + targetId);
}
// 踩票/改票扩展成 Map<key, VoteType> 记录当前票型
```

### Q：accept 没校验是提问者本人？

A：本版简化了，生产必须校验 operatorId == question.author.id。面试时主动指出这个简化点，比被面试官抓到强。

```java
// accept 校验提问者本人：本版简化点，生产必须补
synchronized void accept(String operatorId, String questionId, String answerId) {
    Question q = questions.get(questionId);
    if (!q.author.id.equals(operatorId)) {
        throw new IllegalStateException("only asker can accept");
    }
    q.acceptedAnswerId = answerId;
    answers.get(answerId).author.reputation += ACCEPT_REPUTATION;
}
```

### Q：并发点赞会不会丢计数？

A：upvoteAnswer synchronized 保住「查防重 + 计分 + 加声望」的原子性；高并发下声望可改成事件日志异步聚合，计数走原子自增。

```java
// 并发点赞不丢计数：查防重+计分+加声望同一临界区
synchronized void upvoteAnswer(String voterId, String answerId) {
    Answer a = answers.get(answerId);
    if (voteKeys.add(voterId + ":" + answerId)) {
        a.score++;
        a.author.reputation += UPVOTE_REPUTATION;
    }
}
// 高并发下声望改事件日志异步聚合，计数走原子自增
```

## 翻车点

- 声望加分逻辑散落在各个 vote 方法里重复写
- 不防重复投票
- 采纳不校验问答配对，采纳到别的题的答案
