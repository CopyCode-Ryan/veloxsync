package tech.coffers.veloxsync.engine.failsafe;

import tech.coffers.veloxsync.core.Record;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In-memory implementation of DeadLetterQueue.
 * 
 * <p>
 * Suitable for development and small-scale deployments.
 * For production, consider a persistent implementation backed by
 * a database or message queue.
 *
 * @author VeloxSync Team
 * @since 1.0.0
 */
public class InMemoryDeadLetterQueue implements DeadLetterQueue {

    private final CopyOnWriteArrayList<DeadLetter> deadLetters = new CopyOnWriteArrayList<>();
    private final int maxSize;

    public InMemoryDeadLetterQueue() {
        this(10000);
    }

    public InMemoryDeadLetterQueue(int maxSize) {
        this.maxSize = maxSize;
    }

    @Override
    public void add(Record record, String reason) {
        if (deadLetters.size() >= maxSize) {
            // Remove oldest entries when at capacity
            deadLetters.removeFirst();
        }
        deadLetters.add(new DeadLetter(record, reason, System.currentTimeMillis()));
    }

    @Override
    public List<DeadLetter> getAll() {
        return new ArrayList<>(deadLetters);
    }

    @Override
    public int size() {
        return deadLetters.size();
    }

    @Override
    public void clear() {
        deadLetters.clear();
    }
}
