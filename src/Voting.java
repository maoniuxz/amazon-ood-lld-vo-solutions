import java.util.*;
enum ElectionStatus { OPEN, CLOSED }
class Candidate {
    final String id;
    final String name;
    Candidate(String id, String name) {
        this.id = id;
        this.name = name;
    }
}
// 选民是实体：一人一票的不变量挂在 Voter 身份上
class Voter {
    final String id;
    final String name;
    Voter(String id, String name) {
        this.id = id;
        this.name = name;
    }
}
class Election {
    private final Map<String, Candidate> candidates = new HashMap<>();
    private final Map<String, Integer> tally = new HashMap<>();
    private final Set<String> votedVoterIds = new HashSet<>();
    ElectionStatus status = ElectionStatus.OPEN;
    // 注册候选人
    void addCandidate(Candidate c) {
        candidates.put(c.id, c);
        tally.put(c.id, 0);
    }
    // 是否还在投票期
    boolean isOpen() {
        return status == ElectionStatus.OPEN;
    }
    // 某选民是否已经投过
    boolean hasVoted(Voter voter) {
        return votedVoterIds.contains(voter.id);
    }
    // 投票：一人一票是核心不变量，校验与计票同一临界区
    synchronized void castVote(Voter voter, String candidateId) {
        if (!isOpen()) {
            throw new IllegalStateException("election closed");
        }
        if (!candidates.containsKey(candidateId)) {
            throw new IllegalArgumentException("unknown candidate");
        }
        if (hasVoted(voter)) {
            throw new IllegalStateException("already voted");
        }
        votedVoterIds.add(voter.id);
        tally.merge(candidateId, 1, Integer::sum);
    }
    // 关闭投票
    void close() {
        status = ElectionStatus.CLOSED;
    }
    // 当前得票（开放期间也可查实时计数）
    int votesOf(String candidateId) {
        return tally.getOrDefault(candidateId, 0);
    }
    // 赢家：票数最高者，并列时返回先达到者（简化口径，面试时说明）
    Candidate winner() {
        Candidate best = null;
        for (Candidate c : candidates.values()) {
            if (best == null || votesOf(c.id) > votesOf(best.id)) {
                best = c;
            }
        }
        return best;
    }
}
public class Voting {
    // smoke: 3 票投 A、1 票投 B，重复投票被拒，A 获胜
    public static void main(String[] args) {
        Election e = new Election();
        e.addCandidate(new Candidate("A", "Alice"));
        e.addCandidate(new Candidate("B", "Bob"));
        e.castVote(new Voter("v1", "Voter 1"), "A");
        e.castVote(new Voter("v2", "Voter 2"), "A");
        e.castVote(new Voter("v3", "Voter 3"), "B");
        e.castVote(new Voter("v4", "Voter 4"), "A");
        try {
            e.castVote(new Voter("v1", "Voter 1"), "B");
        } catch (IllegalStateException ex) {
            System.out.println("dup rejected");
        }
        e.close();
        System.out.println("winner=" + e.winner().id + " votes=" + e.votesOf("A"));
    }
}
