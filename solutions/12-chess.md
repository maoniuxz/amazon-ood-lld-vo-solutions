# 12. Chess

- **时间预算**：设计+编码约 25 分钟（大题：六种走法 + isLegalMove 是核心，将军/胜负只讲）（核心代码 132 行）
- **Pattern / 关键词**：多态/模板 / 只写核心
- **核心 Java 源码**：[`src/Chess.java`](../src/Chess.java)

> **这题的灵魂**：分工：Piece 只管几何走法（含兵），Board 管路径阻挡，Game 用 isLegalMove 管完整合法性；将军/将死只讲

## 澄清问题

- 要支持哪些棋子？兵的升变、吃过路兵要不要？
- 要不要判将军/将死/和棋？
- 人人对战还是人机？
- 坐标怎么表示？

**默认假设（问不到就按这个走）**：写六种棋子基本走法含兵首步两格（升变/吃过路兵只讲）；将军将死只讲不写；双人对战；二维数组坐标。

## 核心 API

- `boolean isValidMove(Board b, int r1, int c1, int r2, int c2)（Piece）`
- `boolean pathClear(int r1, int c1, int r2, int c2)（Board）`
- `boolean isLegalMove(int r1, int c1, int r2, int c2)（ChessGame）`
- `boolean move(int r1, int c1, int r2, int c2)（ChessGame）`

## 精简类设计

- Color — WHITE / BLACK
- Piece — 抽象基类（color / isValidMove）
- Rook / Knight / Bishop / Queen / King / Pawn — 六种几何规则（兵含首步两格）
- Board — 8×8 网格 + pathClear / isInside / isEmpty
- ChessGame — 轮次 + isLegalMove 校验 + move 编排

## UML 类图

完整 UML 类图 · 带连接线（类 12 个：实线框真写 10 · 虚线框只讲 2）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% Color：真写
    class Color {
        <<enumeration>>
        WHITE
        BLACK
    }
    cssClass "Color" write
    %% Piece：真写
    class Piece {
        <<abstract>>
        color
        isValidMove(b, r1, c1, r2, c2)
    }
    cssClass "Piece" write
    %% Rook：真写
    class Rook {
        isValidMove()
    }
    cssClass "Rook" write
    %% Knight：真写
    class Knight {
        isValidMove()
    }
    cssClass "Knight" write
    %% Bishop：真写
    class Bishop {
        isValidMove()
    }
    cssClass "Bishop" write
    %% Queen：真写
    class Queen {
        isValidMove()
    }
    cssClass "Queen" write
    %% King：真写
    class King {
        isValidMove()
    }
    cssClass "King" write
    %% Pawn：真写
    class Pawn {
        isValidMove()
    }
    cssClass "Pawn" write
    %% Board：真写
    class Board {
        grid
        pathClear()
        isInside(r, c)
        isEmpty(r, c)
    }
    cssClass "Board" write
    %% ChessGame：真写
    class ChessGame {
        board
        turn
        isLegalMove()
        move()
    }
    cssClass "ChessGame" write
    %% Move：只讲不写
    class Move {
        from
        to
        captured
    }
    cssClass "Move" talk
    %% CheckDetector：只讲不写
    class CheckDetector {
        isInCheck(color)
        isMate(color)
    }
    cssClass "CheckDetector" talk
    Piece "1" <|-- "1" Rook : 继承，继承基类
    Piece "1" <|-- "1" Knight : 继承，继承基类
    Piece "1" <|-- "1" Bishop : 继承，继承基类
    Piece "1" <|-- "1" Queen : 继承，继承基类
    Piece "1" <|-- "1" King : 继承，继承基类
    Piece "1" <|-- "1" Pawn : 继承，继承基类
    ChessGame "1" *-- "1" Board : 组合，持棋盘
    Board "1" o-- "0..32" Piece : 聚合，棋盘格引用棋子
    Piece "1" --> "1" Color : 关联，棋子归属一方
    ChessGame "1" ..> "1" CheckDetector : 依赖，落子后判胜负（只讲）
    ChessGame "1" *-- "0..*" Move : 组合，棋谱历史（只讲）
    Move "1" o-- "0..1" Piece : 聚合，记录被吃棋子（只讲）
    CheckDetector "1" ..> "1" Board : 依赖，扫描棋盘判将军（只讲）
    ChessGame "1" ..> "0..32" Piece : 依赖，落子校验棋子走法
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `Color` | enum | 真写 | 一方 | WHITE \| BLACK | 轮次与归属 |
| `Piece` | abstract class | 真写 | 多态基类 | color \| isValidMove(b, r1, c1, r2, c2) | 棋子基类：子类只答几何走法 |
| `Rook` | class | 真写 | Piece 实现 | isValidMove() | 车：直线 + 路径检查 |
| `Knight` | class | 真写 | Piece 实现 | isValidMove() | 马：走日，不受阻挡 |
| `Bishop` | class | 真写 | Piece 实现 | isValidMove() | 象：斜线 + 路径检查 |
| `Queen` | class | 真写 | Piece 实现 | isValidMove() | 后：直线或斜线 |
| `King` | class | 真写 | Piece 实现 | isValidMove() | 王：一格 |
| `Pawn` | class | 真写 | Piece 子类 | isValidMove(...) | 直行不吃、斜吃、首步两格 |
| `Board` | class | 真写 | 棋盘 | grid \| pathClear(...) \| isInside(r, c) \| isEmpty(r, c) | 占用状态与路径判断归棋盘管 |
| `ChessGame` | class | 真写 | 服务/编排 | board \| turn \| isLegalMove(...) \| move(...) | 轮次校验与落子编排 |
| `Move` | class | 只讲不写 | 只讲：棋谱记录 | from \| to \| captured | 悔棋与棋谱回放（命令模式） |
| `CheckDetector` | class | 只讲不写 | 只讲：胜负判定 | isInCheck(color) \| isMate(color) | 将军/将死判定，复用 isValidMove |

### UML 连接线关系清单

- Rook ——▷ Piece（1→1）：继承，继承基类
- Knight ——▷ Piece（1→1）：继承，继承基类
- Bishop ——▷ Piece（1→1）：继承，继承基类
- Queen ——▷ Piece（1→1）：继承，继承基类
- King ——▷ Piece（1→1）：继承，继承基类
- Pawn ——▷ Piece（1→1）：继承，继承基类
- ChessGame ◆—— Board（1→1）：组合，持棋盘
- Board ◇—— Piece（1→0..32）：聚合，棋盘格引用棋子
- Piece —— Color（1→1）：关联，棋子归属一方
- ChessGame - - -> CheckDetector（1→1）：依赖，落子后判胜负（只讲）
- ChessGame ◆—— Move（1→0..*）：组合，棋谱历史（只讲）
- Move ◇—— Piece（1→0..1）：聚合，记录被吃棋子（只讲）
- CheckDetector - - -> Board（1→1）：依赖，扫描棋盘判将军（只讲）
- ChessGame - - -> Piece（1→0..32）：依赖，落子校验棋子走法

## 核心 Java 代码（132 行）

源文件：[`src/Chess.java`](../src/Chess.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
enum Color { WHITE, BLACK }
// 棋子基类：子类只回答「几何上能不能这样走」，吃子/将军由 Board 判断
abstract class Piece {
    final Color color;
    Piece(Color color) {
        this.color = color;
    }
    // 从 (r1,c1) 到 (r2,c2) 的走法是否合法（滑动棋子还要查路径阻挡）
    abstract boolean isValidMove(Board b, int r1, int c1, int r2, int c2);
}
class Rook extends Piece {
    Rook(Color c) { super(c); }
    public boolean isValidMove(Board b, int r1, int c1, int r2, int c2) {
        return (r1 == r2 || c1 == c2) && b.pathClear(r1, c1, r2, c2);
    }
}
class Knight extends Piece {
    Knight(Color c) { super(c); }
    public boolean isValidMove(Board b, int r1, int c1, int r2, int c2) {
        int dr = Math.abs(r1 - r2);
        int dc = Math.abs(c1 - c2);
        return (dr == 2 && dc == 1) || (dr == 1 && dc == 2);
    }
}
class Bishop extends Piece {
    Bishop(Color c) { super(c); }
    public boolean isValidMove(Board b, int r1, int c1, int r2, int c2) {
        return Math.abs(r1 - r2) == Math.abs(c1 - c2) && b.pathClear(r1, c1, r2, c2);
    }
}
class Queen extends Piece {
    Queen(Color c) { super(c); }
    public boolean isValidMove(Board b, int r1, int c1, int r2, int c2) {
        boolean straight = r1 == r2 || c1 == c2;
        boolean diagonal = Math.abs(r1 - r2) == Math.abs(c1 - c2);
        return (straight || diagonal) && b.pathClear(r1, c1, r2, c2);
    }
}
class King extends Piece {
    King(Color c) { super(c); }
    public boolean isValidMove(Board b, int r1, int c1, int r2, int c2) {
        return Math.max(Math.abs(r1 - r2), Math.abs(c1 - c2)) == 1;
    }
}
// 兵：直行不吃、斜行才吃、首步可走两格（升变/吃过路兵只讲）
class Pawn extends Piece {
    Pawn(Color c) { super(c); }
    // 白兵向上（行号减小），黑兵向下
    public boolean isValidMove(Board b, int r1, int c1, int r2, int c2) {
        int dir = color == Color.WHITE ? -1 : 1;
        int startRow = color == Color.WHITE ? 6 : 1;
        Piece target = b.grid[r2][c2];
        if (c1 == c2 && target == null) {
            if (r2 == r1 + dir) {
                return true;
            }
            return r1 == startRow && r2 == r1 + 2 * dir && b.isEmpty(r1 + dir, c1);
        }
        return Math.abs(c2 - c1) == 1
            && r2 == r1 + dir
            && target != null
            && target.color != color;
    }
}
class Board {
    final Piece[][] grid = new Piece[8][8];
    // 坐标是否在棋盘内
    boolean isInside(int r, int c) {
        return r >= 0 && r < 8 && c >= 0 && c < 8;
    }
    // 某格是否为空
    boolean isEmpty(int r, int c) {
        return grid[r][c] == null;
    }
    // 起终点之间的格子是否全空（不含终点）
    boolean pathClear(int r1, int c1, int r2, int c2) {
        int dr = Integer.signum(r2 - r1);
        int dc = Integer.signum(c2 - c1);
        int r = r1 + dr;
        int c = c1 + dc;
        while (r != r2 || c != c2) {
            if (grid[r][c] != null) {
                return false;
            }
            r += dr;
            c += dc;
        }
        return true;
    }
}
class ChessGame {
    final Board board = new Board();
    Color turn = Color.WHITE;
    // 完整合法性：越界 -> 轮次 -> 有子 -> 终点非己方 -> 几何走法
    boolean isLegalMove(int r1, int c1, int r2, int c2) {
        if (!board.isInside(r1, c1) || !board.isInside(r2, c2)) {
            return false;
        }
        Piece p = board.grid[r1][c1];
        if (p == null || p.color != turn) {
            return false;
        }
        Piece target = board.grid[r2][c2];
        if (target != null && target.color == turn) {
            return false;
        }
        return p.isValidMove(board, r1, c1, r2, c2);
    }
    // 走一步：合法才落子并换边（将军/送王判定只讲不写）
    boolean move(int r1, int c1, int r2, int c2) {
        if (!isLegalMove(r1, c1, r2, c2)) {
            return false;
        }
        board.grid[r2][c2] = board.grid[r1][c1];
        board.grid[r1][c1] = null;
        turn = turn == Color.WHITE ? Color.BLACK : Color.WHITE;
        return true;
    }
}
public class Chess {
    // smoke: 白兵首步两格、黑马跳、白车直行，三步都合法
    public static void main(String[] args) {
        ChessGame game = new ChessGame();
        game.board.grid[6][4] = new Pawn(Color.WHITE);
        game.board.grid[7][1] = new Knight(Color.BLACK);
        game.board.grid[0][0] = new Rook(Color.WHITE);
        System.out.println(game.move(6, 4, 4, 4));
        System.out.println(game.move(7, 1, 5, 2));
        System.out.println(game.move(0, 0, 0, 5));
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- Piece 基类 + 六个子类的 isValidMove（含兵）
- Board.pathClear 的步进扫描
- ChessGame.isLegalMove 五步校验编排

### 只讲不写（口头扩展，标准答案见下）

- 兵的升变、吃过路兵（基本走法已真写）为什么单独复杂
- 将军判定：试走后看王是否被攻击，将死/逼和
- 不能送王：isLegalMove 还差将军一层（试走回滚）
- 棋谱记录与悔棋（命令模式存 Move）

## 只讲不写 · 面试标准答案

### 1. 兵的升变、吃过路兵（基本走法已真写）为什么单独复杂

**Talk track（30–60 秒，照着说）**：“The pawn is the only piece whose move and capture differ, whose direction depends on color, and which carries state: the initial double step, promotion on the last rank, and en passant which depends on the opponent's previous move. That last one means legality is not a function of the board alone; the game must remember the last move. The basic pawn move, including the initial double step, is in the core code; promotion and en passant are the parts I would describe rather than rush.”

关键签名（被要求写，先落这几行）：

```java
void promote(Pawn pawn, Piece chosen); // 升变骨架
    boolean canEnPassant(Pawn pawn, Move lastMove); // 吃过路兵看上一步
}
```

- **核心不变量 / 并发 / 一致性**：兵直走不吃、斜走必吃；首步两格需中间格空；升变必选一子不能停留为兵；吃过路兵只在紧接着的一步有效。
- **扩展路径（被追问时先写哪几行）**：基本走法已在核心代码；被追问先写升变：兵到末行时 move 里把 grid 格换成所选子；吃过路兵需 ChessGame 记 lastMove。
- **与核心代码的接点**：接点：Pawn 已真写；升变与吃过路兵需 ChessGame.move 额外处理（换子/删被吃兵）。

### 2. 将军判定：试走后看王是否被攻击，将死/逼和

**Talk track（30–60 秒，照着说）**：“Check detection reuses what we already have: find the king, then ask whether any opposing piece has a valid move onto the king's square, using the same isValidMove and pathClear. Checkmate is check plus no legal move that escapes it, and stalemate is no legal move without check. Legal here must include the cannot-expose-your-king rule, so move generation and check detection are mutually dependent and must be designed together.”

关键签名（被要求写，先落这几行）：

```java
boolean isInCheck(Board b, Color color);
boolean isMate(Board b, Color color);
boolean hasAnyLegalMove(Board b, Color color);
```

- **核心不变量 / 并发 / 一致性**：将军判定复用 isValidMove 不另写攻击逻辑；将死=被将军且无合法步；逼和=未被将军但无合法步，判和。
- **扩展路径（被追问时先写哪几行）**：先写 isInCheck：定位王 → 遍历敌子 → 任一 isValidMove 到王格返回 true；isMate 再叠加 hasAnyLegalMove 取反。
- **与核心代码的接点**：接点：ChessGame.move 落子后调 CheckDetector 判对方状态；Board 提供遍历棋子的入口。

### 3. 不能送王：isLegalMove 还差将军一层（试走回滚）

**Talk track（30–60 秒，照着说）**：“Geometric legality is not full legality: a move that leaves your own king in check is illegal, for example moving a pinned piece. The standard implementation is simulate and rollback: apply the move on the board, test whether your king is attacked, and undo if so. That requires move application to be reversible, including restoring any captured piece, which is another reason to record moves as objects.”

关键签名（被要求写，先落这几行）：

```java
// 本版 isLegalMove 已含越界/轮次/几何校验，末尾加：
// 试走 -> isInCheck(自己) -> 回滚
```

- **核心不变量 / 并发 / 一致性**：任何落子后己方王不能处于被将军状态；试走必须完全可逆（含被吃子恢复）；校验失败棋盘状态不变。
- **扩展路径（被追问时先写哪几行）**：在现有 isLegalMove 末尾加试走：保存 target 子 → 移动 → isInCheck(turn) → 恢复两格 → 返回取反结果。
- **与核心代码的接点**：接点：ChessGame.isLegalMove 几何校验通过后、返回前插入试走判将军；复用 CheckDetector.isInCheck。

### 4. 棋谱记录与悔棋（命令模式存 Move）

**Talk track（30–60 秒，照着说）**：“Recording each move as an object, from, to, and the captured piece, gives undo, replay, and notation almost for free. Undo pops the last move, moves the piece back, and restores the captured piece and the turn. This is the Command pattern in miniature. The captured piece field is the detail people forget, and without it undo cannot restore the board exactly.”

关键签名（被要求写，先落这几行）：

```java
record Move(int r1, int c1, int r2, int c2, Piece captured) {}
void undo();
```

- **核心不变量 / 并发 / 一致性**：Move 必须记被吃子才能精确回滚；悔棋后轮次翻回；棋谱与棋盘状态始终一致（同进同退）。
- **扩展路径（被追问时先写哪几行）**：先写 Move 记录类，ChessGame.move 成功后 history.add(new Move(...))；undo 弹栈恢复 grid 两格与 turn。
- **与核心代码的接点**：接点：ChessGame 持有 Deque<Move> history；move 落子段记录，新增 undo 与之对称。

## Dry run

白兵在 (6,4)，黑马在 (7,1)，白车在 (0,0)。move(6,4 → 4,4)：兵首步两格、中间格空 → true；move(7,1 → 5,2)：马走日 → true；move(0,0 → 0,5)：轮到白方，车直行无阻 → true。输出 true / true / true。

## Follow-up 速答（文字 + 示例代码）

### Q：为什么 pathClear 放在 Board 而不是 Piece 里？

A：路径上有没有子是棋盘的状态，不是棋子的知识。Piece 只回答几何形状，Board 回答占用情况，Game 负责编排——三层分工是这题的评分主线。

```java
// pathClear 归 Board：路径占用是棋盘状态，不是棋子知识
boolean pathClear(int r1, int c1, int r2, int c2) {
    int dr = Integer.signum(r2 - r1);
    int dc = Integer.signum(c2 - c1);
    int r = r1 + dr;
    int c = c1 + dc;
    while (r != r2 || c != c2) {
        if (grid[r][c] != null) return false;
        r += dr;
        c += dc;
    }
    return true;
}
```

### Q：怎么判断将军？

A：走完一步后，找对方王的位置，遍历己方所有棋子看任一能否合法吃到王。判定函数复用 isValidMove 即可，不需要新逻辑。

```java
// 判断将军：遍历敌子看能否合法吃到王，复用 isValidMove
boolean isInCheck(Board b, Color color) {
    int[] king = findKing(b, color);
    for (int r = 0; r < 8; r++) {
        for (int c = 0; c < 8; c++) {
            Piece p = b.grid[r][c];
            if (p != null && p.color != color && p.isValidMove(b, r, c, king[0], king[1])) {
                return true;
            }
        }
    }
    return false;
}
```

### Q：「不能送王」怎么实现？

A：试走 → 判自己王是否被攻击 → 被攻击就回滚。所以 move 要支持模拟落子与撤销，或在副本棋盘上验证。

```java
// 不能送王：试走 -> 判自己王是否被攻击 -> 回滚
Piece moving = board.grid[r1][c1];
Piece captured = board.grid[r2][c2];
board.grid[r2][c2] = moving;
board.grid[r1][c1] = null;
boolean exposesKing = isInCheck(board, turn);
board.grid[r1][c1] = moving;
board.grid[r2][c2] = captured;
if (exposesKing) {
    return false;
}
```

### Q：兵为什么最难？

A：兵是唯一走法和吃法不同、方向与颜色相关、还有首步/升变/吃过路兵四种特例的棋子。本版把基本走法+首步两格真写，升变/吃过路兵只讲，是时间与完整度的取舍。

```java
// 兵最难：走吃不同 + 方向与颜色相关（骨架示意）
class Pawn extends Piece {
    Pawn(Color color) {
        super(color);
    }
    public boolean isValidMove(Board b, int r1, int c1, int r2, int c2) {
        int dir = color == Color.WHITE ? -1 : 1;
        boolean straight = c1 == c2 && r2 - r1 == dir && b.grid[r2][c2] == null;
        boolean capture = Math.abs(c2 - c1) == 1 && r2 - r1 == dir && b.grid[r2][c2] != null;
        return straight || capture;
    }
}
```

## 翻车点

- 把所有棋子写进一个大 switch
- 兵完全缺席（六种棋子只写五种还不说明）
- move 不查越界，坐标出界直接崩
- 硬写将军/将死把时间耗光，走法反而没写完
