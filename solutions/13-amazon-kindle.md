# 13. Amazon Kindle

- **时间预算**：设计+编码约 18 分钟（核心代码 115 行）
- **Pattern / 关键词**：状态分离
- **核心 Java 源码**：[`src/Kindle.java`](../src/Kindle.java)

> **这题的灵魂**：书（目录数据）和阅读进度（用户数据）必须分离：User 持有 Library，进度是 (user, book) 二维的

## 澄清问题

- 书的格式有哪些？要不要真的解析？
- 进度同步到什么粒度：页、百分比还是位置？
- 书签、笔记、划线要不要？
- 一本书能不能多设备同时读？

**默认假设（问不到就按这个走）**：格式只用枚举标记不解析；进度按页；只写书签；多设备同步只讲不写。

## 核心 API

- `void download(User user, String bookId)`
- `int nextPage(User user, String bookId)`
- `void addBookmark(User user, String bookId)`
- `int progressPercent(User user, String bookId)`

## 精简类设计

- BookFormat — EPUB / MOBI / PDF
- Book — id / title / format / totalPages
- User — 用户实体：id / name
- Library — 个人书库：owner + book → ReadingProgress
- ReadingProgress — currentPage + bookmarks + advance() / percent() / isFinished()
- KindleService — 目录 + 各用户 Library

## UML 类图

完整 UML 类图 · 带连接线（类 9 个：实线框真写 6 · 虚线框只讲 3）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% BookFormat：真写
    class BookFormat {
        <<enumeration>>
        EPUB
        MOBI
        PDF
    }
    cssClass "BookFormat" write
    %% Book：真写
    class Book {
        id
        title
        format
        totalPages
    }
    cssClass "Book" write
    %% User：真写
    class User {
        id
        name
    }
    cssClass "User" write
    %% Library：真写
    class Library {
        owner
        progressByBook
        progressOf(bookId)
    }
    cssClass "Library" write
    %% ReadingProgress：真写
    class ReadingProgress {
        currentPage
        bookmarks
        advance(totalPages)
        percent(totalPages)
        isFinished(totalPages)
    }
    cssClass "ReadingProgress" write
    %% KindleService：真写
    class KindleService {
        catalog
        libraries
        download(user, bookId)
        nextPage(user, bookId)
    }
    cssClass "KindleService" write
    %% FormatParser：只讲不写
    class FormatParser {
        <<interface>>
        pageCount()
        render(page)
    }
    cssClass "FormatParser" talk
    %% SyncService：只讲不写
    class SyncService {
        push()
        pull()
        merge()
    }
    cssClass "SyncService" talk
    %% NoteStore：只讲不写
    class NoteStore {
        addNote()
        listNotes()
    }
    cssClass "NoteStore" talk
    KindleService "1" *-- "1..*" Book : 组合，书目目录
    Book "1" --> "1" BookFormat : 关联，书的格式
    KindleService "1" ..> "1" SyncService : 依赖，打开/退出时同步进度（只讲）
    FormatParser "1" ..> "1" BookFormat : 依赖，按格式选解析器（只讲）
    KindleService "1" ..> "1" FormatParser : 依赖，按格式选解析器（只讲）
    SyncService "1" ..> "0..*" ReadingProgress : 依赖，合并多端进度（只讲）
    NoteStore "1" ..> "0..*" ReadingProgress : 依赖，同属用户数据层（只讲）
    Library "1" --> "1" User : 关联，书库主人
    Library "1" *-- "0..*" ReadingProgress : 组合，每本书一份进度
    KindleService "1" *-- "0..*" Library : 组合，各用户书库
    KindleService "1" ..> "1" User : 依赖，API 入参
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `BookFormat` | enum | 真写 | 格式 | EPUB \| MOBI \| PDF | 只标记不解析 |
| `Book` | class | 真写 | 目录实体 | id \| title \| format \| totalPages | 书目共享数据 |
| `User` | class | 真写 | 实体 | id \| name | 书库和进度挂在用户身上 |
| `Library` | class | 真写 | 实体 | owner \| progressByBook \| progressOf(bookId) | 个人书库，替代两级裸 Map |
| `ReadingProgress` | class | 真写 | 用户数据 | currentPage \| bookmarks \| advance(totalPages) \| percent(totalPages) \| isFinished(totalPages) | (user, book) 二维进度，与 Book 分离是核心 |
| `KindleService` | class | 真写 | 服务 | catalog \| libraries \| download(user, bookId) \| nextPage(user, bookId) | 目录 + 用户书库两级 Map |
| `FormatParser` | interface | 只讲不写 | 只讲：解析器（Factory 选） | pageCount() \| render(page) | 真实格式解析，Factory 按格式造实现 |
| `SyncService` | class | 只讲不写 | 只讲：多端同步 | push() \| pull() \| merge() | 按 updatedAt 合并多设备进度 |
| `NoteStore` | class | 只讲不写 | 只讲：笔记划线 | addNote() \| listNotes() | 笔记与进度同属用户数据层 |

### UML 连接线关系清单

- KindleService ◆—— Book（1→1..*）：组合，书目目录
- Book —— BookFormat（1→1）：关联，书的格式
- KindleService - - -> SyncService（1→1）：依赖，打开/退出时同步进度（只讲）
- FormatParser - - -> BookFormat（1→1）：依赖，按格式选解析器（只讲）
- KindleService - - -> FormatParser（1→1）：依赖，按格式选解析器（只讲）
- SyncService - - -> ReadingProgress（1→0..*）：依赖，合并多端进度（只讲）
- NoteStore - - -> ReadingProgress（1→0..*）：依赖，同属用户数据层（只讲）
- Library —— User（1→1）：关联，书库主人
- Library ◆—— ReadingProgress（1→0..*）：组合，每本书一份进度
- KindleService ◆—— Library（1→0..*）：组合，各用户书库
- KindleService - - -> User（1→1）：依赖，API 入参

## 核心 Java 代码（115 行）

源文件：[`src/Kindle.java`](../src/Kindle.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
// 格式由枚举表达，解析细节只讲不写（面试口径）
enum BookFormat { EPUB, MOBI, PDF }
class Book {
    final String id;
    final String title;
    final BookFormat format;
    final int totalPages;
    Book(String id, String title, BookFormat format, int totalPages) {
        this.id = id;
        this.title = title;
        this.format = format;
        this.totalPages = totalPages;
    }
}
// 用户是实体：书库和进度都挂在用户身上
class User {
    final String id;
    final String name;
    User(String id, String name) {
        this.id = id;
        this.name = name;
    }
}
// 阅读进度：每个用户每本书一份，书签和当前页都在这里
class ReadingProgress {
    int currentPage = 1;
    final TreeSet<Integer> bookmarks = new TreeSet<>();
    // 翻到下一页，到末页停住，返回新页码
    int advance(int totalPages) {
        if (currentPage < totalPages) {
            currentPage++;
        }
        return currentPage;
    }
    // 是否读完
    boolean isFinished(int totalPages) {
        return currentPage >= totalPages;
    }
    // 进度百分比（整数）
    int percent(int totalPages) {
        return currentPage * 100 / totalPages;
    }
    // 在当前页加书签
    void addBookmark() {
        bookmarks.add(currentPage);
    }
}
// 个人书库：一个用户拥有的书 -> 各自的进度
// 用 Library 类替代 Map<String, Map<...>> 两级裸 Map
class Library {
    final User owner;
    private final Map<String, ReadingProgress> progressByBook = new HashMap<>();
    Library(User owner) {
        this.owner = owner;
    }
    // 加入一本书（已有则不重置进度）
    void add(String bookId) {
        progressByBook.putIfAbsent(bookId, new ReadingProgress());
    }
    // 取某本书的进度，不在书库就报错
    ReadingProgress progressOf(String bookId) {
        ReadingProgress p = progressByBook.get(bookId);
        if (p == null) {
            throw new IllegalStateException("book not in library");
        }
        return p;
    }
}
class KindleService {
    private final Map<String, Book> catalog = new HashMap<>();
    private final Map<String, Library> libraries = new HashMap<>();
    void addBook(Book b) {
        catalog.put(b.id, b);
    }
    // 购买/下载到用户的书库
    void download(User user, String bookId) {
        if (!catalog.containsKey(bookId)) {
            throw new IllegalArgumentException("unknown book");
        }
        libraryOf(user).add(bookId);
    }
    // 翻到下一页，返回新页码
    int nextPage(User user, String bookId) {
        Book b = catalog.get(bookId);
        return libraryOf(user).progressOf(bookId).advance(b.totalPages);
    }
    // 在当前页加书签
    void addBookmark(User user, String bookId) {
        libraryOf(user).progressOf(bookId).addBookmark();
    }
    // 阅读进度百分比
    int progressPercent(User user, String bookId) {
        Book b = catalog.get(bookId);
        return libraryOf(user).progressOf(bookId).percent(b.totalPages);
    }
    // 取用户的书库，没有就建一个
    private Library libraryOf(User user) {
        return libraries.computeIfAbsent(user.id, k -> new Library(user));
    }
}
public class Kindle {
    // smoke: 下载一本 200 页的书，翻 49 页到第 50 页 = 25%
    public static void main(String[] args) {
        KindleService kindle = new KindleService();
        kindle.addBook(new Book("b1", "SICP", BookFormat.EPUB, 200));
        User zed = new User("zed", "Zed");
        kindle.download(zed, "b1");
        for (int i = 0; i < 49; i++) {
            kindle.nextPage(zed, "b1");
        }
        kindle.addBookmark(zed, "b1");
        System.out.println("progress=" + kindle.progressPercent(zed, "b1") + "%");
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- Book / User / Library / ReadingProgress 分离建模
- ReadingProgress.advance 末页钳制 + percent
- Library.progressOf 取进度（不用两级裸 Map）

### 只讲不写（口头扩展，标准答案见下）

- 多设备进度同步（最后写入者赢 / 按时间戳合并）
- 真实格式解析用 Factory 造 Parser，接口统一翻页
- 笔记/划线/查词典
- 离线下载与 DRM 只提一句

## 只讲不写 · 面试标准答案

### 1. 多设备进度同步（最后写入者赢 / 按时间戳合并）

**Talk track（30–60 秒，照着说）**：“Each device keeps reading progress locally and syncs when online. Every progress record carries an updated-at timestamp and a device id; on sync, the server keeps the newest record per user and book, which is last-writer-wins. Bookmarks merge as a union so neither device loses them. The failure mode to avoid is a stale device coming back online and overwriting newer progress, which the timestamp comparison prevents.”

关键签名（被要求写，先落这几行）：

```java
void push(String userId, String bookId, ReadingProgress p, long updatedAt);
ReadingProgress pull(String userId, String bookId);
```

- **核心不变量 / 并发 / 一致性**：进度按 (user,book) 合并、时间戳新者赢；书签取并集不丢；旧设备上线不能覆盖新进度。
- **扩展路径（被追问时先写哪几行）**：先写：ReadingProgress 加 updatedAt 字段，push 时与服务端现值比时间戳，大者覆盖 currentPage、bookmarks addAll 取并集。
- **与核心代码的接点**：接点：KindleService.nextPage/addBookmark 更新 updatedAt；打开/退出阅读时调 SyncService.push/pull。

### 2. 真实格式解析用 Factory 造 Parser，接口统一翻页

**Talk track（30–60 秒，照着说）**：“EPUB, MOBI, and PDF parse completely differently, but the reading flow only needs page count and render-this-page. So I define a FormatParser interface with those two operations, one implementation per format, and a factory that picks by the book's format enum. Adding AZW3 later is one new parser plus one factory branch; KindleService and progress logic never change. The parser is also where reflowable formats convert locations to pages.”

关键签名（被要求写，先落这几行）：

```java
interface FormatParser { int pageCount(Book b); String render(Book b, int page); }
FormatParser parserFor(BookFormat format);
```

- **核心不变量 / 并发 / 一致性**：阅读流程只依赖 FormatParser 接口；格式差异封在实现内；新格式只加实现+工厂分支，不改服务层。
- **扩展路径（被追问时先写哪几行）**：先写 FormatParser 接口 + parserFor 的 switch 骨架（EPUB/MOBI/PDF 各返回对应实现），实现类先抛 UnsupportedOperationException 占位说明。
- **与核心代码的接点**：接点：KindleService.download 时按 book.format 取 parser 算 totalPages；nextPage 渲染时经 parser.render。

### 3. 笔记/划线/查词典

**Talk track（30–60 秒，照着说）**：“Notes and highlights belong to the user-data layer, same as progress: keyed by user and book, anchored to a location in the text rather than a page number, because reflow changes pagination. Each note stores the anchor, the highlighted text snapshot, and the comment, so it still displays even if the book is re-rendered. Dictionary lookup is a read-only service call on the selected word and does not touch reading state at all.”

关键签名（被要求写，先落这几行）：

```java
void addNote(String userId, String bookId, int location, String text);
List<Note> listNotes(String userId, String bookId);
String define(String word);
```

- **核心不变量 / 并发 / 一致性**：笔记锚点用 location/百分比不用页码；笔记与进度同属 (user,book) 数据、互不覆盖；查词是只读旁路。
- **扩展路径（被追问时先写哪几行）**：先写 Note 类（location/text/createdAt）+ NoteStore 的 Map<user, Map<book, List<Note>>> 与 addNote/listNotes。
- **与核心代码的接点**：接点：与 ReadingProgress 并列存放在用户书库层；KindleService 新增 addNote 委托 NoteStore。

### 4. 离线下载与 DRM 只提一句

**Talk track（30–60 秒，照着说）**：“Offline reading means the book file and progress live on device, with sync reconciling later, which the timestamp merge already handles. DRM is a licensing layer: the downloaded file is encrypted and the device holds a license key tied to the purchasing account, checked at open time. I would name both, state where they attach, and move on, because neither changes the core modeling of catalog versus per-user progress.”

关键签名（被要求写，先落这几行）：

```java
void downloadOffline(String userId, String bookId);
boolean checkLicense(String userId, String bookId);
```

- **核心不变量 / 并发 / 一致性**：离线进度靠时间戳合并、不能丢；DRM 校验在打开书时、与阅读进度解耦；未授权设备不能打开已购书。
- **扩展路径（被追问时先写哪几行）**：先写 checkLicense 骨架：查 libraryOf(user).progressOf(bookId) 是否存在（已购）→ 返回布尔；downloadOffline 复用 download 并标记本地缓存。
- **与核心代码的接点**：接点：KindleService.download 前加 checkLicense；离线标记加在 ReadingProgress 或设备本地存储层。

## Dry run

上架 SICP（200 页），User zed download 后翻 49 页 → advance 到第 50 页，加书签；progressPercent = 50×100/200 = 25%。输出 progress=25%。

## Follow-up 速答（文字 + 示例代码）

### Q：进度为什么不直接放 Book 里？

A：同一本书被一万个用户读，进度是每人一份的。放 Book 里等于全站共用一个页码——(user, book) 复合键建模是这题的核心考点。

```java
// 进度不放 Book 里：User → Library → 每书一份进度
private final Map<String, Library> libraries = new HashMap<>();
ReadingProgress progressOf(User user, String bookId) {
    return libraryOf(user).progressOf(bookId);
}
// Book 只存共享书目信息，currentPage/bookmarks 在 ReadingProgress
```

### Q：翻页按页码在重排版格式下有问题？

A：EPUB 是流式排版，页码随字号变。真实 Kindle 用 location/百分比定位。本版用页码是简化口径，要主动说明并给出百分比方案。

```java
// 重排版格式用百分比/location 定位，不用页码
int progressPercent(User user, String bookId) {
    ReadingProgress p = libraryOf(user).progressOf(bookId);
    Book b = catalog.get(bookId);
    return p.percent(b.totalPages);
}
// EPUB 字号变化页码就变，百分比/location 跨设备稳定
```

### Q：多设备进度冲突怎么合并？

A：每份进度带 updatedAt，同步时取较新者；想更细可以取 max(位置) 并保留两端书签的并集。

```java
// 多设备冲突：ReadingProgress 需加 updatedAt 字段，新者赢、书签取并集
void merge(ReadingProgress local, ReadingProgress remote) {
    if (remote.updatedAt > local.updatedAt) {
        local.currentPage = remote.currentPage;
        local.updatedAt = remote.updatedAt;
    }
    local.bookmarks.addAll(remote.bookmarks);
}
```

### Q：新格式 AZW3 怎么加？

A：枚举加一项 + 新增一个 Parser 实现（Factory 选），阅读流程不变；解析器只讲不写，接口先留出来。

```java
// 新格式 AZW3：枚举加一项 + 新 Parser 实现，阅读流程不变
FormatParser parserFor(BookFormat format) {
    return switch (format) {
        case EPUB -> new EpubParser();
        case MOBI -> new MobiParser();
        case PDF -> new PdfParser();
        case AZW3 -> new Azw3Parser();
    };
}
```

## 翻车点

- 把 currentPage 放进 Book
- 用户只剩 userId 字符串、书库是 Map<String, Map<...>> 两级裸 Map
- 书签只存一个整数而不是集合
- 花时间写格式解析，进度模型反而没建
