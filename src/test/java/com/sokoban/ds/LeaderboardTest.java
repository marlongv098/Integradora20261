package com.sokoban.ds;

import com.sokoban.model.PlayerResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class LeaderboardTest {

    private Leaderboard lb;

    @BeforeEach
    void setUp() {
        lb = new Leaderboard(3);
    }

    private PlayerResult r(String name, int moves, int pushes, long ms) {
        return new PlayerResult(name, "nivel-01", moves, pushes, ms);
    }

    @Test
    void addResult_menosDeK_todosEntran() {
        lb.addResult(r("A", 10, 3, 1000L));
        lb.addResult(r("B", 20, 5, 2000L));
        assertEquals(2, lb.size());
    }

    @Test
    void addResult_superaK_peorEsDescartado() {
        lb.addResult(r("A", 10, 3, 1000L));
        lb.addResult(r("B", 20, 5, 2000L));
        lb.addResult(r("C", 30, 7, 3000L));
        lb.addResult(r("D", 15, 4, 1500L)); // mejor que C → C sale
        assertEquals(3, lb.size());
        List<PlayerResult> top = lb.getTopK();
        assertTrue(top.stream().noneMatch(x -> x.getPlayerName().equals("C")));
    }

    @Test
    void getTopK_ordenadoMejorPrimero() {
        lb.addResult(r("A", 30, 5, 1000L));
        lb.addResult(r("B", 10, 3, 500L));
        lb.addResult(r("C", 20, 4, 800L));
        List<PlayerResult> top = lb.getTopK();
        assertEquals("B", top.get(0).getPlayerName());
        assertEquals("C", top.get(1).getPlayerName());
        assertEquals("A", top.get(2).getPlayerName());
    }

    @Test
    void wouldQualify_cuandoNoEstaLleno_siempre() {
        lb.addResult(r("A", 10, 3, 1000L));
        assertTrue(lb.wouldQualify(r("X", 999, 999, 999_000L)));
    }

    @Test
    void wouldQualify_cuandoEstaLleno_soloSiEsMejor() {
        lb.addResult(r("A", 10, 3, 1000L));
        lb.addResult(r("B", 20, 5, 2000L));
        lb.addResult(r("C", 30, 7, 3000L));
        assertTrue(lb.wouldQualify(r("D", 5, 1, 500L)));
        assertFalse(lb.wouldQualify(r("E", 99, 9, 9000L)));
    }

    @Test
    void clear_resetea() {
        lb.addResult(r("A", 10, 3, 1000L));
        lb.clear();
        assertEquals(0, lb.size());
        assertEquals(0, lb.getTotalSubmissions());
    }

    @Test
    void totalSubmissions_incluyeDescartados() {
        lb.addResult(r("A", 10, 3, 1000L));
        lb.addResult(r("B", 20, 5, 2000L));
        lb.addResult(r("C", 30, 7, 3000L));
        lb.addResult(r("D", 99, 9, 9000L)); // descartado
        assertEquals(4, lb.getTotalSubmissions());
        assertEquals(3, lb.size());
    }
}
