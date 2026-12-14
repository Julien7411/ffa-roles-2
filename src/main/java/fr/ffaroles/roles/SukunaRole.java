package fr.ffaroles.roles;

import fr.ffaroles.FFARolesPlugin;
import fr.ffaroles.Role;
import fr.ffaroles.fx.Fx;
import fr.ffaroles.util.Targets;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class SukunaRole extends Role {

    private static final Particle.DustOptions DARK_RED = Fx.dust(150, 10, 20, 1.5f);

    public SukunaRole(FFARolesPlugin plugin) {
        super(plugin, "sukuna", "Sukuna", "Jujutsu Kaisen", NamedTextColor.DARK_RED, Material.BONE,
                "Demantelement", 6, "Fendre", 10, "Sanctuaire",
                "Roi des fleaux : recupere 3 coeurs a chaque kill");
    }

    // ---------- Demantelement : rafale de 5 entailles ----------
    @Override
    public boolean ability1(Player p) {
        for (int i = 0; i < 5; i++) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> slash(p), i * 2L);
        }
        return true;
    }

    private void slash(Player p) {
        if (!p.isOnline() || p.isDead()) {
            return;
        }
        ThreadLocalRandom r = ThreadLocalRandom.current();
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().clone().rotateAroundY(Math.toRadians(r.nextDouble(-14, 14)));
        dir.setY(dir.getY() + r.nextDouble(-0.12, 0.12));
        dir.normalize();

        World w = eye.getWorld();
        w.playSound(eye, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 0.7f + (float) r.nextDouble(0.5));
        Set<UUID> hit = new HashSet<>();
        double reach = 12.0;
        for (double d = 1.0; d <= 12.0; d += 0.6) {
            Location l = eye.clone().add(dir.clone().multiply(d));
            if (!l.getBlock().isPassable()) {
                reach = d;
                break;
            }
            Fx.p(l, Particle.DUST, 1, 0.05, DARK_RED);
            Fx.p(l, Particle.CRIT, 1, 0.05, null);
            for (LivingEntity target : Targets.near(p, l, 1.3)) {
                if (hit.add(target.getUniqueId())) {
                    Targets.hurt(p, target, 3.5);
                    Vector push = dir.clone().multiply(0.5);
                    push.setY(0.2);
                    target.setVelocity(push);
                }
            }
        }

        // lame blanche en 3D, orientee dans le sens du tir, avec une inclinaison aleatoire
        Location mid = eye.clone().add(dir.clone().multiply(Math.min(reach, 6.0)));
        mid.setDirection(dir);
        BlockDisplay blade = Fx.block(mid, Material.WHITE_CONCRETE.createBlockData(),
                new Vector3f(0.05f, 2.2f, 5.0f), new Quaternionf().rotateZ((float) r.nextDouble(Math.PI)));
        Fx.animate(plugin, blade, new Vector3f(0.02f, 0.1f, 5.0f),
                new Quaternionf().rotateZ((float) r.nextDouble(Math.PI)), 4);
        Fx.removeLater(plugin, blade, 5);
    }

    // ---------- Fendre : dash tranchant ----------
    @Override
    public boolean ability2(Player p) {
        World w = p.getWorld();
        w.playSound(p.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.2f, 0.5f);
        Vector dir = p.getLocation().getDirection().clone();
        dir.setY(Math.max(-0.3, Math.min(dir.getY(), 0.35)));
        dir.normalize();
        Vector velocity = dir.clone().multiply(1.9);
        velocity.setY(velocity.getY() + 0.12);
        Set<UUID> hit = new HashSet<>();

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                t++;
                if (t > 6 || !p.isOnline() || p.isDead()) {
                    cancel();
                    return;
                }
                p.setVelocity(velocity);
                p.setFallDistance(0f);
                Location body = p.getLocation().add(0, 1.0, 0);
                Fx.sphere(body, 1.2, 14, Particle.DUST, DARK_RED);
                Fx.p(body, Particle.SWEEP_ATTACK, 1, 0.4, null);

                Location bladeLoc = body.clone();
                bladeLoc.setDirection(dir);
                BlockDisplay blade = Fx.block(bladeLoc, Material.WHITE_CONCRETE.createBlockData(),
                        new Vector3f(0.04f, 2.4f, 2.0f), new Quaternionf().rotateZ(t * 0.6f));
                Fx.removeLater(plugin, blade, 3);

                for (LivingEntity target : Targets.near(p, body, 2.0)) {
                    if (hit.add(target.getUniqueId())) {
                        Targets.hurt(p, target, 5.0);
                        Vector push = dir.clone().multiply(1.0);
                        push.setY(0.35);
                        target.setVelocity(push);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
        return true;
    }

    // ---------- Sanctuaire : domaine avec temple et entailles partout ----------
    @Override
    public void ultimate(Player p) {
        Location c = p.getLocation().clone();
        World w = c.getWorld();
        w.playSound(c, Sound.ENTITY_WITHER_SPAWN, 1.2f, 0.7f);

        List<BlockDisplay> parts = new ArrayList<>();
        BlockData pillar = Material.BLACKSTONE.createBlockData();
        float[][] corners = {{3.5f, 3.5f}, {-3.5f, 3.5f}, {3.5f, -3.5f}, {-3.5f, -3.5f}};
        for (float[] k : corners) {
            BlockDisplay d = Fx.block(c.clone().add(k[0], 2.0, k[1]), pillar, new Vector3f(0.05f), new Quaternionf());
            Fx.animate(plugin, d, new Vector3f(0.8f, 4.0f, 0.8f), new Quaternionf(), 12);
            parts.add(d);
        }
        BlockDisplay roof = Fx.block(c.clone().add(0, 4.3, 0), Material.CRIMSON_PLANKS.createBlockData(),
                new Vector3f(0.05f), new Quaternionf());
        Fx.animate(plugin, roof, new Vector3f(10f, 0.5f, 10f), new Quaternionf(), 12);
        parts.add(roof);

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                t++;
                if (t > 120 || !p.isOnline()) {
                    for (BlockDisplay d : parts) {
                        Fx.remove(d);
                    }
                    w.playSound(c, Sound.BLOCK_BEACON_DEACTIVATE, 1f, 0.6f);
                    cancel();
                    return;
                }
                if (t % 10 == 1) {
                    Fx.sphere(c, 10, 80, Particle.DUST, DARK_RED);
                }
                ThreadLocalRandom r = ThreadLocalRandom.current();
                for (int i = 0; i < 2; i++) {
                    double ang = r.nextDouble(Math.PI * 2);
                    double rad = Math.sqrt(r.nextDouble()) * 9.0;
                    Location s = c.clone().add(Math.cos(ang) * rad, r.nextDouble(0.5, 3.5), Math.sin(ang) * rad);
                    Vector dir = new Vector(r.nextDouble(-1, 1), r.nextDouble(-0.6, 0.6), r.nextDouble(-1, 1));
                    if (dir.lengthSquared() < 0.01) {
                        dir = new Vector(1, 0, 0);
                    }
                    dir.normalize();
                    s.setDirection(dir);
                    BlockDisplay slash = Fx.block(s, Material.WHITE_CONCRETE.createBlockData(),
                            new Vector3f(0.04f, 1.4f, 4.0f), new Quaternionf().rotateZ((float) r.nextDouble(Math.PI)));
                    Fx.removeLater(plugin, slash, 3);
                    Fx.p(s, Particle.SWEEP_ATTACK, 1, 0.0, null);
                }
                if (t % 8 == 0) {
                    for (LivingEntity target : Targets.near(p, c, 10)) {
                        Targets.hurt(p, target, 3.5);
                        Fx.p(target.getBoundingBox().getCenter().toLocation(w), Particle.CRIT, 12, 0.4, null);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // ---------- Passif : soin a chaque kill ----------
    @Override
    public void onKill(Player killer) {
        AttributeInstance max = killer.getAttribute(Attribute.MAX_HEALTH);
        double maxHealth = max != null ? max.getValue() : 20.0;
        killer.setHealth(Math.min(maxHealth, killer.getHealth() + 6.0));
    }
}
