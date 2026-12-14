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
