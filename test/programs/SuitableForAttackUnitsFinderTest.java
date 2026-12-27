package programs;

import com.battle.heroes.army.Unit;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static programs.TestUnits.at;

class SuitableForAttackUnitsFinderTest {
    private final SuitableForAttackUnitsFinderImpl finder = new SuitableForAttackUnitsFinderImpl();

    @Test
    void leftArmyExposesTheRightmostLivingUnitAtEachHeight() {
        Unit front = at(2, 4);
        Unit alone = at(0, 20);
        Unit middle = at(1, 0);
        List<List<Unit>> columns = List.of(List.of(alone, at(0, 4)), List.of(middle), List.of(front));
        List<Unit> result = finder.getSuitableUnits(columns, true);
        assertEquals(List.of(middle, front, alone), result);
        Collections.swap(result, 0, 1);
        assertSame(front, result.get(0));
    }

    @Test
    void rightArmyExposesTheLeftmostUnitRegardlessOfColumnOrder() {
        Unit front = at(24, 6);
        Unit other = at(25, 7);
        List<List<Unit>> columns = List.of(List.of(at(26, 6), at(26, 7)), List.of(front), List.of(other));
        assertEquals(List.of(front, other), finder.getSuitableUnits(columns, false));
    }

    @Test
    void deathOpensALaneEvenWithAGapBetweenColumns() {
        Unit rear = at(0, 5);
        Unit front = at(2, 5);
        List<List<Unit>> columns = List.of(List.of(rear), List.of(), List.of(front));
        assertEquals(List.of(front), finder.getSuitableUnits(columns, true));
        front.setAlive(false);
        assertEquals(List.of(rear), finder.getSuitableUnits(columns, true));
    }

    @Test
    void returnsNoTargetsForEmptyOrDeadArmy() {
        Unit dead = at(24, 3);
        dead.setAlive(false);
        assertTrue(finder.getSuitableUnits(List.of(), true).isEmpty());
        assertTrue(finder.getSuitableUnits(List.of(List.of(), List.of(dead), List.of()), false).isEmpty());
    }
}
