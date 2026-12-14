import java.util.*;
class QaUser {
    final String id;
    final String name;
    int reputation = 0;
    QaUser(String id, String name) {
        this.id = id;
        this.name = name;
    }
}
class Tag {
    final String name;
    Tag(String name) {
        this.name = name;
    }
}
class Question {
    final String id;
    final QaUser author;
    final String title;
    final Set<Tag> tags = new HashSet<>();
    int score = 0;
    String acceptedAnswerId; // null = 未采纳
    Question(String id, QaUser author, String title) {
        this.id = id;
        this.author = author;
        this.title = title;
    }
    // 给问题打标签
    void addTag(Tag tag) {
        tags.add(tag);
    }
    // 是否已有采纳答案
    boolean hasAcceptedAnswer() {
        return acceptedAnswerId != null;
    }
}
class Answer {
    final String id;
    final QaUser author;
    final String questionId;
    int score = 0;
    Answer(String id, QaUser author, String questionId) {
        this.id = id;
        this.author = author;
        this.questionId = questionId;
    }
}
class QaService {
    static final int UPVOTE_REPUTATION = 10;
    static final int ACCEPT_REPUTATION = 15;
    private final Map<String, Question> questions = new HashMap<>();
    private final Map<String, Answer> answers = new HashMap<>();
    private final Set<String> voteKeys = new HashSet<>(); // voterId:targetId 防重复投票
    // 提问
    void ask(Question q) {
        questions.put(q.id, q);
    }
    // 回答
    void answer(Answer a) {
        if (!questions.containsKey(a.questionId)) {
            throw new IllegalArgumentException("unknown question");
        }
        answers.put(a.id, a);
    }
    // 某人是否已对某目标投过票
    boolean hasVoted(String voterId, String targetId) {
        return voteKeys.contains(voterId + ":" + targetId);
    }
    // 给答案投票：+1 时作者 +10 声望，一人对同一目标只能投一次
    synchronized void upvoteAnswer(String voterId, String answerId) {
        Answer a = answers.get(answerId);
        if (a == null) {
            throw new IllegalArgumentException("unknown answer");
        }
        if (hasVoted(voterId, answerId)) {
            throw new IllegalStateException("already voted");
        }
        voteKeys.add(voterId + ":" + answerId);
        a.score++;
        a.author.reputation += UPVOTE_REPUTATION;
    }
    // 采纳前置条件：问答配对且未采纳过
    private boolean canAccept(Question q, Answer a, String questionId) {
        return q != null
            && a != null
            && a.questionId.equals(questionId)
            && !q.hasAcceptedAnswer();
    }
    // 采纳答案：被采纳作者 +15 声望，一题只能采纳一个
    synchronized void accept(String questionId, String answerId) {
        Question q = questions.get(questionId);
        Answer a = answers.get(answerId);
        if (!canAccept(q, a, questionId)) {
            throw new IllegalStateException("cannot accept this answer");
        }
        q.acceptedAnswerId = answerId;
        a.author.reputation += ACCEPT_REPUTATION;
    }
}
public class StackOverflowQa {
    // smoke: 回答被赞 1 次又被采纳，作者声望 = 10 + 15 = 25
    public static void main(String[] args) {
        QaService qa = new QaService();
        QaUser asker = new QaUser("u1", "Asker");
        QaUser expert = new QaUser("u2", "Expert");
        Question q = new Question("q1", asker, "How does GC work?");
        q.addTag(new Tag("java"));
        qa.ask(q);
        qa.answer(new Answer("a1", expert, "q1"));
        qa.upvoteAnswer("u3", "a1");
        qa.accept("q1", "a1");
        System.out.println("reputation=" + expert.reputation);
    }
}
