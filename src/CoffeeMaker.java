import java.util.*;
// 配方：一杯饮品需要哪些原料各多少
class Recipe {
    final String name;
    final Map<String, Integer> ingredients; // 原料 -> 用量(ml/g)
    final long priceCents;
    Recipe(String name, Map<String, Integer> ingredients, long priceCents) {
        this.name = name;
        this.ingredients = ingredients;
        this.priceCents = priceCents;
    }
}
// 原料库存：检查和扣减必须成对出现，先全量检查再统一扣减
class Inventory {
    private final Map<String, Integer> stock = new HashMap<>();
    // 补货
    void refill(String ingredient, int amount) {
        stock.merge(ingredient, amount, Integer::sum);
    }
    // 是否够做一份配方
    boolean canMake(Recipe recipe) {
        return missingIngredients(recipe).isEmpty();
    }
    // 缺哪些原料（canMake 的依据，报错时也能告诉用户缺什么）
    List<String> missingIngredients(Recipe recipe) {
        List<String> missing = new ArrayList<>();
        for (Map.Entry<String, Integer> e : recipe.ingredients.entrySet()) {
            if (stock.getOrDefault(e.getKey(), 0) < e.getValue()) {
                missing.add(e.getKey());
            }
        }
        return missing;
    }
    // 扣减一份配方的原料（调用前必须先 canMake）
    void deduct(Recipe recipe) {
        for (Map.Entry<String, Integer> e : recipe.ingredients.entrySet()) {
            stock.merge(e.getKey(), -e.getValue(), Integer::sum);
        }
    }
    // 查某原料余量
    int level(String ingredient) {
        return stock.getOrDefault(ingredient, 0);
    }
}
class CoffeeMakerService {
    private final Inventory inventory = new Inventory();
    private final Map<String, Recipe> menu = new HashMap<>();
    void addRecipe(Recipe r) {
        menu.put(r.name, r);
    }
    // 补货转发
    void refill(String ingredient, int amount) {
        inventory.refill(ingredient, amount);
    }
    // 做一杯：查配方 -> 查库存 -> 扣减 -> 出杯，全成全败
    synchronized String brew(String drinkName) {
        Recipe r = menu.get(drinkName);
        if (r == null) {
            throw new IllegalArgumentException("unknown drink");
        }
        if (!inventory.canMake(r)) {
            throw new IllegalStateException(
                "insufficient ingredients for " + drinkName + ": " + inventory.missingIngredients(r));
        }
        inventory.deduct(r);
        return "brewed " + drinkName;
    }
    // 查库存转发
    int level(String ingredient) {
        return inventory.level(ingredient);
    }
}
public class CoffeeMaker {
    // smoke: 100ml 牛奶做一杯拿铁（用 60ml）后剩 40ml
    public static void main(String[] args) {
        CoffeeMakerService maker = new CoffeeMakerService();
        maker.addRecipe(new Recipe("latte", Map.of("milk", 60, "coffee", 30), 450));
        maker.refill("milk", 100);
        maker.refill("coffee", 100);
        System.out.println(maker.brew("latte"));
        System.out.println("milkLeft=" + maker.level("milk"));
    }
}
