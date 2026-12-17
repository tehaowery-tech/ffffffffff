package dev.mbcombat;

import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.HexFormat;
import java.util.concurrent.ThreadLocalRandom;

public final class CombatListener implements Listener {
    private final MbCombat plugin;
    private final SwingAnimator animator;

    public CombatListener(MbCombat plugin) {
        this.plugin = plugin;
        this.animator = new SwingAnimator(plugin);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Settings s = plugin.settings();
        if (!s.useFont || !s.sendPack || s.packUrl.isEmpty()) return;
        try {
            byte[] hash = s.packSha1.isEmpty() ? null : HexFormat.of().parseHex(s.packSha1.trim());
            if (hash != null) {
                event.getPlayer().setResourcePack(s.packUrl, hash);
            } else {
                event.getPlayer().setResourcePack(s.packUrl);
            }
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().warning("hud.resource-pack.sha1 має бути hex-рядком з 40 символів");
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.forget(event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onSwing(PlayerAnimationEvent event) {
        if (event.getAnimationType() != PlayerAnimationType.ARM_SWING) return;

        Settings s = plugin.settings();
        if (!s.animEnabled) return;

        Player player = event.getPlayer();
        if (!plugin.isActive(player)) return;
        if (!s.isWeapon(player.getInventory().getItemInMainHand().getType())) return;

        AimState state = plugin.state(player);
        long now = plugin.currentTick();
        if (now - state.lastSwingTick < s.animCooldown) return;
        if (isMining(player)) return;

        state.lastSwingTick = now;
        animator.play(player, state.direction());
    }

    /** Металевий дзвін при влучанні мечем. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        Settings s = plugin.settings();
        if (!s.hitSound) return;
        DamageCause cause = event.getCause();
        if (cause != DamageCause.ENTITY_ATTACK && cause != DamageCause.ENTITY_SWEEP_ATTACK) return;
        if (!(event.getDamager() instanceof Player attacker) || !plugin.isActive(attacker)) return;
        if (!s.isWeapon(attacker.getInventory().getItemInMainHand().getType())) return;

        event.getEntity().getWorld().playSound(event.getEntity().getLocation(),
                Sound.ITEM_TRIDENT_HIT, SoundCategory.PLAYERS, s.soundVolume * 0.6f, 1.7f);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        DamageCause cause = event.getCause();
        if (cause != DamageCause.ENTITY_ATTACK && cause != DamageCause.ENTITY_SWEEP_ATTACK) return;
        if (!plugin.isActive(victim)) return;

        Settings s = plugin.settings();
        if (!s.isWeapon(victim.getInventory().getItemInMainHand().getType())) return;
        if (victim.getInventory().getItemInOffHand().getType() != Material.SHIELD) return;

        AimState victimState = plugin.state(victim);
        long now = plugin.currentTick();
        // щит на перезарядці після попереднього спрацювання
        if (now < victimState.shieldReadyTick) return;

        // стрілка щита — протилежна до стрілки меча
        Direction shieldDir = victimState.direction().opposite();

        Direction attackDir;
        Entity damager = event.getDamager();
        if (damager instanceof Player attacker && plugin.isActive(attacker)) {
            attackDir = plugin.state(attacker).direction();
        } else if (damager instanceof LivingEntity && s.affectMobs) {
            attackDir = Direction.values()[ThreadLocalRandom.current().nextInt(Direction.values().length)];
        } else {
            return;
        }

        // супротивник стоїть обличчям до нас, тому ліво/право дзеркальні
        Direction seen = s.mirrorHorizontal ? attackDir.mirrorHorizontal() : attackDir;
        if (seen != shieldDir) return;

        event.setDamage(event.getDamage() * (1.0 - s.shieldReduction));
        victimState.shieldReadyTick = now + s.shieldCooldownTicks;
        if (s.blockSound) {
            victim.getWorld().playSound(victim.getLocation(), Sound.ITEM_SHIELD_BLOCK, 0.5f, 1.6f);
        }
    }

    /** true, якщо гравець б'є по блоку (копає), а не махає мечем по повітрю чи ворогу. */
    private boolean isMining(Player player) {
        Location eye = player.getEyeLocation();
        Vector dir = eye.getDirection();
        RayTraceResult block = player.getWorld()
                .rayTraceBlocks(eye, dir, 4.5, FluidCollisionMode.NEVER, true);
        if (block == null || block.getHitPosition() == null) return false;

        double blockDist = block.getHitPosition().distance(eye.toVector());
        RayTraceResult entity = player.getWorld().rayTraceEntities(
                eye, dir, blockDist, 0.3, e -> e != player && e instanceof LivingEntity);
        return entity == null;
    }
}
