package fr.ffaroles;

import fr.ffaroles.fx.Fx;
import fr.ffaroles.roles.GojoRole;
import fr.ffaroles.roles.MegumiRole;
import fr.ffaroles.roles.NobaraRole;
import fr.ffaroles.roles.SukunaRole;
import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class FFARolesPlugin extends JavaPlugin {

    private RoleManager roleManager;
    private NamespacedKey roleItemKey;

    @Override
    public void onEnable() {
        roleItemKey = new NamespacedKey(this, "role_item");
        roleManager = new RoleManager(this);

        // Jujutsu Kaisen
        roleManager.register(new GojoRole(this));
        roleManager.register(new SukunaRole(this));
        roleManager.register(new MegumiRole(this));
        roleManager.register(new NobaraRole(this));

        getServer().getPluginManager().registerEvents(new RoleListener(this), this);

        RoleCommand command = new RoleCommand(this);
        PluginCommand pluginCommand = getCommand("role");
        if (pluginCommand != null) {
            pluginCommand.setExecutor(command);
            pluginCommand.setTabCompleter(command);
        }

        roleManager.startHud();
        getLogger().info(roleManager.all().size() + " roles charges.");
    }

    @Override
    public void onDisable() {
        if (roleManager != null) {
            roleManager.shutdown();
        }
        Fx.removeAll();
    }

    public RoleManager getRoleManager() {
        return roleManager;
    }

    public NamespacedKey getRoleItemKey() {
        return roleItemKey;
    }
}
