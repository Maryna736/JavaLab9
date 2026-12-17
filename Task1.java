import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

class Account {
    private static final AtomicInteger COUNTER = new AtomicInteger();
    final int id = COUNTER.incrementAndGet();
    private int balance;

    Account(int balance) { this.balance = balance; }

    int getBalance() { return balance; }

    boolean withdraw(int amount) {
        if (balance < amount) return false; // баланс не може бути від'ємним
        balance -= amount;
        return true;
    }

    void deposit(int amount) { balance += amount; }
}

class Bank {
    public boolean transfer(Account from, Account to, int amount) {
        if (from == to) return true;

        // Фіксований порядок захоплення замків (за id) => без deadlock
        Account first  = from.id < to.id ? from : to;
        Account second = from.id < to.id ? to : from;

        synchronized (first) {
            synchronized (second) {
                if (!from.withdraw(amount)) return false;
                to.deposit(amount);
                return true;
            }
        }
    }

    public long totalMoney(List<Account> accounts) {
        long sum = 0;
        for (Account a : accounts) {
            synchronized (a) { sum += a.getBalance(); }
        }
        return sum;
    }
}

public class Task1 {
    public static void main(String[] args) throws InterruptedException {
        final int ACCOUNTS = 100;
        final int THREADS = 5000;

        Bank bank = new Bank();
        Random rnd = new Random();

        List<Account> accounts = new ArrayList<>();
        for (int i = 0; i < ACCOUNTS; i++) {
            accounts.add(new Account(rnd.nextInt(10_000)));
        }

        long before = bank.totalMoney(accounts);
        System.out.println("Грошей до переказів:    " + before);

        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch done = new CountDownLatch(THREADS);

        for (int i = 0; i < THREADS; i++) {
            pool.execute(() -> {
                try {
                    ThreadLocalRandom r = ThreadLocalRandom.current();
                    Account from = accounts.get(r.nextInt(ACCOUNTS));
                    Account to = accounts.get(r.nextInt(ACCOUNTS));
                    bank.transfer(from, to, r.nextInt(5_000));
                } finally {
                    done.countDown();
                }
            });
        }

        done.await();
        pool.shutdown();

        long after = bank.totalMoney(accounts);
        System.out.println("Грошей після переказів: " + after);
        System.out.println(before == after ? "OK: суми збігаються" : "ПОМИЛКА: суми різні!");
    }
}
