package com.sokoban.ds;

import com.sokoban.model.GameState;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EmptyStackException;
import java.util.Optional;

/**
 * <h2>Estructura 2: Pila de Undo (Deshacer Acción)</h2>
 *
 * <p>Implementa la funcionalidad de <em>deshacer</em> (Ctrl+Z) del jugador
 * mediante una pila LIFO (Last In, First Out). Cada vez que el jugador realiza
 * un movimiento válido, el estado anterior se apila. Al presionar UNDO, el
 * estado más reciente se desapila y se restaura.
 *
 * <h3>¿Por qué una pila?</h3>
 * <p>La semántica de UNDO es exactamente la de una pila: el último estado
 * guardado es el primero en restaurarse. No se necesita acceso aleatorio;
 * solo PUSH (guardar) y POP (restaurar).
 *
 * <h3>Implementación con {@code ArrayDeque}:</h3>
 * <p>Java recomienda {@link ArrayDeque} sobre {@link java.util.Stack} por:
 * <ul>
 *   <li>{@code Stack} extiende {@code Vector}, que tiene sincronización
 *       innecesaria y overhead de memoria.</li>
 *   <li>{@code ArrayDeque} es respaldada por un array dinámico (amortizado O(1)
 *       push/pop) sin sincronización.</li>
 *   <li>Según <em>Effective Java</em> (Bloch, Item 65): "Usar Deque como pila".</li>
 * </ul>
 *
 * <h3>Análisis de complejidad:</h3>
 * <table border="1">
 *   <tr><th>Operación</th><th>Tiempo</th><th>Espacio</th></tr>
 *   <tr><td>{@link #push(GameState)}</td>
 *       <td>O(1) amortizado</td>
 *       <td>O(1) amortizado</td></tr>
 *   <tr><td>{@link #undo()}</td>
 *       <td>O(1)</td>
 *       <td>O(1)</td></tr>
 *   <tr><td>{@link #peek()}</td>
 *       <td>O(1)</td>
 *       <td>O(1)</td></tr>
 *   <tr><td>{@link #clear()}</td>
 *       <td>O(n)</td>
 *       <td>—</td></tr>
 *   <tr><td>Espacio total</td>
 *       <td colspan="2">O(n · B) — n estados guardados, B cajas por estado</td></tr>
 * </table>
 *
 * <p><strong>Nota espacial importante:</strong> cada {@link GameState} almacena una copia
 * del conjunto de cajas. Con B cajas y n estados en la pila, el espacio es O(n·B).
 * Para niveles con muchas cajas y profundidad de undo ilimitada, considerar
 * {@link #UndoStack(int)} con un límite de profundidad.
 *
 * <h3>Complejidad del {@code ArrayDeque} subyacente:</h3>
 * <p>{@code ArrayDeque} duplica su capacidad cuando se llena (como {@code ArrayList}).
 * El análisis amortizado demuestra que n operaciones push cuestan O(n) total,
 * es decir, O(1) amortizado por operación.
 */
public class UndoStack {

    /** Pila principal de estados. Usamos {@code Deque} como interfaz (principio de
     *  programación a interfaces, no implementaciones — Effective Java, Item 64). */
    private final Deque<GameState> stack;

    /**
     * Límite máximo de estados en la pila.
     * {@code -1} = sin límite.
     */
    private final int maxDepth;

    // ─────────────────────────────────────────────────────
    //  Constructores
    // ─────────────────────────────────────────────────────

    /**
     * Crea una pila de undo sin límite de profundidad.
     * Adecuado para juego académico donde se quiere undo ilimitado.
     */
    public UndoStack() {
        this(-1);
    }

    /**
     * Crea una pila de undo con profundidad máxima.
     * Al superar {@code maxDepth}, el estado más antiguo es descartado
     * (ventana deslizante), limitando el consumo de memoria.
     *
     * <p>Útil para versiones de producción que quieran limitar el undo a K movimientos.
     *
     * @param maxDepth profundidad máxima (&gt; 0, o -1 para ilimitado)
     */
    public UndoStack(int maxDepth) {
        if (maxDepth == 0 || maxDepth < -1) {
            throw new IllegalArgumentException(
                    "maxDepth debe ser > 0 o -1 (ilimitado). Recibido: " + maxDepth);
        }
        this.stack    = new ArrayDeque<>();
        this.maxDepth = maxDepth;
    }

    // ─────────────────────────────────────────────────────
    //  API pública
    // ─────────────────────────────────────────────────────

    /**
     * Guarda el estado actual antes de realizar un movimiento.
     * Llamar a este método ANTES de aplicar el movimiento al estado del juego.
     *
     * <p>Si se configuró {@code maxDepth}, descarta el estado más antiguo
     * cuando se supera el límite (ventana FIFO de estados de undo).
     *
     * <p><strong>Complejidad: O(1) amortizado.</strong>
     *
     * @param state estado actual del tablero a guardar (no nulo)
     */
    public void push(GameState state) {
        if (state == null) throw new IllegalArgumentException("state no puede ser null");

        // Si hay límite y estamos al tope, descartar el más antiguo (frente del deque)
        if (maxDepth > 0 && stack.size() >= maxDepth) {
            stack.pollFirst(); // O(1) — remueve el elemento más antiguo (abajo de la pila)
        }

        stack.push(state); // O(1) amortizado — añade al frente (arriba de la pila)
    }

    /**
     * Deshace el último movimiento: retorna y elimina el estado más reciente.
     *
     * <p>Semántica: el estado retornado debe reemplazar al estado actual del juego.
     *
     * <p><strong>Complejidad: O(1).</strong>
     *
     * @return el estado anterior al último movimiento
     * @throws EmptyStackException si no hay movimientos para deshacer
     */
    public GameState undo() {
        if (stack.isEmpty()) {
            throw new EmptyStackException(); // Semántica estándar de pila
        }
        return stack.pop(); // O(1) — remueve y retorna el frente (tope de la pila)
    }

    /**
     * Versión segura de {@link #undo()} que no lanza excepción.
     * Retorna {@link Optional#empty()} si la pila está vacía.
     *
     * <p><strong>Complejidad: O(1).</strong>
     *
     * @return Optional con el estado anterior, o vacío si no hay undo disponible
     */
    public Optional<GameState> tryUndo() {
        return stack.isEmpty() ? Optional.empty() : Optional.of(stack.pop());
    }

    /**
     * Consulta el estado que se restauraría con el próximo UNDO
     * sin removerlo de la pila.
     *
     * <p><strong>Complejidad: O(1).</strong>
     *
     * @return estado en el tope de la pila
     * @throws EmptyStackException si la pila está vacía
     */
    public GameState peek() {
        if (stack.isEmpty()) throw new EmptyStackException();
        return stack.peek();
    }

    /**
     * @return {@code true} si hay al menos un estado para deshacer
     */
    public boolean canUndo() { return !stack.isEmpty(); }

    /**
     * @return número de estados actualmente en la pila
     */
    public int size() { return stack.size(); }

    /**
     * @return {@code true} si la pila está vacía
     */
    public boolean isEmpty() { return stack.isEmpty(); }

    /**
     * @return profundidad máxima configurada (-1 = ilimitada)
     */
    public int getMaxDepth() { return maxDepth; }

    /**
     * Limpia todos los estados de la pila.
     * Llamar al iniciar un nuevo nivel o al hacer RESET.
     *
     * <p><strong>Complejidad: O(n).</strong>
     */
    public void clear() { stack.clear(); }

    @Override
    public String toString() {
        return String.format("UndoStack{size=%d, maxDepth=%s, canUndo=%b}",
                size(),
                maxDepth == -1 ? "∞" : String.valueOf(maxDepth),
                canUndo());
    }
}

