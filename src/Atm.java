import java.util.*;
// 银行卡是核心实体：PIN 属于卡，不属于账户
class Card {
    final String number;
    final String pin;
    final String accountId;
    Card(String number, String pin, String accountId) {
        this.number = number;
        this.pin = pin;
        this.accountId = accountId;
    }
    // 校验 PIN
    boolean verifyPin(String inputPin) {
        return pin.equals(inputPin);
    }
}
class Account {
    final String id;
    long balanceCents;
    Account(String id, long balanceCents) {
        this.id = id;
        this.balanceCents = balanceCents;
    }
    // 余额是否够取这笔
    boolean canWithdraw(long amountCents) {
        return amountCents > 0 && balanceCents >= amountCents;
    }
    // 扣款（调用前必须先 canWithdraw）
    void debit(long amountCents) {
        balanceCents -= amountCents;
    }
}
// 出钞器：按面额贪心组钞，组不出整额就失败（不部分出钞）
class CashDispenser {
    private final TreeMap<Integer, Integer> cassettes = new TreeMap<>(Comparator.reverseOrder());
    // 装入某面额的钞票（面额单位：分）
    void load(int denomination, int count) {
        cassettes.merge(denomination, count, Integer::sum);
    }
    // 规划出钞组合，不修改库存；无解返回 null
    Map<Integer, Integer> plan(long amountCents) {
        Map<Integer, Integer> result = new LinkedHashMap<>();
        long remaining = amountCents;
        for (Map.Entry<Integer, Integer> e : cassettes.entrySet()) {
            int use = (int) Math.min(e.getValue(), remaining / e.getKey());
            if (use > 0) {
                result.put(e.getKey(), use);
                remaining -= (long) use * e.getKey();
            }
        }
        return remaining == 0 ? result : null;
    }
    // 按规划真正扣减库存
    void commit(Map<Integer, Integer> plan) {
        for (Map.Entry<Integer, Integer> e : plan.entrySet()) {
            cassettes.merge(e.getKey(), -e.getValue(), Integer::sum);
        }
    }
}
// 校验链的一环：通过就放行，失败抛异常
interface WithdrawalValidator {
    void validate(Account account, long amountCents);
}
class BalanceValidator implements WithdrawalValidator {
    // 余额必须够
    public void validate(Account account, long amountCents) {
        if (!account.canWithdraw(amountCents)) {
            throw new IllegalStateException("insufficient funds");
        }
    }
}
class LimitValidator implements WithdrawalValidator {
    static final long DAILY_LIMIT = 50000; // 每日上限 500 元
    // 单笔不得超过每日限额（简化：不记当日累计）
    public void validate(Account account, long amountCents) {
        if (amountCents > DAILY_LIMIT) {
            throw new IllegalStateException("over daily limit");
        }
    }
}
class AtmService {
    private final Map<String, Account> accounts = new HashMap<>();
    private final CashDispenser dispenser = new CashDispenser();
    private final List<WithdrawalValidator> chain = List.of(new BalanceValidator(), new LimitValidator());
    void addAccount(Account a) {
        accounts.put(a.id, a);
    }
    // 给出钞器装钞
    void loadCash(int denomination, int count) {
        dispenser.load(denomination, count);
    }
    // 取款：验卡 PIN -> 跑校验链 -> 规划出钞 -> 扣款扣钞
    Map<Integer, Integer> withdraw(Card card, String pin, long amountCents) {
        Account a = accounts.get(card.accountId);
        if (a == null || !card.verifyPin(pin)) {
            throw new IllegalArgumentException("bad card or pin");
        }
        for (WithdrawalValidator v : chain) {
            v.validate(a, amountCents);
        }
        Map<Integer, Integer> plan = dispenser.plan(amountCents);
        if (plan == null) {
            throw new IllegalStateException("cannot dispense amount");
        }
        a.debit(amountCents);
        dispenser.commit(plan);
        return plan;
    }
}
public class Atm {
    // smoke: 取 180 元 = 100x1 + 50x1 + 20x1 + 10x1
    public static void main(String[] args) {
        AtmService atm = new AtmService();
        atm.addAccount(new Account("acc-1", 100000));
        atm.loadCash(10000, 2);
        atm.loadCash(5000, 2);
        atm.loadCash(2000, 2);
        atm.loadCash(1000, 2);
        Card card = new Card("6222-0001", "1234", "acc-1");
        Map<Integer, Integer> notes = atm.withdraw(card, "1234", 18000);
        System.out.println(notes);
    }
}
