package dev.mbcombat;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Напрямок атаки гравця в стилі Mount &amp; Blade.
 * Рух камери накопичується у векторі (x, y); напрямок міняється лише коли
 * вектор помітно зміщується (поріг + гістерезис), тож стрілка не смикається на кожен піксель.
 */
public final class AimState {
    private double x = 0.6;  // + = вправо
    private double y = 0.0;  // + = вниз
    private Direction direction = Direction.RIGHT;

    private World lastWorld;
    private float lastYaw;
    private float lastPitch;
    private boolean initialized;

    // службові поля HUD / анімації
    boolean hudShown;
    Direction shownSword;
    Direction shownShield;
    long lastHudTick;
    long lastSwingTick = -1000;
    long shieldReadyTick = 0;

    public Direction direction() {
        return direction;
    }

    public void update(Player player, Settings s) {
        Location loc = player.getLocation();
        float yaw = loc.getYaw();
        float pitch = loc.getPitch();

        if (!initialized || loc.getWorld() != lastWorld) {
            initialized = true;
            lastWorld = loc.getWorld();
            lastYaw = yaw;
            lastPitch = pitch;
            return;
        }

        double dYaw = wrap(yaw - lastYaw);
        double dPitch = pitch - lastPitch;
        lastYaw = yaw;
        lastPitch = pitch;

        // телепорт, відкидання тощо — не рахуємо як рух мишкою
        if (Math.abs(dYaw) > s.maxDeltaPerTick || Math.abs(dPitch) > s.maxDeltaPerTick) return;
        if (dYaw == 0.0 && dPitch == 0.0) return;

        // на екрані горизонтальний рух стискається, коли дивишся вгору/вниз
        double horizontal = dYaw * Math.cos(Math.toRadians(pitch));
        x += horizontal * s.sensitivity;
        y += dPitch * s.sensitivity;

        double len = Math.hypot(x, y);
        if (len > s.maxMagnitude) {
            x = x / len * s.maxMagnitude;
            y = y / len * s.maxMagnitude;
        }
        pickDirection(s);
    }

    private void pickDirection(Settings s) {
        Direction candidate;
        if (Math.abs(x) >= Math.abs(y)) {
            candidate = x >= 0 ? Direction.RIGHT : Direction.LEFT;
        } else {
            candidate = y >= 0 ? Direction.DOWN : Direction.UP;
        }
        if (candidate == direction) return;

        double cand = component(candidate);
        double cur = component(direction);
        if (cand >= s.switchThreshold && cand > cur + s.hysteresis) {
            direction = candidate;
        }
    }

    /** Наскільки вектор прицілу "дивиться" в бік d. */
    private double component(Direction d) {
        return switch (d) {
            case RIGHT -> x;
            case LEFT -> -x;
            case DOWN -> y;
            case UP -> -y;
        };
    }

    private static double wrap(double d) {
        d = d % 360.0;
        if (d > 180.0) d -= 360.0;
        if (d < -180.0) d += 360.0;
        return d;
    }
}
