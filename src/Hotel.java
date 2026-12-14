import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
enum RoomType { SINGLE, DOUBLE, SUITE }
class Room {
    final int number;
    final RoomType type;
    final long pricePerNight;
    Room(int number, RoomType type, long pricePerNight) {
        this.number = number;
        this.type = type;
        this.pricePerNight = pricePerNight;
    }
}
// 住客是核心实体：订单挂 Guest 对象，不只是一个名字字符串
class Guest {
    final String id;
    final String name;
    Guest(String id, String name) {
        this.id = id;
        this.name = name;
    }
}
enum ReservationStatus { CONFIRMED, CANCELLED }
class Reservation {
    final String id;
    final int roomNumber;
    final Guest guest;
    final LocalDate checkIn;
    final LocalDate checkOut;
    ReservationStatus status = ReservationStatus.CONFIRMED;
    Reservation(String id, int roomNumber, Guest guest, LocalDate in, LocalDate out) {
        this.id = id;
        this.roomNumber = roomNumber;
        this.guest = guest;
        this.checkIn = in;
        this.checkOut = out;
    }
    // 区间重叠判断：[in, out) 半开区间，退房日可再入住
    boolean overlaps(LocalDate in, LocalDate out) {
        return in.isBefore(checkOut) && out.isAfter(checkIn);
    }
    // 是否仍有效（未取消）
    boolean isActive() {
        return status == ReservationStatus.CONFIRMED;
    }
}
class HotelService {
    private final List<Room> rooms = new ArrayList<>();
    private final Map<String, Reservation> reservations = new HashMap<>();
    private int nextId = 1;
    void addRoom(Room room) {
        rooms.add(room);
    }
    // 搜索：房型匹配且日期区间内没有已确认订单
    List<Room> search(RoomType type, LocalDate in, LocalDate out) {
        List<Room> result = new ArrayList<>();
        for (Room r : rooms) {
            if (r.type == type && isFree(r.number, in, out)) {
                result.add(r);
            }
        }
        return result;
    }
    // 判断某房间在区间内是否被占
    private boolean isFree(int roomNumber, LocalDate in, LocalDate out) {
        for (Reservation res : reservations.values()) {
            if (res.roomNumber != roomNumber) {
                continue;
            }
            if (res.isActive() && res.overlaps(in, out)) {
                return false;
            }
        }
        return true;
    }
    // 日期区间是否合法
    private boolean isValidRange(LocalDate in, LocalDate out) {
        return in != null && out != null && out.isAfter(in);
    }
    // 总价：晚数 × 每晚价（价格日历只讲不写）
    long calculatePriceCents(Room room, LocalDate in, LocalDate out) {
        long nights = ChronoUnit.DAYS.between(in, out);
        return nights * room.pricePerNight;
    }
    // 预订：先校验可用再落单，两步在同一锁内
    synchronized Reservation book(int roomNumber, Guest guest, LocalDate in, LocalDate out) {
        if (!isValidRange(in, out)) {
            throw new IllegalArgumentException("checkOut must be after checkIn");
        }
        if (!isFree(roomNumber, in, out)) {
            throw new IllegalStateException("room not available");
        }
        Reservation res = new Reservation("R" + (nextId++), roomNumber, guest, in, out);
        reservations.put(res.id, res);
        return res;
    }
    // 取消：改状态而不是删记录，方便审计和退款
    synchronized void cancel(String reservationId) {
        Reservation res = reservations.get(reservationId);
        if (res == null) {
            throw new IllegalArgumentException("unknown reservation");
        }
        res.status = ReservationStatus.CANCELLED;
    }
}
public class Hotel {
    // smoke: 订 2 晚总价 40000，重叠搜索 0 间，取消后 1 间
    public static void main(String[] args) {
        HotelService hotel = new HotelService();
        Room room = new Room(101, RoomType.DOUBLE, 20000);
        hotel.addRoom(room);
        LocalDate in = LocalDate.of(2026, 12, 20);
        LocalDate out = LocalDate.of(2026, 12, 22);
        Reservation r = hotel.book(101, new Guest("g1", "Zed"), in, out);
        System.out.println("booked=" + r.id);
        System.out.println("total=" + hotel.calculatePriceCents(room, in, out));
        System.out.println("searchOverlap=" + hotel.search(RoomType.DOUBLE, in, out).size());
        hotel.cancel(r.id);
        System.out.println("afterCancel=" + hotel.search(RoomType.DOUBLE, in, out).size());
    }
}
