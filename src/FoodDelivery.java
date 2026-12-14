import java.util.*;
// 订单状态机：只允许沿箭头走，终态不可再变
enum OrderStatus { PLACED, CONFIRMED, PREPARING, PICKED_UP, DELIVERED, CANCELLED }
class Restaurant {
    final String id;
    final int x;
    final int y;
    Restaurant(String id, int x, int y) {
        this.id = id;
        this.x = x;
        this.y = y;
    }
}
class Driver {
    final String id;
    final int x;
    final int y;
    boolean available = true;
    Driver(String id, int x, int y) {
        this.id = id;
        this.x = x;
        this.y = y;
    }
    // 是否空闲可派
    boolean isAvailable() {
        return available;
    }
    // 到餐厅的曼哈顿距离
    int distanceTo(Restaurant restaurant) {
        return Math.abs(x - restaurant.x) + Math.abs(y - restaurant.y);
    }
}
class Order {
    final String id;
    final String customerId;
    final Restaurant restaurant;
    final long totalCents;
    OrderStatus status = OrderStatus.PLACED;
    String driverId;
    Order(String id, String customerId, Restaurant restaurant, long totalCents) {
        this.id = id;
        this.customerId = customerId;
        this.restaurant = restaurant;
        this.totalCents = totalCents;
    }
    // 状态转移守卫表：当前状态能不能跳到 next
    boolean canTransitionTo(OrderStatus next) {
        return switch (status) {
            case PLACED -> next == OrderStatus.CONFIRMED || next == OrderStatus.CANCELLED;
            case CONFIRMED -> next == OrderStatus.PREPARING || next == OrderStatus.CANCELLED;
            case PREPARING -> next == OrderStatus.PICKED_UP;
            case PICKED_UP -> next == OrderStatus.DELIVERED;
            default -> false;
        };
    }
}
class DeliveryService {
    private final Map<String, Order> orders = new HashMap<>();
    private final List<Driver> drivers = new ArrayList<>();
    private int nextId = 1;
    void addDriver(Driver d) {
        drivers.add(d);
    }
    // 下单：订单绑定餐厅，派单时才知道去哪取餐
    Order placeOrder(String customerId, Restaurant restaurant, long totalCents) {
        Order o = new Order("O" + (nextId++), customerId, restaurant, totalCents);
        orders.put(o.id, o);
        return o;
    }
    // 推进状态：非法跳转直接抛错
    void advance(String orderId, OrderStatus next) {
        Order o = orders.get(orderId);
        if (!o.canTransitionTo(next)) {
            throw new IllegalStateException("bad transition " + o.status + " -> " + next);
        }
        o.status = next;
    }
    // 派单：选离餐厅最近的空闲骑手并原子占用
    synchronized String assignDriver(String orderId) {
        Order o = orders.get(orderId);
        Driver best = findNearestDriver(o.restaurant);
        if (best == null) {
            throw new IllegalStateException("no driver available");
        }
        best.available = false;
        o.driverId = best.id;
        return best.id;
    }
    // 在空闲骑手里找离餐厅最近的
    private Driver findNearestDriver(Restaurant restaurant) {
        Driver best = null;
        for (Driver d : drivers) {
            if (!d.isAvailable()) {
                continue;
            }
            if (best == null || d.distanceTo(restaurant) < best.distanceTo(restaurant)) {
                best = d;
            }
        }
        return best;
    }
}
public class FoodDelivery {
    // smoke: 下单 -> 确认 -> 派离餐厅最近的骑手
    public static void main(String[] args) {
        DeliveryService svc = new DeliveryService();
        svc.addDriver(new Driver("d-far", 10, 10));
        svc.addDriver(new Driver("d-near", 1, 2));
        Restaurant restaurant = new Restaurant("r1", 0, 0);
        Order o = svc.placeOrder("cust-1", restaurant, 2599);
        svc.advance(o.id, OrderStatus.CONFIRMED);
        System.out.println("driver=" + svc.assignDriver(o.id));
        System.out.println("status=" + o.status);
    }
}
