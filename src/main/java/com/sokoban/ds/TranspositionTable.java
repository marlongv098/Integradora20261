package com.sokoban.ds;

import com.sokoban.hash.ZobristHasher;
import com.sokoban.model.GameState;

import java.util.HashMap;
import java.util.Map;

/**
 * <h2>Estructura 1 — Tabla de Transposición (HashMap + Zobrist)</h2>
 *
 * <p>Registra los estados del tablero ya visitados para evitar re-explorar
 * ciclos en el grafo de estados. Técnica clásica en IA para juegos y en
 * algoritmos de búsqueda (BFS, A*, IDA*).
 *
 * <h3>Arquitectura interna</h3>
 * <pre>
 *   HashMap&lt;Long, GameState&gt;
 *     clave  = hash Zobrist de 64 bits
 *     valor  = GameState original (para resolver colisiones de hash)
 * </pre>
 *
 * <h3>Manejo de colisiones Zobrist</h3>
 * <p>Prob(colisión) ≈ 2^-64. Si ocurre, se compara con {@code equals()}
 * antes de marcar como visitado → sin falsos positivos.
 *
 * <h3>Complejidad</h3>
 * <table border="1">
 *   <tr><th>Operación</th><th>Promedio</th><th>Espacio</th></tr>
 *   <tr><td>markVisited</td><td>O(B)</td><td>O(1) amortizado</td></tr>
 *   <tr><td>isVisited</td><td>O(B)</td><td>O(1)</td></tr>
 *   <tr><td>checkAndMark</td><td>O(B)</td><td>O(1)</td></tr>
 *   <tr><td>clear</td><td>O(n)</td><td>—</td></tr>
 *   <tr><td>Total espacio</td><td colspan="2">O(n·B)</td></tr>
 * </table>
 * B = número de cajas, n = estados almacenados.
 */
public class TranspositionTable {

    private final Map<Long, GameState> table;
    private final ZobristHasher hasher;
    private long hitCount;
    private long insertCount;

    public TranspositionTable(ZobristHasher hasher) {
        this(hasher, 16);
    }

    /**
     * @param hasher          hasher configurado para el tamaño del tablero
     * @param initialCapacity pre-dimensionar para evitar rehashings (usa estimación × 4/3)
     */
    public TranspositionTable(ZobristHasher hasher, int initialCapacity) {
        this.hasher      = hasher;
        this.table       = new HashMap<>(initialCapacity);
        this.hitCount    = 0L;
        this.insertCount = 0L;
    }

    /**
     * Registra el estado como visitado. Complejidad: O(B) promedio.
     */
    public void markVisited(GameState state) {
        long key = hasher.hash(state);
        table.putIfAbsent(key, state);
        insertCount++;
    }

    /**
     * Verifica si el estado ya fue visitado. Complejidad: O(B) promedio.
     *
     * <p>Si hay colisión de hash (hash igual, estado diferente), retorna
     * {@code false} conservativamente para no perder estados no explorados.
     */
    public boolean isVisited(GameState state) {
        long key    = hasher.hash(state);
        GameState stored = table.get(key);
        if (stored == null) return false;
        boolean visited = stored.equals(state);
        if (visited) hitCount++;
        return visited;
    }

    /**
     * Atajo: verifica y marca en una sola llamada. Complejidad: O(B).
     *
     * <pre>
     *   if (transTable.checkAndMark(nextState)) continue; // ya visitado
     * </pre>
     *
     * @return true si el estado ya estaba → ciclo detectado
     */
    public boolean checkAndMark(GameState state) {
        if (isVisited(state)) return true;
        markVisited(state);
        return false;
    }

    /** Limpia todos los estados. Complejidad: O(n). */
    public void clear() {
        table.clear();
        hitCount    = 0L;
        insertCount = 0L;
    }

    public int    size()           { return table.size();  }
    public boolean isEmpty()       { return table.isEmpty(); }
    public long   getHitCount()    { return hitCount;      }
    public long   getInsertCount() { return insertCount;   }
    public double getHitRatio()    {
        return insertCount == 0 ? 0.0 : (double) hitCount / insertCount;
    }

    @Override
    public String toString() {
        return String.format(
            "TranspositionTable{size=%d, hits=%d, inserciones=%d, hitRatio=%.2f%%}",
            size(), hitCount, insertCount, getHitRatio() * 100);
    }
}
