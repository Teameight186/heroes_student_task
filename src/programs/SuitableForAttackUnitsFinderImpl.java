package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.List;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {

    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        Unit[] front = new Unit[Battlefield.HEIGHT];
        for (List<Unit> column : unitsByRow) {
            for (Unit unit : column) {
                if (unit == null || !unit.isAlive()) {
                    continue;
                }
                int y = unit.getyCoordinate();
                Unit current = front[y];
                if (current == null || closerToEnemy(unit, current, isLeftArmyTarget)) {
                    front[y] = unit;
                }
            }
        }

        List<Unit> targets = new ArrayList<>();
        for (Unit unit : front) {
            if (unit != null) {
                targets.add(unit);
            }
        }
        return targets;
    }

    private static boolean closerToEnemy(Unit unit, Unit current, boolean leftArmy) {
        return leftArmy ? unit.getxCoordinate() > current.getxCoordinate()
                : unit.getxCoordinate() < current.getxCoordinate();
    }
}
