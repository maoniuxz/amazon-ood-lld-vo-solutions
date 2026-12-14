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
