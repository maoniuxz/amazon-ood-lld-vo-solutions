# 20. Tic-Tac-Toe

- **时间预算**：设计+编码约 15 分钟（核心代码 113 行）
- **Pattern / 关键词**：规则建模
- **核心 Java 源码**：[`src/TicTacToe.java`](../src/TicTacToe.java)

> **这题的灵魂**：判胜只查经过落子点的四条线，O(n) 不要全盘扫；Player 是实体，isValidMove 先校验再落子判胜

## 澄清问题

- 棋盘固定 3×3 还是 N×N？
- 人人还是人机？要不要 AI？
- 连成几子算赢（五子棋式）？
- 要不要悔棋/计分？

**默认假设（问不到就按这个走）**：N×N 通用、连满 N 子赢；双人；AI 只讲不写（minimax 一句话）。

## 核心 API

- `boolean move(int r, int c)`
- `boolean isValidMove(int r, int c)`
- `boolean isDraw()`

## 精简类设计

- Mark — X / O / EMPTY + opponent()
- Player — 玩家实体：name / mark
- Board — n + grid + isInside() / isEmpty() / place()
- TicTacToeGame — current Player / winner / moves + isValidMove() / hasWon()

## UML 类图

完整 UML 类图 · 带连接线（类 6 个：实线框真写 4 · 虚线框只讲 2）。图例：实线粗框（`write`）= 面试真写的类；虚线灰框（`talk`）= 只讲不写的类，只在 UML 里出现、不进核心代码。
连线：`*--` 组合、`o--` 聚合、`-->` 关联、`..>` 依赖、`<|--` 继承、`<|..` 实现；线旁标注多重性与关系含义。

```mermaid
classDiagram
    classDef write fill:#ffffff,stroke:#111827,stroke-width:2px,color:#111827
    classDef talk fill:#f3f4f6,stroke:#6b7280,stroke-width:1px,stroke-dasharray:5 4,color:#374151
    %% Mark：真写
    class Mark {
        <<enumeration>>
        X
        O
        EMPTY
    }
    cssClass "Mark" write
    %% Player：真写
    class Player {
        name
        mark
    }
    cssClass "Player" write
    %% Board：真写
    class Board {
        n
        grid
        isInside(r, c)
        isEmpty(r, c)
    }
    cssClass "Board" write
    %% TicTacToeGame：真写
    class TicTacToeGame {
        board
        current
        winner
        move(r, c)
        isValidMove(r, c)
        hasWon(r, c)
    }
    cssClass "TicTacToeGame" write
    %% AiPlayer：只讲不写
    class AiPlayer {
        bestMove(board)
    }
    cssClass "AiPlayer" talk
    %% MoveHistory：只讲不写
    class MoveHistory {
        push()
        pop()
    }
    cssClass "MoveHistory" talk
    TicTacToeGame "1" *-- "1" Board : 组合，持棋盘
    Board "1" --> "1" Mark : 关联，每格一个标记
    AiPlayer "1" ..> "1" TicTacToeGame : 依赖，读棋盘算最佳落子（只讲）
    TicTacToeGame "1" *-- "1" MoveHistory : 组合，历史栈（只讲）
    MoveHistory "1" ..> "1" Board : 依赖，悔棋恢复棋盘（只讲）
    AiPlayer "1" ..> "1" Board : 依赖，读棋盘算最佳落子（只讲）
    TicTacToeGame "1" *-- "2" Player : 组合，两名玩家
    Player "1" --> "1" Mark : 关联，玩家标记
```

### UML 类框清单

| 类 | 类型 | 真写 / 只讲 | Pattern 角色 | 关键字段与方法 | 用途 |
| --- | --- | --- | --- | --- | --- |
| `Mark` | enum | 真写 | 棋子标记 | X \| O \| EMPTY | 格子与轮次 |
| `Player` | class | 真写 | 实体 | name \| mark | 轮次是轮到哪个 Player |
| `Board` | class | 真写 | 棋盘 | n \| grid \| isInside(r, c) \| isEmpty(r, c) | N×N 棋盘数据 |
| `TicTacToeGame` | class | 真写 | 服务/规则 | board \| current \| winner \| move(r, c) \| isValidMove(r, c) \| hasWon(r, c) | 落子校验与四线判胜 |
| `AiPlayer` | class | 只讲不写 | 只讲：AI 对手 | bestMove(board) | minimax + alpha-beta，一句话带过 |
| `MoveHistory` | class | 只讲不写 | 只讲：悔棋栈 | push() \| pop() | 存落子历史支持悔棋 |

### UML 连接线关系清单

- TicTacToeGame ◆—— Board（1→1）：组合，持棋盘
- Board —— Mark（1→1）：关联，每格一个标记
- AiPlayer - - -> TicTacToeGame（1→1）：依赖，读棋盘算最佳落子（只讲）
- TicTacToeGame ◆—— MoveHistory（1→1）：组合，历史栈（只讲）
- MoveHistory - - -> Board（1→1）：依赖，悔棋恢复棋盘（只讲）
- AiPlayer - - -> Board（1→1）：依赖，读棋盘算最佳落子（只讲）
- TicTacToeGame ◆—— Player（1→2）：组合，两名玩家
- Player —— Mark（1→1）：关联，玩家标记

## 核心 Java 代码（113 行）

源文件：[`src/TicTacToe.java`](../src/TicTacToe.java)，可独立编译运行（带 `main`）。

```java
import java.util.*;
enum Mark {
    X, O, EMPTY;
    // 对手标记
    Mark opponent() {
        return this == X ? O : X;
    }
}
// 玩家是实体：名字 + 标记，轮次是「轮到哪个 Player」
class Player {
    final String name;
    final Mark mark;
    Player(String name, Mark mark) {
        this.name = name;
        this.mark = mark;
    }
}
class Board {
    final int n;
    final Mark[][] grid;
    Board(int n) {
        this.n = n;
        grid = new Mark[n][n];
        for (Mark[] row : grid) {
            Arrays.fill(row, Mark.EMPTY);
        }
    }
    // 坐标是否在棋盘内
    boolean isInside(int r, int c) {
        return r >= 0 && r < n && c >= 0 && c < n;
    }
    // 某格是否为空
    boolean isEmpty(int r, int c) {
        return grid[r][c] == Mark.EMPTY;
    }
    // 落子
    void place(int r, int c, Mark mark) {
        grid[r][c] = mark;
    }
}
class TicTacToeGame {
    private final Board board;
    private final Player first;
    private final Player second;
    private Player current;
    private int moves = 0;
    Mark winner = Mark.EMPTY;
    TicTacToeGame(int n, Player first, Player second) {
        board = new Board(n);
        this.first = first;
        this.second = second;
        current = first;
    }
    // 落子是否合法：未终局、未越界、格子为空
    boolean isValidMove(int r, int c) {
        return winner == Mark.EMPTY
            && board.isInside(r, c)
            && board.isEmpty(r, c);
    }
    // 落子：校验 -> 落子 -> 判胜负 -> 换手
    boolean move(int r, int c) {
        if (!isValidMove(r, c)) {
            return false;
        }
        board.place(r, c, current.mark);
        moves++;
        if (hasWon(r, c)) {
            winner = current.mark;
        }
        current = current == first ? second : first;
        return true;
    }
    // 只查经过 (r,c) 的行、列、两条对角线，O(n)
    private boolean hasWon(int r, int c) {
        Mark m = board.grid[r][c];
        int n = board.n;
        boolean rowWin = true;
        boolean colWin = true;
        for (int i = 0; i < n; i++) {
            rowWin = rowWin && board.grid[r][i] == m;
            colWin = colWin && board.grid[i][c] == m;
        }
        if (rowWin || colWin) {
            return true;
        }
        boolean diagWin = r == c;
        for (int i = 0; diagWin && i < n; i++) {
            diagWin = board.grid[i][i] == m;
        }
        boolean antiWin = r + c == n - 1;
        for (int i = 0; antiWin && i < n; i++) {
            antiWin = board.grid[i][n - 1 - i] == m;
        }
        return diagWin || antiWin;
    }
    // 是否平局
    boolean isDraw() {
        return winner == Mark.EMPTY && moves == board.n * board.n;
    }
}
public class TicTacToe {
    // smoke: X 走完第一行获胜
    public static void main(String[] args) {
        TicTacToeGame game = new TicTacToeGame(3,
            new Player("Alice", Mark.X), new Player("Bob", Mark.O));
        game.move(0, 0); // Alice X
        game.move(1, 0); // Bob O
        game.move(0, 1); // Alice X
        game.move(1, 1); // Bob O
        game.move(0, 2); // Alice X wins
        System.out.println("winner=" + game.winner);
    }
}
```

## 写什么 vs 只讲什么

### 白板上真写

- move 的 isValidMove 校验 + 落子 + 换手
- hasWon 只查行/列/双对角四条线
- isDraw 用 moves 计数判断

### 只讲不写（口头扩展，标准答案见下）

- 人机 AI：minimax + alpha-beta 剪枝，3×3 可全搜
- N×N 且 K 子连珠：hasWon 改为沿四方向各数连续子
- 悔棋：存 move 历史栈
- 联网对战的状态同步只提一句

## 只讲不写 · 面试标准答案

### 1. 人机 AI：minimax + alpha-beta 剪枝，3×3 可全搜

**Talk track（30–60 秒，照着说）**：“Tic-tac-toe's state space is tiny, so minimax over all continuations is trivially fast, and alpha-beta pruning is almost unnecessary but worth naming. The AI evaluates terminal positions, win, loss, draw, and picks the move maximizing its outcome assuming optimal defense. For larger boards like Gomoku, full search explodes, so you cap depth and add a heuristic evaluation of lines; the search skeleton stays the same.”

关键签名（被要求写，先落这几行）：

```java
int[] bestMove(Board board, Mark aiMark);
int minimax(Board board, Mark turn, int alpha, int beta);
```

- **核心不变量 / 并发 / 一致性**：AI 只在合法空格落子；评估函数胜>和>负严格有序；搜索不改变真实棋盘（试落子要回滚）。
- **扩展路径（被追问时先写哪几行）**：先写 bestMove 遍历空格试落子调 minimax 取最优；minimax 终局返回 +1/0/-1，轮流 max/min。
- **与核心代码的接点**：接点：AiPlayer 读 TicTacToeGame 的 board 算落子，再调 game.move(r,c) 落子；游戏规则不感知 AI。

### 2. N×N 且 K 子连珠：hasWon 改为沿四方向各数连续子

**Talk track（30–60 秒，照着说）**：“Generalizing to N by N with K in a row changes only win detection: from the last move, count consecutive same marks in four directions, horizontal, vertical, and both diagonals, counting both ways along each axis. If any axis reaches K, that player wins. Checking only lines through the last move keeps it O(K) instead of scanning the board, and the move and turn logic are untouched.”

关键签名（被要求写，先落这几行）：

```java
boolean hasWonK(int r, int c, int k);
int countDir(int r, int c, int dr, int dc, Mark m);
```

- **核心不变量 / 并发 / 一致性**：胜负只可能由刚落子产生，只查过该子的四轴；双向计数含落子本身；越界即停不报错。
- **扩展路径（被追问时先写哪几行）**：先写 countDir 沿方向数连续同色，hasWonK 对四轴做 1+正向+反向>=k 判断。
- **与核心代码的接点**：接点：替换 TicTacToeGame.hasWon 内部实现，move 调用点与 Board 不变。

### 3. 悔棋：存 move 历史栈

**Talk track（30–60 秒，照着说）**：“Undo is a history stack: every successful move pushes its coordinates and mark, and undo pops the last entry, clears the cell, and flips the turn back. If a winner was already declared, undo must also clear the winner and reopen the game. It is the same command-history idea as chess notation, minus captured pieces, which makes it a clean thirty-second extension to describe.”

关键签名（被要求写，先落这几行）：

```java
void undo();
// Deque<int[]> history 存 {r, c}，move 成功时 push
```

- **核心不变量 / 并发 / 一致性**：历史栈与棋盘落子一一对应；悔棋后轮次与落子数同步回退；已判胜后悔棋要清 winner 重开对局。
- **扩展路径（被追问时先写哪几行）**：先写 Deque<int[]> history，move 成功 push，undo 弹栈清 grid[r][c]=EMPTY、moves--、turn 翻回、winner=EMPTY。
- **与核心代码的接点**：接点：TicTacToeGame.move 落子段加 push；新增 undo 与 move 对称。

### 4. 联网对战的状态同步只提一句

**Talk track（30–60 秒，照着说）**：“Online play makes the server authoritative: clients send move intents, the server validates turn and legality with exactly this game logic, applies the move, and broadcasts the new state. Clients never decide wins locally. Reconnection means sending the current board snapshot. I would name server authority and move validation, and stop there, because the networking layer does not change the game model.”

关键签名（被要求写，先落这几行）：

```java
boolean submitMove(String gameId, String playerId, int r, int c);
Board snapshot(String gameId);
```

- **核心不变量 / 并发 / 一致性**：服务器是唯一事实源，客户端只发意图；落子校验（轮次/空格）全在服务器；重连靠快照恢复。
- **扩展路径（被追问时先写哪几行）**：先写 submitMove：查对局与 playerId 对应 Mark → 调 game.move(r,c) → 成功广播 snapshot。
- **与核心代码的接点**：接点：TicTacToeGame 作为服务器端对局对象被持有；move/hasWon 逻辑原样复用。

## Dry run

Alice(X) (0,0)、Bob(O) (1,0)、Alice (0,1)、Bob (1,1)、Alice (0,2)：第 5 手落子后 hasWon 查第 0 行全 X → winner=X。输出 winner=X。

## Follow-up 速答（文字 + 示例代码）

### Q：判胜为什么不用每次全盘扫描？

A：全盘扫是 O(n²) 且大部分线与本次落子无关。胜负只能由刚落的子产生，只查它所在的行、列和（若在对角线上）两条对角线，O(n) 足够。

```java
// 判胜只查落子所在行列对角线，O(n) 不全盘扫
private boolean hasWon(int r, int c) {
    Mark m = board.grid[r][c];
    boolean rowWin = true;
    boolean colWin = true;
    for (int i = 0; i < board.n; i++) {
        rowWin &= board.grid[r][i] == m;
        colWin &= board.grid[i][c] == m;
    }
    return rowWin || colWin;
}
// 对角线同理：r==c 查主对角，r+c==n-1 查副对角
```

### Q：改成五子棋（15×15、五连胜）要动哪？

A：hasWon 从「整行相等」改成「以落子点为中心、沿 4 个方向各数连续同色子 ≥5」，Board 和 move 流程不动。

```java
// 五子棋：以落子点为中心四方向数连续同色子 >=5
boolean hasWonK(int r, int c, int k) {
    Mark m = board.grid[r][c];
    int[][] dirs = {{0, 1}, {1, 0}, {1, 1}, {1, -1}};
    for (int[] d : dirs) {
        int count = 1 + countDir(r, c, d[0], d[1], m) + countDir(r, c, -d[0], -d[1], m);
        if (count >= k) {
            return true;
        }
    }
    return false;
}
```

### Q：AI 怎么下？

A：3×3 状态空间小，minimax 全搜 + 胜负评分即可；大棋盘要加深度限制和启发式评估。面试里一句话带过，别真写。

```java
// AI minimax 骨架：3x3 全搜，胜 +1 / 和 0 / 负 -1
int minimax(Mark turn) {
    if (winner == Mark.X) {
        return 1;
    }
    if (winner == Mark.O) {
        return -1;
    }
    if (isDraw()) {
        return 0;
    }
    int best = turn == Mark.X ? Integer.MIN_VALUE : Integer.MAX_VALUE;
    // 遍历空格试落子、递归、回滚，取 max/min
    return best;
}
```

### Q：为什么建 Player 类，Mark 枚举不够吗？

A：纯双人同机 Mark 枚举确实够；本版建 Player 是因为轮次语义是「轮到谁」且名字/计分迟早要挂。克制建模也是评分点——如果面试官只问胜负逻辑，先写 Mark 版、Player 口头提，是更快的取舍。

```java
// 本版 current 是 Player；极简版可只用 Mark turn
private Player current; // 极简版: private Mark turn = Mark.X;
boolean move(int r, int c) {
    if (board.grid[r][c] != Mark.EMPTY || winner != Mark.EMPTY) {
        return false;
    }
    board.place(r, c, current.mark);
    moves++;
    if (hasWon(r, c)) {
        winner = current.mark;
    }
    current = current == first ? second : first;
    return true;
}
```

## 翻车点

- 每次落子全盘 O(n²) 扫描判胜
- 简单题硬凑七八个类，过度设计
- 落子不校验占用和终局后继续落子
