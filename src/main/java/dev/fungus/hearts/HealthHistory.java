package dev.fungus.hearts;

public final class HealthHistory {
    private float health = -1;
    private float displayed;
    private float maximum;
    private double lastSeen;
    private double displayedAt;
    private double blinkUntil = -100;

    public void update(float next, float max, double time) {
        update(next, max, time, true);
    }

    public void update(float next, float max, double time, boolean invulnerable) {
        float points = HeartLayout.finiteHealth(next);
        float rounded = (float) Math.ceil(points);
        if (health < 0 || max != maximum || time < lastSeen || time - lastSeen > 20) {
            health = rounded;
            displayed = points;
            displayedAt = time;
            blinkUntil = time - 100;
        } else {
            if (invulnerable && rounded < health) {
                displayedAt = time;
                blinkUntil = time + 20;
            } else if (invulnerable && rounded > health) {
                displayedAt = time;
                blinkUntil = time + 10;
            }
            if (time - displayedAt > 20) {
                displayed = points;
                displayedAt = time;
            }
            health = rounded;
        }
        maximum = max;
        lastSeen = time;
    }

    public float previous() { return displayed; }

    public boolean flashing(double time) {
        int remaining = (int) Math.ceil(blinkUntil - time);
        return remaining > 0 && remaining / 3 % 2 == 1;
    }
}
