package fr.ffaroles.roles;

import fr.ffaroles.FFARolesPlugin;
import fr.ffaroles.Role;
import fr.ffaroles.fx.Fx;
import fr.ffaroles.fx.Projectiles;
import fr.ffaroles.util.Targets;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class NobaraRole extends Role {

    private static final Particle.DustOptions ORANGE = Fx.dust(255, 140, 30, 1.4f);
    private static final long MARK_DURATION_MS = 7000L;

    private record Mark(UUID owner, long expires) { }

    private final Map<UUID, Mark> marks = new HashMap<>();

    public NobaraRole(FFARolesPlugin plugin) {
        super(plugin, "nobara", "Nobara", "Jujutsu Kaisen", NamedTextColor.GOLD, Material.IRON_NUGGET,
                "Clous", 5, "Resonance", 10, "Pluie de clous", "");
    }

    private void mark(Player owner, LivingEntity target) {
        marks.put(target.getUniqueId(), new Mark(owner.getUniqueId(), System.currentTimeMillis() + MARK_DURATION_MS));
        target.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 140, 0, false, false));
        Fx.sphere(target.getBoundingBox().getCenter().toLocation(target.getWorld()), 0.8, 14, Particle.DUST, ORANGE);
    }

    private List<LivingEntity> marked(Player owner) {
        long now = System.currentTimeMillis();
        List<LivingEntity> out = new ArrayList<>();
        Iterator<Map.Entry<UUID, Mark>> it = marks.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Mark> entry = it.next();
            if (entry.getValue().expires() < now) {
                it.remove();
                continue;
            }
            if (!entry.getValue().owner().equals(owner.getUniqueId())) {
                continue;
            }
            Entity entity = Bukkit.getEntity(entry.getKey());
            if (entity instanceof LivingEntity living && !living.isDead()) {
                out.add(living);
            } else {
                it.remove();
            }
        }
        return out;
    }

    // ---------- Clous : 3 clous en eventail qui marquent l'ennemi ----------
    @Override
    public boolean ability1(Player p) {
        Location eye = p.getEyeLocation();
        p.getWorld().playSound(eye, Sound.ENTITY_ARROW_SHOOT, 1f, 1.6f);
        double[] angles = {-8, 0, 8};
        for (double angle : angles) {
            Vector dir = eye.getDirection().clone().rotateAroundY(Math.toRadians(angle));
            Location start = eye.clone().add(dir.clone().multiply(1.0));
            Projectiles.launch(plugin, p, start, dir, 1.8, 14, 0.9,
                    Material.IRON_BLOCK.createBlockData(), new Vector3f(0.1f, 0.1f, 0.8f), false,
                    loc -> Fx.p(loc, Particle.CRIT, 1, 0.0, null),
                    (loc, hit) -> {
                        Fx.p(loc, Particle.CRIT, 8, 0.2, null);
                        if (hit != null) {
                            Targets.hurt(p, hit, 3.0);
                            mark(p, hit);
                        }
                    });
        }
        return true;
    }

    // ---------- Resonance : fait exploser tous les ennemis marques ----------
    @Override
    public boolean ability2(Player p) {
        List<LivingEntity> targets = marked(p);
        if (targets.isEmpty()) {
            p.sendActionBar(Component.text("Aucun ennemi marque", NamedTextColor.RED));
            return false;
        }
        p.getWorld().playSound(p.getLocation(), Sound.BLOCK_ANVIL_LAND, 1f, 1.8f);
        for (LivingEntity target : targets) {
            Fx.line(p.getEyeLocation(), target.getBoundingBox().getCenter().toLocation(target.getWorld()),
                    0.4, Particle.DUST, ORANGE);
            marks.remove(target.getUniqueId());
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (target.isDead() || !target.isValid()) {
                    return;
                }
                Location l = target.getBoundingBox().getCenter().toLocation(target.getWorld());
                World w = l.getWorld();
                w.playSound(l, Sound.ENTITY_GENERIC_EXPLODE, 1f, 1.4f);
                w.spawnParticle(Particle.EXPLOSION, l, 1);
                Fx.sphere(l, 2.2, 40, Particle.DUST, ORANGE);
                Fx.burst(plugin, l, Material.ORANGE_STAINED_GLASS.createBlockData(), 0.5f, 3.5f, 6, 90f);
                Targets.hurt(p, target, 8.0);
                target.setVelocity(new Vector(0, 0.8, 0));
            }, 8L);
        }
        return true;
    }

    // ---------- Pluie de clous : zone ou tombent des clous pendant 5 secondes ----------
    @Override
    public void ultimate(Player p) {
        Location center = Targets.aimPoint(p, 22);
        World w = center.getWorld();
        w.playSound(center, Sound.ENTITY_EVOKER_PREPARE_ATTACK, 1.5f, 0.8f);

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                t++;
                if (t > 100 || !p.isOnline()) {
                    cancel();
                    return;
                }
                if (t % 10 == 1) {
                    Fx.ring(center.clone().add(0, 0.2, 0), 7.0, 40, Particle.DUST, ORANGE);
                }
                ThreadLocalRandom r = ThreadLocalRandom.current();
                double angle = r.nextDouble(Math.PI * 2);
                double radius = Math.sqrt(r.nextDouble()) * 7.0;
                Location ground = center.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
                ground.setY(Targets.groundY(ground.clone().add(0, 4, 0)));
                strike(p, ground);
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void strike(Player owner, Location ground) {
        Location top = ground.clone().add(0, 12, 0);
        top.setPitch(90f);
        BlockDisplay nail = Fx.block(top, Material.IRON_BLOCK.createBlockData(),
                new Vector3f(0.14f, 0.14f, 1.3f), new Quaternionf());
        nail.setTeleportDuration(4);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (nail.isValid()) {
                Location g = ground.clone().add(0, 0.6, 0);
                g.setPitch(90f);
                nail.teleport(g);
            }
        }, 1L);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Fx.remove(nail);
            Fx.p(ground.clone().add(0, 0.2, 0), Particle.CRIT, 10, 0.3, null);
            ground.getWorld().playSound(ground, Sound.ENTITY_ARROW_HIT, 0.6f, 1.5f);
            for (LivingEntity target : Targets.near(owner, ground, 1.8)) {
                Targets.hurt(owner, target, 3.0);
                mark(owner, target);
            }
        }, 6L);
    }
}
