package top.kiralyoil.pengovault.commands;

import top.kiralyoil.pengovault.database.DatabaseManager;
import top.kiralyoil.pengovault.economy.PengoEconomy;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;

public class EconomyCommands implements CommandExecutor {

    private final DatabaseManager db;
    private final PengoEconomy economy;

    public EconomyCommands(DatabaseManager db, PengoEconomy economy) {
        this.db = db;
        this.economy = economy;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (command.getName().equalsIgnoreCase("bal")) {
            return handleBal(sender, args);
        } else if (command.getName().equalsIgnoreCase("baltop")) {
            return handleBaltop(sender);
        } else if (command.getName().equalsIgnoreCase("pay")) {
            return handlePay(sender, args);
        } else if (command.getName().equalsIgnoreCase("padmin")) {
            return handlePadmin(sender, args);
        }
        return false;
    }

    private boolean handleBal(CommandSender sender, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(Component.text("A konzolhoz nincs számla kötve. (Lépj be a játékba)", NamedTextColor.RED));
                return true;
            }
            Player player = (Player) sender;
            double balance = economy.getBalance(player);
            sender.sendMessage(Component.text("Számla: ", NamedTextColor.GREEN)
                    .append(Component.text(economy.format(balance), NamedTextColor.GOLD)));
            return true;
        } else {
             if (!sender.hasPermission("pengovault.admin")) {
                 sender.sendMessage(Component.text("Nincsen jogod más számlájának megnézésére.", NamedTextColor.RED));
                 return true;
             }
            OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
            if (!economy.hasAccount(target)) {
                 sender.sendMessage(Component.text("Ez a játékos még sosem játszott...", NamedTextColor.RED));
                 return true;
            }
            double balance = economy.getBalance(target);
            sender.sendMessage(Component.text(target.getName() + " játékos számlája: ", NamedTextColor.GREEN)
                    .append(Component.text(economy.format(balance), NamedTextColor.GOLD)));
            return true;
        }
    }

    private boolean handleBaltop(CommandSender sender) {
        sender.sendMessage(Component.text("--- Top 20 Leggazdagabb játékos ---", NamedTextColor.GOLD));
        Map<String, Double> top = db.getTopAccounts(20);
        int i = 1;
        for (Map.Entry<String, Double> entry : top.entrySet()) {
            String uuidStr = entry.getKey();
            OfflinePlayer p = Bukkit.getOfflinePlayer(UUID.fromString(uuidStr));
            String name = p.getName() != null ? p.getName() : "Ismeretlen";
            sender.sendMessage(Component.text(i + ". " + name + ": ", NamedTextColor.YELLOW)
                    .append(Component.text(economy.format(entry.getValue()), NamedTextColor.GREEN)));
            i++;
        }
        return true;
    }

    private boolean handlePay(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(Component.text("Csak játékosok adhatnak pénzt.", NamedTextColor.RED));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(Component.text("Használat: /pay <játékos> <összeg>", NamedTextColor.RED));
            return true;
        }

        Player payer = (Player) sender;
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        
        if (payer.getUniqueId().equals(target.getUniqueId())) {
             sender.sendMessage(Component.text("Magadnak nem adhatsz pénzt.", NamedTextColor.RED));
             return true;
        }

        if (!economy.hasAccount(target)) {
            sender.sendMessage(Component.text("Nem található ilyen játékos.", NamedTextColor.RED));
            return true;
        }

        double amount;
        try {
            amount = Double.parseDouble(args[1]);
        } catch (NumberFormatException e) {
            sender.sendMessage(Component.text("Érvénytelen összeg.", NamedTextColor.RED));
            return true;
        }

        if (amount <= 0) {
            sender.sendMessage(Component.text("Összegnek pozitív kell lennie.", NamedTextColor.RED));
            return true;
        }

        if (!economy.has(payer, amount)) {
            sender.sendMessage(Component.text("Nincs elég pénzed.", NamedTextColor.RED));
            return true;
        }

        economy.withdrawPlayer(payer, amount);
        economy.depositPlayer(target, amount);

        payer.sendMessage(Component.text("Fizettél ", NamedTextColor.GREEN)
                .append(Component.text(target.getName(), NamedTextColor.YELLOW))
                .append(Component.text(" játékosnak", NamedTextColor.GREEN))
                .append(Component.text(" " + economy.format(amount) + "t.", NamedTextColor.GOLD)));

        if (target.isOnline()) {
            ((Player) target).sendMessage(Component.text("Kaptál ", NamedTextColor.GREEN)
                    .append(Component.text(economy.format(amount) + "t ", NamedTextColor.GOLD))
                    .append(Component.text(payer.getName(), NamedTextColor.YELLOW))
                    .append(Component.text(" játékostól.", NamedTextColor.GREEN)));
        }
        return true;
    }

    private boolean handlePadmin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("pengovault.admin")) {
            sender.sendMessage(Component.text("Nincs jogod ehhez.", NamedTextColor.RED));
            return true;
        }
        if (args.length < 3) {
            sender.sendMessage(Component.text("Használat: /padmin <give|take> <játékos> <összeg>", NamedTextColor.RED));
            return true;
        }

        String action = args[0].toLowerCase();
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        double amount;

        try {
            amount = Double.parseDouble(args[2]);
        } catch (NumberFormatException e) {
            sender.sendMessage(Component.text("Érvénytelen összeg.", NamedTextColor.RED));
            return true;
        }
        
        if (!economy.hasAccount(target)) {
            // basically ignoráljuk ha nincs még a dbbe a játékos
            sender.sendMessage(Component.text("Nem található ilyen játékos.", NamedTextColor.RED));
            return true;
        }

        if (action.equals("give")) {
            economy.depositPlayer(target, amount);
            sender.sendMessage(Component.text("Adtál " + economy.format(amount) + "t " + target.getName() + " játékosnak.", NamedTextColor.GREEN));
        } else if (action.equals("take")) {
            economy.withdrawPlayer(target, amount);
            sender.sendMessage(Component.text("Elvettél " + economy.format(amount) + "t " + target.getName() + " játékostól.", NamedTextColor.GREEN));
        } else {
             sender.sendMessage(Component.text("Ismeretlen művelet. Használj give-t vagy take-t.", NamedTextColor.RED));
        }

        return true;
    }
}
