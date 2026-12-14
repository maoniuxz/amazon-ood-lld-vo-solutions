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
