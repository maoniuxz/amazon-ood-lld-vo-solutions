import java.util.*;
// 座位状态：锁座是这题的灵魂，必须有 HELD 中间态
enum SeatStatus { AVAILABLE, HELD, BOOKED }
// 电影是目录实体；Show 是它的一场放映，两者不要混
class Movie {
    final String title;
    final int durationMinutes;
    Movie(String title, int durationMinutes) {
        this.title = title;
        this.durationMinutes = durationMinutes;
    }
}

class Seat {
    final String id;
    SeatStatus status = SeatStatus.AVAILABLE;
    String heldBy;
    long holdUntilMillis;
    Seat(String id) {
        this.id = id;
    }
    // 锁座是否已过期（惰性过期：判断时才看，不开定时器）
    boolean holdExpired(long now) {
        return status == SeatStatus.HELD && holdUntilMillis <= now;
    }
    // 现在能不能被锁：空闲，或上一个锁已过期
    boolean isAvailable(long now) {
        return status == SeatStatus.AVAILABLE || holdExpired(now);
    }
    // 是否正被某用户有效持有（confirm 的前置条件）
    boolean isHeldBy(String user, long now) {
        return status == SeatStatus.HELD
            && user.equals(heldBy)
            && !holdExpired(now);
    }
    // 锁给某用户，带过期时间
    void holdFor(String user, long now, long ttlMillis) {
        status = SeatStatus.HELD;
        heldBy = user;
        holdUntilMillis = now + ttlMillis;
    }
    // 支付成功后确认成已售
    void book() {
        status = SeatStatus.BOOKED;
        heldBy = null;
    }
}

class Show {
    final Movie movie;
    final Map<String, Seat> seats = new LinkedHashMap<>();
    Show(Movie movie, int seatCount) {
        this.movie = movie;
        for (int i = 1; i <= seatCount; i++) {
            seats.put("S" + i, new Seat("S" + i));
        }
    }
    // 按编号取座位，不存在返回 null
    Seat seat(String seatId) {
        return seats.get(seatId);
    }
}

class BookingService {
    static final long HOLD_TTL = 10L * 60 * 1000;
    // 锁座：全部座位可用才一起锁，任一冲突整单失败（原子性）
    synchronized boolean hold(Show show, List<String> seatIds, String user, long now) {
        for (String id : seatIds) {
            Seat s = show.seat(id);
            if (s == null || !s.isAvailable(now)) {
                return false;
            }
        }
        for (String id : seatIds) {
            show.seat(id).holdFor(user, now, HOLD_TTL);
        }
        return true;
    }
    // 支付成功后确认：必须是本人持有且未过期
    synchronized boolean confirm(Show show, List<String> seatIds, String user, long now) {
        for (String id : seatIds) {
            Seat s = show.seat(id);
            if (s == null || !s.isHeldBy(user, now)) {
                return false;
            }
        }
        for (String id : seatIds) {
            show.seat(id).book();
        }
        return true;
    }
}

public class MovieTicket {
    // smoke: 锁座 -> 另一人抢同座失败 -> 本人确认成功
    public static void main(String[] args) {
        Show show = new Show(new Movie("Dune 3", 155), 5);
        BookingService svc = new BookingService();
        long now = 1000L;
        System.out.println(svc.hold(show, List.of("S1", "S2"), "alice", now));
        System.out.println(svc.hold(show, List.of("S2"), "bob", now));
        System.out.println(svc.confirm(show, List.of("S1", "S2"), "alice", now + 1000));
        System.out.println(show.seat("S1").status);
    }
}
