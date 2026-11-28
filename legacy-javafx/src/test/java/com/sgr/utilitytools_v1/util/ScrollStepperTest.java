package com.sgr.utilitytools_v1.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ScrollStepperTest {

    @Test
    void oneMouseWheelNotchIsOneStep() {
        ScrollStepper s = new ScrollStepper(40);
        assertEquals(1, s.steps(40));
        assertEquals(-1, s.steps(-40));
        assertEquals(1, s.steps(40));
    }

    @Test
    void scrollingUpAddsAndDownSubtracts() {
        ScrollStepper s = new ScrollStepper(40);
        assertEquals(3, s.steps(120));
        assertEquals(-2, s.steps(-80));
    }

    @Test
    void smallTouchpadDeltasAccumulateUntilOneStep() {
        ScrollStepper s = new ScrollStepper(40);
        assertEquals(0, s.steps(15));
        assertEquals(0, s.steps(15));
        assertEquals(1, s.steps(15)); // 45 acumulados
        assertEquals(0, s.steps(30)); // 5 + 30 = 35
        assertEquals(1, s.steps(10)); // 45
    }

    @Test
    void changingDirectionDiscardsLeftover() {
        ScrollStepper s = new ScrollStepper(40);
        assertEquals(0, s.steps(30));
        assertEquals(0, s.steps(-30)); // não vira "0 líquido": recomeça no sentido novo
        assertEquals(-1, s.steps(-10));
    }
}
