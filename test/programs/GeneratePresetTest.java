package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

import static java.util.stream.Collectors.counting;
import static java.util.stream.Collectors.groupingBy;
import static org.junit.jupiter.api.Assertions.*;
import static programs.TestUnits.*;

class GeneratePresetTest {
    private final GeneratePresetImpl generator = new GeneratePresetImpl();

    @Test
    void spendsAllGamePointsAndMaximizesAttackAndHealth() {
        Army army = generator.generate(gameTemplates(), 1500);
        assertEquals(1500, army.getPoints());
        assertEquals(150, army.getUnits().stream().mapToInt(Unit::getBaseAttack).sum());
        assertEquals(805, army.getUnits().stream().mapToInt(Unit::getHealth).sum());
        assertEquals(Map.of("Knight", 11L, "Swordsman", 11L, "Pikeman", 11L, "Archer", 9L),
                army.getUnits().stream().collect(groupingBy(Unit::getUnitType, counting())));
    }

    @Test
    void respectsBudgetAndTypeLimitAcrossBudgets() {
        List<Unit> templates = gameTemplates();
        for (int budget = 0; budget <= 1800; budget++) {
            Army army = generator.generate(templates, budget);
            assertTrue(army.getPoints() <= budget);
            assertEquals(army.getPoints(), army.getUnits().stream().mapToInt(Unit::getCost).sum());
            assertTrue(army.getUnits().stream().collect(groupingBy(Unit::getUnitType, counting()))
                    .values().stream().allMatch(count -> count <= 11));
        }
    }

    @Test
    void bulkPurchasesMatchSelectingOneUnitAtATime() {
        List<Unit> templates = new ArrayList<>(gameTemplates());
        templates.add(template("Scout", 7, 2, 15));
        templates.add(template("Guard", 25, 3, 35));
        for (int budget = 0; budget <= 2200; budget++) {
            List<String> actual = generator.generate(templates, budget).getUnits().stream()
                    .map(Unit::getUnitType).toList();
            assertEquals(buyOneAtATime(templates, budget), actual, "Budget " + budget);
        }
    }

    private static List<String> buyOneAtATime(List<Unit> templates, int budget) {
        Comparator<Unit> ranking = Comparator
                .comparingDouble((Unit unit) -> (double) unit.getBaseAttack() / unit.getCost())
                .thenComparingDouble(unit -> (double) unit.getHealth() / unit.getCost())
                .thenComparingInt(Unit::getBaseAttack);
        Map<String, Integer> counts = new HashMap<>();
        List<String> result = new ArrayList<>();
        while (result.size() < 63) {
            Unit best = null;
            for (Unit unit : templates) {
                if (unit.getCost() <= budget && counts.getOrDefault(unit.getUnitType(), 0) < 11
                        && (best == null || ranking.compare(unit, best) > 0)) {
                    best = unit;
                }
            }
            if (best == null) {
                break;
            }
            result.add(best.getUnitType());
            counts.merge(best.getUnitType(), 1, Integer::sum);
            budget -= best.getCost();
        }
        return result;
    }

    @Test
    void comparesRatiosBeforeAbsoluteStatsAndUsesRemainingPoints() {
        Unit weak = template("Weak", 200, 1, 10);
        Unit strong = template("Strong", 10, 6, 40);
        Unit efficient = template("Efficient", 5, 5, 30);
        Army army = generator.generate(List.of(weak, strong, efficient), 40);
        assertEquals(List.of("Efficient 1", "Weak 1"), army.getUnits().stream().map(Unit::getName).toList());
        assertEquals(40, army.getPoints());
    }

    @Test
    void breaksAttackRatioTiesByHealthRatio() {
        Unit heavy = template("Heavy", 90, 20, 100);
        Unit light = template("Light", 50, 10, 50);
        Army army = generator.generate(List.of(heavy, light), 100);
        assertEquals(List.of("Light 1", "Light 2"), army.getUnits().stream().map(Unit::getName).toList());
    }

    @Test
    void handlesMissingOrUnaffordableTemplates() {
        assertTrue(generator.generate(List.of(), 100).getUnits().isEmpty());
        assertTrue(generator.generate(gameTemplates(), 19).getUnits().isEmpty());
        assertTrue(generator.generate(List.of(template("Free", 1, 1, 0)), 1).getUnits().isEmpty());
    }

    @Test
    void createsIndependentUnitsEvenWithRepeatedTemplates() {
        Unit template = template("Knight", 30, 5, 50);
        template.getAttackBonuses().put("Archer", 1.5);
        List<Unit> units = generator.generate(List.of(template, template), 1500).getUnits();
        assertEquals(11, units.size());
        Unit first = units.get(0);
        Unit second = units.get(1);
        assertNotSame(template, first);
        assertNotSame(first, second);
        assertEquals(template.getAttackBonuses(), first.getAttackBonuses());
        first.getAttackBonuses().clear();
        assertFalse(second.getAttackBonuses().isEmpty());
        assertFalse(template.getAttackBonuses().isEmpty());
        assertNotSame(first.getDefenceBonuses(), second.getDefenceBonuses());
    }

    @Test
    void placesEveryUnitInAUniqueCellAndStopsWhenBoardIsFull() {
        List<Unit> templates = IntStream.range(0, 8).mapToObj(i -> template("Type" + i, 1, 1, 1)).toList();
        Army army = generator.generate(templates, 1000);
        Set<Integer> cells = new HashSet<>();
        Set<String> names = new HashSet<>();
        for (Unit unit : army.getUnits()) {
            assertTrue(unit.isAlive());
            assertTrue(unit.getxCoordinate() >= 0 && unit.getxCoordinate() <= 2);
            assertTrue(unit.getyCoordinate() >= 0 && unit.getyCoordinate() <= 20);
            assertTrue(cells.add(unit.getxCoordinate() * 21 + unit.getyCoordinate()));
            assertTrue(names.add(unit.getName()));
        }
        assertEquals(63, cells.size());
        assertEquals(63, army.getPoints());
    }
}
