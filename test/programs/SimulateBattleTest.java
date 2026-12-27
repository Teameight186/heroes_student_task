package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Program;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static programs.TestUnits.template;

@Timeout(5)
class SimulateBattleTest {
    private final List<Unit> attackers = new ArrayList<>();
    private final List<Unit> targets = new ArrayList<>();
    private final SimulateBattleImpl simulator = new SimulateBattleImpl((unit, target) -> {
        attackers.add(unit);
        targets.add(target);
    });

    @Test
    void startsWithTheStrongestAndFinishesUnequalQueues() throws InterruptedException {
        Unit computer = fighter(9, () -> null);
        Unit weak = fighter(1, () -> kill(computer));
        Unit middle = fighter(3, () -> null);
        Unit strong = fighter(5, () -> null);
        Army player = army(weak, strong, middle);
        simulator.simulate(player, army(computer));
        assertEquals(List.of(computer, strong, middle, weak), attackers);
        assertEquals(List.of(weak, strong, middle), player.getUnits());
        assertNull(targets.get(0));
        assertSame(computer, targets.get(3));
    }

    @Test
    void skipsDeadBeforeTheirTurnAndStopsMidRound() throws InterruptedException {
        Unit alreadyDead = kill(fighter(100, () -> fail("Already dead")));
        Unit firstEnemy = fighter(7, () -> fail("Killed before its turn"));
        Unit secondEnemy = fighter(4, () -> null);
        Unit first = fighter(8, () -> kill(firstEnemy));
        Unit second = fighter(6, () -> kill(secondEnemy));
        Unit extra = fighter(2, () -> fail("Battle is over"));
        simulator.simulate(army(extra, first, second), army(secondEnemy, firstEnemy, alreadyDead));
        assertEquals(List.of(first, secondEnemy, second), attackers);
    }

    @Test
    void sortsAgainAfterAttackChangesAndBreaksTiesForPlayer() throws InterruptedException {
        Unit enemy = fighter(5, () -> null);
        Unit promoted = fighter(1, () -> {
            if (enemy.getHealth() == 8) {
                kill(enemy);
            }
            return enemy;
        });
        Unit captain = fighter(5, () -> {
            enemy.setHealth(enemy.getHealth() - 1);
            promoted.setBaseAttack(6);
            return enemy;
        });
        simulator.simulate(army(captain, promoted), army(enemy));
        assertEquals(List.of(captain, enemy, promoted, promoted, enemy, captain, promoted), attackers);
        assertFalse(enemy.isAlive());
    }

    @Test
    void logsBothKindsOfSkippedTurnAndEndsAStalemate() throws InterruptedException {
        Unit blocked = template("Knight", 10, 4, 10);
        program(blocked, () -> blocked);
        Unit idle = fighter(3, () -> null);
        simulator.simulate(army(blocked), army(idle));
        assertEquals(List.of(blocked, idle), attackers);
        assertSame(blocked, targets.get(0));
        assertNull(targets.get(1));
    }

    @Test
    void handlesSimultaneousDeathsAndDoesNotMutateArmyLists() throws InterruptedException {
        Unit player = template("Knight", 10, 5, 10);
        Unit enemy = fighter(1, () -> fail("Already dead"));
        program(player, () -> {
            kill(player);
            return kill(enemy);
        });
        Army left = army(enemy);
        Army right = army(player);
        simulator.simulate(right, left);
        assertEquals(List.of(player), attackers);
        assertEquals(List.of(enemy), targets);
        assertEquals(1, left.getUnits().size());
        assertEquals(1, right.getUnits().size());
    }

    @Test
    void anEmptySideOrADeadSideCannotStartBattle() throws InterruptedException {
        Unit player = fighter(5, () -> fail("No enemies"));
        simulator.simulate(army(player), army());
        simulator.simulate(army(kill(fighter(1, () -> null))), army(player));
        assertTrue(attackers.isEmpty());
    }

    @Test
    void propagatesInterruptionWithoutLoggingAnUnfinishedAttack() {
        Unit player = fighter(5, () -> {
            throw new InterruptedException();
        });
        assertThrows(InterruptedException.class, () -> simulator.simulate(army(player), army(fighter(1, () -> null))));
        assertTrue(attackers.isEmpty());
    }

    @Test
    void handlesLargeArmiesWithManyDeathsInOneRound() throws InterruptedException {
        int size = 20_000;
        List<Unit> players = new ArrayList<>(size);
        List<Unit> enemies = new ArrayList<>(size);
        AtomicInteger victim = new AtomicInteger();
        for (int i = 0; i < size; i++) {
            enemies.add(fighter(1, () -> null));
            players.add(fighter(2 + i % 100, () -> kill(enemies.get(victim.getAndIncrement()))));
        }
        simulator.simulate(new Army(players), new Army(enemies));
        assertEquals(size, victim.get());
        assertEquals(size * 2 - 1, attackers.size());
        assertTrue(enemies.stream().noneMatch(Unit::isAlive));
    }

    @Test
    void completesOneThousandRoundsWithOneLossPerRound() throws InterruptedException {
        int rounds = 1000;
        List<Unit> enemies = new ArrayList<>();
        for (int i = 0; i < rounds; i++) {
            enemies.add(fighter(1, () -> null));
        }
        AtomicInteger victim = new AtomicInteger();
        Unit player = fighter(2, () -> kill(enemies.get(victim.getAndIncrement())));
        AtomicInteger turns = new AtomicInteger();
        SimulateBattleImpl battle = new SimulateBattleImpl((unit, target) -> turns.incrementAndGet());

        battle.simulate(army(player), new Army(enemies));

        assertEquals(rounds, victim.get());
        assertEquals(rounds * (rounds + 1) / 2, turns.get());
        assertTrue(enemies.stream().noneMatch(Unit::isAlive));
    }

    private static Army army(Unit... units) {
        return new Army(List.of(units));
    }

    private static Unit kill(Unit unit) {
        unit.setAlive(false);
        unit.setHealth(0);
        return unit;
    }

    private static Unit fighter(int attack, Action action) {
        Unit unit = template("Unit", 10, attack, 10);
        program(unit, action);
        return unit;
    }

    private static void program(Unit fighter, Action action) {
        fighter.setProgram(new Program(fighter, null, null, null) {
            @Override
            public Unit attack() throws InterruptedException {
                return action.attack();
            }
        });
    }

    private interface Action {
        Unit attack() throws InterruptedException;
    }
}
