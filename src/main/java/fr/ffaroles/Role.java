package fr.ffaroles;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;

/**
 * Un role = 2 competences (clic droit / accroupi + clic droit), un ultime (touche F) et un passif optionnel.
 * Pour creer un nouveau role : heriter de cette classe puis l'enregistrer dans FFARolesPlugin.
 */
public abstract class Role {

    protected final FFARolesPlugin plugin;
    private final String id;
    private final String name;
    private final String universe;
    private final NamedTextColor color;
    private final Material icon;
    private final String[] abilityNames = new String[2];
    private final int[] cooldowns = new int[2];
    private final String ultimateName;
    private final String passive;

    protected Role(FFARolesPlugin plugin, String id, String name, String universe, NamedTextColor color, Material icon,
                   String ability1, int cooldown1, String ability2, int cooldown2,
                   String ultimateName, String passive) {
        this.plugin = plugin;
        this.id = id;
        this.name = name;
        this.universe = universe;
        this.color = color;
        this.icon = icon;
        this.abilityNames[0] = ability1;
        this.abilityNames[1] = ability2;
        this.cooldowns[0] = cooldown1;
        this.cooldowns[1] = cooldown2;
        this.ultimateName = ultimateName;
        this.passive = passive;
    }

    /** Clic droit. Retourne true si la competence a ete utilisee (le cooldown demarre). */
    public abstract boolean ability1(Player player);

    /** Accroupi + clic droit. Retourne true si la competence a ete utilisee. */
    public abstract boolean ability2(Player player);

    /** Ultime (touche F), appele seulement quand la jauge est pleine. */
    public abstract void ultimate(Player player);

    public void onDamaged(Player victim, EntityDamageEvent event) { }

    public void onKill(Player killer) { }

    public void onAssign(Player player) { }

    public void onRemove(Player player) { }

    public String getId() { return id; }

    public String getName() { return name; }

    public String getUniverse() { return universe; }

    public NamedTextColor getColor() { return color; }

    public Material getIcon() { return icon; }

    public String getAbilityName(int index) { return abilityNames[index]; }

    public int getCooldownSeconds(int index) { return cooldowns[index]; }

    public String getUltimateName() { return ultimateName; }

    public String getPassive() { return passive; }
}
