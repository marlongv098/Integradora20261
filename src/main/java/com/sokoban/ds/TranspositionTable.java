package com.sokoban.ds;

import com.sokoban.hash.ZobristHasher;
import com.sokoban.model.GameState;

import java.util.HashMap;
import java.util.Map;

/**
 * <h2>Estructura 1: Tabla de Transposición</h2>
 *
 * <p>Una tabla de transposición es una tabla hash que registra los estados
 * del tablero ya visitados, evitando re-explorar ciclos en el grafo de estados.
 * Es una técnica clásica en IA para juegos (ajedrez, go, Sokoban) y en
 * algoritmos de búsqueda (BFS, A*, IDA*).
 *
 * <h3>¿Qué es un ciclo en el grafo de estados?</h3>
 * <p>En Sokoban, el jugador puede moverse libremente sin empujar cajas,
 * lo que crea ciclos: A → B → A → B → ... Un solucionador sin memoria
 * exploraría estos ciclos infinitamente. La tabla de transposición corta
 * estos ciclos en O(1) por consulta.
 *
 * <h3>Arquitectura interna:</h3>
 * <pre>
 *   HashMap&lt;Long, GameState&gt;
 *       │
 *       ├── Clave: hash Zobrist de 64 bits del estado
 *       └── Valor: GameState original (para verificar colisiones)
 * </pre>
 *
 * <p>Usar {@code Long} (hash Zobrist) como clave en lugar de {@code GameState}
 * directamente tiene dos ventajas:
 * <ul>
 *   <li>El hash es O(1) para comparar (primitivo de 64 bits).</li>
 *   <li>Permite actualizaciones incrementales del hash fuera de esta clase.</li>
 * </ul>
 *
 * <h3>Manejo de colisiones Zobrist:</h3>
 * <p>Si dos estados distintos producen el mismo hash de 64 bits (probabilidad ≈ 2^-64),
 * se comparan con {@link GameState#equals} antes de marcar como visitado.
 * Este diseño evita falsos positivos (nunca se ignora un estado no visitado).
 *
 * <h3>Análisis de complejidad:</h3>
 * <table border="1">
 *   <tr><th>Operación</th><th>Tiempo promedio</th><th>Tiempo peor caso</th><th>Espacio</th></tr>
 *   <tr><td>{@link #markVisited(GameState)}</td>
 *       <td>O(B) — hash Zobrist</td>
 *       <td>O(B·n) — colisiones (improbable)</td>
 *       <td>O(1) amortizado</td></tr>
 *   <tr><td>{@link #isVisited(GameState)}</td>
 *       <td>O(B) — hash Zobrist</td>
 *       <td>O(B·n) — colisiones (improbable)</td>
 *       <td>O(1)</td></tr>
 *   <tr><td>{@link #clear()}</td>
 *       <td>O(n)</td>
 *       <td>O(n)</td>
 *       <td>—</td></tr>
 *   <tr><td>Espacio total</td>
 *       <td colspan="2">O(n · B) — n estados, B cajas promedio</td>
 *       <td></td></tr>
 * </table>
 * donde n = estados almacenados, B = número de cajas por estado.
 *
 * <h3>Factor de carga del HashMap:</h3>
 * <p>Java's HashMap usa factor de carga 0.75 por defecto. Cuando se supera,
 * la tabla se redimensiona (O(n) rehashing). La tabla de transposición
 * puede pre-dimensionarse con {@link #TranspositionTable(ZobristHasher, int)}
 * para evitar rehashings en niveles complejos.
 */
public class TranspositionTable {

    /**
     * Mapa interno: clave = hash Zobrist de 64 bits, valor = estado original.
     * Se mantiene el estado para resolver colisiones de hash.
     *
     * <p>Nota: usamos {@code Long} (objeto) como clave porque HashMap requiere
     * tipos objeto. Java autoboxea los {@code long} primitivos.
     */
    private final Map<Long, GameState> table;

    /** Hasher Zobrist para computar claves de 64 bits. */
    private final ZobristHasher hasher;

    /** Contador de cuántas veces se evitó re-explorar un estado (hit rate). */
    private long hitCount;

    /** Contador de estados insertados. */
    private long insertCount;

    // ─────────────────────────────────────────────────────
    //  Constructores
    // ─────────────────────────────────────────────────────

    /**
     * Crea una tabla de transposición con capacidad inicial por defecto (16).
     *
     * @param hasher hasher Zobrist configurado para el tamaño del tablero
     */
    public TranspositionTable(ZobristHasher hasher) {
        this(hasher, 16);
    }

    /**
     * Crea una tabla de transposición con capacidad inicial específica.
     * Pre-dimensionar evita rehashings cuando se conoce la escala del nivel.
     *
     * <p>Regla práctica: usar capacidad inicial = estimación de estados × (4/3)
     * para mantener factor de carga bajo 0.75 sin redimensionar.
     *
     * @param hasher          hasher Zobrist
     * @param initialCapacity capacidad inicial del HashMap subyacente
     */
    public TranspositionTable(ZobristHasher hasher, int initialCapacity) {
        this.hasher      = hasher;
        this.table       = new HashMap<>(initialCapacity);
        this.hitCount    = 0L;
        this.insertCount = 0L;
    }

    // ─────────────────────────────────────────────────────
    //  API pública
    // ─────────────────────────────────────────────────────

    /**
     * Registra el estado como visitado en la tabla.
     *
     * <p>Si ya existe una entrada para el mismo hash, se verifica con
     * {@code equals} para distinguir colisión real de Zobrist vs. estado
     * genuinamente igual (no hace nada en ambos casos con este diseño).
     *
     * <p><strong>Complejidad promedio: O(B)</strong> — dominado por cálculo del hash.
     *
     * @param state estado a registrar (no nulo)
     */
    public void markVisited(GameState state) {
        long key = hasher.hash(state);
        // putIfAbsent: solo inserta si la clave no existía → no sobreescribe
        table.putIfAbsent(key, state);
        insertCount++;
    }

    /**
     * Verifica si el estado ya fue visitado.
     *
     * <p>Manejo de colisiones Zobrist: si encontramos una entrada con el mismo
     * hash pero diferente estado (colisión real), retornamos {@code false}
     * conservativamente para no perdernos un estado no explorado.
     *
     * <p><strong>Complejidad promedio: O(B)</strong> — dominado por cálculo del hash.
     *
     * @param state estado a consultar (no nulo)
     * @return {@code true} si el estado ya fue visitado anteriormente
     */
    public boolean isVisited(GameState state) {
        long key = hasher.hash(state);
        GameState stored = table.get(key);

        if (stored == null) {
            return false; // No está en la tabla → no visitado
        }

        // Verificación por colisión: confirmar que es el mismo estado lógico
        boolean visited = stored.equals(state);
        if (visited) hitCount++;
        return visited;
    }

    /**
     * Marca como visitado y retorna {@code true} si ya lo era.
     * Conveniente para usar en bucles de búsqueda:
     * <pre>
     *   if (transTable.checkAndMark(nextState)) continue; // ya visitado
     * </pre>
     *
     * <p><strong>Complejidad promedio: O(B)</strong>
     *
     * @param state estado a verificar y registrar
     * @return {@code true} si el estado ya estaba en la tabla (ciclo detectado)
     */
    public boolean checkAndMark(GameState state) {
        if (isVisited(state)) return true;
        markVisited(state);
        return false;
    }

    /**
     * Limpia todos los estados registrados. Usar al iniciar un nuevo nivel
     * o una nueva búsqueda.
     *
     * <p><strong>Complejidad: O(n)</strong> — limpia n entradas del mapa.
     */
    public void clear() {
        table.clear();
        hitCount    = 0L;
        insertCount = 0L;
    }

    // ─────────────────────────────────────────────────────
    //  Estadísticas y diagnóstico
    // ─────────────────────────────────────────────────────

    /**
     * @return número de estados actualmente registrados en la tabla
     */
    public int size() { return table.size(); }

    /**
     * @return {@code true} si la tabla no tiene estados registrados
     */
    public boolean isEmpty() { return table.isEmpty(); }

    /**
     * @return número de veces que se detectó un estado como ya visitado (hit rate).
     *         Útil para medir la eficiencia del corte de ciclos.
     */
    public long getHitCount() { return hitCount; }

    /**
     * @return número total de llamadas a {@link #markVisited}
     */
    public long getInsertCount() { return insertCount; }

    /**
     * Calcula el porcentaje de hits (estados detectados como repetidos).
     *
     * @return ratio hits/inserciones entre 0.0 y 1.0, o 0.0 si no hay inserciones
     */
    public double getHitRatio() {
        return insertCount == 0 ? 0.0 : (double) hitCount / insertCount;
    }

    @Override
    public String toString() {
        return String.format(
                "TranspositionTable{size=%d, hits=%d, inserciones=%d, hitRatio=%.2f%%}",
                size(), hitCount, insertCount, getHitRatio() * 100);
    }
}

