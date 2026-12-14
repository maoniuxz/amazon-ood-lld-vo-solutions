# 16. Unix File Search

- **时间预算**：设计+编码约 20 分钟（核心代码 115 行）
- **Pattern / 关键词**：Composite
- **核心 Java 源码**：[`src/FileSearch.java`](../src/FileSearch.java)

> **这题的灵魂**：条件即对象：每个条件一个 Criteria 类，And/OrCriteria 把条件组合成树（Composite 落在条件侧）

## 澄清问题

- 搜索条件有哪些：名字、大小、扩展名、时间？
- 条件之间是 AND 还是也要 OR/NOT？
- 目录本身算不算命中？要不要跟随软链接？
- 文件系统是真实磁盘还是内存树？

**默认假设（问不到就按这个走）**：内存树；条件 AND 组合；只命中文件不命中目录；软链接只讲不写。

## 核心 API

- `boolean matches(FileNode node)（SearchCriteria）`
- `List search(FileNode root, SearchCriteria criteria)`

## 精简类设计

- FileNode — name / size / isDir / children + isFile()
- SearchCriteria — 条件接口
- NameCriteria / MinSizeCriteria / ExtensionCriteria — 叶子条件
- AndCriteria / OrCriteria — 组合条件（Composite）
- FileSearcher — DFS + 路径收集

## UML 类图

完整 UML 类图 · 带连接线（类 9 个：实线框真写 8 · 虚线框只讲 1）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% FileNode：真写
    class FileNode {
        name
        sizeBytes
        isDir
        children
        isFile()
    }
    cssClass "FileNode" write
    %% SearchCriteria：真写
    class SearchCriteria {
        <<interface>>
        matches(node)
    }
    cssClass "SearchCriteria" write
    %% NameCriteria：真写
    class NameCriteria {
        matches()
    }
    cssClass "NameCriteria" write
    %% MinSizeCriteria：真写
    class MinSizeCriteria {
        matches()
    }
    cssClass "MinSizeCriteria" write
    %% ExtensionCriteria：真写
    class ExtensionCriteria {
        matches()
    }
    cssClass "ExtensionCriteria" write
    %% AndCriteria：真写
    class AndCriteria {
        parts
        matches()
    }
    cssClass "AndCriteria" write
    %% OrCriteria：真写
    class OrCriteria {
        parts
        matches(node)
    }
    cssClass "OrCriteria" write
    %% FileSearcher：真写
    class FileSearcher {
        search(root, criteria)
    }
    cssClass "FileSearcher" write
    %% NotCriteria：只讲不写
    class NotCriteria {
        matches()
    }
    cssClass "NotCriteria" talk
    FileNode "1" *-- "0..*" FileNode : 组合，目录持有子节点（自关联）
    SearchCriteria "1" <|.. "1" NameCriteria : 实现，实现条件接口
    SearchCriteria "1" <|.. "1" MinSizeCriteria : 实现，实现条件接口
    SearchCriteria "1" <|.. "1" ExtensionCriteria : 实现，实现条件接口
    SearchCriteria "1" <|.. "1" AndCriteria : 实现，实现条件接口
    AndCriteria "1" *-- "1..*" SearchCriteria : 组合，持有子条件（Composite 落点）
    SearchCriteria "1" <|.. "1" OrCriteria : 实现，实现条件接口
    FileSearcher "1" ..> "1" SearchCriteria : 依赖，遍历时委托条件判断
    SearchCriteria "1" <|.. "1" NotCriteria : 实现，实现条件接口（只讲）
    NotCriteria "1" *-- "1" SearchCriteria : 组合，包装一个子条件（只讲）
    FileSearcher "1" ..> "1" FileNode : 依赖，遍历文件树
    OrCriteria "1" *-- "1..*" SearchCriteria : 组合，持有子条件（Composite 落点）
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `FileNode` | class | 真写 | 树节点 | name \| sizeBytes \| isDir \| children \| isFile() | 文件与目录统一节点（isDir 标记） |
| `SearchCriteria` | interface | 真写 | 条件接口 | matches(node) | 一个条件只管一件事 |
| `NameCriteria` | class | 真写 | 叶子条件 | matches() | 名字含关键词 |
| `MinSizeCriteria` | class | 真写 | 叶子条件 | matches() | 大小不小于阈值 |
| `ExtensionCriteria` | class | 真写 | 叶子条件 | matches() | 扩展名匹配 |
| `AndCriteria` | class | 真写 | Composite 组合 | parts \| matches() | 全部子条件满足才命中，可再嵌套 |
| `OrCriteria` | class | 真写 | Composite | parts \| matches(node) | 任一子条件满足即命中 |
| `FileSearcher` | class | 真写 | 遍历器 | search(root, criteria) | DFS 遍历 + 路径收集 |
| `NotCriteria` | class | 只讲不写 | 只讲：组合条件 | matches() | 取反包装一个子条件 |

### UML 连接线关系清单

- FileNode ◆—— FileNode（1→0..*）：组合，目录持有子节点（自关联）
- NameCriteria ——▷ SearchCriteria（1→1）：实现，实现条件接口
- MinSizeCriteria ——▷ SearchCriteria（1→1）：实现，实现条件接口
- ExtensionCriteria ——▷ SearchCriteria（1→1）：实现，实现条件接口
- AndCriteria ——▷ SearchCriteria（1→1）：实现，实现条件接口
- AndCriteria ◆—— SearchCriteria（1→1..*）：组合，持有子条件（Composite 落点）
- OrCriteria ——▷ SearchCriteria（1→1）：实现，实现条件接口
- FileSearcher - - -> SearchCriteria（1→1）：依赖，遍历时委托条件判断
- NotCriteria ——▷ SearchCriteria（1→1）：实现，实现条件接口（只讲）
- NotCriteria ◆—— SearchCriteria（1→1）：组合，包装一个子条件（只讲）
- FileSearcher - - -> FileNode（1→1）：依赖，遍历文件树
- OrCriteria ◆—— SearchCriteria（1→1..*）：组合，持有子条件（Composite 落点）

## 核心 Java 代码（115 行）

源文件：[`src/FileSearch.java`](../src/FileSearch.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
// 文件节点：目录和文件统一成树（Composite 的简化：一个类 + isDir 标记）
class FileNode {
    final String name;
    final long sizeBytes;
    final boolean isDir;
    final List<FileNode> children = new ArrayList<>();
    FileNode(String name, long sizeBytes, boolean isDir) {
        this.name = name;
        this.sizeBytes = sizeBytes;
        this.isDir = isDir;
    }
    void add(FileNode child) {
        children.add(child);
    }
    // 是否是文件（只有文件参与条件判断）
    boolean isFile() {
        return !isDir;
    }
}
// 搜索条件接口：每个条件只管一件事，可自由组合
interface SearchCriteria {
    boolean matches(FileNode node);
}
class NameCriteria implements SearchCriteria {
    private final String keyword;
    NameCriteria(String keyword) {
        this.keyword = keyword.toLowerCase();
    }
    // 名字包含关键词（不区分大小写）
    public boolean matches(FileNode node) {
        return node.name.toLowerCase().contains(keyword);
    }
}
class MinSizeCriteria implements SearchCriteria {
    private final long minBytes;
    MinSizeCriteria(long minBytes) {
        this.minBytes = minBytes;
    }
    // 文件大小不小于阈值
    public boolean matches(FileNode node) {
        return node.sizeBytes >= minBytes;
    }
}
class ExtensionCriteria implements SearchCriteria {
    private final String ext;
    ExtensionCriteria(String ext) {
        this.ext = ext.startsWith(".") ? ext.toLowerCase() : "." + ext.toLowerCase();
    }
    // 扩展名匹配（带点比较，防 app.logx 误命中 .log）
    public boolean matches(FileNode node) {
        return node.name.toLowerCase().endsWith(ext);
    }
}
// 组合条件：全部子条件都满足才算命中（Composite 落在条件侧）
class AndCriteria implements SearchCriteria {
    private final List<SearchCriteria> parts;
    AndCriteria(List<SearchCriteria> parts) {
        this.parts = parts;
    }
    public boolean matches(FileNode node) {
        for (SearchCriteria c : parts) {
            if (!c.matches(node)) {
                return false;
            }
        }
        return true;
    }
}
// 组合条件：任一子条件满足即命中，和 And 对称
class OrCriteria implements SearchCriteria {
    private final List<SearchCriteria> parts;
    OrCriteria(List<SearchCriteria> parts) {
        this.parts = parts;
    }
    public boolean matches(FileNode node) {
        for (SearchCriteria c : parts) {
            if (c.matches(node)) {
                return true;
            }
        }
        return false;
    }
}
class FileSearcher {
    // DFS 遍历整棵树，只对文件判断条件，收集命中路径
    List<String> search(FileNode root, SearchCriteria criteria) {
        List<String> result = new ArrayList<>();
        walk(root, "/" + root.name, criteria, result);
        return result;
    }
    private void walk(FileNode node, String path, SearchCriteria criteria, List<String> out) {
        if (node.isFile() && criteria.matches(node)) {
            out.add(path);
        }
        for (FileNode child : node.children) {
            walk(child, path + "/" + child.name, criteria, out);
        }
    }
}
public class FileSearch {
    // smoke: AND 找名字含 log 且 >= 1KB；OR 找 .txt 或 >= 1KB
    public static void main(String[] args) {
        FileNode root = new FileNode("root", 0, true);
        root.add(new FileNode("app.log", 2048, false));
        root.add(new FileNode("notes.txt", 100, false));
        FileNode sub = new FileNode("var", 0, true);
        sub.add(new FileNode("error.log", 512, false));
        root.add(sub);
        SearchCriteria and = new AndCriteria(List.of(new NameCriteria("log"), new MinSizeCriteria(1024)));
        System.out.println(new FileSearcher().search(root, and));
        SearchCriteria or = new OrCriteria(List.of(new ExtensionCriteria("txt"), new MinSizeCriteria(1024)));
        System.out.println(new FileSearcher().search(root, or));
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- FileNode 树 + FileSearcher 的 DFS
- 三个叶子 Criteria
- And/OrCriteria 的组合判断

### 只讲不写（口头扩展，标准答案见下）

- NotCriteria 同样再加一个类（OrCriteria 已真写）
- 真实磁盘实现：java.nio.file.Files.walk 替换内存树
- 软链接环路检测（visited inode 集合）
- 大目录并行遍历与结果流式返回

## 只讲不写 · 面试标准答案

### 1. NotCriteria 同样再加一个类（OrCriteria 已真写）

**Talk track（30–60 秒，照着说）**：“NOT is the same Composite move as AND and OR, which are already in the core code: it implements SearchCriteria and wraps a single child criterion, negating its result. Because the searcher only knows the interface, expressions like name contains report AND NOT extension tmp compose freely. The design point to say out loud is that boolean algebra over criteria costs one small class per operator and zero changes to traversal.”

关键签名（被要求写，先落这几行）：

```java
class NotCriteria implements SearchCriteria { public boolean matches(FileNode n) { /* 取反子条件 */ } }
class NotCriteria implements SearchCriteria { public boolean matches(FileNode n) { return !child.matches(n); } }
```

- **核心不变量 / 并发 / 一致性**：组合条件与叶子同接口可任意嵌套；NOT 只包一个子条件；短路求值（OR 首真即返、AND 首假即返）。
- **扩展路径（被追问时先写哪几行）**：OrCriteria 已真写；先写 NotCriteria 存单个 child 取反，构造方式与 And/OrCriteria 对齐。
- **与核心代码的接点**：接点：调用方组装条件树时 new NotCriteria(child)；FileSearcher.search 签名不变。

### 2. 真实磁盘实现：java.nio.file.Files.walk 替换内存树

**Talk track（30–60 秒，照着说）**：“Against a real disk, the in-memory FileNode tree becomes a stream from Files.walk, and each Path is adapted to the same attributes the criteria read: name, size, extension, is-directory. The criteria and composition logic do not change at all; only the traversal source changes. I would also handle IOException per entry, skipping unreadable directories instead of failing the whole search, which is how find behaves.”

关键签名（被要求写，先落这几行）：

```java
Stream<Path> walk(Path root);
boolean matchesPath(SearchCriteria c, Path p);
```

- **核心不变量 / 并发 / 一致性**：条件逻辑与遍历来源解耦；单个目录读失败跳过不中断全搜索；流必须关闭（try-with-resources）。
- **扩展路径（被追问时先写哪几行）**：先写 searchOnDisk：try (Stream<Path> s = Files.walk(root)) 过滤 criteria 适配判断后收集路径字符串。
- **与核心代码的接点**：接点：FileSearcher 新增 searchOnDisk(Path, SearchCriteria)；SearchCriteria 接口可加 Path 适配层或把 Path 转 FileNode。

### 3. 软链接环路检测（visited inode 集合）

**Talk track（30–60 秒，照着说）**：“Symbolic links can create cycles: a directory linking to its own ancestor makes naive recursion infinite. The defense is tracking visited real paths or file keys, inode identity, and skipping directories already seen. Files.walk does not follow links by default, which is the safe default; if following is required, the visited set is mandatory. I would state the default explicitly because it is a correctness and security boundary.”

关键签名（被要求写，先落这几行）：

```java
Set<Object> visitedFileKeys = new HashSet<>();
// 入目录前：if (!visited.add(fileKey)) skip;
```

- **核心不变量 / 并发 / 一致性**：每个真实目录最多遍历一次；默认不跟随软链接；跟随模式必须带 visited 防环。
- **扩展路径（被追问时先写哪几行）**：先写 walk 改造：递归进子目录前用 node 的 realPath/fileKey 查 visited，已在集合则跳过。
- **与核心代码的接点**：接点：FileSearcher.walk 增加 visited 参数；FileNode 需带 realPath 或 fileKey 字段（真实磁盘版由 Path 提供）。

### 4. 大目录并行遍历与结果流式返回

**Talk track（30–60 秒，照着说）**：“For huge trees, collecting all results before returning wastes memory and latency. I would stream results through a consumer or iterator so callers see matches as they are found, and parallelize traversal with a work-stealing pool over subdirectories when the tree is wide. The trade-off is ordering: parallel results arrive unordered, so if sorted output matters, collect and sort, or accept the cost explicitly.”

关键签名（被要求写，先落这几行）：

```java
void searchStreaming(FileNode root, SearchCriteria c, Consumer<String> onMatch);
// 并行版：ForkJoinPool 按子目录拆任务
```

- **核心不变量 / 并发 / 一致性**：流式返回不囤积全部结果；并行遍历结果无序要明说；回调异常不能拖垮遍历线程池。
- **扩展路径（被追问时先写哪几行）**：先写 searchStreaming：walk 命中即 onMatch.accept(path) 不建列表；并行版把子目录提交 ForkJoinTask 递归。
- **与核心代码的接点**：接点：FileSearcher.search 保留收集版，新增流式版共用 walk 核心；criteria 判断不变。

## Dry run

树：/root 下 app.log(2048)、notes.txt(100)，/root/var 下 error.log(512)。AND 条件 = 名字含 log 且 ≥1024B → 只命中 /root/app.log；OR 条件 = .txt 或 ≥1024B → 命中 /root/app.log 与 /root/notes.txt。输出 [/root/app.log] 与 [/root/app.log, /root/notes.txt]。

## Follow-up 速答（文字 + 示例代码）

### Q：Composite 体现在哪？

A：AndCriteria 和叶子条件实现同一个 SearchCriteria 接口，组合条件里可以再嵌组合条件，调用方无感——这就是 Composite：整体和部分同接口。本题它落在条件侧而不是文件树侧，要说清楚。

```java
// Composite 落点：AndCriteria 与叶子同接口，可再嵌组合
class AndCriteria implements SearchCriteria {
    private final List<SearchCriteria> parts;
    AndCriteria(List<SearchCriteria> parts) {
        this.parts = parts;
    }
    public boolean matches(FileNode node) {
        return parts.stream().allMatch(p -> p.matches(node));
    }
}
```

### Q：加一个 OR 条件要改哪里？

A：本版 OrCriteria 已真写（任一子条件满足即命中），search 和已有条件零改动。NOT 同理一个 NotCriteria 包一层。

```java
// OR 条件已真写：OrCriteria 任一满足即命中，search 零改动
class OrCriteria implements SearchCriteria {
    private final List<SearchCriteria> parts;
    OrCriteria(List<SearchCriteria> parts) {
        this.parts = parts;
    }
    public boolean matches(FileNode node) {
        return parts.stream().anyMatch(p -> p.matches(node));
    }
}
```

### Q：文件树为什么不用 Composite 建两个类？

A：File/Directory 双类也是经典写法，但本题查询逻辑的复杂度在条件侧；FileNode 用 isDir 标记足够，省下的行数给条件组合。两种都行，讲清取舍即可。

```java
// FileNode 单类 + isDir 标记：查询复杂度在条件侧，不在树侧
class FileNode {
    final String name;
    final long sizeBytes;
    final boolean isDir;
    final List<FileNode> children = new ArrayList<>();
}
// 双类 File/Directory 也行，讲清取舍：省行数给条件组合
```

### Q：真实 find 还要防什么？

A：软链接成环会无限递归，要记 visited 的真实路径/inode；权限不足的目录要跳过并记录而不是整棵搜索失败。

```java
// 防软链接环路：FileNode 需加 realPath 字段，visited 记真实路径
void walk(FileNode node, String path, SearchCriteria c, List<String> out, Set<String> visited) {
    if (node.isDir && !visited.add(node.realPath)) {
        return;
    }
    if (!node.isDir && c.matches(node)) {
        out.add(path);
    }
    for (FileNode child : node.children) {
        walk(child, path + "/" + child.name, c, out, visited);
    }
}
```

## 翻车点

- 把所有条件写进一个 Search 类的 if 链
- 目录也参与条件判断，结果混进目录
- 不提 Composite 落点，或硬说文件树是 Composite 却写不出组合语义
