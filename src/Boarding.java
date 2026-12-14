import java.util.*;
// 登机组别：数字越小越先登机
enum BoardingGroup { FIRST_CLASS, BUSINESS, ECONOMY_PREMIUM, ECONOMY }
enum PassengerStatus { CHECKED_IN, BOARDED, NO_SHOW }
// 航班是实体：登机队列属于某个航班的某个登机口
class Flight {
    final String number;
    final String gate;
    Flight(String number, String gate) {
        this.number = number;
        this.gate = gate;
    }
}
class Passenger {
    final String id;
    final String name;
    final BoardingGroup group;
    final String seat;
    final int checkInSeq; // 同组内按值机顺序
    PassengerStatus status = PassengerStatus.CHECKED_IN;
    Passenger(String id, String name, BoardingGroup group, String seat, int checkInSeq) {
        this.id = id;
        this.name = name;
        this.group = group;
        this.seat = seat;
        this.checkInSeq = checkInSeq;
    }
    // 是否已登机
    boolean isBoarded() {
        return status == PassengerStatus.BOARDED;
    }
}
class BoardingService {
    // 登机顺序规则单独命名：先组别，后值机顺序
    // 规则变更（特殊乘客优先）只改这个比较器
    static final Comparator<Passenger> BOARDING_ORDER =
        Comparator.comparing((Passenger p) -> p.group)
            .thenComparingInt(p -> p.checkInSeq);
    private final Flight flight;
    private final PriorityQueue<Passenger> queue = new PriorityQueue<>(BOARDING_ORDER);
    private final Map<String, Passenger> byId = new HashMap<>();
    private boolean gateClosed = false;
    BoardingService(Flight flight) {
        this.flight = flight;
    }
    // 值机：入队等待登机
    synchronized void checkIn(Passenger p) {
        if (gateClosed) {
            throw new IllegalStateException("gate closed");
        }
        byId.put(p.id, p);
        queue.add(p);
    }
    // 叫下一批：按登机顺序取出 n 人并标记已登机
    synchronized List<Passenger> boardNext(int n) {
        List<Passenger> batch = new ArrayList<>();
        while (!queue.isEmpty() && batch.size() < n) {
            Passenger p = queue.poll();
            p.status = PassengerStatus.BOARDED;
            batch.add(p);
        }
        return batch;
    }
    // 关闸：队列里剩下的人标记为误机
    synchronized void closeGate() {
        gateClosed = true;
        Passenger p;
        while ((p = queue.poll()) != null) {
            p.status = PassengerStatus.NO_SHOW;
        }
    }
    // 查某乘客状态
    PassengerStatus statusOf(String passengerId) {
        Passenger p = byId.get(passengerId);
        if (p == null) {
            throw new IllegalArgumentException("unknown passenger: " + passengerId);
        }
        return p.status;
    }
}
public class Boarding {
    // smoke: 经济舱先值机，但第一批叫到的应是头等舱
    public static void main(String[] args) {
        BoardingService svc = new BoardingService(new Flight("UA123", "A7"));
        svc.checkIn(new Passenger("p1", "Eco Eve", BoardingGroup.ECONOMY, "28C", 1));
        svc.checkIn(new Passenger("p2", "First Fred", BoardingGroup.FIRST_CLASS, "1A", 2));
        svc.checkIn(new Passenger("p3", "Biz Beth", BoardingGroup.BUSINESS, "5B", 3));
        List<Passenger> first = svc.boardNext(2);
        System.out.println(first.get(0).name + ", " + first.get(1).name);
        svc.closeGate();
        System.out.println("p1=" + svc.statusOf("p1"));
    }
}
