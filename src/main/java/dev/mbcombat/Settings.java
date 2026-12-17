package dev.mbcombat;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;

public final class Settings {
    // aim
    public final double sensitivity;
    public final double switchThreshold;
    public final double hysteresis;
    public final double maxMagnitude;
    public final double maxDeltaPerTick;

    // hud
    public final int refreshTicks;
    public final int stayMs;
    public final int spreadSpaces;
    public final int glyphSpaces;
    public final boolean bold;
    public final TextColor swordColor;
    public final TextColor shieldColor;
    public final String glyphUp;
    public final String glyphDown;
    public final String glyphLeft;
    public final String glyphRight;

    // shield
    public final double shieldReduction;
    public final int shieldCooldownTicks;
    public final boolean mirrorHorizontal;
    public final boolean affectMobs;
    public final boolean blockSound;

    // animation
    public final boolean animEnabled;
    public final int animTicks;
    public final int animCooldown;
    public final int pointsPerTick;
    public final double radius;
    public final double halfAngle;
    public final boolean sparks;

    private final List<String> weaponSuffixes;

    public Settings(FileConfiguration c) {
        sensitivity = c.getDouble("aim.sensitivity", 0.06);
        switchThreshold = c.getDouble("aim.switch-threshold", 0.30);
        hysteresis = c.getDouble("aim.hysteresis", 0.15);
        maxMagnitude = c.getDouble("aim.max-magnitude", 0.85);
        maxDeltaPerTick = c.getDouble("aim.max-delta-per-tick", 45.0);

        refreshTicks = Math.max(1, c.getInt("hud.refresh-ticks", 8));
        stayMs = Math.max(100, c.getInt("hud.stay-ms", 600));
        spreadSpaces = Math.max(0, c.getInt("hud.spread-spaces", 4));
        glyphSpaces = Math.max(0, c.getInt("hud.glyph-spaces", 2));
        bold = c.getBoolean("hud.bold", true);
        swordColor = color(c.getString("hud.sword-color", "#FFFFFF"), NamedTextColor.WHITE);
        shieldColor = color(c.getString("hud.shield-color", "#555555"), NamedTextColor.DARK_GRAY);
        glyphUp = c.getString("hud.glyph-up", "^");
        glyphDown = c.getString("hud.glyph-down", "\u2193");
        glyphLeft = c.getString("hud.glyph-left", "\u2190");
        glyphRight = c.getString("hud.glyph-right", "\u2192");

        shieldReduction = clamp01(c.getDouble("shield.damage-reduction", 0.15));
        shieldCooldownTicks = Math.max(0, c.getInt("shield.cooldown-ticks", 60));
        mirrorHorizontal = c.getBoolean("shield.mirror-horizontal", true);
        affectMobs = c.getBoolean("shield.affect-mobs", true);
        blockSound = c.getBoolean("shield.sound", true);

        animEnabled = c.getBoolean("animation.enabled", true);
        animTicks = Math.max(1, c.getInt("animation.duration-ticks", 5));
        animCooldown = Math.max(0, c.getInt("animation.cooldown-ticks", 6));
        pointsPerTick = Math.max(1, c.getInt("animation.points-per-tick", 3));
        radius = c.getDouble("animation.radius", 2.2);
        halfAngle = c.getDouble("animation.half-angle-degrees", 65.0);
        sparks = c.getBoolean("animation.sparks", true);

        List<String> suffixes = c.getStringList("weapon-suffixes");
        weaponSuffixes = suffixes.isEmpty() ? List.of("_SWORD") : suffixes;
    }

    public boolean isWeapon(Material m) {
        String n = m.name();
        for (String suffix : weaponSuffixes) {
            if (n.endsWith(suffix.toUpperCase())) return true;
        }
        return false;
    }

    private static TextColor color(String hex, TextColor fallback) {
        TextColor parsed = hex == null ? null : TextColor.fromHexString(hex);
        return parsed != null ? parsed : fallback;
    }

    private static double clamp01(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }
}
