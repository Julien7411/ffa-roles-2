package fr.ffaroles.roles;

import fr.ffaroles.FFARolesPlugin;
import fr.ffaroles.Role;
import fr.ffaroles.fx.Fx;
import fr.ffaroles.fx.Projectiles;
import fr.ffaroles.util.Targets;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class GojoRole extends Role {

    private static final Particle.DustOptions RED = Fx.dust(255, 50, 50, 1.4f);
    private static final Particle.DustOptions BLUE = Fx.dust(70, 130, 255, 1.4f);
    private static final Particle.DustOptions VIOLET = Fx.dust(180, 70, 255, 1.8f);

    public GojoRole(FFARolesPlugin plugin) {
        super(plugin, "gojo", "Gojo", "Jujutsu Kaisen", NamedTextColor.AQUA, Material.ENDER_EYE,
                "Rouge", 8, "Bleu", 12, "Violet",
                "Infini : degats de projectiles reduits de moitie");
    }

    // ---------- Rouge : orbe qui explose et repousse ----------
    @Override
    public boolean ability1(Player p) {
        Location eye = p.getEyeLocation();
        Location start = eye.clone().add(eye.getDirection().multiply(1.2));
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1f, 0.6f);
        Projectiles.launch(plugin, p, start, eye.getDirection(), 1.3, 30, 1.2,
                Material.RED_CONCRETE.createBlockData(), new Vector3f(0.7f), true,
                loc -> Fx.sphere(loc, 0.9, 12, Particle.DUST, RED),
                (loc, hit) -> explodeRed(p, loc));
        return true;
    }

    private void explodeRed(Player owner, Location loc) {
        World w = loc.getWorld();
        w.playSound(loc, Sound.ENTITY_GENERIC_EXPLODE, 1.2f, 1.2f);
        Fx.sphere(loc, 3.5, 80, Particle.DUST, RED);
        w.spawnParticle(Particle.EXPLOSION, loc, 1);
        Fx.burst(plugin, loc, Material.RED_STAINED_GLASS.createBlockData(), 0.7f, 6f, 6, 120f);
        for (LivingEntity target : Targets.near(owner, loc, 4.5)) {
            Vector push = target.getLocation().toVector().subtract(loc.toVector());
            if (push.lengthSquared() < 0.01) {
                push = new Vector(0, 1, 0);
            }
            push.normalize().multiply(1.6);
            push.setY(0.6);
            target.setVelocity(push);
            Targets.hurt(owner, target, 6.0);
        }
    }

    // ---------- Bleu : vortex qui attire ----------
    @Override
    public boolean ability2(Player p) {
        Location center = Targets.aimPoint(p, 12).add(0, 0.8, 0);
        World w = center.getWorld();
        w.playSound(center, Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.8f);
        BlockDisplay orb = Fx.block(center, Material.BLUE_CONCRETE.createBlockData(), new Vector3f(1.0f), new Quaternionf());
        BlockDisplay shell = Fx.block(center, Material.LIGHT_BLUE_STAINED_GLASS.createBlockData(), new Vector3f(2.4f), new Quaternionf());

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                t++;
                if (t > 60) {
                    Fx.remove(orb);
                    Fx.remove(shell);
                    cancel();
                    return;
                }
                Fx.spin(orb, new Vector3f(1.0f), new Quaternionf().rotateXYZ(t * 0.25f, t * 0.35f, 0f), 1);
                Fx.spin(shell, new Vector3f(2.4f), new Quaternionf().rotateXYZ(-t * 0.2f, t * 0.3f, t * 0.1f), 1);

                for (LivingEntity target : Targets.near(p, center, 7)) {
                    Vector pull = center.toVector().subtract(target.getBoundingBox().getCenter());
                    double len = pull.length();
                    if (len > 0.3) {
                        target.setVelocity(target.getVelocity().multiply(0.4).add(pull.multiply(0.5 / len)));
                    }
                    if (t % 10 == 0) {
                        Targets.hurt(p, target, 2.0);
                    }
                }

                // spirales qui convergent vers le centre
                for (int arm = 0; arm < 3; arm++) {
                    for (double r = 6.0; r > 1.0; r -= 1.5) {
                        double ang = t * 0.5 + arm * (2 * Math.PI / 3) + r * 0.8;
                        Location l = center.clone().add(Math.cos(ang) * r, Math.sin(ang * 0.5) * r * 0.25, Math.sin(ang) * r);
                        Fx.p(l, Particle.DUST, 1, 0.0, BLUE);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
        return true;
    }

    // ---------- Violet : fusion Rouge + Bleu puis rayon devastateur ----------
    @Override
    public void ultimate(Player p) {
        p.getWorld().playSound(p.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 1.5f, 0.8f);
        BlockDisplay red = Fx.block(p.getEyeLocation(), Material.RED_CONCRETE.createBlockData(), new Vector3f(0.6f), new Quaternionf());
        BlockDisplay blue = Fx.block(p.getEyeLocation(), Material.BLUE_CONCRETE.createBlockData(), new Vector3f(0.6f), new Quaternionf());

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (!p.isOnline() || p.isDead()) {
                    Fx.remove(red);
                    Fx.remove(blue);
                    cancel();
                    return;
                }
                t++;
                Location eye = p.getEyeLocation();
                Vector fwd = eye.getDirection();
                Vector right = fwd.clone().crossProduct(new Vector(0, 1, 0));
                if (right.lengthSquared() < 0.001) {
                    right = new Vector(1, 0, 0);
                }
                right.normalize();
                Vector up = right.clone().crossProduct(fwd).normalize();

                Location front = eye.clone().add(fwd.clone().multiply(2.0));
                double radius = 1.6 * (1.0 - t / 20.0);
                double ang = t * 0.6;
                Vector off = right.clone().multiply(Math.cos(ang) * radius).add(up.clone().multiply(Math.sin(ang) * radius));
                Location redPos = front.clone().add(off);
                Location bluePos = front.clone().subtract(off);
                red.teleport(redPos);
                blue.teleport(bluePos);
                Fx.p(redPos, Particle.DUST, 3, 0.1, RED);
                Fx.p(bluePos, Particle.DUST, 3, 0.1, BLUE);

                if (t >= 20) {
                    Fx.remove(red);
                    Fx.remove(blue);
                    cancel();
                    fireViolet(p);
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void fireViolet(Player p) {
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().clone();
        World w = eye.getWorld();
        w.playSound(eye, Sound.ENTITY_GENERIC_EXPLODE, 1.5f, 0.6f);
        w.playSound(eye, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.2f, 1.4f);
        Set<UUID> hit = new HashSet<>();

        new BukkitRunnable() {
            double d = 1.5;

            @Override
            public void run() {
                for (int i = 0; i < 5; i++) {
                    if (d > 34) {
                        cancel();
                        return;
                    }
                    Location l = eye.clone().add(dir.clone().multiply(d));
                    if (!l.getBlock().isPassable()) {
                        Fx.sphere(l, 3.0, 60, Particle.DUST, VIOLET);
                        Fx.burst(plugin, l, Material.PURPLE_STAINED_GLASS.createBlockData(), 0.8f, 5f, 8, 120f);
                        cancel();
                        return;
                    }
                    Fx.sphere(l, 1.6, 14, Particle.DUST, VIOLET);
                    Fx.p(l, Particle.END_ROD, 2, 0.3, null);
                    if (((int) d) % 3 == 0) {
                        Fx.burst(plugin, l, Material.PURPLE_STAINED_GLASS.createBlockData(), 0.6f, 3.4f, 8, 100f);
                    }
                    for (LivingEntity target : Targets.near(p, l, 2.2)) {
                        if (hit.add(target.getUniqueId())) {
                            Targets.hurt(p, target, 14.0);
                            Vector push = dir.clone().multiply(1.2);
                            push.setY(0.4);
                            target.setVelocity(push);
                        }
                    }
                    d += 1.0;
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // ---------- Passif : Infini ----------
    @Override
    public void onDamaged(Player victim, EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.PROJECTILE) {
            event.setDamage(event.getDamage() * 0.5);
        }
    }
}
