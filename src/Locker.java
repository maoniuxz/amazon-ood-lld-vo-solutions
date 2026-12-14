import java.util.*;
// 尺寸等级：包裹只能进 >= 自己尺寸的柜子
enum LockerSize { SMALL, MEDIUM, LARGE }
// 包裹是核心实体：有编号也有尺寸，不能只传一个 String
class Package {
    final String id;
    final LockerSize size;
    Package(String id, LockerSize size) {
        this.id = id;
        this.size = size;
    }
}

class LockerUnit {
    final String id;
    final LockerSize size;
    Package pkg; // null = 空闲
    LockerUnit(String id, LockerSize size) {
        this.id = id;
        this.size = size;
    }
    // 柜子是否空闲
    boolean isFree() {
        return pkg == null;
    }
    // 核心判断：空闲且尺寸够大，才能装下这个包裹
    boolean canFit(Package p) {
        return isFree() && size.ordinal() >= p.size.ordinal();
    }
    // 占用柜子（调用前必须先 canFit）
    void assign(Package p) {
        pkg = p;
    }
    // 释放柜子，返回取走的包裹
    Package release() {
        Package p = pkg;
        pkg = null;
        return p;
    }
}

class LockerService {
    private final List<LockerUnit> lockers = new ArrayList<>();
    // 注册一个柜子
    void addLocker(LockerUnit locker) {
        lockers.add(locker);
    }
    // 投递：找最小的能装下的柜子，原子占用
    synchronized String deliver(Package pkg) {
        LockerUnit best = findBestLocker(pkg);
        if (best == null) {
            throw new IllegalStateException("no locker available");
        }
        best.assign(pkg);
        return best.id;
    }
    // best-fit 扫描：能装下的里面选最小的，不浪费大柜
    private LockerUnit findBestLocker(Package pkg) {
        LockerUnit best = null;
        for (LockerUnit l : lockers) {
            if (!l.canFit(pkg)) {
                continue;
            }
            if (best == null || l.size.ordinal() < best.size.ordinal()) {
                best = l;
            }
        }
        return best;
    }
    // 取件：凭包裹号找到柜子并释放
    synchronized String pickup(String packageId) {
        for (LockerUnit l : lockers) {
            if (l.pkg != null && packageId.equals(l.pkg.id)) {
                l.release();
                return l.id;
            }
        }
        throw new IllegalArgumentException("package not found");
    }
}

public class Locker {
    // smoke: 投递两个包裹再取走一个
    public static void main(String[] args) {
        LockerService svc = new LockerService();
        svc.addLocker(new LockerUnit("L1", LockerSize.SMALL));
        svc.addLocker(new LockerUnit("L2", LockerSize.LARGE));
        System.out.println(svc.deliver(new Package("PKG-1", LockerSize.SMALL)));
        System.out.println(svc.deliver(new Package("PKG-2", LockerSize.MEDIUM)));
        System.out.println(svc.pickup("PKG-1"));
    }
}
