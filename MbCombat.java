package dev.mbcombat;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class MbCombat extends JavaPlugin {
    private Settings settings;
    private Hud hud;
    private final Map<UUID, AimState> states = new HashMap<>();
    private final Set<UUID> disabled = new HashSet<>();
    private long tick;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        settings = new Settings(getConfig());
        hud = new Hud(this);

        Bukkit.getPluginManager().registerEvents(new CombatListener(this), this);
        Bukkit.getScheduler().runTaskTimer(this, this::tickAll, 1L, 1L);
    }

    @Override
    public void onDisable() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            AimState st = states.get(p.getUniqueId());
            if (st != null && st.hudShown) hud.hide(p);
        }
        states.clear();
    }

    public Settings settings() {
        return settings;
    }

    public long currentTick() {
        return tick;
    }

    public AimState state(Player p) {
        return states.computeIfAbsent(p.getUniqueId(), k -> new AimState());
    }

    public boolean isActive(Player p) {
        return !disabled.contains(p.getUniqueId());
    }

    public void forget(Player p) {
        states.remove(p.getUniqueId());
    }

    private void tickAll() {
        tick++;
        for (Player p : Bukkit.getOnlinePlayers()) {
            AimState st = state(p);

            if (p.isDead() || p.getGameMode() == GameMode.SPECTATOR) {
                hideHud(p, st);
                continue;
            }

            // приціл відстежуємо завжди, щоб напрямок був актуальний у момент удару
            st.update(p, settings);

            if (!isActive(p) || !settings.isWeapon(p.getInventory().getItemInMainHand().getType())) {
                hideHud(p, st);
                continue;
            }

            // під час перезарядки щита його стрілка ховається
            boolean hasShield = p.getInventory().getItemInOffHand().getType() == Material.SHIELD
                    && tick >= st.shieldReadyTick;
            Direction sword = st.direction();
            Direction shield = hasShield ? sword.opposite() : null;

            boolean changed = !st.hudShown || st.shownSword != sword || st.shownShield != shield;
            if (changed || tick - st.lastHudTick >= settings.refreshTicks) {
                hud.show(p, sword, shield);
                st.hudShown = true;
                st.shownSword = sword;
                st.shownShield = shield;
                st.lastHudTick = tick;
            }
        }
    }

    private void hideHud(Player p, AimState st) {
        if (st.hudShown) {
            hud.hide(p);
            st.hudShown = false;
            st.shownSword = null;
            st.shownShield = null;
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("§e/mbcombat <toggle|reload>");
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "toggle" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("Тільки для гравців.");
                    return true;
                }
                if (disabled.remove(p.getUniqueId())) {
                    p.sendMessage("§aMbCombat увімкнено.");
                } else {
                    disabled.add(p.getUniqueId());
                    hideHud(p, state(p));
                    p.sendMessage("§cMbCombat вимкнено.");
                }
            }
            case "reload" -> {
                if (!sender.hasPermission("mbcombat.admin")) {
                    sender.sendMessage("§cНемає прав.");
                    return true;
                }
                reloadConfig();
                settings = new Settings(getConfig());
                sender.sendMessage("§aКонфіг перезавантажено.");
            }
            default -> sender.sendMessage("§e/mbcombat <toggle|reload>");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        return args.length == 1 ? List.of("toggle", "reload") : List.of();
    }
}
