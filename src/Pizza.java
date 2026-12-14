import java.util.*;
// 口径：VO 主推 RuleEngine（规则列表），Decorator 只作为备选口头提
enum PizzaSize { SMALL, MEDIUM, LARGE }
// 配料是实体：每种配料有自己的价格，不是统一价的字符串
class Topping {
    final String name;
    final long priceCents;
    Topping(String name, long priceCents) {
        this.name = name;
        this.priceCents = priceCents;
    }
}
class PizzaOrder {
    final PizzaSize size;
    final List<Topping> toppings = new ArrayList<>();
    boolean stuffedCrust;
    String couponCode; // null = 无券
    PizzaOrder(PizzaSize size) {
        this.size = size;
    }
    // 加一份配料
    void addTopping(Topping topping) {
        toppings.add(topping);
    }
}
// 一条计价规则：拿到订单和当前小计，返回本规则贡献（可为负）
// 券规则依赖小计，所以签名必须带 subtotalSoFar，顺序因此重要
interface PriceRule {
    long applyCents(PizzaOrder order, long subtotalSoFar);
}
class SizeRule implements PriceRule {
    // 尺寸基础价
    public long applyCents(PizzaOrder order, long subtotalSoFar) {
        return switch (order.size) {
            case SMALL -> 800;
            case MEDIUM -> 1100;
            case LARGE -> 1400;
        };
    }
}
class ToppingRule implements PriceRule {
    // 每份配料按自己的价格累加
    public long applyCents(PizzaOrder order, long subtotalSoFar) {
        long sum = 0;
        for (Topping t : order.toppings) {
            sum += t.priceCents;
        }
        return sum;
    }
}
class CrustRule implements PriceRule {
    // 芝心饼边加 300 分
    public long applyCents(PizzaOrder order, long subtotalSoFar) {
        return order.stuffedCrust ? 300 : 0;
    }
}
// 百分比券也是一条规则，注册在最后，按当前小计打折
class CouponRule implements PriceRule {
    // SAVE10 = 九折，贡献为负的小计 10%
    public long applyCents(PizzaOrder order, long subtotalSoFar) {
        if (!"SAVE10".equals(order.couponCode)) {
            return 0;
        }
        return -subtotalSoFar * 10 / 100;
    }
}
class PizzaPriceCalculator {
    private final List<PriceRule> rules = new ArrayList<>();
    // 注册一条规则，顺序即执行顺序
    void addRule(PriceRule rule) {
        rules.add(rule);
    }
    // 依次跑完所有规则：每条规则看到的是跑到它为止的小计
    long totalCents(PizzaOrder order) {
        long subtotal = 0;
        for (PriceRule rule : rules) {
            subtotal += rule.applyCents(order, subtotal);
        }
        return subtotal;
    }
}
public class Pizza {
    // smoke: 大披萨 + 2 配料 + 芝心边 + 九折券
    public static void main(String[] args) {
        PizzaPriceCalculator calc = new PizzaPriceCalculator();
        calc.addRule(new SizeRule());
        calc.addRule(new ToppingRule());
        calc.addRule(new CrustRule());
        calc.addRule(new CouponRule());
        PizzaOrder order = new PizzaOrder(PizzaSize.LARGE);
        order.addTopping(new Topping("pepperoni", 150));
        order.addTopping(new Topping("mushroom", 150));
        order.stuffedCrust = true;
        order.couponCode = "SAVE10";
        System.out.println("total=" + calc.totalCents(order));
    }
}
