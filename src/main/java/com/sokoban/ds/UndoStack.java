package com.sokoban.ds;

import com.sokoban.model.GameState;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EmptyStackException;
import java.util.Optional;

/**
 * <h2>Estructura 2 — Pila de Undo (ArrayDeque LIFO)</h2>
 *
 * <p>Implementa la funcionalidad de deshacer (Ctrl+Z) del jugador.
 * Cada movimiento válido apila el estado anterior; UNDO lo desapila y restaura.
 *
 * <h3>¿Por qué ArrayDeque y no Stack?</h3>
 * <ul>
 *   <li>{@code java.util.Stack} extiende {@code Vector} → sincronización
 *       innecesaria y overhead.</li>
 *   <li>{@code ArrayDeque} array dinámico sin sincronización → O(1) amortizado.</li>
 *   <li>Effective Java (Bloch, Item 65): "Usar Deque como pila".</li>
 * </ul>
 *
 * <h3>Complejidad</h3>
 * <table border="1">
 *   <tr><th>Operación</th><th>Tiempo</th><th>Espacio</th></tr>
 *   <tr><td>push</td><td>O(1) amortizado</td><td>O(1) amortizado</td></tr>
 *   <tr><td>undo / pop</td><td>O(1)</td><td>O(1)</td></tr>
 *   <tr><td>peek</td><td>O(1)</td><td>O(1)</td></tr>
 *   <tr><td>clear</td><td>O(n)</td><td>—</td></tr>
 *   <tr><td>Total espacio</td><td colspan="2">O(n·B)</td></tr>
 * </table>
 * Con límite de profundidad: O(K·B) espacio.
 */
public class UndoStack {

    /** Interfaz Deque (Effective Java §64: programar a interfaces). */
    private final Deque<GameState> stack;

    /** Profundidad máxima. -1 = ilimitada. */
    private final int maxDepth;

    /** Pila sin límite de profundidad (undo ilimitado). */
    public UndoStack() { this(-1); }

    /**
     * Pila con profundidad máxima.
     * Al superar el límite, el estado más antiguo se descarta (ventana deslizante).
     *
     * @param maxDepth máximo de estados guardados (&gt; 0 o -1 para ilimitado)
     */
    public UndoStack(int maxDepth) {
        if (maxDepth == 0 || maxDepth < -1)
            throw new IllegalArgumentException(
                    "maxDepth debe ser > 0 o -1. Recibido: " + maxDepth);
        this.stack    = new ArrayDeque<>();
        this.maxDepth = maxDepth;
    }

    /**
     * Guarda el estado actual ANTES de aplicar un movimiento.
     * Complejidad: O(1) amortizado.
     */
    public void push(GameState state) {
        if (state == null) throw new IllegalArgumentException("state no puede ser null");
        if (maxDepth > 0 && stack.size() >= maxDepth)
            stack.pollLast(); // descarta el más antiguo (abajo de la pila)
        stack.push(state);
    }

    /**
     * Deshace el último movimiento: retorna y elimina el estado más reciente.
     * Complejidad: O(1).
     *
     * @throws EmptyStackException si no hay movimientos para deshacer
     */
    public GameState undo() {
        if (stack.isEmpty()) throw new EmptyStackException();
        return stack.pop();
    }

    /**
     * Versión segura que no lanza excepción.
     * Complejidad: O(1).
     */
    public Optional<GameState> tryUndo() {
        return stack.isEmpty() ? Optional.empty() : Optional.of(stack.pop());
    }

    /**
     * Consulta el próximo estado de undo sin extraerlo.
     * Complejidad: O(1).
     */
    public GameState peek() {
        if (stack.isEmpty()) throw new EmptyStackException();
        return stack.peek();
    }

    public boolean canUndo()    { return !stack.isEmpty(); }
    public int     size()       { return stack.size();     }
    public boolean isEmpty()    { return stack.isEmpty();  }
    public int     getMaxDepth(){ return maxDepth;         }

    /** Limpia la pila. Llamar al iniciar nivel o al hacer RESET. O(n). */
    public void clear() { stack.clear(); }

    @Override
    public String toString() {
        return String.format("UndoStack{size=%d, maxDepth=%s, canUndo=%b}",
                size(), maxDepth == -1 ? "∞" : String.valueOf(maxDepth), canUndo());
    }
}
