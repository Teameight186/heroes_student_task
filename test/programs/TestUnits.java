package programs;

import com.battle.heroes.army.Unit;

import java.util.HashMap;
import java.util.List;

final class TestUnits {
    private TestUnits() {
    }

    static Unit at(int x, int y) {
        Unit unit = template("Knight", 30, 5, 50);
        unit.setxCoordinate(x);
        unit.setyCoordinate(y);
        return unit;
    }

    static Unit template(String type, int health, int attack, int cost) {
        String attackType = type.equals("Archer") ? "Ranged combat" : "Close combat";
        return new Unit(type, type, health, attack, cost, attackType,
                new HashMap<>(), new HashMap<>(), 0, 0);
    }

    static List<Unit> gameTemplates() {
        return List.of(template("Knight", 30, 5, 50), template("Swordsman", 20, 4, 40),
                template("Pikeman", 15, 3, 30), template("Archer", 10, 2, 20));
    }
}
