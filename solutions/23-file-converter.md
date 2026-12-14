# 23. File Converter（Bonus）

- **时间预算**：设计+编码约 22 分钟（核心代码 103 行）
- **Pattern / 关键词**：图 + BFS / 无 GoF
- **核心 Java 源码**：[`src/FileConverter.java`](../src/FileConverter.java)

> **这题的灵魂**：口径不变：没有合适的 GoF pattern——格式是图的节点、转换器是边，findPath 用 BFS 找最短链，canConvert 先问能不能转

## 澄清问题

- 有哪些格式、哪些能直接互转？
- 多跳转换有损耗，要最少跳数还是最高质量？
- 转换失败怎么办？
- 文件大小和处理方式：内存还是流式？

**默认假设（问不到就按这个走）**：最少跳数优先（BFS）；失败抛异常；小文件内存处理，流式只讲不写。

## 核心 API

- `void register(Converter c)`
- `boolean canConvert(String from, String to)`
- `List findPath(String from, String to)`
- `byte[] convert(byte[] input, String from, String to)`

## 精简类设计

- Converter — 接口：from / to / convert（格式用 String 是有意取舍：开放集合，枚举会写死插件格式）
- PrefixConverter — 示例实现（前缀模拟转码）
- ConverterGraph — 邻接表 + BFS + cameFrom 回溯 + canConvert()

## UML 类图

完整 UML 类图 · 带连接线（类 6 个：实线框真写 3 · 虚线框只讲 3）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% Converter：真写
    class Converter {
        <<interface>>
        from()
        to()
        convert()
    }
    cssClass "Converter" write
    %% PrefixConverter：真写
    class PrefixConverter {
        from()
        to()
        convert()
    }
    cssClass "PrefixConverter" write
    %% ConverterGraph：真写
    class ConverterGraph {
        edges
        register(c)
        canConvert(from, to)
        findPath(from, to)
        convert(input, from, to)
    }
    cssClass "ConverterGraph" write
    %% WeightedEdge：只讲不写
    class WeightedEdge {
        cost
        qualityLoss
    }
    cssClass "WeightedEdge" talk
    %% PluginLoader：只讲不写
    class PluginLoader {
        loadAll()
    }
    cssClass "PluginLoader" talk
    %% StreamConverter：只讲不写
    class StreamConverter {
        <<interface>>
        convertStream(in, out)
    }
    cssClass "StreamConverter" talk
    Converter "1" <|.. "1" PrefixConverter : 实现，实现转换器接口
    Converter "1" <|.. "1" StreamConverter : 实现，扩展接口（只讲）
    ConverterGraph "1" *-- "0..*" Converter : 组合，邻接表持有全部边
    ConverterGraph "1" ..> "1" PluginLoader : 依赖，启动时批量注册（只讲）
    ConverterGraph "1" ..> "1" WeightedEdge : 依赖，带权选路时读边权（只讲）
    WeightedEdge "1" --> "1" Converter : 关联，带权转换边（只讲）
    PluginLoader "1" ..> "0..*" Converter : 依赖，扫描注册转换器（只讲）
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `Converter` | interface | 真写 | 图边接口 | from() \| to() \| convert() | 一条直接转换边 |
| `PrefixConverter` | class | 真写 | 示例实现 | from() \| to() \| convert() | 前缀模拟转码，真实实现替换此处 |
| `ConverterGraph` | class | 真写 | 图 + BFS | edges \| register(c) \| canConvert(from, to) \| findPath(from, to) \| convert(input, from, to) | 邻接表存边，BFS 找最短链，cameFrom 回溯 |
| `WeightedEdge` | class | 只讲不写 | 只讲：带权边 | cost \| qualityLoss | 按损耗选路时 BFS 换 Dijkstra |
| `PluginLoader` | class | 只讲不写 | 只讲：插件注册 | loadAll() | 启动扫描配置/插件自动注册转换器 |
| `StreamConverter` | interface | 只讲不写 | 只讲：流式转换 | convertStream(in, out) | 大文件流式处理，不整文件进内存 |

### UML 连接线关系清单

- PrefixConverter ——▷ Converter（1→1）：实现，实现转换器接口
- StreamConverter ——▷ Converter（1→1）：实现，扩展接口（只讲）
- ConverterGraph ◆—— Converter（1→0..*）：组合，邻接表持有全部边
- ConverterGraph - - -> PluginLoader（1→1）：依赖，启动时批量注册（只讲）
- ConverterGraph - - -> WeightedEdge（1→1）：依赖，带权选路时读边权（只讲）
- WeightedEdge —— Converter（1→1）：关联，带权转换边（只讲）
- PluginLoader - - -> Converter（1→0..*）：依赖，扫描注册转换器（只讲）

## 核心 Java 代码（103 行）

源文件：[`src/FileConverter.java`](../src/FileConverter.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
// 口径：这题没有合适的 GoF pattern，本质是格式图 + BFS 最短转换链
// 格式用 String 是有意取舍：格式集合开放（插件注册），枚举会写死
interface Converter {
    String from();
    String to();
    byte[] convert(byte[] input);
}
// 示例转换器：用加前缀模拟真实转码，面试时说明真实实现替换这里
class PrefixConverter implements Converter {
    private final String from;
    private final String to;
    PrefixConverter(String from, String to) {
        this.from = from;
        this.to = to;
    }
    public String from() {
        return from;
    }
    public String to() {
        return to;
    }
    public byte[] convert(byte[] input) {
        byte[] header = ("[" + from + "->" + to + "]").getBytes();
        byte[] out = Arrays.copyOf(header, header.length + input.length);
        System.arraycopy(input, 0, out, header.length, input.length);
        return out;
    }
}
class ConverterGraph {
    private final Map<String, List<Converter>> edges = new HashMap<>();
    // 注册一条直接转换边
    void register(Converter c) {
        edges.computeIfAbsent(c.from(), k -> new ArrayList<>()).add(c);
    }
    // 是否存在转换路径（先问能不能转，再真正转）
    boolean canConvert(String from, String to) {
        try {
            findPath(from, to);
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }
    // 找最短转换链：BFS，返回要依次执行的转换器
    List<Converter> findPath(String from, String to) {
        if (from.equals(to)) {
            return List.of();
        }
        Map<String, Converter> cameFrom = new HashMap<>(); // 格式 -> 到达它的转换器
        Map<String, String> prevFormat = new HashMap<>();
        Deque<String> queue = new ArrayDeque<>();
        queue.add(from);
        cameFrom.put(from, null);
        while (!queue.isEmpty()) {
            String cur = queue.poll();
            for (Converter c : edges.getOrDefault(cur, List.of())) {
                if (cameFrom.containsKey(c.to())) {
                    continue;
                }
                cameFrom.put(c.to(), c);
                prevFormat.put(c.to(), cur);
                if (c.to().equals(to)) {
                    return rebuild(cameFrom, prevFormat, from, to);
                }
                queue.add(c.to());
            }
        }
        throw new IllegalStateException("no conversion path " + from + " -> " + to);
    }
    // 从终点沿 cameFrom 回溯出正序链
    private List<Converter> rebuild(Map<String, Converter> cameFrom, Map<String, String> prevFormat,
                                    String from, String to) {
        LinkedList<Converter> path = new LinkedList<>();
        String cur = to;
        while (!cur.equals(from)) {
            path.addFirst(cameFrom.get(cur));
            cur = prevFormat.get(cur);
        }
        return path;
    }
    // 执行转换：沿链依次转码
    byte[] convert(byte[] input, String from, String to) {
        byte[] data = input;
        for (Converter c : findPath(from, to)) {
            data = c.convert(data);
        }
        return data;
    }
}
public class FileConverter {
    // smoke: docx -> pdf -> png 两跳完成，反向无路径
    public static void main(String[] args) {
        ConverterGraph graph = new ConverterGraph();
        graph.register(new PrefixConverter("docx", "pdf"));
        graph.register(new PrefixConverter("pdf", "png"));
        graph.register(new PrefixConverter("docx", "html"));
        byte[] out = graph.convert("hello".getBytes(), "docx", "png");
        System.out.println(new String(out));
        System.out.println("pathLen=" + graph.findPath("docx", "png").size());
        System.out.println("canConvertBack=" + graph.canConvert("png", "docx"));
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- ConverterGraph 的邻接表注册
- BFS + cameFrom/prevFormat 记录前驱
- canConvert 先判可达，convert 沿链依次执行

### 只讲不写（口头扩展，标准答案见下）

- 边带权重（质量损耗/耗时）时 BFS 换 Dijkstra
- 大文件流式转换与临时文件管理
- 转换器插件化注册（SPI/配置发现）
- 环路与不可达的处理（本版靠 visited 防环）

## 只讲不写 · 面试标准答案

### 1. 边带权重（质量损耗/耗时）时 BFS 换 Dijkstra

**Talk track（30–60 秒，照着说）**：“Once edges carry costs, quality loss or conversion time, fewest hops is no longer best. The graph stays, but path-finding becomes Dijkstra: a priority queue over formats by accumulated cost, relaxing edges until the target is settled. The came-from reconstruction is identical. I would name the trigger explicitly: uniform edge cost means BFS, weighted cost means Dijkstra, and picking wrong gives a valid but suboptimal chain.”

关键签名（被要求写，先落这几行）：

```java
List<Converter> findCheapestPath(String from, String to);
// PriorityQueue 按累计 cost 扩展，cameFrom 回溯同 BFS
```

- **核心不变量 / 并发 / 一致性**：边权非负（损耗/耗时）Dijkstra 才成立；已 settled 节点不再更新；回溯链与最优代价一致。
- **扩展路径（被追问时先写哪几行）**：先写 Dijkstra 骨架：dist Map + PriorityQueue，弹出最小 dist 格式，逐边 relax 并记 cameFrom。
- **与核心代码的接点**：接点：ConverterGraph 新增 findCheapestPath 与 findPath 并列；WeightedEdge 提供 cost，Converter 接口可加 cost() 默认 1。

### 2. 大文件流式转换与临时文件管理

**Talk track（30–60 秒，照着说）**：“Loading whole files into memory breaks on large inputs, so converters should stream: read chunks from an InputStream, transform, write to an OutputStream, chaining streams through the path. Intermediate results go to temp files or piped streams, and temp files must be cleaned up in a finally block even on failure. The graph and path logic are unchanged; only the edge execution model changes from byte arrays to streams.”

关键签名（被要求写，先落这几行）：

```java
void convertStream(InputStream in, OutputStream out, String from, String to);
// 沿链逐段流式转码，临时文件 finally 清理
```

- **核心不变量 / 并发 / 一致性**：内存占用与文件大小无关（分块处理）；临时文件失败也清理；流式链中途失败不产出半成品冒充成功。
- **扩展路径（被追问时先写哪几行）**：先写 StreamConverter 接口 convertStream(in,out)，ConverterGraph.convertStream 沿 findPath 链逐段接力临时文件。
- **与核心代码的接点**：接点：新增 StreamConverter 扩展 Converter；ConverterGraph.convert 保留小文件版，大文件走 convertStream。

### 3. 转换器插件化注册（SPI/配置发现）

**Talk track（30–60 秒，照着说）**：“Hard-coding registrations does not scale to dozens of formats. With Java SPI or a config file, converters are discovered at startup: ServiceLoader loads every Converter implementation on the classpath and registers it into the graph. Adding a format becomes dropping in a jar, no graph code changes. The graph is built once at startup and read-only afterwards, which also makes concurrent conversion safe without locks.”

关键签名（被要求写，先落这几行）：

```java
void loadAll(ConverterGraph graph);
// ServiceLoader.load(Converter.class).forEach(graph::register)
```

- **核心不变量 / 并发 / 一致性**：图启动时构建、运行期只读（天然线程安全）；插件加载失败要隔离不能拖垮全部格式；重复边注册要去重或明确覆盖规则。
- **扩展路径（被追问时先写哪几行）**：先写 PluginLoader.loadAll：ServiceLoader 遍历 Converter 逐个 graph.register，单个失败 catch 后记录跳过。
- **与核心代码的接点**：接点：启动时 PluginLoader.loadAll(graph) 替代手动 register；ConverterGraph.register 不变。

### 4. 环路与不可达的处理（本版靠 visited 防环）

**Talk track（30–60 秒，照着说）**：“Conversion graphs naturally contain cycles, docx to pdf to docx, so traversal must track visited formats or it loops forever; the came-from map doubles as that visited set. Unreachable targets are the other case: BFS exhausts the reachable component and reports no path, which should be a clear error naming both formats, not a hang or a partial conversion. Both behaviors fall out of standard BFS bookkeeping.”

关键签名（被要求写，先落这几行）：

```java
List<Converter> findPath(String from, String to);
// cameFrom 兼作 visited 防环；队列耗尽抛 no conversion path
```

- **核心不变量 / 并发 / 一致性**：每个格式最多入队一次（visited）；不可达明确报错不挂死；同格式转换返回空链直接透传。
- **扩展路径（被追问时先写哪几行）**：先写 BFS 骨架：cameFrom.containsKey 跳过已访，队列空仍未达目标抛 IllegalStateException。
- **与核心代码的接点**：接点：即 ConverterGraph.findPath 现实现；convert 调用前先 findPath 校验可达再执行。

## Dry run

注册边 docx→pdf、pdf→png、docx→html。convert(hello, docx, png)：BFS 找到 docx→pdf→png（2 跳），依次执行输出带两层前缀标记的内容，pathLen=2；canConvert(png, docx) 无反向路径返回 false。

## Follow-up 速答（文字 + 示例代码）

### Q：为什么说这题没有 GoF pattern？

A：硬套的话 Chain of Responsibility 形状有点像，但链是线性的、这里是图且要最短路径。识别出「这是图问题」比背 pattern 更重要——完整版的口径就是 graph + BFS、无 GoF，面试时理直气壮地讲。

```java
// 无 GoF：这是图 + BFS 最短链，不是线性责任链
List<Converter> findPath(String from, String to) {
    Map<String, Converter> cameFrom = new HashMap<>();
    Deque<String> queue = new ArrayDeque<>(List.of(from));
    cameFrom.put(from, null);
    while (!queue.isEmpty()) {
        String cur = queue.poll();
        for (Converter c : edges.getOrDefault(cur, List.of())) {
            if (cameFrom.putIfAbsent(c.to(), c) == null) queue.add(c.to());
        }
    }
    return rebuild(cameFrom, from, to);
}
```

### Q：BFS 为什么保证最少跳数？

A：BFS 按层扩展，第一次到达目标时的路径跳数最少。前提是每条边代价相同；代价不同（按损耗）就要换 Dijkstra 并说明为什么。

```java
// BFS 按层扩展保证最少跳数；边代价不同换 Dijkstra
while (!queue.isEmpty()) {
    String cur = queue.poll();
    for (Converter c : edges.getOrDefault(cur, List.of())) {
        if (cameFrom.containsKey(c.to())) {
            continue;
        }
        cameFrom.put(c.to(), c);
        prevFormat.put(c.to(), cur);
        queue.add(c.to());
    }
}
// 第一次到达目标即最少跳数，前提是每条边代价相同
```

### Q：路径怎么回溯出来的？

A：BFS 时用 cameFrom 记每个格式是被哪条边到达的，到达目标后从终点倒着走回起点，再翻转成正序链——和 DP 路径回溯是同一个套路。

```java
// cameFrom 回溯：从终点倒走回起点，再翻转成正序链
LinkedList<Converter> path = new LinkedList<>();
String cur = to;
while (!cur.equals(from)) {
    path.addFirst(cameFrom.get(cur));
    cur = prevFormat.get(cur);
}
return path;
// 与 DP 路径回溯同套路：记前驱、倒走、翻转
```

### Q：转换器很多时注册表怎么维护？

A：启动时扫描配置/插件目录自动注册，图只在启动时构建、运行期只读，天然线程安全；热更新才需要考虑换图的一致性。

```java
// 注册表维护：启动时插件扫描自动注册，图运行期只读
void loadAll(ConverterGraph graph) {
    for (Converter c : ServiceLoader.load(Converter.class)) {
        graph.register(c);
    }
}
// 图只在启动构建，运行期只读天然线程安全；热更新才需换图一致性
```

## 翻车点

- 硬套 Chain/Strategy 等 pattern 名，讲不出图结构
- BFS 不记前驱，只返回跳数拿不到路径
- 不防环，格式图有环时死循环
