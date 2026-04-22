package com.sokoban.ds;

import com.sokoban.model.Command;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

/**
 * <h2>Estructura 4: Input Buffer (Cola de Comandos)</h2>
 *
 * <p>Implementa un buffer de entrada FIFO (First In, First Out) para los
 * comandos del jugador. Resuelve el problema de <em>input buffering</em>:
 * cuando el usuario presiona teclas rápidamente, los comandos no deben
 * perderse aunque el motor de juego no los procese inmediatamente.
 *
 * <h3>¿Por qué se necesita un buffer de input?</h3>
 * <p>En un juego con animaciones o con lógica de actualización por frames,
 * el procesamiento de input y la actualización del estado son asíncronos.
 * Sin buffer:
 * <pre>
 *   Frame 1: jugador presiona ↑, ↑, → (rápido)
 *   Procesado: solo ↑ (las otras se pierden)
 * </pre>
 * Con buffer:
 * <pre>
 *   Frame 1: encolar [↑, ↑, →]
 *   Frame 1: procesar ↑
 *   Frame 2: procesar ↑
 *   Frame 3: procesar →  ← ningún input se pierde
 * </pre>
 *
 * <h3>¿Por qué una cola (FIFO) y no una pila (LIFO)?</h3>
 * <p>Los comandos deben procesarse en el <strong>orden en que fueron generados</strong>
 * por el jugador. Una pila invertiría el orden (el último presionado se procesaría
 * primero), lo cual es incorrecto. La cola preserva la secuencia causal.
 *
 * <h3>Implementación con {@code ArrayDeque}:</h3>
 * <p>Se usa {@code ArrayDeque} (no {@code LinkedList}) porque:
 * <ul>
 *   <li>Acceso a cabeza/cola en O(1) real (no amortizado para deque de array).</li>
 *   <li>Mejor localidad de caché que una lista enlazada.</li>
 *   <li>Menos overhead de objeto por nodo (sin nodos enlazados).</li>
 * </ul>
 *
 * <h3>Análisis de complejidad:</h3>
 * <table border="1">
 *   <tr><th>Operación</th><th>Tiempo</th><th>Espacio</th></tr>
 *   <tr><td>{@link #enqueue(Command)}</td>
 *       <td>O(1) amortizado</td>
 *       <td>O(1) amortizado</td></tr>
 *   <tr><td>{@link #dequeue()}</td>
 *       <td>O(1)</td>
 *       <td>O(1)</td></tr>
 *   <tr><td>{@link #peek()}</td>
 *       <td>O(1)</td>
 *       <td>O(1)</td></tr>
 *   <tr><td>{@link #drainAll()}</td>
 *       <td>O(n) — procesa todos los comandos pendientes</td>
 *       <td>O(1)</td></tr>
 *   <tr><td>Espacio total</td>
 *       <td colspan="2">O(n) — n comandos encolados</td></tr>
 * </table>
 *
 * <h3>Capacidad máxima:</h3>
 * <p>Se puede limitar la capacidad para evitar acumulación de comandos obsoletos
 * (por ejemplo, si el juego se pausa). Con {@link #InputBuffer(int)}, los
 * comandos en exceso se descartan silenciosamente (drop-tail policy).
 */
public class InputBuffer {

    /** Cola interna FIFO de comandos. */
    private final Deque<Command> queue;

    /**
     * Capacidad máxima del buffer.
     * {@code -1} = sin límite (buffer no acotado).
     */
    private final int capacity;

    /** Total de comandos encolados desde la creación (incluyendo descartados). */
    private long totalEnqueued;

    /** Total de comandos descartados por capacidad llena. */
    private long totalDropped;

    // ─────────────────────────────────────────────────────
    //  Constructores
    // ─────────────────────────────────────────────────────

    /**
     * Crea un buffer de capacidad ilimitada.
     * Adecuado para pruebas y análisis de replays.
     */
    public InputBuffer() {
        this(-1);
    }

    /**
     * Crea un buffer con capacidad máxima.
     * Cuando el buffer está lleno, nuevos comandos se descartan (drop-tail).
     *
     * <p>Capacidades recomendadas:
     * <ul>
     *   <li>Juego con animaciones: 8–16 comandos</li>
     *   <li>Análisis de soluciones / replay: sin límite (-1)</li>
     * </ul>
     *
     * @param capacity capacidad máxima (&gt; 0, o -1 para ilimitado)
     */
    public InputBuffer(int capacity) {
        if (capacity == 0 || capacity < -1) {
            throw new IllegalArgumentException(
                    "capacity debe ser > 0 o -1 (ilimitado). Recibido: " + capacity);
        }
        this.queue         = new ArrayDeque<>();
        this.capacity      = capacity;
        this.totalEnqueued = 0L;
        this.totalDropped  = 0L;
    }

    // ─────────────────────────────────────────────────────
    //  API pública
    // ─────────────────────────────────────────────────────

    /**
     * Añade un comando al final de la cola (generado por el jugador).
     *
     * <p>Si el buffer está lleno (capacidad configurada), el comando se descarta
     * silenciosamente y se incrementa {@link #getTotalDropped()}.
     *
     * <p><strong>Complejidad: O(1) amortizado.</strong>
     *
     * @param command comando a encolar (no nulo)
     * @return {@code true} si el comando fue encolado; {@code false} si fue descartado
     */
    public boolean enqueue(Command command) {
        if (command == null) throw new IllegalArgumentException("command no puede ser null");
        totalEnqueued++;

        if (capacity > 0 && queue.size() >= capacity) {
            totalDropped++;
            return false; // drop-tail: descartamos el nuevo (la cola vieja se preserva)
        }

        queue.offer(command); // O(1) amortizado — añade al final de la cola
        return true;
    }

    /**
     * Extrae y retorna el próximo comando a procesar (frente de la cola).
     *
     * <p>Llamar desde el bucle principal del juego (game loop) en cada frame.
     *
     * <p><strong>Complejidad: O(1).</strong>
     *
     * @return el próximo comando
     * @throws java.util.NoSuchElementException si la cola está vacía
     */
    public Command dequeue() {
        if (queue.isEmpty()) {
            throw new java.util.NoSuchElementException("InputBuffer vacío");
        }
        return queue.poll(); // O(1) — extrae del frente
    }

    /**
     * Versión segura de {@link #dequeue()} que retorna {@link Optional#empty()}
     * si la cola está vacía.
     *
     * <p><strong>Complejidad: O(1).</strong>
     *
     * @return Optional con el siguiente comando, o vacío si no hay pendientes
     */
    public Optional<Command> tryDequeue() {
        return Optional.ofNullable(queue.poll());
    }

    /**
     * Consulta el próximo comando sin extraerlo de la cola.
     *
     * <p><strong>Complejidad: O(1).</strong>
     *
     * @return el próximo comando, o {@code null} si está vacía
     */
    public Command peek() {
        return queue.peek();
    }

    /**
     * Procesa todos los comandos pendientes llamando al consumidor dado.
     * El buffer queda vacío después de esta operación.
     *
     * <p>Uso típico en el game loop cuando se quiere procesar todos los
     * inputs acumulados en un tick:
     * <pre>
     *   inputBuffer.drainAll(cmd -&gt; gameEngine.process(cmd));
     * </pre>
     *
     * <p><strong>Complejidad: O(n)</strong> donde n = comandos pendientes.
     *
     * @param consumer función que procesa cada comando en orden FIFO
     */
    public void drainAll(java.util.function.Consumer<Command> consumer) {
        while (!queue.isEmpty()) {
            consumer.accept(queue.poll()); // O(1) por iteración
        }
    }

    /**
     * Descarta todos los comandos pendientes sin procesarlos.
     * Útil al pausar el juego, cambiar de nivel o reiniciar.
     *
     * <p><strong>Complejidad: O(n).</strong>
     */
    public void clear() {
        queue.clear();
    }

    // ─────────────────────────────────────────────────────
    //  Estado y estadísticas
    // ─────────────────────────────────────────────────────

    /** @return número de comandos actualmente en la cola (pendientes de procesar) */
    public int size() { return queue.size(); }

    /** @return {@code true} si no hay comandos pendientes */
    public boolean isEmpty() { return queue.isEmpty(); }

    /** @return capacidad máxima (-1 = ilimitada) */
    public int getCapacity() { return capacity; }

    /** @return total de comandos encolados desde la creación (incluye descartados) */
    public long getTotalEnqueued() { return totalEnqueued; }

    /** @return total de comandos descartados por capacidad llena */
    public long getTotalDropped() { return totalDropped; }

    /**
     * @return razón de comandos descartados (0.0 si ninguno fue descartado)
     */
    public double getDropRate() {
        return totalEnqueued == 0 ? 0.0 : (double) totalDropped / totalEnqueued;
    }

    @Override
    public String toString() {
        return String.format(
                "InputBuffer{pendientes=%d, capacidad=%s, total=%d, descartados=%d}",
                size(),
                capacity == -1 ? "∞" : String.valueOf(capacity),
                totalEnqueued, totalDropped);
    }
}

