import java.util.*;
enum VehicleType { MOTORCYCLE, CAR, TRUCK }
// 车是核心实体：车牌 + 车型。不建 Motorcycle/Car 子类——差异只有尺寸和费率，枚举足够
class Vehicle {
    final String plate;
    final VehicleType type;
    Vehicle(String plate, VehicleType type) {
        this.plate = plate;
        this.type = type;
    }
}

class ParkingSpot {
    final int id;
    final VehicleType size;
    Ticket ticket; // null = 空闲
    ParkingSpot(int id, VehicleType size) {
        this.id = id;
        this.size = size;
    }
    boolean isFree() {
        return ticket == null;
    }
    // 核心判断：空闲且车位尺寸 >= 车型，才能停这辆车
    boolean canFit(Vehicle v) {
        return isFree() && size.ordinal() >= v.type.ordinal();
    }
}

class Ticket {
    final Vehicle vehicle;
    final int spotId;
    final long entryMillis;
    Ticket(Vehicle vehicle, int spotId, long entryMillis) {
        this.vehicle = vehicle;
        this.spotId = spotId;
        this.entryMillis = entryMillis;
    }
}
interface FeeStrategy {
    long feeCents(Vehicle vehicle, long minutes);
}

class FlatHourlyFee implements FeeStrategy {
    public long feeCents(Vehicle vehicle, long minutes) {
        long rate = switch (vehicle.type) {
            case MOTORCYCLE -> 100;
            case CAR -> 300;
            case TRUCK -> 500;
        };
        long hours = Math.max(1, (minutes + 59) / 60);
        return rate * hours;
    }
}

class ParkingLot {
    private final List<ParkingSpot> spots = new ArrayList<>();
    private final FeeStrategy feeStrategy;
    ParkingLot(FeeStrategy feeStrategy) {
        this.feeStrategy = feeStrategy;
    }
    void addSpot(ParkingSpot spot) {
        spots.add(spot);
    }
    // 停车：best-fit 选最小的能停下的空位，不占大车位
    synchronized Ticket park(Vehicle vehicle, long nowMillis) {
        ParkingSpot spot = findSpot(vehicle);
        if (spot == null) {
            throw new IllegalStateException("lot full for " + vehicle.type);
        }
        Ticket ticket = new Ticket(vehicle, spot.id, nowMillis);
        spot.ticket = ticket;
        return ticket;
    }
    // 分配策略：所有 canFit 的车位里选尺寸最小的
    private ParkingSpot findSpot(Vehicle vehicle) {
        ParkingSpot best = null;
        for (ParkingSpot s : spots) {
            if (!s.canFit(vehicle)) {
                continue;
            }
            if (best == null || s.size.ordinal() < best.size.ordinal()) {
                best = s;
            }
        }
        return best;
    }
    // 离场：按票据里的 Vehicle 算费并释放车位，返回费用（分）
    synchronized long leave(String plate, long nowMillis) {
        for (ParkingSpot s : spots) {
            if (s.ticket != null && plate.equals(s.ticket.vehicle.plate)) {
                Ticket ticket = s.ticket;
                long minutes = (nowMillis - ticket.entryMillis) / 60000;
                s.ticket = null;
                return feeStrategy.feeCents(ticket.vehicle, minutes);
            }
        }
        throw new IllegalArgumentException("not parked: " + plate);
    }
}

public class Parking {
    // smoke: CAR 停 2 小时收 600，TRUCK 停 1 小时收 500（费率跟着车走）
    public static void main(String[] args) {
        ParkingLot lot = new ParkingLot(new FlatHourlyFee());
        lot.addSpot(new ParkingSpot(1, VehicleType.CAR));
        lot.addSpot(new ParkingSpot(2, VehicleType.TRUCK));
        Ticket t = lot.park(new Vehicle("ABC-123", VehicleType.CAR), 0L);
        System.out.println("spot=" + t.spotId);
        System.out.println("fee=" + lot.leave("ABC-123",  2L * 3600 * 1000));
        Ticket truck = lot.park(new Vehicle("TRK-9", VehicleType.TRUCK), 0L);
        System.out.println("truckSpot=" + truck.spotId);
        System.out.println("truckFee=" + lot.leave("TRK-9",  3600L * 1000));
    }
}
