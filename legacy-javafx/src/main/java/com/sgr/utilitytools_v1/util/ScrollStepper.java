package com.sgr.utilitytools_v1.util;

/**
 * Converte o movimento da roda do mouse (ScrollEvent.getDeltaY) em passos inteiros.
 * Um "clique" da roda (deltaY = 40) vira exatamente 1 passo; touchpads, que enviam muitos
 * deltas pequenos, vão acumulando até completar um passo. Rolar para cima dá passos positivos.
 */
public final class ScrollStepper {

    private final double threshold;
    private double accumulated;

    public ScrollStepper(double threshold) {
        if (threshold <= 0) throw new IllegalArgumentException("threshold deve ser positivo");
        this.threshold = threshold;
    }

    public int steps(double deltaY) {
        // Mudou o sentido da rolagem: descarta o resíduo do sentido anterior.
        if (deltaY != 0 && accumulated != 0 && Math.signum(deltaY) != Math.signum(accumulated)) {
            accumulated = 0;
        }
        accumulated += deltaY;
        int steps = (int) ((accumulated + Math.signum(accumulated) * 1e-6) / threshold);
        accumulated -= steps * threshold;
        return steps;
    }

    public void reset() {
        accumulated = 0;
    }
}
