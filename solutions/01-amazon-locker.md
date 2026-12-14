# 01. Amazon Locker

- **时间预算**：设计+编码约 20 分钟（核心代码 92 行）
- **Pattern / 关键词**：状态/枚举 / 原子 claim
- **核心 Java 源码**：[`src/Locker.java`](../src/Locker.java)

> **这题的灵魂**：包裹是实体（Package），柜子用 canFit(pkg) 一句话判断能不能装；deliver 的「找柜+占用」必须是一个原子动作

## 澄清问题

- 柜子有几种尺寸？包裹尺寸和柜子尺寸是同一套等级吗？
- 取件凭什么凭证：取件码、包裹号还是订单号？
- 柜子满了怎么办：报错、排队还是推荐附近站点？
- 包裹超时未取要不要处理？

**默认假设（问不到就按这个走）**：三档尺寸同等级；凭包裹号取件；满了直接抛异常；超时清理只讲不写。

## 核心 API

- `String deliver(Package pkg)`
- `String pickup(String packageId)`
- `void addLocker(LockerUnit locker)`
- `boolean canFit(Package pkg)（LockerUnit）`

## 精简类设计

- LockerSize — 枚举，ordinal 天然表达大小顺序
- Package — 包裹实体：id / size
- LockerUnit — 一个柜子：id / size / pkg（null=空）+ canFit()
- LockerService — 柜子池 + deliver / pickup，findBestLocker 做 best-fit

## UML 类图

完整 UML 类图 · 带连接线（类 7 个：实线框真写 4 · 虚线框只讲 3）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% LockerSize：真写
    class LockerSize {
        <<enumeration>>
        ordinal()
    }
    cssClass "LockerSize" write
    %% Package：真写
    class Package {
        id
        size
    }
    cssClass "Package" write
    %% LockerUnit：真写
    class LockerUnit {
        id
        size
        pkg
        canFit(pkg)
        isFree()
    }
    cssClass "LockerUnit" write
    %% LockerService：真写
    class LockerService {
        deliver(pkg)
        pickup(packageId)
        findBestLocker(pkg)
    }
    cssClass "LockerService" write
    %% PickupCodeStore：只讲不写
    class PickupCodeStore {
        <<interface>>
        issueCode()
        verify(code)
    }
    cssClass "PickupCodeStore" talk
    %% NotificationService：只讲不写
    class NotificationService {
        <<interface>>
        notifyPickupReady()
    }
    cssClass "NotificationService" talk
    %% ExpiryCleaner：只讲不写
    class ExpiryCleaner {
        cleanExpired()
    }
    cssClass "ExpiryCleaner" talk
    LockerService "1" *-- "1..*" LockerUnit : 组合，服务持有全部柜子
    LockerService "1" ..> "1" PickupCodeStore : 依赖，投递成功后发取件码（只讲）
    LockerService "1" ..> "1" NotificationService : 依赖，到柜/超时时发通知（只讲）
    ExpiryCleaner "1" ..> "1" LockerService : 依赖，定时调用释放过期柜子（只讲）
    LockerUnit "1" --> "1" LockerSize : 关联，每个柜子有一个尺寸等级
    ExpiryCleaner "1" ..> "1" NotificationService : 依赖，清退前通知（只讲）
    LockerUnit "1" --> "0..1" Package : 关联，柜中包裹
    Package "1" --> "1" LockerSize : 关联，包裹尺寸
    LockerService "1" ..> "1" Package : 依赖，deliver 入参
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `LockerSize` | enum | 真写 | 尺寸等级 | ordinal() 比较大小 | 包裹与柜子共用同一套等级 |
| `Package` | class | 真写 | 实体 | id \| size | 包裹实体，尺寸随包裹走 |
| `LockerUnit` | class | 真写 | 实体 | id \| size \| pkg \| canFit(pkg) \| isFree() | 一个柜子，pkg 为 null 表示空闲 |
| `LockerService` | class | 真写 | 服务/原子 claim | deliver(pkg) \| pickup(packageId) \| findBestLocker(pkg) | 柜子池，deliver 的找柜+占用是原子动作 |
| `PickupCodeStore` | interface | 只讲不写 | 只讲：凭证存储 | issueCode() \| verify(code) | 取件码生成与校验，生产用随机码+哈希存 |
| `NotificationService` | interface | 只讲不写 | 只讲：通知 | notifyPickupReady() | 包裹到柜后通知收件人 |
| `ExpiryCleaner` | class | 只讲不写 | 只讲：定时清理 | cleanExpired() | 超时未取的包裹清退与二次通知 |

### UML 连接线关系清单

- LockerService ◆—— LockerUnit（1→1..*）：组合，服务持有全部柜子
- LockerService - - -> PickupCodeStore（1→1）：依赖，投递成功后发取件码（只讲）
- LockerService - - -> NotificationService（1→1）：依赖，到柜/超时时发通知（只讲）
- ExpiryCleaner - - -> LockerService（1→1）：依赖，定时调用释放过期柜子（只讲）
- LockerUnit —— LockerSize（1→1）：关联，每个柜子有一个尺寸等级
- ExpiryCleaner - - -> NotificationService（1→1）：依赖，清退前通知（只讲）
- LockerUnit —— Package（1→0..1）：关联，柜中包裹
- Package —— LockerSize（1→1）：关联，包裹尺寸
- LockerService - - -> Package（1→1）：依赖，deliver 入参

## 核心 Java 代码（92 行）

源文件：[`src/Locker.java`](../src/Locker.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
// 尺寸等级：包裹只能进 >= 自己尺寸的柜子
enum LockerSize { SMALL, MEDIUM, LARGE }
// 包裹是核心实体：有编号也有尺寸，不能只传一个 String
class Package {
    final String id;
    final LockerSize size;
    Package(String id, LockerSize size) {
        this.id = id;
        this.size = size;
    }
}

class LockerUnit {
    final String id;
    final LockerSize size;
    Package pkg; // null = 空闲
    LockerUnit(String id, LockerSize size) {
        this.id = id;
        this.size = size;
    }
    // 柜子是否空闲
    boolean isFree() {
        return pkg == null;
    }
    // 核心判断：空闲且尺寸够大，才能装下这个包裹
    boolean canFit(Package p) {
        return isFree() && size.ordinal() >= p.size.ordinal();
    }
    // 占用柜子（调用前必须先 canFit）
    void assign(Package p) {
        pkg = p;
    }
    // 释放柜子，返回取走的包裹
    Package release() {
        Package p = pkg;
        pkg = null;
        return p;
    }
}

class LockerService {
    private final List<LockerUnit> lockers = new ArrayList<>();
    // 注册一个柜子
    void addLocker(LockerUnit locker) {
        lockers.add(locker);
    }
    // 投递：找最小的能装下的柜子，原子占用
    synchronized String deliver(Package pkg) {
        LockerUnit best = findBestLocker(pkg);
        if (best == null) {
            throw new IllegalStateException("no locker available");
        }
        best.assign(pkg);
        return best.id;
    }
    // best-fit 扫描：能装下的里面选最小的，不浪费大柜
    private LockerUnit findBestLocker(Package pkg) {
        LockerUnit best = null;
        for (LockerUnit l : lockers) {
            if (!l.canFit(pkg)) {
                continue;
            }
            if (best == null || l.size.ordinal() < best.size.ordinal()) {
                best = l;
            }
        }
        return best;
    }
    // 取件：凭包裹号找到柜子并释放
    synchronized String pickup(String packageId) {
        for (LockerUnit l : lockers) {
            if (l.pkg != null && packageId.equals(l.pkg.id)) {
                l.release();
                return l.id;
            }
        }
        throw new IllegalArgumentException("package not found");
    }
}

public class Locker {
    // smoke: 投递两个包裹再取走一个
    public static void main(String[] args) {
        LockerService svc = new LockerService();
        svc.addLocker(new LockerUnit("L1", LockerSize.SMALL));
        svc.addLocker(new LockerUnit("L2", LockerSize.LARGE));
        System.out.println(svc.deliver(new Package("PKG-1", LockerSize.SMALL)));
        System.out.println(svc.deliver(new Package("PKG-2", LockerSize.MEDIUM)));
        System.out.println(svc.pickup("PKG-1"));
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- Package + LockerUnit.canFit(pkg) 核心判断
- deliver 的 best-fit 扫描（最小够用）
- pickup 按包裹号释放

### 只讲不写（口头扩展，标准答案见下）

- 取件码生成与校验（随机码 + 哈希存）
- 超时未取的定时清理与通知
- 多站点选站、柜子故障标记
- 分布式部署时用 DB 唯一约束防并发抢柜

## 只讲不写 · 面试标准答案

### 1. 取件码生成与校验（随机码 + 哈希存）

**Talk track（30–60 秒，照着说）**：“In production I would not use the package id as the credential. On delivery, the service generates a long random code, stores only its hash together with the locker id and an expiry, and sends the plain code to the customer. Pickup verifies the hash, checks expiry, and counts failed attempts, so a leaked database does not leak usable codes and brute force gets rate-limited and locked out.”

关键签名（被要求写，先落这几行）：

```java
String issueCode(String packageId, String lockerId);
boolean verify(String code, String lockerId);
```

- **核心不变量 / 并发 / 一致性**：明文码只出现一次（发给用户时），库里只存哈希；码与柜子+包裹绑定且有过期；校验失败计数，超限锁定该柜。
- **扩展路径（被追问时先写哪几行）**：被要求写时先写：SecureRandom 生成 8 位码 → MessageDigest 哈希 → 存 Map<codeHash, LockerId+expiry>，verify 时重算哈希比对。
- **与核心代码的接点**：接点：LockerService.deliver 成功占用后调 issueCode；pickup 改为先 verify 再释放柜子。

### 2. 超时未取的定时清理与通知

**Talk track（30–60 秒，照着说）**：“I would run a periodic cleaner that scans occupied lockers whose pickup deadline has passed. For each one it first sends a reminder, and after a grace period it releases the locker and marks the package for return to the carrier. The key point is that releasing must go through the same synchronized path as pickup, so the cleaner can never free a locker that was just picked up.”

关键签名（被要求写，先落这几行）：

```java
int cleanExpired(long nowMillis);
// 返回本轮清退的包裹数
```

- **核心不变量 / 并发 / 一致性**：清退与取件互斥（同一把锁/同一条件更新）；先通知、后清退；清退后包裹状态可追踪（退回而非消失）。
- **扩展路径（被追问时先写哪几行）**：先写骨架：遍历 lockers，pkg!=null 且 deadline<now 的收集起来，在 synchronized 块内逐个置空并记录退回清单。
- **与核心代码的接点**：接点：ExpiryCleaner 定时调用 LockerService 新增的 releaseExpired(now)；deliver 时给 LockerUnit 记 deadline 字段。

### 3. 多站点选站、柜子故障标记

**Talk track（30–60 秒，照着说）**：“With multiple sites, I would add a LockerSite above the current service: each site owns its lockers, and delivery first picks a site by distance and availability of the needed size, then runs the same best-fit claim inside that site. A faulty locker gets an out-of-service flag, and the claim scan simply skips it, so maintenance never requires changing the allocation logic.”

关键签名（被要求写，先落这几行）：

```java
LockerSite pickSite(Location at, LockerSize size);
void markOutOfService(String lockerId);
```

- **核心不变量 / 并发 / 一致性**：故障柜永不被分配；选站只看「该尺寸是否有空柜」，不预留跨站状态；站内 claim 仍是原子动作。
- **扩展路径（被追问时先写哪几行）**：先写：LockerUnit 加 boolean outOfService，deliver 扫描加一条件跳过；再写 Site 列表按距离排序后逐个试 deliver。
- **与核心代码的接点**：接点：LockerService 升为单站实现，上层 SiteRouter 持有多个 LockerService；deliver 签名加站点参数或由路由层决定。

### 4. 分布式部署时用 DB 唯一约束防并发抢柜

**Talk track（30–60 秒，照着说）**：“The synchronized block only works inside one JVM. In a distributed deployment the claim becomes a conditional update in the database: update the locker row set package id where id equals the candidate and package id is null. If exactly one row changes, I won the locker; if zero, someone else took it and I retry the next best fit. The invariant stays the same, only the mechanism moves from a lock to the database.”

关键签名（被要求写，先落这几行）：

```java
int claimInDb(String lockerId, String packageId);
// UPDATE ... SET package_id=? WHERE id=? AND package_id IS NULL
```

- **核心不变量 / 并发 / 一致性**：一个柜子同时最多一个包裹，由 DB 条件更新保证；失败必须重试次优柜，不能报错了事；重试有上限防活锁。
- **扩展路径（被追问时先写哪几行）**：先写：候选柜按 best-fit 排序成列表，循环 claimInDb，返回 1 即成功，全部失败才抛 no locker。
- **与核心代码的接点**：接点：替换 LockerService.deliver 内部的 synchronized 占用段，扫描与排序逻辑不变。

## Dry run

站点有 SMALL 的 L1、LARGE 的 L2。deliver(Package PKG-1, SMALL) → canFit 命中 L1、L2，best-fit 选 L1（不浪费大柜）；deliver(PKG-2, MEDIUM) → L1 已占 canFit 为 false，只能进 L2；pickup(PKG-1) → L1 释放，pkg 置 null。输出 L1 / L2 / L1。

## Follow-up 速答（文字 + 示例代码）

### Q：为什么用 best-fit 而不是 first-fit？

A：大柜是稀缺资源，first-fit 会让小包裹占掉大柜，后来的大包裹无柜可用。best-fit 按 ordinal 找最小够用的，代价是 O(n) 扫描，柜子数量级下完全可接受。

```java
// best-fit：扫描时保留「最小够用」的空柜，而不是第一个空柜
LockerUnit best = null;
for (LockerUnit l : lockers) {
    if (l.canFit(pkg)) {
        if (best == null || l.size.ordinal() < best.size.ordinal()) {
            best = l;
        }
    }
}
```

### Q：两个快递员同时投递会抢同一个柜子吗？

A：deliver 加 synchronized，「检查空闲 + 占用」在同一临界区，不会双占。真实系统里换成 DB 的 UPDATE ... WHERE package_id IS NULL 靠行锁/乐观锁保证。

```java
// 并发抢柜：synchronized 让「查空闲 + 占用」成为一个原子动作
synchronized String deliver(Package pkg) {
    LockerUnit best = findBestLocker(pkg);
    if (best == null) {
        throw new IllegalStateException("no locker available");
    }
    best.assign(pkg);
    return best.id;
}
// 分布式版把占用换成：UPDATE locker SET package_id=? WHERE id=? AND package_id IS NULL
```

### Q：取件码被暴力试怎么办？

A：取件码要够长随机、校验失败计数限流、过期失效；本版用包裹号是简化口径，面试时主动说明这一点。

```java
// 取件码防暴力：失败计数 + 锁定（字段加在 LockerService 上）
private final Map<String, Integer> failedAttempts = new HashMap<>();
boolean verifyPickup(String lockerId, String code) {
    if (failedAttempts.getOrDefault(lockerId, 0) >= 5) {
        return false;
    }
    boolean ok = codeStore.verify(code, lockerId);
    if (!ok) {
        failedAttempts.merge(lockerId, 1, Integer::sum);
    }
    return ok;
}
```

### Q：柜子数量很大时扫描太慢？

A：按尺寸分桶维护空闲集合（如 EnumMap<Size, Set<Locker>>），deliver 只查 ≥ 目标尺寸的桶，接近 O(1)。

```java
// 按尺寸分桶：deliver 只查 >= 目标尺寸的桶，接近 O(1)
private final EnumMap<LockerSize, Deque<LockerUnit>> freeBySize = new EnumMap<>(LockerSize.class);
LockerUnit claimFromBucket(LockerSize pkgSize) {
    for (LockerSize s : LockerSize.values()) {
        if (s.ordinal() >= pkgSize.ordinal() && !freeBySize.get(s).isEmpty()) {
            return freeBySize.get(s).pollFirst();
        }
    }
    return null;
}
```

## 翻车点

- 只写 first-fit 不提大柜浪费
- 没有 Package 类，包裹只剩 String + 尺寸参数，尺寸判断散在 deliver 里
- deliver 分两步（先查后占）不讲并发原子性
- 把超时/通知/多站点全写进去，核心反而没写完
