package com.group12.miata.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrafficLightTest {

    @Test
    void constructorSetsInitialState() {
        TrafficLight light = new TrafficLight(10, 20, 3);

        assertEquals(10, light.getX());
        assertEquals(20, light.getY());
        assertEquals(3, light.getPhaseDurationTicks());
        assertEquals(3, light.getTicksUntilSwitch());
        assertEquals(TrafficLightPhase.NS_GREEN, light.getCurrentPhase());
    }

    @Test
    void constructorRejectsNonPositivePhaseDuration() {
        assertThrows(IllegalArgumentException.class, () -> new TrafficLight(0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new TrafficLight(0, 0, -1));
    }

    @Test
    void tickSwitchesPhaseAfterDurationAndResetsCounter() {
        TrafficLight light = new TrafficLight(0, 0, 2);

        light.tick();
        assertEquals(TrafficLightPhase.NS_GREEN, light.getCurrentPhase());
        assertEquals(1, light.getTicksUntilSwitch());

        light.tick();
        assertEquals(TrafficLightPhase.EW_GREEN, light.getCurrentPhase());
        assertEquals(2, light.getTicksUntilSwitch());
    }

    @Test
    void setPhaseDurationResetsCountdown() {
        TrafficLight light = new TrafficLight(0, 0, 5);

        light.tick();
        light.tick();
        assertEquals(3, light.getTicksUntilSwitch());

        light.setPhaseDurationTicks(4);
        assertEquals(4, light.getPhaseDurationTicks());
        assertEquals(4, light.getTicksUntilSwitch());
    }

    @Test
    void canProceedReflectsCurrentPhaseRules() {
        TrafficLight light = new TrafficLight(0, 0, 1);

        assertTrue(light.canProceed(Direction.NORTH, Direction.EAST));

        light.tick(); // switch to EW_GREEN

        assertTrue(light.canProceed(Direction.EAST, Direction.NORTH));
    }
}
