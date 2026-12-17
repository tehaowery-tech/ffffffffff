package dev.mbcombat;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;

import java.time.Duration;

/**
 * Малює стрілки навколо прицілу через title/subtitle.
 * Вгору — title (над прицілом), вліво/вправо/вниз — subtitle (під прицілом).
 */
public final class Hud {
    private final MbCombat plugin;

    public Hud(MbCombat plugin) {
        this.plugin = plugin;
    }

    public void show(Player player, Direction sword, Direction shield) {
        Settings s = plugin.settings();

        Component title = Component.empty();
        if (sword == Direction.UP) {
            title = arrow(s, s.glyphUp, s.swordColor);
        } else if (shield == Direction.UP) {
            title = arrow(s, s.glyphUp, s.shieldColor);
        }

        // слоти subtitle: [ліво] [центр] [право]
        Component[] slots = new Component[3];
        put(slots, s, sword, s.swordColor);
        put(slots, s, shield, s.shieldColor);

        Component blankSide = Component.text(pad(s.glyphSpaces));
        Component center;
        if (slots[1] != null) {
            int side = Math.max(0, (s.spreadSpaces - s.glyphSpaces) / 2);
            center = Component.text()
                    .append(Component.text(pad(side)))
                    .append(slots[1])
                    .append(Component.text(pad(side)))
                    .build();
        } else {
            center = Component.text(pad(s.spreadSpaces));
        }

        Component subtitle = Component.text()
                .append(slots[0] != null ? slots[0] : blankSide)
                .append(center)
                .append(slots[2] != null ? slots[2] : blankSide)
                .build();

        player.showTitle(Title.title(
                title,
                subtitle,
                Title.Times.times(Duration.ZERO, Duration.ofMillis(s.stayMs), Duration.ZERO)));
    }

    public void hide(Player player) {
        player.clearTitle();
    }

    private void put(Component[] slots, Settings s, Direction d, TextColor color) {
        if (d == null) return;
        switch (d) {
            case LEFT -> slots[0] = arrow(s, s.glyphLeft, color);
            case DOWN -> slots[1] = arrow(s, s.glyphDown, color);
            case RIGHT -> slots[2] = arrow(s, s.glyphRight, color);
            default -> { /* UP йде в title */ }
        }
    }

    private Component arrow(Settings s, String glyph, TextColor color) {
        return Component.text(glyph, color).decoration(TextDecoration.BOLD, s.bold);
    }

    private static String pad(int n) {
        return " ".repeat(Math.max(0, n));
    }
}
