package com.sokoban.ds;

import com.sokoban.model.Command;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * <h2>Estructura 4 — Input Buffer (ArrayDeque FIFO)</h2>
 *
 * <p>Buffer de entrada para comandos del jugador. Resuelve el problema de
 * input buffering: cuando el usuario presiona teclas más rápido que la
 * velocidad de procesamiento del juego, los comandos no se pierden.
 *
 * <h3>¿Por qué cola FIFO y no pila LIFO?</h3>
 * <p>Los comandos deben procesarse en el orden en que fueron generados.
 * Una pila invertiría el orden → incorrecto. La cola preserva la secuencia causal.
 *
 * <h3>¿Por qué ArrayDeque y no LinkedList?</h3>
 * <ul>
 *   <li>Mejor localidad de caché (array contiguo vs nodos dispersos).</li>
 *   <li>Menos overhead por elemento (~4 bytes vs 24 bytes por nodo).</li>
 *   <li>O(1) en ambos extremos.</li>
 * </ul>
 *
 * <h3>Complejidad</h3>
 * <table border="1">
 *   <tr><th>Operación</th><th>Tiempo</th><th>Espacio</th></tr>
 *   <tr><td>enqueue</td><td>O(1) amortizado</td><td>O(1) amortizado</td></tr>
 *   <tr><td>dequeue</td><td>O(1)</td><td>O(1)</td></tr>
 *   <tr><td>peek</td><td>O(1)</td><td>O(1)</td></tr>
 *   <tr><td>drainAll</td><td>O(n)</td><td>O(1)</td></tr>
 *   <tr><td>Total espacio</td><td colspan="2">O(n)</td></tr>
 * </table>
 *
 * <h3>Política de desbordamiento</h3>
 * <p>Drop-tail: cuando el buffer está lleno, el nuevo comando se descarta
 * (la cola existente se preserva). Se puede monitorear con {@link #getDropRate()}.
 */
public class InputBuffer {

    private final Deque<Command> queue;
    /** Capacidad máxima. -1 = ilimitada. */
    private final int capacity;
    private long totalEnqueued;
    private long totalDropped;

    /** Buffer de capacidad ilimitada (para replays y tests). */
    public InputBuffer() { this(-1); }

    /**
     * Buffer acotado.
     * @param capacity máximo de comandos en cola (&gt; 0 o -1 para ilimitado)
     */
    public InputBuffer(int capacity) {
        if (capacity == 0 || capacity < -1)
            throw new IllegalArgumentException(
                    "capacity debe ser > 0 o -1. Recibido: " + capacity);
        this.queue         = new ArrayDeque<>();
        this.capacity      = capacity;
        this.totalEnqueued = 0L;
        this.totalDropped  = 0L;
    }

    /**
     * Encola un comando del jugador. Complejidad: O(1) amortizado.
     *
     * @param command comando a encolar (no nulo)
     * @return true si fue encolado; false si fue descartado por capacidad llena
     */
    public boolean enqueue(Command command) {
        if (command == null) throw new IllegalArgumentException("command null");
        totalEnqueued++;
        if (capacity > 0 && queue.size() >= capacity) {
            totalDropped++;
            return false;
        }
        queue.offer(command);
        return true;
    }

    /**
     * Extrae el próximo comando (frente de la cola). Complejidad: O(1).
     * @throws NoSuchElementException si la cola está vacía
     */
    public Command dequeue() {
        if (queue.isEmpty()) throw new NoSuchElementException("InputBuffer vacío");
        return queue.poll();
    }

    /**
     * Versión segura que retorna Optional. Complejidad: O(1).
     */
    public Optional<Command> tryDequeue() {
        return Optional.ofNullable(queue.poll());
    }

    /**
     * Consulta el próximo comando sin extraerlo. Complejidad: O(1).
     */
    public Command peek() { return queue.peek(); }

    /**
     * Procesa todos los comandos pendientes en orden FIFO. Complejidad: O(n).
     * <pre>
     *   inputBuffer.drainAll(cmd -&gt; gameEngine.process(cmd));
     * </pre>
     */
    public void drainAll(Consumer<Command> consumer) {
        while (!queue.isEmpty()) consumer.accept(queue.poll());
    }

    /** Descarta todos los comandos pendientes. O(n). */
    public void clear() { queue.clear(); }

    public int    size()            { return queue.size();   }
    public boolean isEmpty()        { return queue.isEmpty(); }
    public int    getCapacity()     { return capacity;        }
    public long   getTotalEnqueued(){ return totalEnqueued;   }
    public long   getTotalDropped() { return totalDropped;    }
    public double getDropRate() {
        return totalEnqueued == 0 ? 0.0 : (double) totalDropped / totalEnqueued;
    }

    @Override
    public String toString() {
        return String.format(
            "InputBuffer{pendientes=%d, capacidad=%s, total=%d, descartados=%d}",
            size(), capacity == -1 ? "∞" : String.valueOf(capacity),
            totalEnqueued, totalDropped);
    }
}
