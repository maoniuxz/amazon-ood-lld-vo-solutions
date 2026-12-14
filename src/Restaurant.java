import java.util.*;
class DiningTable {
    final int id;
    final int capacity;
    DiningTable(int id, int capacity) {
        this.id = id;
        this.capacity = capacity;
    }
    // 这张桌坐不坐得下这一行人
    boolean canSeat(int partySize) {
        return capacity >= partySize;
    }
}
class TableReservation {
    static final int DURATION_HOURS = 2; // 每单占用 2 小时
    final String id;
    final int tableId;
    final String guest;
    final int partySize;
    final int startHour; // 简化：整点时段
    boolean cancelled = false;
    TableReservation(String id, int tableId, String guest, int partySize, int startHour) {
        this.id = id;
        this.tableId = tableId;
        this.guest = guest;
        this.partySize = partySize;
        this.startHour = startHour;
    }
    // 占用结束时刻（不含）
    int endHour() {
        return startHour + DURATION_HOURS;
    }
    // 是否仍有效
    boolean isActive() {
        return !cancelled;
    }
    // 时段重叠：[start, end) 半开区间
    boolean overlaps(int hour) {
        return hour < endHour() && hour + DURATION_HOURS > startHour;
    }
}
class RestaurantService {
    private final List<DiningTable> tables = new ArrayList<>();
    private final Map<String, TableReservation> reservations = new HashMap<>();
    private int nextId = 1;
    void addTable(DiningTable t) {
        tables.add(t);
    }
    // 订桌：best-fit 选最小够坐且时段无冲突的桌
    synchronized TableReservation reserve(String guest, int partySize, int startHour) {
        DiningTable best = findBestTable(partySize, startHour);
        if (best == null) {
            throw new IllegalStateException("no table available");
        }
        TableReservation r = new TableReservation("T" + (nextId++), best.id, guest, partySize, startHour);
        reservations.put(r.id, r);
        return r;
    }
    // best-fit 扫描：canSeat 且 isFree 里选容量最小的
    private DiningTable findBestTable(int partySize, int startHour) {
        DiningTable best = null;
        for (DiningTable t : tables) {
            if (!t.canSeat(partySize) || !isFree(t.id, startHour)) {
                continue;
            }
            if (best == null || t.capacity < best.capacity) {
                best = t;
            }
        }
        return best;
    }
    // 某桌在某时段是否被占
    private boolean isFree(int tableId, int hour) {
        for (TableReservation r : reservations.values()) {
            if (r.tableId == tableId && r.isActive() && r.overlaps(hour)) {
                return false;
            }
        }
        return true;
    }
    // 取消预订
    void cancel(String reservationId) {
        TableReservation r = reservations.get(reservationId);
        if (r == null) {
            throw new IllegalArgumentException("unknown reservation");
        }
        r.cancelled = true;
    }
}
public class Restaurant {
    // smoke: 2 人订 18 点拿到 2 人小桌，4 人拿到 4 人桌
    public static void main(String[] args) {
        RestaurantService svc = new RestaurantService();
        svc.addTable(new DiningTable(1, 2));
        svc.addTable(new DiningTable(2, 4));
        svc.addTable(new DiningTable(3, 8));
        System.out.println("party2->table" + svc.reserve("alice", 2, 18).tableId);
        System.out.println("party4->table" + svc.reserve("bob", 4, 18).tableId);
        System.out.println("party3->table" + svc.reserve("carol", 3, 18).tableId);
    }
}
