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
