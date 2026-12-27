package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static programs.Battlefield.DEPLOYMENT_WIDTH;
import static programs.Battlefield.HEIGHT;

public class GeneratePresetImpl implements GeneratePreset {
    private static final int MAX_PER_TYPE = 11;
    private static final int CAPACITY = DEPLOYMENT_WIDTH * HEIGHT;
    private static final Edge[] POSITIONS = deploymentOrder();

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        Army army = new Army();
        List<Unit> candidates = new ArrayList<>();
        for (Unit unit : unitList) {
            if (unit.getCost() > 0 && unit.getCost() <= maxPoints) {
                candidates.add(unit);
            }
        }
        candidates.sort(GeneratePresetImpl::compareEfficiency);

        Set<String> selectedTypes = new HashSet<>();
        int remaining = maxPoints;
        for (Unit template : candidates) {
            if (!selectedTypes.add(template.getUnitType())) {
                continue;
            }
            int free = CAPACITY - army.getUnits().size();
            int count = Math.min(Math.min(MAX_PER_TYPE, free), remaining / template.getCost());
            for (int number = 1; number <= count; number++) {
                Edge position = POSITIONS[army.getUnits().size()];
                army.getUnits().add(createUnit(template, number, position));
            }
            remaining -= count * template.getCost();
            if (remaining == 0 || army.getUnits().size() == CAPACITY) {
                break;
            }
        }
        army.setPoints(maxPoints - remaining);
        return army;
    }

    private static int compareEfficiency(Unit first, Unit second) {
        long firstCost = first.getCost();
        long secondCost = second.getCost();
        int attack = Long.compare(second.getBaseAttack() * firstCost, first.getBaseAttack() * secondCost);
        if (attack != 0) {
            return attack;
        }
        int health = Long.compare(second.getHealth() * firstCost, first.getHealth() * secondCost);
        return health != 0 ? health : Integer.compare(second.getBaseAttack(), first.getBaseAttack());
    }

    private static Unit createUnit(Unit template, int number, Edge position) {
        return new Unit(template.getUnitType() + " " + number, template.getUnitType(),
                template.getHealth(), template.getBaseAttack(), template.getCost(), template.getAttackType(),
                new HashMap<>(template.getAttackBonuses()), new HashMap<>(template.getDefenceBonuses()),
                position.getX(), position.getY());
    }

    private static Edge[] deploymentOrder() {
        Edge[] positions = new Edge[CAPACITY];
        int next = 0;
        for (int x = DEPLOYMENT_WIDTH - 1; x >= 0; x--) {
            for (int y = 0; y < HEIGHT; y++) {
                if (y % 3 != 1) {
                    positions[next++] = new Edge(x, y);
                }
            }
        }
        for (int x = 0; x < DEPLOYMENT_WIDTH; x++) {
            for (int y = 1; y < HEIGHT; y += 3) {
                positions[next++] = new Edge(x, y);
            }
        }
        return positions;
    }
}
