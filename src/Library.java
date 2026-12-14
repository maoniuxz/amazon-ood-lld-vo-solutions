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
