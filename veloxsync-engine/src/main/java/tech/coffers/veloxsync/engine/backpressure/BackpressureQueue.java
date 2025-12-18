package tech.coffers.veloxsync.engine.backpressure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Bounded blocking queue with backpressure support.
 * 
 * <p>
 * This queue is a critical component for preventing OutOfMemoryError.
 * When the queue is full, producers are blocked until consumers drain it.
 *
 * <p>
 * <b>How it prevents OOM:</b>
 * <ul>
 * <li>Fixed capacity limits the number of records in memory</li>
 * <li>Blocks producers when queue is full (backpressure)</li>
 * <li>Combined with Virtual Threads, blocked producers don't waste
 * resources</li>
 * </ul>
 *
 * <p>
 * <b>Memory calculation:</b>
 * If each record is ~1KB and capacity is 10,000, max memory usage is ~10MB.
 * This is predictable and controllable.
 *
 * @param <T> The type of elements in the queue
 * @author VeloxSync Team
 * @since 1.0.0
 */
public class BackpressureQueue<T> {

    private static final Logger log = LoggerFactory.getLogger(BackpressureQueue.class);

    private final BlockingQueue<T> queue;
    private final int capacity;
    private final AtomicBoolean complete = new AtomicBoolean(false);

    /**
     * Creates a backpressure queue with the specified capacity.
     *
     * @param capacity Maximum number of elements in the queue
     */
    public BackpressureQueue(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive");
        }
        this.capacity = capacity;
        this.queue = new LinkedBlockingQueue<>(capacity);
    }

    /**
     * Adds an element to the queue, blocking if full.
     * 
     * <p>
     * This method implements backpressure by blocking the calling thread
     * when the queue is at capacity. With virtual threads, this blocking
     * is very efficient.
     *
     * @param element The element to add
     */
    public void put(T element) {
        try {
            queue.put(element);
            if (log.isTraceEnabled() && queue.size() >= capacity * 0.9) {
                log.trace("Queue is nearly full: {}/{}", queue.size(), capacity);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while adding to queue", e);
        }
    }

    /**
     * Offers an element to the queue with a timeout.
     *
     * @param element The element to add
     * @param timeout Maximum time to wait
     * @param unit    Time unit
     * @return true if element was added, false if timeout elapsed
     */
    public boolean offer(T element, long timeout, TimeUnit unit) {
        try {
            return queue.offer(element, timeout, unit);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Retrieves and removes an element, waiting if necessary.
     *
     * @return The element, or null if the queue is complete and empty
     */
    public T take() {
        try {
            return queue.take();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    /**
     * Retrieves and removes an element with a timeout.
     *
     * @return The element, or null if timeout elapsed or queue is complete
     */
    public T poll() {
        try {
            return queue.poll(100, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    /**
     * Retrieves and removes an element with the specified timeout.
     *
     * @param timeout Maximum time to wait
     * @param unit    Time unit
     * @return The element, or null if timeout elapsed
     */
    public T poll(long timeout, TimeUnit unit) {
        try {
            return queue.poll(timeout, unit);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    /**
     * Marks the queue as complete (no more elements will be added).
     */
    public void markComplete() {
        complete.set(true);
    }

    /**
     * Returns whether the queue is marked as complete.
     */
    public boolean isComplete() {
        return complete.get();
    }

    /**
     * Returns whether the queue is empty.
     */
    public boolean isEmpty() {
        return queue.isEmpty();
    }

    /**
     * Returns the current number of elements in the queue.
     */
    public int size() {
        return queue.size();
    }

    /**
     * Returns the queue capacity.
     */
    public int getCapacity() {
        return capacity;
    }

    /**
     * Returns the remaining capacity.
     */
    public int remainingCapacity() {
        return queue.remainingCapacity();
    }

    /**
     * Clears the queue.
     */
    public void clear() {
        queue.clear();
    }
}
