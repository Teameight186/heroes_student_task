package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static programs.Battlefield.HEIGHT;
import static programs.Battlefield.WIDTH;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {
    private static final int CELLS = WIDTH * HEIGHT;
    private static final int UNVISITED = -1;
    private static final int BLOCKED = -2;

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        if (!onBoard(attackUnit) || !onBoard(targetUnit)) {
            return List.of();
        }
        int start = index(attackUnit);
        int goal = index(targetUnit);
        int[] previous = new int[CELLS];
        Arrays.fill(previous, UNVISITED);
        for (Unit unit : existingUnitList) {
            if (unit.isAlive() && onBoard(unit)) {
                previous[index(unit)] = BLOCKED;
            }
        }
        previous[goal] = UNVISITED;
        previous[start] = start;

        List<Edge> direct = directPath(start, goal, previous);
        if (!direct.isEmpty()) {
            return direct;
        }

        int[] queue = new int[CELLS];
        int head = 0;
        int tail = 0;
        queue[tail++] = start;
        while (head < tail) {
            int current = queue[head++];
            int x = current % WIDTH;
            int y = current / WIDTH;
            for (int ny = Math.max(0, y - 1); ny <= Math.min(HEIGHT - 1, y + 1); ny++) {
                for (int nx = Math.max(0, x - 1); nx <= Math.min(WIDTH - 1, x + 1); nx++) {
                    int next = ny * WIDTH + nx;
                    if (previous[next] != UNVISITED) {
                        continue;
                    }
                    previous[next] = current;
                    if (next == goal) {
                        return restorePath(start, goal, previous);
                    }
                    queue[tail++] = next;
                }
            }
        }
        return List.of();
    }

    private static List<Edge> directPath(int start, int goal, int[] previous) {
        int x = start % WIDTH;
        int y = start / WIDTH;
        int targetX = goal % WIDTH;
        int targetY = goal / WIDTH;
        List<Edge> path = new ArrayList<>();
        path.add(new Edge(x, y));
        while (x != targetX || y != targetY) {
            x += Integer.compare(targetX, x);
            y += Integer.compare(targetY, y);
            if (previous[y * WIDTH + x] == BLOCKED) {
                return List.of();
            }
            path.add(new Edge(x, y));
        }
        return path;
    }

    private static List<Edge> restorePath(int start, int goal, int[] previous) {
        List<Edge> path = new ArrayList<>();
        for (int cell = goal; cell != start; cell = previous[cell]) {
            path.add(new Edge(cell % WIDTH, cell / WIDTH));
        }
        path.add(new Edge(start % WIDTH, start / WIDTH));
        Collections.reverse(path);
        return path;
    }

    private static boolean onBoard(Unit unit) {
        return Battlefield.contains(unit.getxCoordinate(), unit.getyCoordinate());
    }

    private static int index(Unit unit) {
        return unit.getyCoordinate() * WIDTH + unit.getxCoordinate();
    }
}
