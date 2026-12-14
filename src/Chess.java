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
