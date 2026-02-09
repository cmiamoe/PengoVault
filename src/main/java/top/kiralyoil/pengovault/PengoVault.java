package top.kiralyoil.pengovault;

import top.kiralyoil.pengovault.commands.EconomyCommands;
import top.kiralyoil.pengovault.database.DatabaseManager;
import top.kiralyoil.pengovault.economy.PengoEconomy;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

public class PengoVault extends JavaPlugin {

    private DatabaseManager db;
    private PengoEconomy economy;

    @Override
    public void onEnable() {
        db = new DatabaseManager(getDataFolder(), getLogger());
        db.init();
        economy = new PengoEconomy(this, db);

        if (getServer().getPluginManager().getPlugin("Vault") != null) {
            getServer().getServicesManager().register(Economy.class, economy, this, ServicePriority.Normal);
            getLogger().info("Vault hooked :D");
        } else {
            getLogger().warning("A PengoVault sajna nem fog elindulni, mivel NINCS VAULT! <----- Admin figyelj!!!!");
        }

        EconomyCommands commands = new EconomyCommands(db, economy);
        getCommand("bal").setExecutor(commands);
        getCommand("baltop").setExecutor(commands);
        getCommand("pay").setExecutor(commands);
        getCommand("padmin").setExecutor(commands);

        getServer().getPluginManager().registerEvents(new top.kiralyoil.pengovault.listeners.PlayerListener(economy), this);
        getLogger().info("PengoVault elindult :D");
    }

    @Override
    public void onDisable() {
        if (db != null) {
            db.close();
        }
        getLogger().info("PengoVault leállt (Remélem ténylegesen ezt akartad, ha nem akkor baj van xd)");
    }
}
