# 04. Library Management

- **时间预算**：设计+编码约 18 分钟（核心代码 115 行）
- **Pattern / 关键词**：集合不变量
- **核心 Java 源码**：[`src/Library.java`](../src/Library.java)

> **这题的灵魂**：Book（书目）、BookCopy（副本）、Member（会员）三者分开；canBorrow/isAvailable/calculateFine 各归其位

## 澄清问题

- 一本书有多个副本吗？借还针对书还是副本？
- 每人最多借几本、借期多久？
- 逾期罚款怎么算？
- 要不要预约/续借？

**默认假设（问不到就按这个走）**：多副本、借还针对副本；上限 5 本；借期 14 天；逾期每天 25 分。

## 核心 API

- `String borrow(String title, Member member, long now)`
- `long returnCopy(String copyId, long now)`
- `int availableCount(String title)`
- `boolean canBorrow()（Member）`

## 精简类设计

- Book — 书目：title / author（共享目录数据）
- Member — 会员：id / loanCount + canBorrow()
- BookCopy — 副本：copyId / book / borrowedBy / dueMillis + isAvailable() / isOverdue()
- LibraryService — 副本表 + borrow / returnCopy / calculateFine

## UML 类图

完整 UML 类图 · 带连接线（类 6 个：实线框真写 4 · 虚线框只讲 2）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% Book：真写
    class Book {
        title
        author
    }
    cssClass "Book" write
    %% BookCopy：真写
    class BookCopy {
        copyId
        book
        borrowedBy
        dueMillis
        isAvailable()
        isOverdue(now)
    }
    cssClass "BookCopy" write
    %% Member：真写
    class Member {
        id
        loanCount
        canBorrow()
    }
    cssClass "Member" write
    %% LibraryService：真写
    class LibraryService {
        borrow(title, member, now)
        returnCopy(copyId, now)
        calculateFine(copy, now)
    }
    cssClass "LibraryService" write
    %% ReservationQueue：只讲不写
    class ReservationQueue {
        enqueue()
        pollNext(title)
    }
    cssClass "ReservationQueue" talk
    %% FineRecord：只讲不写
    class FineRecord {
        memberId
        amount
        paid
    }
    cssClass "FineRecord" talk
    LibraryService "1" *-- "1..*" BookCopy : 组合，馆藏全部副本
    LibraryService "1" ..> "1" Member : 依赖，借书时查 canBorrow
    LibraryService "1" ..> "1" ReservationQueue : 依赖，无副本时入队预约（只讲）
    LibraryService "1" ..> "1" FineRecord : 依赖，还书逾期时生成罚款单（只讲）
    Member "1" ..> "0..*" BookCopy : 依赖，会员借阅副本
    ReservationQueue "1" ..> "0..*" BookCopy : 依赖，还书递补副本（只讲）
    BookCopy "1" --> "1" Book : 关联，副本属于哪本书
    BookCopy "1" --> "0..1" Member : 关联，当前借阅人
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `Book` | class | 真写 | 实体 | title \| author | 书目共享数据 |
| `BookCopy` | class | 真写 | 实体副本 | copyId \| book \| borrowedBy \| dueMillis \| isAvailable() \| isOverdue(now) | 借还针对副本，不针对书目 |
| `Member` | class | 真写 | 实体 | id \| loanCount \| canBorrow() | 借阅上限挂在会员身上 |
| `LibraryService` | class | 真写 | 服务 | borrow(title, member, now) \| returnCopy(copyId, now) \| calculateFine(copy, now) | 副本表 + 每人借阅计数 |
| `ReservationQueue` | class | 只讲不写 | 只讲：预约队列 | enqueue() \| pollNext(title) | 书被借光时排队，还书优先转队首 |
| `FineRecord` | class | 只讲不写 | 只讲：罚款账单 | memberId \| amount \| paid | 要做账单/支付时把罚款金额独立建模 |

### UML 连接线关系清单

- LibraryService ◆—— BookCopy（1→1..*）：组合，馆藏全部副本
- LibraryService - - -> Member（1→1）：依赖，借书时查 canBorrow
- LibraryService - - -> ReservationQueue（1→1）：依赖，无副本时入队预约（只讲）
- LibraryService - - -> FineRecord（1→1）：依赖，还书逾期时生成罚款单（只讲）
- Member - - -> BookCopy（1→0..*）：依赖，会员借阅副本
- ReservationQueue - - -> BookCopy（1→0..*）：依赖，还书递补副本（只讲）
- BookCopy —— Book（1→1）：关联，副本属于哪本书
- BookCopy —— Member（1→0..1）：关联，当前借阅人

## 核心 Java 代码（115 行）

源文件：[`src/Library.java`](../src/Library.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
class Book {
    final String title;
    final String author;
    Book(String title, String author) {
        this.title = title;
        this.author = author;
    }
}
// 会员：借阅上限挂在会员身上，不是散在 Service 的计数表里
class Member {
    static final int MAX_LOANS = 5;
    final String id;
    int loanCount = 0;
    Member(String id) {
        this.id = id;
    }
    boolean canBorrow() {
        return loanCount < MAX_LOANS;
    }
}
// 实体副本：借还针对副本，一本书可以有多本
class BookCopy {
    final String copyId;
    final Book book;
    Member borrowedBy; // null = 在架
    long dueMillis;
    BookCopy(String copyId, Book book) {
        this.copyId = copyId;
        this.book = book;
    }
    boolean isAvailable() {
        return borrowedBy == null;
    }
    boolean isOverdue(long now) {
        return borrowedBy != null && now > dueMillis;
    }
}

class LibraryService {
    static final long LOAN_DAYS = 14;
    static final long FINE_PER_DAY = 25; // 分
    private final Map<String, BookCopy> copies = new LinkedHashMap<>();
    void addCopy(BookCopy copy) {
        copies.put(copy.copyId, copy);
    }
    // 按书名搜索，返回在架副本数
    int availableCount(String title) {
        int n = 0;
        for (BookCopy c : copies.values()) {
            if (c.book.title.equals(title) && c.isAvailable()) {
                n++;
            }
        }
        return n;
    }
    // 借书：先查会员上限，再找任意在架副本
    synchronized String borrow(String title, Member member, long now) {
        if (!member.canBorrow()) {
            throw new IllegalStateException("borrow limit reached");
        }
        BookCopy copy = findAvailableCopy(title);
        if (copy == null) {
            throw new IllegalStateException("no copy available");
        }
        copy.borrowedBy = member;
        copy.dueMillis = now + LOAN_DAYS * 24L * 3600 * 1000;
        member.loanCount++;
        return copy.copyId;
    }
    private BookCopy findAvailableCopy(String title) {
        for (BookCopy c : copies.values()) {
            if (c.book.title.equals(title) && c.isAvailable()) {
                return c;
            }
        }
        return null;
    }
    // 还书：返回逾期罚款（分），并释放副本
    synchronized long returnCopy(String copyId, long now) {
        BookCopy c = copies.get(copyId);
        if (c == null || c.isAvailable()) {
            throw new IllegalArgumentException("copy not on loan");
        }
        long fine = calculateFine(c, now);
        c.borrowedBy.loanCount--;
        c.borrowedBy = null;
        return fine;
    }
    // 罚款计算：逾期天数 × 日费率，未逾期为 0
    private long calculateFine(BookCopy copy, long now) {
        if (!copy.isOverdue(now)) {
            return 0;
        }
        long overdueDays = (now - copy.dueMillis) / (24L * 3600 * 1000);
        return overdueDays * FINE_PER_DAY;
    }
}

public class Library {
    // smoke: 借一本，逾期 2 天还，罚款 50 分
    public static void main(String[] args) {
        LibraryService lib = new LibraryService();
        Book ddd = new Book("DDD", "Evans");
        lib.addCopy(new BookCopy("C1", ddd));
        lib.addCopy(new BookCopy("C2", ddd));
        Member zed = new Member("m1");
        long now = 0L;
        String copyId = lib.borrow("DDD", zed, now);
        System.out.println("borrowed=" + copyId);
        System.out.println("available=" + lib.availableCount("DDD"));
        long late = now + 16L * 24 * 3600 * 1000;
        System.out.println("fine=" + lib.returnCopy(copyId, late));
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- Book / Member / BookCopy 三个实体分开建
- borrow：canBorrow → findAvailableCopy → 标记借出
- returnCopy：calculateFine 算逾期罚款

### 只讲不写（口头扩展，标准答案见下）

- 预约队列：书被借光时排队，到书通知队首
- 续借规则（无预约时可续一次）
- 按作者/ISBN 的多维搜索与索引
- 罚款上限与停借联动

## 只讲不写 · 面试标准答案

### 1. 预约队列：书被借光时排队，到书通知队首

**Talk track（30–60 秒，照着说）**：“When every copy is on loan, borrow enqueues the member on a per-title waiting queue instead of just failing. The interesting moment is return: before the copy goes back on the shelf, I check the queue, and if someone is waiting the copy becomes held for the head of the queue with a pickup deadline, and we notify them. That ordering, queue first, shelf second, is what makes reservations fair.”

关键签名（被要求写，先落这几行）：

```java
int reserve(String title, String memberId);
// 返回排队位置；还书时优先转给队首
```

- **核心不变量 / 并发 / 一致性**：还书先满足队列再上架；队首预留带过期，过期自动转下一位；同一会员同书不能重复排队。
- **扩展路径（被追问时先写哪几行）**：先写 Map<String, Deque<String>> waitQueues，reserve 入队；returnCopy 末尾查队列，有人则把副本 borrowedBy 预留给队首。
- **与核心代码的接点**：接点：LibraryService.borrow 无副本分支改为入队（或新增 reserve）；returnCopy 释放后接递补逻辑。

### 2. 续借规则（无预约时可续一次）

**Talk track（30–60 秒，照着说）**：“Renewal extends the due date, but only if nobody is waiting for that title and the loan has not already been renewed. Those two guards are the whole feature: without the queue check, one member can starve the waiting list forever. I would also cap renewals at one and compute the new due date from today, not from the old due date, so renewing early is not punished.”

关键签名（被要求写，先落这几行）：

```java
long renew(String copyId, String memberId, long now);
// 返回新到期时间；有预约或已续过则抛异常
```

- **核心不变量 / 并发 / 一致性**：有预约队列时不可续；每笔借阅最多续一次；只能借阅本人续；新到期日从续借日起算。
- **扩展路径（被追问时先写哪几行）**：先写 renew 骨架：查副本与借阅人 → 查 waitQueues 为空 → 查 renewed 标记 → dueMillis = now + LOAN_DAYS。
- **与核心代码的接点**：接点：BookCopy 加 boolean renewed，borrow 时重置；LibraryService 新增 renew，与 returnCopy 共用副本查找。

### 3. 按作者/ISBN 的多维搜索与索引

**Talk track（30–60 秒，照着说）**：“Search by title currently scans every copy, which is fine at interview scale. For author or ISBN search I would maintain secondary indexes: maps from author and ISBN to the set of copy ids, updated when a copy is added or removed. The copies map stays the source of truth, and indexes are derived views, so they can always be rebuilt. Availability still comes from checking borrowedBy on the actual copies.”

关键签名（被要求写，先落这几行）：

```java
List<BookCopy> searchByAuthor(String author);
List<BookCopy> searchByIsbn(String isbn);
```

- **核心不变量 / 并发 / 一致性**：copies 是唯一事实源，索引是派生视图；加/删副本必须同步更新索引；索引命中后仍要查真实副本状态。
- **扩展路径（被追问时先写哪几行）**：先写 Map<String, Set<String>> byAuthor，addCopy 时同步登记，searchByAuthor 按 id 回查 copies 过滤在架。
- **与核心代码的接点**：接点：LibraryService.addCopy 增加索引登记；availableCount 可改为走 byTitle 索引缩小扫描范围。

### 4. 罚款上限与停借联动

**Talk track（30–60 秒，照着说）**：“Fines need two guardrails: a cap, so a lost book does not accrue infinite fines, usually capped at the replacement price, and a borrowing block, so a member with unpaid fines above a threshold cannot borrow more. The fine itself becomes a FineRecord with amount and paid flag once money is involved, because returning a number from returnCopy is not enough to run a payment flow or an audit.”

关键签名（被要求写，先落这几行）：

```java
long unpaidFineCents(String memberId);
void payFine(String memberId, long amountCents);
```

- **核心不变量 / 并发 / 一致性**：罚款有上限（封顶）；未付罚款超阈值停借；罚款记录可审计（金额、原因、已付标记），不能只是一个返回值。
- **扩展路径（被追问时先写哪几行）**：先写：returnCopy 算罚款后 Math.min(fine, cap) 并生成 FineRecord 入账；borrow 开头查 unpaidFine 超阈值则拒绝。
- **与核心代码的接点**：接点：LibraryService 持有 List<FineRecord> 或按 member 分组；borrow 入口加停借校验，returnCopy 末尾记账。

## Dry run

馆藏 Book《DDD》两本副本 C1、C2。borrow(DDD, Member m1) → canBorrow 通过，借出 C1，到期日 = 今天+14 天；availableCount(DDD) = 1；第 16 天还 C1 → isOverdue 为 true，calculateFine = 2 天 × 25 = 50 分。输出 borrowed=C1 available=1 fine=50。

## Follow-up 速答（文字 + 示例代码）

### Q：为什么 Book 和 BookCopy 要分开？

A：书目信息（书名/作者）是共享的，借还状态是每本实体独有的。合成一个类会出现同一本书多行数据状态不一致，这是这题的第一个评分点。

```java
// Book 与 BookCopy 分开：书目共享、副本独有状态（本版已真写 Book/Member/BookCopy）
class Book {
    // title/author 是共享书目信息
    final String title;
    final String author;
    Book(String title, String author) {
        // 副本只引用 Book，不复制书名作者
        this.title = title;
        this.author = author;
    }
}
// BookCopy 只留 copyId + book 引用 + borrowedBy + dueMillis
```

### Q：借阅上限怎么查得快？

A：本版 loanCount 挂在 Member 对象上，canBorrow() 一句话判断，借/还时增减，O(1)。也可以按 member 反查借阅记录，但计数法更直接。

```java
// 借阅上限 O(1)：计数挂在 Member 上，canBorrow 一句话
if (!member.canBorrow()) {
    throw new IllegalStateException("borrow limit reached");
}
// 借出成功后：member.loanCount++;
// 还书成功后：copy.borrowedBy.loanCount--;
```

### Q：热门书被借光，用户想预约？

A：每本书一个等待队列，returnCopy 时先查队列，有人等就直接转 HELD 给队首并通知，而不是放回在架。

```java
// 预约队列：还书时先查队列，有人等就直接转给队首
private final Map<String, Deque<String>> waitQueues = new HashMap<>();
String nextWaiting(String title) {
    Deque<String> q = waitQueues.getOrDefault(title, new ArrayDeque<>());
    return q.pollFirst();
}
// returnCopy 释放副本前：String next = nextWaiting(c.book.title);
// next != null 时把副本预留给 next 并通知，而不是放回在架
```

### Q：罚款要不要单独建模？

A：金额小可以直接返回；要做账单/支付就抽 Fine 记录（memberId、金额、原因、已付标记），面试时口头提即可。

```java
// 罚款独立建模：要做账单/支付时抽 FineRecord
class FineRecord {
    final String memberId;
    final String copyId;
    final long amountCents;
    boolean paid;
    FineRecord(String memberId, String copyId, long amountCents) {
        this.memberId = memberId;
        this.copyId = copyId;
        this.amountCents = amountCents;
    }
}
```

## 翻车点

- Book 和 Copy 不分，只有一张书表（灵魂说分开、代码却没 Book 是最典型的自相矛盾）
- 会员只剩 memberId 字符串，借阅上限散在 Service 计数表里
- borrow 不查借阅上限
- 还书不算逾期或把副本状态忘了释放
