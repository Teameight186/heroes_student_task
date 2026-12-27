package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.computer.ComputerArcherProgram;
import com.battle.heroes.army.programs.computer.ComputerKnightProgram;
import com.battle.heroes.army.programs.computer.ComputerPikemanProgram;
import com.battle.heroes.army.programs.computer.ComputerSwordsmanProgram;
import com.battle.heroes.army.programs.user.UserArcherProgram;
import com.battle.heroes.army.programs.user.UserKnightProgram;
import com.battle.heroes.army.programs.user.UserPikemanProgram;
import com.battle.heroes.army.programs.user.UserSwordsmanProgram;
import com.battle.heroes.util.GameSpeedUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static programs.TestUnits.gameTemplates;

class BattleIntegrationTest {
    private final GameSpeedUtil speed = new GameSpeedUtil(0);
    private final SuitableForAttackUnitsFinderImpl targets = new SuitableForAttackUnitsFinderImpl();
    private final UnitTargetPathFinderImpl paths = new UnitTargetPathFinderImpl();

    @Test
    @Timeout(10)
    void fullArmiesFightToCompletionUsingAllEightLibraryPrograms() throws InterruptedException {
        GeneratePresetImpl generator = new GeneratePresetImpl();
        Army computer = generator.generate(gameTemplates(), 1500);
        Army player = generator.generate(gameTemplates(), 1500);
        for (Unit unit : player.getUnits()) {
            unit.setxCoordinate(26 - unit.getxCoordinate());
            unit.setProgram(switch (unit.getUnitType()) {
                case "Archer" -> new UserArcherProgram(unit, player, computer, speed);
                case "Knight" -> new UserKnightProgram(unit, player, computer, speed, targets, paths);
                case "Pikeman" -> new UserPikemanProgram(unit, player, computer, speed, targets, paths);
                case "Swordsman" -> new UserSwordsmanProgram(unit, player, computer, speed, targets, paths);
                default -> throw new AssertionError(unit.getUnitType());
            });
        }
        for (Unit unit : computer.getUnits()) {
            unit.setProgram(switch (unit.getUnitType()) {
                case "Archer" -> new ComputerArcherProgram(unit, computer, player, speed);
                case "Knight" -> new ComputerKnightProgram(unit, computer, player, speed, targets, paths);
                case "Pikeman" -> new ComputerPikemanProgram(unit, computer, player, speed, targets, paths);
                case "Swordsman" -> new ComputerSwordsmanProgram(unit, computer, player, speed, targets, paths);
                default -> throw new AssertionError(unit.getUnitType());
            });
        }

        AtomicInteger hits = new AtomicInteger();
        SimulateBattleImpl simulator = new SimulateBattleImpl((unit, target) -> {
            assertTrue(unit.isAlive());
            assertNotNull(target);
            assertNotSame(unit, target);
            hits.incrementAndGet();
        });
        simulator.simulate(player, computer);
        assertTrue(hits.get() >= 161);
        assertNotEquals(player.getUnits().stream().anyMatch(Unit::isAlive),
                computer.getUnits().stream().anyMatch(Unit::isAlive));
    }
}
