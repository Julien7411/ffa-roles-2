package fr.ffaroles;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;

public final class RoleListener implements Listener {

    private final FFARolesPlugin plugin;
    private final RoleManager manager;

    public RoleListener(FFARolesPlugin plugin) {
        this.plugin = plugin;
        this.manager = plugin.getRoleManager();
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (!manager.isRoleItem(event.getItem())) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        manager.useAbility(player, player.isSneaking() ? 1 : 0);
    }

    @EventHandler
    public void onSwap(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        if (manager.getRole(player) == null) {
            return;
        }
        event.setCancelled(true);
        manager.useUltimate(player);
    }

    /** Charge l'ultime en infligeant des degats. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDealDamage(EntityDamageByEntityEvent event) {
        Player attacker = null;
        if (event.getDamager() instanceof Player direct) {
            attacker = direct;
        } else if (event.getDamager() instanceof Projectile projectile
                && projectile.getShooter() instanceof Player shooter) {
            attacker = shooter;
        }
        if (attacker != null && event.getEntity() != attacker) {
            manager.addCharge(attacker, event.getFinalDamage() * 1.5);
        }
    }

    /** Passifs : le role de la victime peut modifier les degats recus. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTakeDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        Role role = manager.getRole(victim);
        if (role != null) {
            role.onDamaged(victim, event);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player dead = event.getEntity();
        event.getDrops().removeIf(manager::isRoleItem);
        manager.resetCharge(dead);
        Player killer = dead.getKiller();
        if (killer != null) {
            manager.addCharge(killer, 30.0);
            Role role = manager.getRole(killer);
            if (role != null) {
                role.onKill(killer);
            }
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> manager.giveItem(player));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        manager.giveItem(event.getPlayer());
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (manager.isRoleItem(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (manager.isRoleItem(event.getCurrentItem()) || manager.isRoleItem(event.getCursor())) {
            event.setCancelled(true);
        }
    }
}
