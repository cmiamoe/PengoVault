package top.kiralyoil.pengovault.listeners;

import top.kiralyoil.pengovault.economy.PengoEconomy;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class PlayerListener implements Listener {

    private final PengoEconomy economy;

    public PlayerListener(PengoEconomy economy) {
        this.economy = economy;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!economy.hasAccount(event.getPlayer())) {
            economy.createPlayerAccount(event.getPlayer());
        }
    }
}
