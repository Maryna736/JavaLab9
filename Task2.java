import java.util.concurrent.locks.*;

class RingBuffer<T> {
    private final Object[] items;
    private int head = 0; // індекс читання
    private int tail = 0; // індекс запису
    private final ReentrantLock lock = new ReentrantLock();
    private final Condition notEmpty = lock.newCondition();
    private final Condition notFull = lock.newCondition();

    RingBuffer(int capacity) {
        items = new Object[capacity + 1]; // одна комірка завжди вільна
    }

    private boolean isEmpty() { return head == tail; }
    private boolean isFull()  { return (tail + 1) % items.length == head; }

    public void put(T item) throws InterruptedException {
        lock.lockInterruptibly();
        try {
            while (isFull()) notFull.await();   // буфер повний - чекаємо місця
            items[tail] = item;
            tail = (tail + 1) % items.length;   // перехід на початок кільця
            notEmpty.signal();
        } finally {
            lock.unlock();
        }
    }

    @SuppressWarnings("unchecked")
    public T take() throws InterruptedException {
        lock.lockInterruptibly();
        try {
            while (isEmpty()) notEmpty.await(); // буфер порожній - чекаємо даних
            T item = (T) items[head];
            items[head] = null;
            head = (head + 1) % items.length;
            notFull.signal();
            return item;
        } finally {
            lock.unlock();
        }
    }
}

public class Task2 {
    public static void main(String[] args) throws InterruptedException {
        RingBuffer<String> buffer1 = new RingBuffer<>(10);
        RingBuffer<String> buffer2 = new RingBuffer<>(10);

        // 5 потоків-генераторів (демони)
        for (int i = 1; i <= 5; i++) {
            final int id = i;
            Thread producer = new Thread(() -> {
                int n = 0;
                try {
                    while (true) {
                        buffer1.put("Потік № " + id + " згенерував повідомлення " + (++n));
                    }
                } catch (InterruptedException ignored) { }
            });
            producer.setDaemon(true);
            producer.start();
        }

        // 2 потоки-перекладачі (демони)
        for (int i = 1; i <= 2; i++) {
            final int id = i;
            Thread translator = new Thread(() -> {
                try {
                    while (true) {
                        String msg = buffer1.take();
                        buffer2.put("Потік № " + id + " переклав повідомлення " + msg);
                    }
                } catch (InterruptedException ignored) { }
            });
            translator.setDaemon(true);
            translator.start();
        }

        // Основний потік вичитує та друкує 100 повідомлень
        for (int i = 1; i <= 100; i++) {
            System.out.println(i + ": " + buffer2.take());
        }
        // Усі інші потоки - демони, тож програма завершується
    }
}
