package fr.ffaroles.roles;

import fr.ffaroles.FFARolesPlugin;
import fr.ffaroles.Role;
import fr.ffaroles.fx.Fx;
import fr.ffaroles.fx.Rig;
import fr.ffaroles.util.Targets;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.concurrent.ThreadLocalRandom;

public final class MegumiRole extends Role {

    private static final Particle.DustOptions SHADOW = Fx.dust(15, 15, 25, 1.6f);

    public MegumiRole(FFARolesPlugin plugin) {
        super(plugin, "megumi", "Megumi", "Jujutsu Kaisen", NamedTextColor.DARK_GRAY, Material.INK_SAC,
                "Chiens d'ombre", 9, "Ombre", 14, "Mahoraga", "");
    }

    // ---------- Chiens d'ombre : deux chiens 3D qui poursuivent l'ennemi le plus proche ----------
    @Override
    public boolean ability1(Player p) {
        Location base = p.getLocation().clone().add(0, 0.6, 0);
        Vector forward = p.getEyeLocation().getDirection().clone();
        Vector right = Targets.flatRight(p);
        LivingEntity target = Targets.nearest(p, p.getLocation(), 25);
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_WOLF_GROWL, 1.2f, 0.6f);
        spawnDog(p, base.clone().add(right.clone().multiply(1.0)).add(forward.clone().multiply(0.8)), forward, target);
        spawnDog(p, base.clone().add(right.clone().multiply(-1.0)).add(forward.clone().multiply(0.8)), forward, target);
        return true;
    }

    private void spawnDog(Player owner, Location start, Vector initialDir, LivingEntity target) {
        BlockData black = Material.BLACK_CONCRETE.createBlockData();
        Rig rig = new Rig();
        Location pos = start.clone();
        pos.setDirection(initialDir);
        rig.add(pos, black, new Vector3f(0.45f, 0.4f, 0.95f), new Vector(0, 0, 0));
        rig.add(pos, black, new Vector3f(0.38f, 0.36f, 0.38f), new Vector(0, 0.15, 0.62));
        rig.add(pos, black, new Vector3f(0.12f, 0.12f, 0.45f), new Vector(0, 0.2, -0.68));
        rig.add(pos, Material.RED_CONCRETE.createBlockData(), new Vector3f(0.3f, 0.08f, 0.08f), new Vector(0, 0.25, 0.82));

        Vector velocity = initialDir.clone().normalize().multiply(0.9);

        new BukkitRunnable() {
            int t = 0;
            Vector vel = velocity;

            @Override
            public void run() {
                t++;
                boolean alive = target != null && target.isValid() && !target.isDead();
                Vector desired = vel.clone();
                if (alive) {
                    desired = target.getBoundingBox().getCenter().subtract(pos.toVector());
                    if (desired.lengthSquared() < 1e-6) {
                        desired = vel.clone();
                    }
                }
                desired.normalize().multiply(0.9);
                vel = vel.clone().multiply(0.6).add(desired.multiply(0.4));
                if (vel.lengthSquared() < 1e-6) {
                    vel = desired.clone();
                }
                vel.normalize().multiply(0.9);
                pos.add(vel);
                pos.setDirection(vel);
                rig.move(pos);
                Fx.p(pos, Particle.SMOKE, 2, 0.15, null);
                Fx.p(pos, Particle.DUST, 2, 0.2, SHADOW);

                boolean blocked = !pos.getBlock().isPassable();
                boolean hit = alive && Targets.distance(pos, target) < 1.2;
                if (hit) {
                    Targets.hurt(owner, target, 4.5);
                    Vector push = vel.clone().normalize().multiply(0.9);
                    push.setY(0.35);
                    target.setVelocity(push);
                    pos.getWorld().playSound(pos, Sound.ENTITY_WOLF_HURT, 1f, 0.5f);
                    Fx.sphere(pos, 1.2, 24, Particle.DUST, SHADOW);
                }
                if (hit || blocked || t > 45) {
                    rig.remove();
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // ---------- Ombre : se teleporte derriere l'ennemi, laisse une flaque d'ombre ----------
    @Override
    public boolean ability2(Player p) {
        LivingEntity target = Targets.nearest(p, p.getLocation(), 25);
        if (target == null) {
            p.sendActionBar(Component.text("Aucune cible a portee", NamedTextColor.RED));
            return false;
        }
        Location from = p.getLocation().clone();
        Vector facing = target.getLocation().getDirection().clone().setY(0);
        if (facing.lengthSquared() < 1e-4) {
            facing = new Vector(0, 0, 1);
        }
        facing.normalize();
        Location dest = target.getLocation().clone().subtract(facing.multiply(1.8));
        dest.setY(target.getLocation().getY());
        if (!dest.getBlock().isPassable() || !dest.clone().add(0, 1, 0).getBlock().isPassable()) {
            dest = target.getLocation().clone();
        }
        Vector look = target.getLocation().toVector().subtract(dest.toVector());
        if (look.lengthSquared() > 1e-4) {
            dest.setDirection(look);
        }

        World w = from.getWorld();
        Fx.sphere(from.clone().add(0, 1, 0), 1.2, 30, Particle.DUST, SHADOW);
        p.teleport(dest);
        w.playSound(dest, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 0.6f);
        Fx.sphere(dest.clone().add(0, 1, 0), 1.2, 30, Particle.DUST, SHADOW);

        // flaque d'ombre 3D qui ralentit les ennemis
        Location poolCenter = dest.clone();
        poolCenter.setY(Targets.groundY(dest) + 0.03);
        BlockDisplay pool = Fx.block(poolCenter, Material.BLACK_CONCRETE.createBlockData(),
                new Vector3f(0.1f, 0.04f, 0.1f), new Quaternionf());
        Fx.animate(plugin, pool, new Vector3f(6f, 0.04f, 6f), new Quaternionf(), 6);

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                t++;
                if (t > 40) {
                    Fx.remove(pool);
                    cancel();
                    return;
                }
                if (t % 4 == 0) {
                    Fx.ring(poolCenter.clone().add(0, 0.1, 0), 3.0, 24, Particle.DUST, SHADOW);
                    for (LivingEntity e : Targets.near(p, poolCenter, 3.2)) {
                        e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 30, 2, false, false));
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
        return true;
    }

    // ---------- Mahoraga : geant 3D qui se bat pendant 10 secondes ----------
    @Override
    public void ultimate(Player p) {
        World w = p.getWorld();
        Location base = p.getLocation().clone().add(Targets.flatForward(p).multiply(3));
        base.setY(Targets.groundY(base));
        base.setYaw(p.getLocation().getYaw());
        w.playSound(base, Sound.ENTITY_IRON_GOLEM_REPAIR, 1.5f, 0.5f);
        w.playSound(base, Sound.BLOCK_BELL_RESONATE, 1.5f, 0.5f);

        BlockData white = Material.WHITE_CONCRETE.createBlockData();
        BlockData gray = Material.LIGHT_GRAY_CONCRETE.createBlockData();
        BlockData iron = Material.IRON_BLOCK.createBlockData();
        Rig rig = new Rig();
        rig.add(base, gray, new Vector3f(0.6f, 1.5f, 0.6f), new Vector(0.5, 0.75, 0));
        rig.add(base, gray, new Vector3f(0.6f, 1.5f, 0.6f), new Vector(-0.5, 0.75, 0));
        rig.add(base, white, new Vector3f(1.7f, 1.8f, 0.9f), new Vector(0, 2.4, 0));
        rig.add(base, white, new Vector3f(0.9f, 0.9f, 0.9f), new Vector(0, 3.75, 0));
        rig.add(base, white, new Vector3f(0.5f, 1.6f, 0.5f), new Vector(1.2, 2.5, 0));
        rig.add(base, white, new Vector3f(0.5f, 1.6f, 0.5f), new Vector(-1.2, 2.5, 0));
        rig.add(base, iron, new Vector3f(0.16f, 0.16f, 3.2f), new Vector(1.2, 2.0, 1.6));
        rig.move(base);
        Fx.sphere(base.clone().add(0, 2, 0), 2.5, 50, Particle.END_ROD, null);

        Location pos = base.clone();

        new BukkitRunnable() {
            int t = 0;
            int swing = 0;

            @Override
            public void run() {
                t++;
                if (t > 200 || !p.isOnline() || p.isDead()) {
                    rig.remove();
                    Fx.p(pos.clone().add(0, 2, 0), Particle.POOF, 40, 1.0, null);
                    w.playSound(pos, Sound.BLOCK_BELL_USE, 1.5f, 0.5f);
                    cancel();
                    return;
                }
                LivingEntity target = Targets.nearest(p, pos, 14);
                Location goal = target != null ? target.getLocation() : p.getLocation();
                Vector to = goal.toVector().subtract(pos.toVector());
                to.setY(0);
                double dist = to.length();
                double stop = target != null ? 2.8 : 4.0;
                if (dist > stop) {
                    to.multiply(0.45 / dist);
                    pos.add(to);
                }
                if (dist > 0.2) {
                    pos.setDirection(goal.toVector().subtract(pos.toVector()).setY(0));
                }
                pos.setY(Targets.groundY(pos));
                rig.move(pos);
                Fx.ring(pos.clone().add(0, 4.7, 0), 0.7, 14, Particle.END_ROD, null);

                swing--;
                if (target != null && dist < 4.2 && swing <= 0) {
                    swing = 14;
                    Vector forward = pos.getDirection().clone().setY(0);
                    if (forward.lengthSquared() < 1e-4) {
                        forward = new Vector(0, 0, 1);
                    }
                    forward.normalize();
                    Location front = pos.clone().add(forward.clone().multiply(1.8)).add(0, 1.5, 0);
                    w.playSound(front, Sound.ENTITY_IRON_GOLEM_ATTACK, 1.5f, 0.6f);
                    Location arc = front.clone();
                    arc.setDirection(forward);
                    ThreadLocalRandom r = ThreadLocalRandom.current();
                    BlockDisplay blade = Fx.block(arc, iron, new Vector3f(0.12f, 2.6f, 4.0f),
                            new Quaternionf().rotateZ((float) r.nextDouble(Math.PI)));
                    Fx.removeLater(plugin, blade, 4);
                    Fx.p(front, Particle.SWEEP_ATTACK, 3, 0.8, null);
                    for (LivingEntity e : Targets.near(p, front, 3.2)) {
                        Targets.hurt(p, e, 8.0);
                        Vector push = forward.clone().multiply(1.2);
                        push.setY(0.5);
                        e.setVelocity(push);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }
}
