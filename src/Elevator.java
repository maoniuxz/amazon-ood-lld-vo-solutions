import java.util.*;

enum Direction { UP, DOWN, IDLE }
// 一次乘梯请求：从哪层到哪层，方向由起终点推出
// 只传两个 int 会丢掉「这是谁的请求、往哪走」，派单时讲不清
class Request {
    final int fromFloor;
    final int toFloor;
    Request(int fromFloor, int toFloor) {
        this.fromFloor = fromFloor;
        this.toFloor = toFloor;
    }
    Direction direction() {
        if (toFloor > fromFloor) {
            return Direction.UP;
        }
        if (toFloor < fromFloor) {
            return Direction.DOWN;
        }
        return Direction.IDLE;
    }
}

class ElevatorCar {
    final int id;
    int floor = 1;
    Direction dir = Direction.IDLE;
    // SCAN: 两个方向各一个有序请求集
    final TreeSet<Integer> upStops = new TreeSet<>();
    final TreeSet<Integer> downStops = new TreeSet<>();
    ElevatorCar(int id) {
        this.id = id;
    }
    // 接一个请求：上客层和下客层都登记为停靠点
    void addRequest(Request req) {
        addStop(req.fromFloor);
        addStop(req.toFloor);
    }
    private void addStop(int target) {
        if (target > floor) {
            upStops.add(target);
        } else if (target < floor) {
            downStops.add(target);
        }
    }
    // 当前层是否需要停靠（到达时开门判断）
    boolean shouldStopAt(int f) {
        return upStops.contains(f) || downStops.contains(f);
    }
    // 走一层：先走当前方向，走空再换向（SCAN 核心）
    void step() {
        if (dir == Direction.IDLE) {
            dir = !upStops.isEmpty() ? Direction.UP
                : !downStops.isEmpty() ? Direction.DOWN : Direction.IDLE;
            if (dir == Direction.IDLE) {
                return;
            }
        }
        floor += dir == Direction.UP ? 1 : -1;
        if (shouldStopAt(floor)) {
            upStops.remove(floor);
            downStops.remove(floor);
        }
        if (dir == Direction.UP && upStops.isEmpty()) {
            dir = downStops.isEmpty() ? Direction.IDLE : Direction.DOWN;
        } else if (dir == Direction.DOWN && downStops.isEmpty()) {
            dir = upStops.isEmpty() ? Direction.IDLE : Direction.UP;
        }
    }
    // 粗略代价：距离 + 方向是否顺路，调度器用它选梯
    int costTo(Request req) {
        int dist = Math.abs(floor - req.fromFloor);
        if (dir == Direction.IDLE) {
            return dist;
        }
        boolean sameWay = dir == req.direction();
        return sameWay ? dist : dist + 20;
    }
}

class ElevatorController {
    private final List<ElevatorCar> cars = new ArrayList<>();
    void addCar(ElevatorCar car) {
        cars.add(car);
    }
    ElevatorCar hallCall(Request req) {
        ElevatorCar best = null;
        for (ElevatorCar c : cars) {
            if (best == null || c.costTo(req) < best.costTo(req)) {
                best = c;
            }
        }
        best.addRequest(req);
        return best;
    }
    void stepAll() {
        for (ElevatorCar c : cars) {
            c.step();
        }
    }
}

public class Elevator {
    // smoke: 1 楼呼叫去 5 楼，推进 4 步到达
    public static void main(String[] args) {
        ElevatorController ctl = new ElevatorController();
        ElevatorCar car = new ElevatorCar(1);
        ctl.addCar(car);
        ctl.hallCall(new Request(1, 5));
        for (int i = 0; i < 4; i++) {
            ctl.stepAll();
        }
        System.out.println("floor=" + car.floor + " dir=" + car.dir);
    }
}
