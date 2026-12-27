package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SimulateBattleImpl implements SimulateBattle {
    private PrintBattleLog printBattleLog;

    public SimulateBattleImpl() {
    }

    SimulateBattleImpl(PrintBattleLog printBattleLog) {
        this.printBattleLog = printBattleLog;
    }

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        TurnOrder player = new TurnOrder(playerArmy);
        TurnOrder computer = new TurnOrder(computerArmy);
        long lastHealth = Long.MAX_VALUE;
        while (player.hasSurvivors() && computer.hasSurvivors()) {
            long health = player.totalHealth() + computer.totalHealth();
            if (health == lastHealth) {
                return;
            }
            lastHealth = health;
            player.startRound();
            computer.startRound();
            TurnOrder active = player.strongestAttack() >= computer.strongestAttack() ? player : computer;
            while (player.hasTurns() || computer.hasTurns()) {
                if (active.hasTurns()) {
                    takeTurn(active.next());
                    if (!player.hasSurvivors() || !computer.hasSurvivors()) {
                        return;
                    }
                }
                active = active == player ? computer : player;
            }
        }
    }

    private void takeTurn(Unit attacker) throws InterruptedException {
        Unit target = attacker.getProgram().attack();
        if (printBattleLog != null) {
            printBattleLog.printBattleLog(attacker, target);
        }
    }

    private static final class TurnOrder {
        private final List<Unit> units;
        private int firstAlive;
        private int next;

        TurnOrder(Army army) {
            units = new ArrayList<>(army.getUnits());
        }

        void startRound() {
            units.removeIf(unit -> !unit.isAlive());
            units.sort(Comparator.comparingInt(Unit::getBaseAttack).reversed());
            firstAlive = 0;
            next = 0;
        }

        int strongestAttack() {
            return units.get(0).getBaseAttack();
        }

        boolean hasSurvivors() {
            firstAlive = skipDead(firstAlive);
            return firstAlive < units.size();
        }

        boolean hasTurns() {
            next = skipDead(next);
            return next < units.size();
        }

        Unit next() {
            return units.get(next++);
        }

        private int skipDead(int index) {
            while (index < units.size() && !units.get(index).isAlive()) {
                index++;
            }
            return index;
        }

        long totalHealth() {
            long total = 0;
            for (Unit unit : units) {
                if (unit.isAlive()) {
                    total += unit.getHealth();
                }
            }
            return total;
        }
    }
}
