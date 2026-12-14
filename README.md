# Amazon OOD / LLD VO 可完成版 — 23 题题解

这是 Amazon OOD/LLD VO 可完成版的 23 题题解：21 道主问题 + 2 道 Bonus，按完整版原序排列。
定位是「能在 VO 里真写完」：每题只写核心路径（核心 Java 一般 83–115 行，大题注明只写哪部分），
其余扩展靠讲——每题都给了只讲不写的面试标准答案（30–60 秒英文 talk track + 关键签名），
被追问时能立刻落笔。

每题包含：时间预算、澄清问题与默认假设、核心 API、精简类设计、完整 UML 类图
（Mermaid，标注真写 / 只讲，含类框清单与连接线关系清单）、核心 Java 代码、
写什么 vs 只讲什么、只讲不写面试标准答案、dry run、follow-up 文字回答 + 示例代码、翻车点。

## 23 题索引

| # | 题名 | Pattern / 关键词 | 代码行数 | 题解 | Java 源码 |
| --- | --- | --- | --- | --- | --- |
| 1 | Amazon Locker | 状态/枚举 / 原子 claim | 92 | [solutions/01-amazon-locker.md](solutions/01-amazon-locker.md) | [src/Locker.java](src/Locker.java) |
| 2 | Parking Lot | Strategy / 状态/枚举 | 115 | [solutions/02-parking-lot.md](solutions/02-parking-lot.md) | [src/Parking.java](src/Parking.java) |
| 3 | Movie Ticket Booking | 状态机 / 原子 claim | 105 | [solutions/03-movie-ticket-booking.md](solutions/03-movie-ticket-booking.md) | [src/MovieTicket.java](src/MovieTicket.java) |
| 4 | Library Management | 集合不变量 | 115 | [solutions/04-library-management.md](solutions/04-library-management.md) | [src/Library.java](src/Library.java) |
| 5 | Elevator System | 状态机 / 调度 | 115 | [solutions/05-elevator-system.md](solutions/05-elevator-system.md) | [src/Elevator.java](src/Elevator.java) |
| 6 | Vending Machine | State | 110 | [solutions/06-vending-machine.md](solutions/06-vending-machine.md) | [src/Vending.java](src/Vending.java) |
| 7 | Rate Limiter | Strategy / DI/Clock 注入 | 115 | [solutions/07-rate-limiter.md](solutions/07-rate-limiter.md) | [src/RateLimiter.java](src/RateLimiter.java) |
| 8 | Hotel Reservation | 区间重叠 / 状态/枚举 | 122 | [solutions/08-hotel-reservation.md](solutions/08-hotel-reservation.md) | [src/Hotel.java](src/Hotel.java) |
| 9 | Pizza Price Calculator | RuleEngine / Decorator（备选） | 97 | [solutions/09-pizza-price-calculator.md](solutions/09-pizza-price-calculator.md) | [src/Pizza.java](src/Pizza.java) |
| 10 | Food Delivery | 状态机 | 115 | [solutions/10-food-delivery.md](solutions/10-food-delivery.md) | [src/FoodDelivery.java](src/FoodDelivery.java) |
| 11 | ATM | Chain of Responsibility / 贪心出钞 | 123 | [solutions/11-atm.md](solutions/11-atm.md) | [src/Atm.java](src/Atm.java) |
| 12 | Chess | 多态/模板 / 只写核心 | 132 | [solutions/12-chess.md](solutions/12-chess.md) | [src/Chess.java](src/Chess.java) |
| 13 | Amazon Kindle | 状态分离 | 115 | [solutions/13-amazon-kindle.md](solutions/13-amazon-kindle.md) | [src/Kindle.java](src/Kindle.java) |
| 14 | Restaurant Reservation | 区间重叠 / best-fit | 101 | [solutions/14-restaurant-reservation.md](solutions/14-restaurant-reservation.md) | [src/Restaurant.java](src/Restaurant.java) |
| 15 | Blackjack | 规则建模 | 115 | [solutions/15-blackjack.md](solutions/15-blackjack.md) | [src/Blackjack.java](src/Blackjack.java) |
| 16 | Unix File Search | Composite | 115 | [solutions/16-unix-file-search.md](solutions/16-unix-file-search.md) | [src/FileSearch.java](src/FileSearch.java) |
| 17 | Voting System | 集合不变量 | 89 | [solutions/17-voting-system.md](solutions/17-voting-system.md) | [src/Voting.java](src/Voting.java) |
| 18 | Traffic Light | State / 安全不变量 | 84 | [solutions/18-traffic-light.md](solutions/18-traffic-light.md) | [src/TrafficLight.java](src/TrafficLight.java) |
| 19 | Coffee Maker | 先查后扣 | 83 | [solutions/19-coffee-maker.md](solutions/19-coffee-maker.md) | [src/CoffeeMaker.java](src/CoffeeMaker.java) |
| 20 | Tic-Tac-Toe | 规则建模 | 113 | [solutions/20-tic-tac-toe.md](solutions/20-tic-tac-toe.md) | [src/TicTacToe.java](src/TicTacToe.java) |
| 21 | Airport Boarding | 优先队列 | 93 | [solutions/21-airport-boarding.md](solutions/21-airport-boarding.md) | [src/Boarding.java](src/Boarding.java) |
| 22 | Internal Stack Overflow（Bonus） | 规则建模 | 115 | [solutions/22-internal-stack-overflow.md](solutions/22-internal-stack-overflow.md) | [src/StackOverflowQa.java](src/StackOverflowQa.java) |
| 23 | File Converter（Bonus） | 图 + BFS / 无 GoF | 103 | [solutions/23-file-converter.md](solutions/23-file-converter.md) | [src/FileConverter.java](src/FileConverter.java) |

## 使用说明

### 怎么练一题

1. 先读澄清问题与默认假设，练习开口先问、问不到就按默认假设走。
2. 看核心 API 与 UML：实线粗框是面试真写的类，虚线灰框是只讲不写的类，不要试图全写。
3. 按时间预算计时默写核心 Java，只写「白板上真写」那几项；写完拿 dry run 的例子走一遍。
4. 背只讲不写的 talk track：不写代码也能让面试官确认你懂，被要求写时先落关键签名。
5. 最后过 follow-up（文字 + 示例代码）和翻车点。

### 怎么编译运行

`src/` 下每题是一个独立的单文件 Java 程序（带 `main`），类名与题解代码一致。逐个编译运行，例如第 1 题：

```bash
javac -d /tmp/ood-out src/Locker.java
java -cp /tmp/ood-out Locker
```

注意：每题是互相独立的单文件解答，不同题之间可能重用辅助类名（如 `Card`、`Board`），
所以请逐个文件编译，不要把 `src/` 下全部文件一起编译。

### 目录结构

```text
README.md          本文件：说明 + 23 题索引
solutions/         每题一个 Markdown 题解（01–23，按完整版原序）
src/               每题核心 Java 单文件源码（可独立编译运行）
```
