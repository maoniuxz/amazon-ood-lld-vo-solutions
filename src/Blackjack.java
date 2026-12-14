import java.util.*;
enum Suit { SPADES, HEARTS, DIAMONDS, CLUBS }
class Card {
    final Suit suit;
    final int rank; // 1=A, 11=J, 12=Q, 13=K
    Card(Suit suit, int rank) {
        this.suit = suit;
        this.rank = rank;
    }
    // 是否是 A
    boolean isAce() {
        return rank == 1;
    }
    // 基础点数：人头牌算 10，A 先算 11 由 Hand 降级
    int baseValue() {
        return isAce() ? 11 : Math.min(rank, 10);
    }
}
class Hand {
    final List<Card> cards = new ArrayList<>();
    // 发一张牌
    void add(Card c) {
        cards.add(c);
    }
    // 点数：有 A 且爆牌时把 A 从 11 降为 1，直到不爆或没有 A
    int value() {
        int sum = 0;
        int aces = 0;
        for (Card c : cards) {
            sum += c.baseValue();
            if (c.isAce()) {
                aces++;
            }
        }
        while (sum > 21 && aces > 0) {
            sum -= 10;
            aces--;
        }
        return sum;
    }
    // 是否爆牌
    boolean isBust() {
        return value() > 21;
    }
    // 是否天牌 Blackjack
    boolean isBlackjack() {
        return cards.size() == 2 && value() == 21;
    }
}
class Deck {
    private final Deque<Card> cards = new ArrayDeque<>();
    // 注入固定牌序（标准 52 张的组牌+洗牌只讲不写，见 follow-up）
    Deck(List<Card> fixed) {
        cards.addAll(fixed);
    }
    // 是否发完
    boolean isEmpty() {
        return cards.isEmpty();
    }
    // 发一张牌，牌发完明确报错而不是返回 null 让上层 NPE
    Card deal() {
        if (isEmpty()) {
            throw new IllegalStateException("deck empty");
        }
        return cards.pollFirst();
    }
}
class BlackjackGame {
    // 打一局：玩家先打到 standAt 点停手，庄家补到 17，返回结果文字
    String playRound(Deck deck, int playerStandAt) {
        Hand player = new Hand();
        Hand dealer = new Hand();
        player.add(deck.deal());
        dealer.add(deck.deal());
        player.add(deck.deal());
        dealer.add(deck.deal());
        if (player.isBlackjack()) {
            return "player blackjack";
        }
        while (player.value() < playerStandAt && !player.isBust()) {
            player.add(deck.deal());
        }
        if (player.isBust()) {
            return "player bust " + player.value();
        }
        while (dealer.value() < 17) {
            dealer.add(deck.deal());
        }
        return determineWinner(player, dealer);
    }
    // 比大小定胜负（庄家已补完牌）
    private String determineWinner(Hand player, Hand dealer) {
        if (dealer.isBust()) {
            return "dealer bust, player wins " + player.value();
        }
        if (player.value() > dealer.value()) {
            return "player wins " + player.value() + " vs " + dealer.value();
        }
        if (player.value() < dealer.value()) {
            return "dealer wins " + dealer.value() + " vs " + player.value();
        }
        return "push " + player.value();
    }
}
public class Blackjack {
    // smoke: 玩家 10+8=18 停手，庄家 10+6=16 补到 21，庄家赢
    public static void main(String[] args) {
        List<Card> fixed = List.of(
            new Card(Suit.SPADES, 10), new Card(Suit.HEARTS, 10),
            new Card(Suit.DIAMONDS, 8), new Card(Suit.CLUBS, 6),
            new Card(Suit.SPADES, 5));
        BlackjackGame game = new BlackjackGame();
        System.out.println(game.playRound(new Deck(fixed), 18));
    }
}
