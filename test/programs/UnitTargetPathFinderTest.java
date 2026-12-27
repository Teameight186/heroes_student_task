package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static programs.TestUnits.at;
import static programs.TestUnits.gameTemplates;

class UnitTargetPathFinderTest {
    private final UnitTargetPathFinderImpl finder = new UnitTargetPathFinderImpl();

    @Test
    void includesEndpointsAndUsesDiagonals() {
        Unit start = at(1, 2);
        Unit goal = at(0, 0);
        List<Edge> path = finder.getTargetPath(start, goal, List.of(start, goal));
        assertEquals(3, path.size());
        assertCell(path.get(0), 1, 2);
        assertCell(path.get(1), 0, 1);
        assertCell(path.get(2), 0, 0);
    }

    @Test
    void handlesCoincidentAndOutOfBoundsEndpoints() {
        Unit start = at(26, 20);
        List<Edge> path = finder.getTargetPath(start, start, List.of(start));
        assertEquals(1, path.size());
        assertCell(path.get(0), 26, 20);
        assertTrue(finder.getTargetPath(at(-1, 0), start, List.of()).isEmpty());
        assertTrue(finder.getTargetPath(start, at(27, 21), List.of()).isEmpty());
    }

    @Test
    void ignoresDeadUnitsAndFindsTheOnlyGapInAWall() {
        List<Unit> wall = new ArrayList<>();
        for (int y = 0; y < 21; y++) {
            wall.add(at(1, y));
        }
        Unit start = at(0, 0);
        Unit goal = at(2, 0);
        assertTrue(finder.getTargetPath(start, goal, wall).isEmpty());
        wall.get(20).setAlive(false);
        List<Edge> path = finder.getTargetPath(start, goal, wall);
        assertEquals(41, path.size());
        assertCell(path.get(20), 1, 20);
    }

    @Test
    void everyMeleeUnitCanLeaveTheGeneratedFormation() {
        Army army = new GeneratePresetImpl().generate(gameTemplates(), 1500);
        Unit enemy = at(24, 10);
        for (Unit unit : army.getUnits()) {
            if (unit.getAttackType().equals("Close combat")) {
                assertFalse(finder.getTargetPath(unit, enemy, army.getUnits()).isEmpty(), unit.getName());
            }
        }
    }

    @Test
    void matchesDijkstraOnRandomBoards() {
        Random random = new Random(2026);
        for (int trial = 0; trial < 250; trial++) {
            Unit start = at(random.nextInt(27), random.nextInt(21));
            Unit goal = at(random.nextInt(27), random.nextInt(21));
            boolean[][] blocked = new boolean[27][21];
            List<Unit> units = new ArrayList<>(List.of(start, goal));
            double density = random.nextDouble() * 0.8;
            for (int x = 0; x < 27; x++) {
                for (int y = 0; y < 21; y++) {
                    if (random.nextDouble() < density) {
                        blocked[x][y] = true;
                        units.add(at(x, y));
                    }
                }
            }
            blocked[start.getxCoordinate()][start.getyCoordinate()] = false;
            blocked[goal.getxCoordinate()][goal.getyCoordinate()] = false;
            List<Edge> path = finder.getTargetPath(start, goal, units);
            assertEquals(distance(start, goal, blocked) + 1, path.size(), "Board " + trial);
            if (!path.isEmpty()) {
                assertCell(path.get(0), start.getxCoordinate(), start.getyCoordinate());
                assertCell(path.get(path.size() - 1), goal.getxCoordinate(), goal.getyCoordinate());
                checkSteps(path, blocked);
            }
        }
    }

    private static void checkSteps(List<Edge> path, boolean[][] blocked) {
        Set<Integer> seen = new HashSet<>();
        Edge previous = null;
        for (Edge step : path) {
            int x = step.getX();
            int y = step.getY();
            assertFalse(blocked[x][y]);
            assertTrue(seen.add(x * 21 + y));
            if (previous != null) {
                assertEquals(1, Math.max(Math.abs(x - previous.getX()), Math.abs(y - previous.getY())));
            }
            previous = step;
        }
    }

    private static int distance(Unit start, Unit goal, boolean[][] blocked) {
        record Cell(int x, int y, int distance) {}
        PriorityQueue<Cell> candidates = new PriorityQueue<>(Comparator.comparingInt(Cell::distance));
        boolean[][] visited = new boolean[27][21];
        candidates.add(new Cell(start.getxCoordinate(), start.getyCoordinate(), 0));
        while (!candidates.isEmpty()) {
            Cell cell = candidates.remove();
            if (visited[cell.x()][cell.y()]) {
                continue;
            }
            visited[cell.x()][cell.y()] = true;
            if (cell.x() == goal.getxCoordinate() && cell.y() == goal.getyCoordinate()) {
                return cell.distance();
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    int x = cell.x() + dx;
                    int y = cell.y() + dy;
                    if (x >= 0 && x < 27 && y >= 0 && y < 21 && !blocked[x][y] && !visited[x][y]) {
                        candidates.add(new Cell(x, y, cell.distance() + 1));
                    }
                }
            }
        }
        return -1;
    }

    private static void assertCell(Edge cell, int x, int y) {
        assertEquals(x, cell.getX());
        assertEquals(y, cell.getY());
    }
}
