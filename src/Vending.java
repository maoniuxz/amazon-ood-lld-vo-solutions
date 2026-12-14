import java.util.*;
// 状态接口：投币/选货/退款的合法性由当前状态决定
interface MachineState {
    void insertCoin(VendingMachine m, int cents);
    void select(VendingMachine m, String code);
}

class IdleState implements MachineState {
    // 空闲态投币 -> 进入已投币态
    public void insertCoin(VendingMachine m, int cents) {
        m.balance += cents;
        m.state = new HasMoneyState();
    }
    // 没投币不能选货
    public void select(VendingMachine m, String code) {
        throw new IllegalStateException("insert coin first");
    }
}

class HasMoneyState implements MachineState {
    // 已投币可继续投币
    public void insertCoin(VendingMachine m, int cents) {
        m.balance += cents;
    }
    // 选货：先 canDispense 全量校验，再出货找零回空闲态
    public void select(VendingMachine m, String code) {
        Product product = m.findProduct(code);
        if (!m.canDispense(product)) {
            boolean soldOut = product == null || !product.isInStock();
            throw new IllegalStateException(soldOut ? "sold out: " + code : "insufficient balance");
        }
        product.dispenseOne();
        m.lastChange = m.calculateChange(product);
        m.balance = 0;
        m.state = new IdleState();
        System.out.println("dispensed " + product.name + " change=" + m.lastChange);
    }
}
// 商品是核心实体：格口编码是它自己的字段，不是 Map 的外挂 key
class Product {
    final String code;
    final String name;
    final int priceCents;
    int stock;
    Product(String code, String name, int priceCents, int stock) {
        this.code = code;
        this.name = name;
        this.priceCents = priceCents;
        this.stock = stock;
    }
    // 是否有货
    boolean isInStock() {
        return stock > 0;
    }
    // 出一瓶（调用前必须先 canDispense）
    void dispenseOne() {
        stock--;
    }
}

class VendingMachine {
    MachineState state = new IdleState();
    int balance = 0;
    int lastChange = 0;
    final Map<String, Product> inventory = new HashMap<>();
    // 上架商品
    void addProduct(Product product) {
        inventory.put(product.code, product);
    }
    // 按格口编码找商品，不存在返回 null
    Product findProduct(String code) {
        return inventory.get(code);
    }
    // 核心判断：商品存在、有货、余额够，才能出货
    boolean canDispense(Product product) {
        return product != null
            && product.isInStock()
            && balance >= product.priceCents;
    }
    // 找零金额：余额减售价（硬币组合规划只讲不写）
    int calculateChange(Product product) {
        return balance - product.priceCents;
    }
    // 投币，转发给当前状态
    void insertCoin(int cents) {
        state.insertCoin(this, cents);
    }
    // 选货，转发给当前状态
    void select(String code) {
        state.select(this, code);
    }
    // 退款：退回余额并回到空闲态
    int refund() {
        int amount = balance;
        balance = 0;
        state = new IdleState();
        return amount;
    }
}

public class Vending {
    // smoke: 投 100 分买 70 分可乐，找零 30
    public static void main(String[] args) {
        VendingMachine vm = new VendingMachine();
        vm.addProduct(new Product("A1", "Cola", 70, 2));
        vm.insertCoin(100);
        vm.select("A1");
        System.out.println("stock=" + vm.findProduct("A1").stock);
    }
}
