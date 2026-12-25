package dev.modding.legacyconnector.host.render;

import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;

/** 1.21.1's growing native memory for vertices and indices. */
public final class ByteBufferBuilder implements AutoCloseable {
    private final int initialCapacity;
    private long pointer;
    private int capacity, written, start, results, generation;
    private MeshBuilder builder;

    public ByteBufferBuilder(int capacity) {
        initialCapacity = Math.max(64, capacity);
    }

    public MeshBuilder builder() {
        if (builder == null) builder = new MeshBuilder(initialCapacity);
        return builder;
    }

    /** The address to write the next {@code bytes} to. Addresses given before may no longer hold after this. */
    public long reserve(int bytes) {
        int at = written, end = at + bytes;
        if (end > capacity) {
            int size = Math.max(end, Math.max(initialCapacity, capacity + Math.min(capacity, 1 << 21)));
            pointer = pointer == 0 ? MemoryUtil.nmemAllocChecked(size) : MemoryUtil.nmemReallocChecked(pointer, size);
            capacity = size;
        }
        written = end;
        return pointer + at;
    }

    /** What was written since the last call, or null for nothing. */
    public Result build() {
        if (written == start) return null;
        Result r = new Result(this, start, written - start, generation);
        start = written;
        results++;
        return r;
    }

    public void clear() {
        discard();
    }

    public void discard() {
        if (results > 0) {
            generation++;
            results = 0;
        }
        written = start = 0;
    }

    @Override
    public void close() {
        discard();
        generation++;
        if (pointer != 0) MemoryUtil.nmemFree(pointer);
        pointer = 0;
        capacity = 0;
        if (builder != null) {
            if (builder.building()) builder.end().release();
            // MemoryTracker takes its memory from this allocator and has no method to free it
            MemoryUtil.getAllocator(false).free(MemoryUtil.memAddress0(builder.buffer));
            builder = null;
        }
    }

    public static final class Result implements AutoCloseable {
        private final ByteBufferBuilder memory;
        private final int offset, size, generation;
        private boolean closed;

        private Result(ByteBufferBuilder memory, int offset, int size, int generation) {
            this.memory = memory;
            this.offset = offset;
            this.size = size;
            this.generation = generation;
        }

        ByteBufferBuilder memory() {
            return memory;
        }

        public ByteBuffer byteBuffer() {
            if (generation != memory.generation) throw new IllegalStateException("Buffer is no longer valid");
            return MemoryUtil.memByteBuffer(memory.pointer + offset, size);
        }

        @Override
        public void close() {
            if (closed) return;
            closed = true;
            if (generation == memory.generation && --memory.results <= 0) memory.discard();
        }
    }
}
