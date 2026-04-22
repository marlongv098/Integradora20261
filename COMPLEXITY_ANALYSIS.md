# Análisis de Complejidad — Sokoban Data Structures

## Variables de referencia

| Variable | Significado |
|----------|-------------|
| B | Número de cajas en el nivel |
| K | Tamaño del leaderboard (top-K) |
| n | Número de estados/elementos almacenados |
| R, C | Filas y columnas del tablero |

---

## 1. TranspositionTable (HashMap + Zobrist)

| Operación | Tiempo (promedio) | Espacio |
|-----------|-------------------|---------|
| `markVisited(state)` | O(B) | O(1) amortizado |
| `isVisited(state)` | O(B) | O(1) |
| `checkAndMark(state)` | O(B) | O(1) |
| `clear()` | O(n) | — |
| **Total espacio** | — | **O(n·B)** |

**Notas:**
- O(B) proviene del hash Zobrist que itera sobre las B cajas.
- La tabla interna es un `HashMap<Long, GameState>`: O(1) promedio por operación de mapa.
- Prob(colisión Zobrist) ≈ 2⁻⁶⁴ → despreciable en la práctica.

---

## 2. UndoStack (ArrayDeque LIFO)

| Operación | Tiempo | Espacio |
|-----------|--------|---------|
| `push(state)` | O(1) amortizado | O(1) amortizado |
| `undo() / pop()` | O(1) | O(1) |
| `peek()` | O(1) | O(1) |
| `clear()` | O(n) | — |
| **Total espacio** | — | **O(n·B)** |

Con límite de profundidad K: espacio O(K·B).

**¿Por qué ArrayDeque y no Stack?**
`java.util.Stack` extiende `Vector` → sincronización innecesaria.
`ArrayDeque` es O(1) amortizado sin overhead de sincronización.

---

## 3. Leaderboard (PriorityQueue max-heap invertida)

| Operación | Tiempo | Espacio |
|-----------|--------|---------|
| `addResult(result)` | O(log K) | O(1) |
| `getTopK()` | O(K log K) | O(K) |
| `peek()` | O(1) | O(1) |
| `wouldQualify(result)` | O(1) | O(1) |
| `clear()` | O(K) | — |
| **Total espacio** | — | **O(K) siempre** |

**Algoritmo Top-K con max-heap invertida:**
1. size < K → insertar: O(log K)
2. nuevo mejor que tope → poll + offer: O(log K)
3. nuevo peor o igual → descartar: O(1)

El espacio es **siempre O(K)** independientemente del número de partidas procesadas.

---

## 4. InputBuffer (ArrayDeque FIFO)

| Operación | Tiempo | Espacio |
|-----------|--------|---------|
| `enqueue(command)` | O(1) amortizado | O(1) amortizado |
| `dequeue()` | O(1) | O(1) |
| `peek()` | O(1) | O(1) |
| `drainAll(consumer)` | O(n) | O(1) |
| `clear()` | O(n) | — |
| **Total espacio** | — | **O(n)** |

Con capacidad acotada C: espacio O(min(n, C)).

---

## 5. ZobristHasher

| Operación | Tiempo | Espacio |
|-----------|--------|---------|
| Inicialización | O(R·C) | O(R·C) |
| `hash(GameState)` | O(B) | O(1) |
| `updatePlayerMove(...)` | **O(1)** | O(1) |
| `updateBoxMove(...)` | **O(1)** | O(1) |

La actualización incremental O(1) es la ventaja clave del hashing Zobrist:
no es necesario recalcular el hash completo con cada movimiento.

---

## 6. Modelo (Position, GameState)

### Position
| Operación | Tiempo |
|-----------|--------|
| Construcción | O(1) |
| `equals()` | O(1) |
| `hashCode()` | O(1) |
| `translate()` | O(1) |
| `compareTo()` | O(1) |

### GameState
| Operación | Tiempo |
|-----------|--------|
| Construcción | O(B log B) — ordenar cajas en TreeSet |
| `equals()` | O(B) |
| `hashCode()` | O(B) primera vez; O(1) posteriores (caché) |
| `withPlayer()` | O(B log B) |
| `withBoxMoved()` | O(B log B) |
| `hasBoxAt()` | O(log B) |

---

## Resumen ejecutivo

```
InputBuffer  enqueue/dequeue  : O(1) amortizado
UndoStack    push/undo        : O(1) amortizado
TransTable   checkAndMark     : O(B) — B = número de cajas
Leaderboard  addResult        : O(log K) — K = tamaño del ranking
Leaderboard  getTopK          : O(K log K)
ZobristHasher hash incremental: O(1)
```
