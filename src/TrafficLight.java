import java.util.*;
enum LightColor { GREEN, YELLOW, RED }
// 相位是枚举而不是 int 0-3：每个相位自带时长和下一相位
enum Phase {
    NS_GREEN(5), NS_YELLOW(2), EW_GREEN(5), EW_YELLOW(2);
    final int durationSeconds;
    Phase(int durationSeconds) {
        this.durationSeconds = durationSeconds;
    }
    // 下一相位（循环）
    Phase next() {
        Phase[] all = values();
        return all[(ordinal() + 1) % all.length];
    }
    // 这个相位是不是南北向在走
    boolean isNorthSouth() {
        return this == NS_GREEN || this == NS_YELLOW;
    }
    // 这个相位通行方向的颜色
    LightColor activeColor() {
        return this == NS_GREEN || this == EW_GREEN ? LightColor.GREEN : LightColor.YELLOW;
    }
}
// 一个方向的信号灯
class SignalLight {
    final String directionName;
    LightColor color = LightColor.RED;
    int secondsLeft = 0;
    SignalLight(String directionName) {
        this.directionName = directionName;
    }
    // 切到指定颜色并设定持续秒数
    void switchTo(LightColor next, int seconds) {
        color = next;
        secondsLeft = seconds;
    }
    // 是否红灯
    boolean isRed() {
        return color == LightColor.RED;
    }
}
// 路口控制器：核心不变量是两个方向不能同时非红
class Intersection {
    final SignalLight ns = new SignalLight("NS");
    final SignalLight ew = new SignalLight("EW");
    private Phase phase = Phase.NS_GREEN;
    Intersection() {
        applyPhase(phase);
    }
    // 推进 1 秒：当前相位倒计时结束就切下一相位
    void tick() {
        SignalLight active = phase.isNorthSouth() ? ns : ew;
        active.secondsLeft--;
        if (active.secondsLeft > 0) {
            return;
        }
        phase = phase.next();
        applyPhase(phase);
    }
    // 一次设定两盏灯：通行方向给颜色，另一方向必红
    // 两盏灯在同一方法里赋值，中间态不存在，安全不变量才守得住
    private void applyPhase(Phase p) {
        SignalLight active = p.isNorthSouth() ? ns : ew;
        SignalLight waiting = p.isNorthSouth() ? ew : ns;
        active.switchTo(p.activeColor(), p.durationSeconds);
        waiting.switchTo(LightColor.RED, 0);
    }
    // 安全自检：任一时刻最多一个方向非红
    boolean isSafe() {
        return ns.isRed() || ew.isRed();
    }
}
public class TrafficLight {
    // smoke: 推进 7 秒后 NS 应变红、EW 变绿，且始终安全
    public static void main(String[] args) {
        Intersection x = new Intersection();
        boolean safe = true;
        for (int i = 0; i < 7; i++) {
            x.tick();
            safe = safe && x.isSafe();
        }
        System.out.println("NS=" + x.ns.color + " EW=" + x.ew.color + " safe=" + safe);
    }
}
