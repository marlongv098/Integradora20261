# Sokoban Data Structures

Módulo académico de estructuras de datos implementadas en Java para el proyecto
Sokoban, desarrollado como producto base extensible hacia editor de niveles,
analizador automático de soluciones y ranking global.

## Estructuras implementadas

| Clase | Estructura | Aplicación |
|-------|-----------|------------|
| `TranspositionTable` | HashMap + Zobrist Hashing | Estados visitados, detección de ciclos |
| `UndoStack` | ArrayDeque (pila LIFO) | Deshacer movimientos del jugador |
| `Leaderboard` | PriorityQueue top-K | Mejores K resultados por nivel |
| `InputBuffer` | ArrayDeque (cola FIFO) | Buffer de comandos de teclado |

## Estructura del proyecto

```
src/
├── main/java/com/sokoban/
│   ├── model/         ← Entidades inmutables del dominio
│   ├── hash/          ← Zobrist Hasher
│   └── ds/            ← Las 4 estructuras de datos
└── test/java/com/sokoban/
    ├── model/         ← Tests de modelo
    └── ds/            ← Tests de estructuras
```

## Compilar y ejecutar

```bash
# Compilar
mvn compile

# Ejecutar tests
mvn test

# Ejecutar demo de integración
mvn package -q
java -jar target/sokoban-ds-1.0.0-SNAPSHOT.jar
```

## Análisis de complejidad

Ver [COMPLEXITY_ANALYSIS.md](COMPLEXITY_ANALYSIS.md) para el análisis
completo de complejidad temporal y espacial de todas las estructuras.

## Extensiones futuras planeadas

- `GameEngine` — motor de física del tablero
- `BFSSolver` / `AStarSolver` — solucionadores automáticos (usan `TranspositionTable`)
- Editor de niveles (JavaFX)
- Ranking global con persistencia
