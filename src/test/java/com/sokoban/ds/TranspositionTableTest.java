package com.sokoban.ds;

import com.sokoban.hash.ZobristHasher;
import com.sokoban.model.GameState;
import com.sokoban.model.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class TranspositionTableTest {

    private TranspositionTable table;
    private GameState stateA, stateB;

    @BeforeEach
    void setUp() {
        ZobristHasher hasher = new ZobristHasher(8, 8, 42L);
        table  = new TranspositionTable(hasher);
        stateA = GameState.initial(new Position(2, 2), Set.of(new Position(3, 3)));
        stateB = GameState.initial(new Position(4, 4), Set.of(new Position(5, 5)));
    }

    @Test
    void isVisited_estadoNoInsertado_retornaFalse() {
        assertFalse(table.isVisited(stateA));
    }

    @Test
    void markVisited_luego_isVisited_retornaTrue() {
        table.markVisited(stateA);
        assertTrue(table.isVisited(stateA));
    }

    @Test
    void isVisited_estadoDiferente_retornaFalse() {
        table.markVisited(stateA);
        assertFalse(table.isVisited(stateB));
    }

    @Test
    void checkAndMark_primerVez_retornaFalse_yMarca() {
        assertFalse(table.checkAndMark(stateA));
        assertTrue(table.isVisited(stateA));
    }

    @Test
    void checkAndMark_segundaVez_retornaTrue() {
        table.checkAndMark(stateA);
        assertTrue(table.checkAndMark(stateA));
    }

    @Test
    void size_reflejaInserciones() {
        assertEquals(0, table.size());
        table.markVisited(stateA);
        assertEquals(1, table.size());
        table.markVisited(stateB);
        assertEquals(2, table.size());
    }

    @Test
    void clear_vaciaTodo() {
        table.markVisited(stateA);
        table.markVisited(stateB);
        table.clear();
        assertEquals(0, table.size());
        assertFalse(table.isVisited(stateA));
    }

    @Test
    void estadoConMismaLogica_distintosMoveCount_seMarcaComoVisitado() {
        GameState s1 = new GameState(new Position(2, 2),
                Set.of(new Position(3, 3)), 0, 0, 0L);
        GameState s2 = new GameState(new Position(2, 2),
                Set.of(new Position(3, 3)), 99, 5, 50_000L);
        table.markVisited(s1);
        // s2 tiene misma identidad lógica → debe ser reconocido como visitado
        assertTrue(table.isVisited(s2));
    }
}
