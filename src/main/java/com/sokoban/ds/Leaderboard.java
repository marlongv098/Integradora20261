package com.sokoban.ds;

import com.sokoban.model.PlayerResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * <h2>Estructura 3 — Leaderboard Top-K (PriorityQueue max-heap invertida)</h2>
 *
 * <p>Mantiene eficientemente los K mejores resultados de un nivel.
 *
 * <h3>Algoritmo Top-K</h3>
 * <p>Se usa una <strong>max-heap invertida</strong>: el peor del top-K está
 * en el tope. Esto permite comparar cualquier nuevo resultado en O(1)
 * y reemplazar el peor en O(log K).
 * <ol>
 *   <li>size &lt; K → insertar directamente: O(log K).</li>
 *   <li>nuevo es mejor que tope → poll + offer: O(log K).</li>
 *   <li>nuevo es igual o peor → descartar: O(1).</li>
 * </ol>
 *
 * <h3>Complejidad</h3>
 * <table border="1">
 *   <tr><th>Operación</th><th>Tiempo</th><th>Espacio</th></tr>
 *   <tr><td>addResult</td><td>O(log K)</td><td>O(1)</td></tr>
 *   <tr><td>getTopK</td><td>O(K log K)</td><td>O(K)</td></tr>
 *   <tr><td>peek</td><td>O(1)</td><td>O(1)</td></tr>
 *   <tr><td>wouldQualify</td><td>O(1)</td><td>O(1)</td></tr>
 *   <tr><td>Total espacio</td><td colspan="2">O(K) siempre</td></tr>
 * </table>
 *
 * <h3>¿Por qué max-heap invertida y no min-heap?</h3>
 * <p>Min-heap normal: tope = mejor. Para eliminar el peor habría que hacer O(K) scan.
 * Max-heap (comparador invertido): tope = peor del top-K → extracción del peor O(log K).
 */
public class Leaderboard {

    /** Max-heap por "peor-de-los-mejores": el peor del top-K queda en el tope. */
    private final PriorityQueue<PlayerResult> heap;
    private final int k;
    private final Comparator<PlayerResult> betterComparator;
    private int totalSubmissions;

    /**
     * Leaderboard con criterio combinado estándar: movimientos → empujes → tiempo.
     * @param k número de resultados a mantener (≥ 1)
     */
    public Leaderboard(int k) { this(k, PlayerResult.COMBINED); }

    /**
     * Leaderboard con criterio personalizado.
     * @param k                número de resultados a mantener (≥ 1)
     * @param betterComparator comparador: negativo cuando a es MEJOR que b
     */
    public Leaderboard(int k, Comparator<PlayerResult> betterComparator) {
        if (k < 1) throw new IllegalArgumentException("k debe ser ≥ 1");
        if (betterComparator == null) throw new IllegalArgumentException("comparator null");
        this.k                = k;
        this.betterComparator = betterComparator;
        this.totalSubmissions = 0;
        // Invertimos el comparador: el más "malo" (mayor moves) sube al tope
        this.heap = new PriorityQueue<>(k, betterComparator.reversed());
    }

    /**
     * Procesa un nuevo resultado. Complejidad: O(log K).
     */
    public void addResult(PlayerResult result) {
        if (result == null) throw new IllegalArgumentException("result null");
        totalSubmissions++;
        if (heap.size() < k) {
            heap.offer(result);
        } else if (betterComparator.compare(result, heap.peek()) < 0) {
            heap.poll();
            heap.offer(result);
        }
        // si no es mejor que el peor del top-K → descartado
    }

    /**
     * Retorna el top-K ordenado de mejor (índice 0) a peor.
     * Complejidad: O(K log K).
     */
    public List<PlayerResult> getTopK() {
        List<PlayerResult> all = new ArrayList<>(heap);
        all.sort(betterComparator);
        return all;
    }

    /**
     * Retorna el peor del top-K actual (tope de la heap). Complejidad: O(1).
     */
    public PlayerResult peek() { return heap.peek(); }

    /**
     * ¿Entraría este resultado en el top-K? Complejidad: O(1).
     */
    public boolean wouldQualify(PlayerResult result) {
        if (heap.size() < k) return true;
        return betterComparator.compare(result, heap.peek()) < 0;
    }

    public int     size()                { return heap.size();         }
    public boolean isEmpty()             { return heap.isEmpty();      }
    public int     getK()                { return k;                   }
    public int     getTotalSubmissions() { return totalSubmissions;    }

    /** Limpia el leaderboard. O(K). */
    public void clear() { heap.clear(); totalSubmissions = 0; }

    @Override
    public String toString() {
        List<PlayerResult> top = getTopK();
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Leaderboard{top-%d, partidas=%d}%n", k, totalSubmissions));
        for (int i = 0; i < top.size(); i++)
            sb.append(String.format("  #%d: %s%n", i + 1, top.get(i)));
        return sb.toString();
    }
}
