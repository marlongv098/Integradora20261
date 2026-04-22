package com.sokoban.ds;

import com.sokoban.model.PlayerResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * <h2>Estructura 3: Leaderboard por Nivel (Cola de Prioridad Top-K)</h2>
 *
 * <p>Mantiene eficientemente los <strong>K mejores resultados</strong> de un nivel.
 * "Mejor" se define según un {@link Comparator} configurable (por defecto:
 * menos movimientos → menos empujes → menor tiempo).
 *
 * <h3>Algoritmo Top-K con Min-Heap:</h3>
 * <p>Para mantener los K mejores resultados cuando llegan nuevas partidas,
 * se usa una <strong>max-heap inversa</strong> (heap con el PEOR resultado
 * de los K en el tope):
 * <ol>
 *   <li>Si {@code heap.size() < K}: insertar directamente.</li>
 *   <li>Si nuevo resultado es <strong>mejor</strong> que {@code heap.peek()}
 *       (el peor del top-K): extraer el peor y añadir el nuevo.</li>
 *   <li>Si nuevo resultado es <strong>peor o igual</strong>: descartar.</li>
 * </ol>
 *
 * <p>Este diseño garantiza que la heap tenga exactamente min(n, K) elementos
 * después de n inserciones.
 *
 * <h3>Estructura interna del heap:</h3>
 * <pre>
 *   Heap interna: MAX-heap por "peor-en-top-K"
 *   (comparador invertido del criterio de bondad)
 *
 *   Ejemplo con K=3 y criterio movimientos:
 *   heap = {result con 45 movs}  ← tope (el peor del top-3)
 *          {result con 38 movs}
 *          {result con 32 movs}
 *
 *   Llega nuevo resultado con 40 movs:
 *   40 < 45 (tope) → reemplazar:
 *   heap = {result con 40 movs}  ← nuevo tope
 *          {result con 38 movs}
 *          {result con 32 movs}
 * </pre>
 *
 * <h3>Análisis de complejidad:</h3>
 * <table border="1">
 *   <tr><th>Operación</th><th>Tiempo</th><th>Espacio</th></tr>
 *   <tr><td>{@link #addResult(PlayerResult)}</td>
 *       <td>O(log K) — sift-down/up en heap</td>
 *       <td>O(1)</td></tr>
 *   <tr><td>{@link #getTopK()}</td>
 *       <td>O(K log K) — K extracciones + sort</td>
 *       <td>O(K)</td></tr>
 *   <tr><td>{@link #peek()}</td>
 *       <td>O(1) — tope de la heap</td>
 *       <td>O(1)</td></tr>
 *   <tr><td>Espacio total</td>
 *       <td colspan="2">O(K) — siempre a lo sumo K elementos</td></tr>
 * </table>
 *
 * <p><strong>¿Por qué O(log K) en lugar de O(log n)?</strong>
 * La heap tiene tamaño máximo K (constante), no n. Entonces las operaciones
 * heap son O(log K), que es O(1) si K es fijo.
 *
 * <h3>Comparación con alternativas:</h3>
 * <ul>
 *   <li><strong>ArrayList + sort:</strong> O(n log n) por inserción → ineficiente con muchas partidas.</li>
 *   <li><strong>TreeSet:</strong> O(log n) insert, pero guarda todos los resultados → O(n) espacio.</li>
 *   <li><strong>PriorityQueue Top-K:</strong> O(log K) insert, O(K) espacio → óptimo para este caso.</li>
 * </ul>
 */
public class Leaderboard {

    /**
     * Heap interna: MAX-heap según el criterio de bondad.
     * El tope ({@code heap.peek()}) es el PEOR resultado del top-K actual.
     * Al invertir el comparador de "mejor", el peor queda en el tope.
     */
    private final PriorityQueue<PlayerResult> heap;

    /** Número máximo de resultados a mantener. */
    private final int k;

    /**
     * Comparador de "bondad": define qué resultado es mejor.
     * Guardamos referencia para crear la heap con comparador invertido.
     */
    private final Comparator<PlayerResult> betterComparator;

    /**
     * Número total de partidas recibidas (incluyendo las descartadas).
     * Útil para estadísticas y para distinguir "top-K de n partidas".
     */
    private int totalSubmissions;

    // ─────────────────────────────────────────────────────
    //  Constructores
    // ─────────────────────────────────────────────────────

    /**
     * Crea un leaderboard que mantiene el top-K usando el criterio combinado
     * estándar: movimientos → empujes → tiempo.
     *
     * @param k número de resultados a mantener (k ≥ 1)
     */
    public Leaderboard(int k) {
        this(k, PlayerResult.COMBINED);
    }

    /**
     * Crea un leaderboard con criterio de ordenamiento personalizado.
     *
     * @param k                número de resultados a mantener (k ≥ 1)
     * @param betterComparator comparador que retorna negativo cuando a es MEJOR que b,
     *                         por ejemplo {@link PlayerResult#BY_MOVES}
     */
    public Leaderboard(int k, Comparator<PlayerResult> betterComparator) {
        if (k < 1) throw new IllegalArgumentException("k debe ser ≥ 1. Recibido: " + k);
        if (betterComparator == null) throw new IllegalArgumentException("comparator no puede ser null");

        this.k                 = k;
        this.betterComparator  = betterComparator;
        this.totalSubmissions  = 0;

        // La heap es un MAX-heap de los PEORES del top-K:
        // invertimos el comparador de bondad para que el más "malo" suba al tope.
        this.heap = new PriorityQueue<>(k, betterComparator.reversed());
    }

    // ─────────────────────────────────────────────────────
    //  API pública
    // ─────────────────────────────────────────────────────

    /**
     * Procesa un nuevo resultado de partida.
     *
     * <p>Algoritmo:
     * <ul>
     *   <li>Si {@code size < K}: añadir directamente. O(log K).</li>
     *   <li>Si nuevo resultado es mejor que {@code peek()} (el peor del top-K):
     *       descartar el peor e insertar el nuevo. O(log K).</li>
     *   <li>Si no es mejor: descartar el nuevo. O(1).</li>
     * </ul>
     *
     * <p><strong>Complejidad: O(log K)</strong>
     *
     * @param result resultado de la partida completada (no nulo)
     */
    public void addResult(PlayerResult result) {
        if (result == null) throw new IllegalArgumentException("result no puede ser null");
        totalSubmissions++;

        if (heap.size() < k) {
            // Todavía no hemos llenado el top-K → insertar sin condición
            heap.offer(result);

        } else {
            // Comparar con el PEOR del top-K (tope de la max-heap)
            // betterComparator.compare(result, peek) < 0 → result es MEJOR que el peor
            if (betterComparator.compare(result, heap.peek()) < 0) {
                heap.poll();    // O(log K) — extraer el peor
                heap.offer(result); // O(log K) — insertar el nuevo
            }
            // else: el nuevo resultado no entra en el top-K → descartado silenciosamente
        }
    }

    /**
     * Retorna el top-K ordenado de mejor a peor.
     *
     * <p>La heap no está totalmente ordenada internamente; solo garantiza
     * que el tope es el peor del grupo. Para obtener la lista ordenada,
     * se extraen y reinsertan todos los elementos.
     *
     * <p><strong>Complejidad: O(K log K)</strong> — K extracciones de heap.
     *
     * @return lista de resultados ordenada de mejor (índice 0) a peor (índice K-1)
     */
    public List<PlayerResult> getTopK() {
        // Extraer todos a lista temporal, reinsertarlos y ordenar
        List<PlayerResult> all = new ArrayList<>(heap);
        all.sort(betterComparator); // O(K log K)
        return all;
    }

    /**
     * Consulta el PEOR resultado del top-K actual (tope de la max-heap interna).
     * Útil para determinar rápidamente si una nueva partida tiene oportunidad
     * de entrar al ranking sin hacer un sort completo.
     *
     * <p><strong>Complejidad: O(1)</strong>
     *
     * @return el peor resultado entre los top-K, o {@code null} si está vacío
     */
    public PlayerResult peek() {
        return heap.peek();
    }

    /**
     * Verifica si un resultado potencialmente entraría al top-K actual.
     * Útil para mostrar al jugador si su puntaje es nuevo récord antes
     * de confirmar la partida.
     *
     * <p><strong>Complejidad: O(1)</strong>
     *
     * @param result resultado hipotético a evaluar
     * @return {@code true} si entraría en el top-K
     */
    public boolean wouldQualify(PlayerResult result) {
        if (heap.size() < k) return true;
        return betterComparator.compare(result, heap.peek()) < 0;
    }

    /**
     * @return número actual de resultados en el leaderboard (≤ K)
     */
    public int size() { return heap.size(); }

    /**
     * @return {@code true} si el leaderboard no tiene resultados aún
     */
    public boolean isEmpty() { return heap.isEmpty(); }

    /**
     * @return valor de K configurado
     */
    public int getK() { return k; }

    /**
     * @return total de partidas recibidas (incluyendo no calificadas)
     */
    public int getTotalSubmissions() { return totalSubmissions; }

    /**
     * Limpia todos los resultados del leaderboard.
     *
     * <p><strong>Complejidad: O(K)</strong>
     */
    public void clear() {
        heap.clear();
        totalSubmissions = 0;
    }

    @Override
    public String toString() {
        List<PlayerResult> top = getTopK();
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Leaderboard{top-%d, partidas=%d}%n", k, totalSubmissions));
        for (int i = 0; i < top.size(); i++) {
            sb.append(String.format("  #%d: %s%n", i + 1, top.get(i)));
        }
        return sb.toString();
    }
}

