package com.ossiqn.essentialx;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.*;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.sql.*;
import java.text.DecimalFormat;
import java.util.*;
import java.util.concurrent.TimeUnit;

public class EssentialX extends JavaPlugin implements CommandExecutor {

    private Economy economy;
    private Connection connection;
    private File warpsFile, kitsFile, homesFile, spawnFile, economyFile;
    private FileConfiguration warpsConfig, kitsConfig, homesConfig, economyConfig;
    public FileConfiguration spawnConfig;
    private Map<UUID, Map<String, Long>> kitCooldowns = new HashMap<>();
    private Map<UUID, UUID> lastMessaged = new HashMap<>();
    private Map<UUID, Location> lastLocations = new HashMap<>();
    private Set<UUID> socialSpyEnabled = new HashSet<>();
    private Set<UUID> godMode = new HashSet<>();
    private Set<UUID> afkPlayers = new HashSet<>();
    private Map<String, String> nicknames = new HashMap<>();
    private Set<UUID> ignoreList = new HashSet<>();
    private long serverStartTime;

    @Override
    public void onEnable() {
        serverStartTime = System.currentTimeMillis();
        
        if (!setupEconomy()) {
            getLogger().severe("Vault not found! Disabling plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        saveDefaultConfig();
        setupFiles();
        setupDatabase();
        registerCommands();
        getServer().getPluginManager().registerEvents(new EssentialXListener(this), this);
        
        getLogger().info("========================================");
        getLogger().info("EssentialX Plugin Loaded Successfully!");
        getLogger().info("Created by OSSIQN - Free Release");
        getLogger().info("#𝐌.𝐊.𝐀 𝟏𝟖𝟖𝟏–𝟏𝟗𝟑∞");
        getLogger().info("Version: 1.0.0 | MC 1.16.5-1.21");
        getLogger().info("========================================");
    }

    @Override
    public void onDisable() {
        saveEconomyData();
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        getLogger().info("========================================");
        getLogger().info("EssentialX Plugin Disabled!");
        getLogger().info("Thanks for using - OSSIQN");
        getLogger().info("#𝐌.𝐊.𝐀 𝟏𝟖𝟖𝟏–𝟏𝟗𝟑∞");
        getLogger().info("========================================");
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        economy = rsp.getProvider();
        return economy != null;
    }

    private void setupFiles() {
        warpsFile = new File(getDataFolder(), "warps.yml");
        kitsFile = new File(getDataFolder(), "kits.yml");
        homesFile = new File(getDataFolder(), "homes.yml");
        spawnFile = new File(getDataFolder(), "spawn.yml");
        economyFile = new File(getDataFolder(), "economy.yml");

        if (!warpsFile.exists()) {
            warpsFile.getParentFile().mkdirs();
            try {
                warpsFile.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        if (!kitsFile.exists()) {
            try {
                kitsFile.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        if (!homesFile.exists()) {
            try {
                homesFile.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        if (!spawnFile.exists()) {
            try {
                spawnFile.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        if (!economyFile.exists()) {
            try {
                economyFile.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        warpsConfig = YamlConfiguration.loadConfiguration(warpsFile);
        kitsConfig = YamlConfiguration.loadConfiguration(kitsFile);
        homesConfig = YamlConfiguration.loadConfiguration(homesFile);
        spawnConfig = YamlConfiguration.loadConfiguration(spawnFile);
        economyConfig = YamlConfiguration.loadConfiguration(economyFile);

        if (warpsConfig.get("warps") == null) {
            warpsConfig.createSection("warps");
            saveConfig(warpsConfig, warpsFile);
        }
        if (kitsConfig.get("kits") == null) {
            kitsConfig.createSection("kits");
            saveConfig(kitsConfig, kitsFile);
        }
        if (homesConfig.get("homes") == null) {
            homesConfig.createSection("homes");
            saveConfig(homesConfig, homesFile);
        }
        if (economyConfig.get("balances") == null) {
            economyConfig.createSection("balances");
            saveConfig(economyConfig, economyFile);
        }
    }

    private void setupDatabase() {
        try {
            File dbFile = new File(getDataFolder(), "database.db");
            connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
            
            Statement stmt = connection.createStatement();
            stmt.execute("CREATE TABLE IF NOT EXISTS bans (uuid TEXT PRIMARY KEY, player TEXT, reason TEXT, banned_by TEXT, timestamp LONG)");
            stmt.execute("CREATE TABLE IF NOT EXISTS mutes (uuid TEXT PRIMARY KEY, player TEXT, reason TEXT, muted_by TEXT, duration LONG, timestamp LONG)");
            stmt.execute("CREATE TABLE IF NOT EXISTS warnings (id INTEGER PRIMARY KEY AUTOINCREMENT, uuid TEXT, player TEXT, reason TEXT, warned_by TEXT, timestamp LONG)");
            stmt.execute("CREATE TABLE IF NOT EXISTS seen (uuid TEXT PRIMARY KEY, player TEXT, last_seen LONG)");
            stmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void registerCommands() {
        String[] commands = {"warp", "setwarp", "delwarp", "warps", "kit", "createkit", "deletekit", "kits",
                "balance", "pay", "baltop", "eco", "home", "sethome", "delhome", "homes", "kick", "ban",
                "unban", "mute", "unmute", "warn", "clear", "invsee", "fly", "god", "heal", "feed", "tp",
                "tphere", "back", "spawn", "setspawn", "msg", "r", "ignore", "socialspy", "rtp", "wild", "tpr",
                "hat", "nick", "realname", "seen", "ping", "afk", "broadcast", "alert", "motd", "whois",
                "list", "uptime", "tps", "lag"};
        
        for (String cmd : commands) {
            getCommand(cmd).setExecutor(this);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase();

        switch (cmd) {
            case "warp":
                return handleWarp(sender, args);
            case "setwarp":
                return handleSetWarp(sender, args);
            case "delwarp":
                return handleDelWarp(sender, args);
            case "warps":
                return handleWarps(sender);
            case "kit":
                return handleKit(sender, args);
            case "createkit":
                return handleCreateKit(sender, args);
            case "deletekit":
                return handleDeleteKit(sender, args);
            case "kits":
                return handleKits(sender);
            case "balance":
                return handleBalance(sender, args);
            case "pay":
                return handlePay(sender, args);
            case "baltop":
                return handleBalTop(sender);
            case "eco":
                return handleEco(sender, args);
            case "home":
                return handleHome(sender, args);
            case "sethome":
                return handleSetHome(sender, args);
            case "delhome":
                return handleDelHome(sender, args);
            case "homes":
                return handleHomes(sender);
            case "kick":
                return handleKick(sender, args);
            case "ban":
                return handleBan(sender, args);
            case "unban":
                return handleUnban(sender, args);
            case "mute":
                return handleMute(sender, args);
            case "unmute":
                return handleUnmute(sender, args);
            case "warn":
                return handleWarn(sender, args);
            case "clear":
                return handleClear(sender, args);
            case "invsee":
                return handleInvsee(sender, args);
            case "fly":
                return handleFly(sender, args);
            case "god":
                return handleGod(sender, args);
            case "heal":
                return handleHeal(sender, args);
            case "feed":
                return handleFeed(sender, args);
            case "tp":
                return handleTp(sender, args);
            case "tphere":
                return handleTphere(sender, args);
            case "back":
                return handleBack(sender);
            case "spawn":
                return handleSpawn(sender);
            case "setspawn":
                return handleSetSpawn(sender);
            case "msg":
                return handleMsg(sender, args);
            case "r":
                return handleReply(sender, args);
            case "ignore":
                return handleIgnore(sender, args);
            case "socialspy":
                return handleSocialSpy(sender);
            case "rtp":
            case "wild":
            case "tpr":
                return handleRtp(sender);
            case "hat":
                return handleHat(sender);
            case "nick":
                return handleNick(sender, args);
            case "realname":
                return handleRealname(sender, args);
            case "seen":
                return handleSeen(sender, args);
            case "ping":
                return handlePing(sender, args);
            case "afk":
                return handleAfk(sender);
            case "broadcast":
                return handleBroadcast(sender, args);
            case "alert":
                return handleAlert(sender, args);
            case "motd":
                return handleMotd(sender, args);
            case "whois":
                return handleWhois(sender, args);
            case "list":
                return handleList(sender);
            case "uptime":
                return handleUptime(sender);
            case "tps":
            case "lag":
                return handleTps(sender);
        }
        return false;
    }

    private boolean handleWarp(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.warp")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /warp <name>"));
            return true;
        }

        Player player = (Player) sender;
        String warpName = args[0];

        if (!warpsConfig.contains("warps." + warpName)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.warp-not-found")));
            return true;
        }

        Location loc = deserializeLocation(warpsConfig.getString("warps." + warpName + ".location"));
        if (loc != null) {
            lastLocations.put(player.getUniqueId(), player.getLocation());
            player.teleport(loc);
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.teleport-success")));
        }
        return true;
    }

    private boolean handleSetWarp(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.setwarp")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /setwarp <name>"));
            return true;
        }

        Player player = (Player) sender;
        String warpName = args[0];

        warpsConfig.set("warps." + warpName + ".location", serializeLocation(player.getLocation()));
        warpsConfig.set("warps." + warpName + ".owner", player.getName());
        warpsConfig.set("warps." + warpName + ".created_at", System.currentTimeMillis());
        saveConfig(warpsConfig, warpsFile);

        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.warp-created").replace("{name}", warpName)));
        return true;
    }

    private boolean handleDelWarp(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.delwarp")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /delwarp <name>"));
            return true;
        }

        String warpName = args[0];

        if (!warpsConfig.contains("warps." + warpName)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.warp-not-found")));
            return true;
        }

        warpsConfig.set("warps." + warpName, null);
        saveConfig(warpsConfig, warpsFile);

        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.warp-deleted").replace("{name}", warpName)));
        return true;
    }

    private boolean handleWarps(CommandSender sender) {
        if (!sender.hasPermission("essentialx.warps")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        if (warpsConfig.getConfigurationSection("warps") == null) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cNo warps available."));
            return true;
        }

        Set<String> warps = warpsConfig.getConfigurationSection("warps").getKeys(false);
        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.warp-list").replace("{warps}", String.join(", ", warps))));
        return true;
    }

    private boolean handleKit(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.kit")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /kit <name>"));
            return true;
        }

        Player player = (Player) sender;
        String kitName = args[0];

        if (!kitsConfig.contains("kits." + kitName)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.kit-not-found")));
            return true;
        }

        long cooldown = kitsConfig.getLong("kits." + kitName + ".cooldown", 0);
        UUID playerId = player.getUniqueId();

        if (kitCooldowns.containsKey(playerId) && kitCooldowns.get(playerId).containsKey(kitName)) {
            long lastUsed = kitCooldowns.get(playerId).get(kitName);
            long timePassed = (System.currentTimeMillis() - lastUsed) / 1000;
            
            if (timePassed < cooldown) {
                long timeLeft = cooldown - timePassed;
                sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.kit-cooldown").replace("{time}", formatTime(timeLeft))));
                return true;
            }
        }

        List<ItemStack> items = (List<ItemStack>) kitsConfig.getList("kits." + kitName + ".items");
        if (items != null) {
            for (ItemStack item : items) {
                if (item != null) {
                    player.getInventory().addItem(item);
                }
            }
        }

        if (!kitCooldowns.containsKey(playerId)) {
            kitCooldowns.put(playerId, new HashMap<>());
        }
        kitCooldowns.get(playerId).put(kitName, System.currentTimeMillis());

        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.kit-received").replace("{name}", kitName)));
        return true;
    }

    private boolean handleCreateKit(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.createkit")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /createkit <name> <cooldown>"));
            return true;
        }

        Player player = (Player) sender;
        String kitName = args[0];
        long cooldown;

        try {
            cooldown = Long.parseLong(args[1]);
        } catch (NumberFormatException e) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cInvalid cooldown value."));
            return true;
        }

        List<ItemStack> items = new ArrayList<>();
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() != Material.AIR) {
                items.add(item);
            }
        }

        kitsConfig.set("kits." + kitName + ".items", items);
        kitsConfig.set("kits." + kitName + ".cooldown", cooldown);
        kitsConfig.set("kits." + kitName + ".display_name", kitName);
        kitsConfig.set("kits." + kitName + ".icon", "CHEST");
        saveConfig(kitsConfig, kitsFile);

        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.kit-created").replace("{name}", kitName).replace("{cooldown}", String.valueOf(cooldown))));
        return true;
    }

    private boolean handleDeleteKit(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.deletekit")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /deletekit <name>"));
            return true;
        }

        String kitName = args[0];

        if (!kitsConfig.contains("kits." + kitName)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.kit-not-found")));
            return true;
        }

        kitsConfig.set("kits." + kitName, null);
        saveConfig(kitsConfig, kitsFile);

        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.kit-deleted").replace("{name}", kitName)));
        return true;
    }

    private boolean handleKits(CommandSender sender) {
        if (!sender.hasPermission("essentialx.kits")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        if (kitsConfig.getConfigurationSection("kits") == null) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cNo kits available."));
            return true;
        }

        Set<String> kits = kitsConfig.getConfigurationSection("kits").getKeys(false);
        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.kit-list").replace("{kits}", String.join(", ", kits))));
        return true;
    }

    private boolean handleBalance(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.balance")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can check their own balance."));
                return true;
            }
            Player player = (Player) sender;
            double balance = economy.getBalance(player);
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.balance-self").replace("{balance}", String.valueOf(balance))));
        } else {
            OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
            double balance = economy.getBalance(target);
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.balance-other").replace("{player}", args[0]).replace("{balance}", String.valueOf(balance))));
        }
        return true;
    }

    private boolean handlePay(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.pay")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /pay <player> <amount>"));
            return true;
        }

        Player player = (Player) sender;
        Player target = Bukkit.getPlayer(args[0]);
        
        if (target == null) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.player-not-found")));
            return true;
        }

        double amount;
        try {
            amount = Double.parseDouble(args[1]);
        } catch (NumberFormatException e) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cInvalid amount."));
            return true;
        }

        if (amount <= 0) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cAmount must be positive."));
            return true;
        }

        if (economy.getBalance(player) < amount) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.insufficient-funds")));
            return true;
        }

        economy.withdrawPlayer(player, amount);
        economy.depositPlayer(target, amount);

        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.pay-success").replace("{player}", target.getName()).replace("{amount}", String.valueOf(amount))));
        target.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.pay-received").replace("{player}", player.getName()).replace("{amount}", String.valueOf(amount))));
        return true;
    }

    private boolean handleBalTop(CommandSender sender) {
        if (!sender.hasPermission("essentialx.baltop")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        Map<String, Double> balances = new HashMap<>();
        for (OfflinePlayer player : Bukkit.getOfflinePlayers()) {
            balances.put(player.getName(), economy.getBalance(player));
        }

        List<Map.Entry<String, Double>> sorted = new ArrayList<>(balances.entrySet());
        sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        sender.sendMessage(colorize(getConfig().getString("prefix") + " &e&lTop Balances:"));
        int count = 0;
        for (Map.Entry<String, Double> entry : sorted) {
            if (count >= 10) break;
            sender.sendMessage(colorize("&e" + (count + 1) + ". &a" + entry.getKey() + "&7: &e$" + entry.getValue()));
            count++;
        }
        return true;
    }

    private boolean handleEco(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.eco")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /eco <give|take|set|reset> <player> [amount]"));
            return true;
        }

        String action = args[0].toLowerCase();
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);

        switch (action) {
            case "give":
                if (args.length < 3) {
                    sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /eco give <player> <amount>"));
                    return true;
                }
                double giveAmount = Double.parseDouble(args[2]);
                economy.depositPlayer(target, giveAmount);
                sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.eco-give").replace("{player}", target.getName()).replace("{amount}", String.valueOf(giveAmount))));
                break;
            case "take":
                if (args.length < 3) {
                    sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /eco take <player> <amount>"));
                    return true;
                }
                double takeAmount = Double.parseDouble(args[2]);
                economy.withdrawPlayer(target, takeAmount);
                sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.eco-take").replace("{player}", target.getName()).replace("{amount}", String.valueOf(takeAmount))));
                break;
            case "set":
                if (args.length < 3) {
                    sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /eco set <player> <amount>"));
                    return true;
                }
                double setAmount = Double.parseDouble(args[2]);
                double current = economy.getBalance(target);
                if (setAmount > current) {
                    economy.depositPlayer(target, setAmount - current);
                } else {
                    economy.withdrawPlayer(target, current - setAmount);
                }
                sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.eco-set").replace("{player}", target.getName()).replace("{amount}", String.valueOf(setAmount))));
                break;
            case "reset":
                double balance = economy.getBalance(target);
                economy.withdrawPlayer(target, balance);
                sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.eco-reset").replace("{player}", target.getName())));
                break;
        }
        return true;
    }

    private boolean handleHome(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.home")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        Player player = (Player) sender;
        String homeName = args.length > 0 ? args[0] : "home";
        String path = "homes." + player.getUniqueId() + "." + homeName;

        if (!homesConfig.contains(path)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.home-not-found")));
            return true;
        }

        Location loc = deserializeLocation(homesConfig.getString(path));
        if (loc != null) {
            lastLocations.put(player.getUniqueId(), player.getLocation());
            player.teleport(loc);
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.teleport-success")));
        }
        return true;
    }

    private boolean handleSetHome(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.sethome")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        Player player = (Player) sender;
        String homeName = args.length > 0 ? args[0] : "home";
        int maxHomes = getMaxHomes(player);

        String basePath = "homes." + player.getUniqueId();
        if (homesConfig.getConfigurationSection(basePath) != null) {
            int currentHomes = homesConfig.getConfigurationSection(basePath).getKeys(false).size();
            if (currentHomes >= maxHomes && !homesConfig.contains(basePath + "." + homeName)) {
                sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.home-limit")));
                return true;
            }
        }

        homesConfig.set(basePath + "." + homeName, serializeLocation(player.getLocation()));
        saveConfig(homesConfig, homesFile);

        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.home-set").replace("{name}", homeName)));
        return true;
    }

    private boolean handleDelHome(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.delhome")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /delhome <name>"));
            return true;
        }

        Player player = (Player) sender;
        String homeName = args[0];
        String path = "homes." + player.getUniqueId() + "." + homeName;

        if (!homesConfig.contains(path)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.home-not-found")));
            return true;
        }

        homesConfig.set(path, null);
        saveConfig(homesConfig, homesFile);

        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.home-deleted").replace("{name}", homeName)));
        return true;
    }

    private boolean handleHomes(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.homes")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        Player player = (Player) sender;
        String basePath = "homes." + player.getUniqueId();

        if (homesConfig.getConfigurationSection(basePath) == null) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cYou have no homes set."));
            return true;
        }

        Set<String> homes = homesConfig.getConfigurationSection(basePath).getKeys(false);
        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.home-list").replace("{homes}", String.join(", ", homes))));
        return true;
    }

    private boolean handleKick(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.kick")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /kick <player> [reason]"));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.player-not-found")));
            return true;
        }

        String reason = args.length > 1 ? String.join(" ", Arrays.copyOfRange(args, 1, args.length)) : "No reason specified";
        
        target.kickPlayer(colorize(getConfig().getString("messages.kick-message").replace("{reason}", reason)));
        Bukkit.broadcastMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.kick-broadcast").replace("{player}", target.getName()).replace("{reason}", reason)));
        return true;
    }

    private boolean handleBan(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.ban")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /ban <player> [reason]"));
            return true;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        String reason = args.length > 1 ? String.join(" ", Arrays.copyOfRange(args, 1, args.length)) : "No reason specified";

        try {
            PreparedStatement stmt = connection.prepareStatement("INSERT OR REPLACE INTO bans (uuid, player, reason, banned_by, timestamp) VALUES (?, ?, ?, ?, ?)");
            stmt.setString(1, target.getUniqueId().toString());
            stmt.setString(2, target.getName());
            stmt.setString(3, reason);
            stmt.setString(4, sender.getName());
            stmt.setLong(5, System.currentTimeMillis());
            stmt.executeUpdate();
            stmt.close();

            if (target.isOnline()) {
                target.getPlayer().kickPlayer(colorize(getConfig().getString("messages.ban-message").replace("{reason}", reason)));
            }

            Bukkit.broadcastMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.ban-broadcast").replace("{player}", target.getName()).replace("{reason}", reason)));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return true;
    }

    private boolean handleUnban(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.unban")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /unban <player>"));
            return true;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);

        try {
            PreparedStatement stmt = connection.prepareStatement("DELETE FROM bans WHERE uuid = ?");
            stmt.setString(1, target.getUniqueId().toString());
            stmt.executeUpdate();
            stmt.close();

            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.unban-success").replace("{player}", target.getName())));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return true;
    }

    private boolean handleMute(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.mute")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /mute <player> <duration> [reason]"));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.player-not-found")));
            return true;
        }

        long duration = parseDuration(args[1]);
        String reason = args.length > 2 ? String.join(" ", Arrays.copyOfRange(args, 2, args.length)) : "No reason specified";

        try {
            PreparedStatement stmt = connection.prepareStatement("INSERT OR REPLACE INTO mutes (uuid, player, reason, muted_by, duration, timestamp) VALUES (?, ?, ?, ?, ?, ?)");
            stmt.setString(1, target.getUniqueId().toString());
            stmt.setString(2, target.getName());
            stmt.setString(3, reason);
            stmt.setString(4, sender.getName());
            stmt.setLong(5, duration);
            stmt.setLong(6, System.currentTimeMillis());
            stmt.executeUpdate();
            stmt.close();

            target.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.mute-message").replace("{duration}", formatTime(duration / 1000)).replace("{reason}", reason)));
            Bukkit.broadcastMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.mute-broadcast").replace("{player}", target.getName()).replace("{duration}", formatTime(duration / 1000)).replace("{reason}", reason)));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return true;
    }

    private boolean handleUnmute(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.unmute")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /unmute <player>"));
            return true;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);

        try {
            PreparedStatement stmt = connection.prepareStatement("DELETE FROM mutes WHERE uuid = ?");
            stmt.setString(1, target.getUniqueId().toString());
            stmt.executeUpdate();
            stmt.close();

            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.unmute-success").replace("{player}", target.getName())));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return true;
    }

    private boolean handleWarn(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.warn")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /warn <player> <reason>"));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.player-not-found")));
            return true;
        }

        String reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length));

        try {
            PreparedStatement stmt = connection.prepareStatement("INSERT INTO warnings (uuid, player, reason, warned_by, timestamp) VALUES (?, ?, ?, ?, ?)");
            stmt.setString(1, target.getUniqueId().toString());
            stmt.setString(2, target.getName());
            stmt.setString(3, reason);
            stmt.setString(4, sender.getName());
            stmt.setLong(5, System.currentTimeMillis());
            stmt.executeUpdate();
            stmt.close();

            target.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.warn-message").replace("{reason}", reason)));
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.warn-broadcast").replace("{player}", target.getName()).replace("{reason}", reason)));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return true;
    }

    private boolean handleClear(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.clear")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        Player target;
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(colorize(getConfig().getString("prefix") + " &cYou must specify a player."));
                return true;
            }
            target = (Player) sender;
        } else {
            target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.player-not-found")));
                return true;
            }
        }

        target.getInventory().clear();
        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.inventory-cleared")));
        return true;
    }

    private boolean handleInvsee(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.invsee")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /invsee <player>"));
            return true;
        }

        Player player = (Player) sender;
        Player target = Bukkit.getPlayer(args[0]);

        if (target == null) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.player-not-found")));
            return true;
        }

        player.openInventory(target.getInventory());
        return true;
    }

    private boolean handleFly(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.fly")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        Player target;
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(colorize(getConfig().getString("prefix") + " &cYou must specify a player."));
                return true;
            }
            target = (Player) sender;
        } else {
            target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.player-not-found")));
                return true;
            }
        }

        boolean newState = !target.getAllowFlight();
        target.setAllowFlight(newState);
        target.setFlying(newState);

        String message = newState ? getConfig().getString("messages.fly-enabled") : getConfig().getString("messages.fly-disabled");
        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + message));
        return true;
    }

    private boolean handleGod(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.god")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        Player target;
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(colorize(getConfig().getString("prefix") + " &cYou must specify a player."));
                return true;
            }
            target = (Player) sender;
        } else {
            target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.player-not-found")));
                return true;
            }
        }

        UUID targetId = target.getUniqueId();
        boolean newState = !godMode.contains(targetId);

        if (newState) {
            godMode.add(targetId);
        } else {
            godMode.remove(targetId);
        }

        String message = newState ? getConfig().getString("messages.god-enabled") : getConfig().getString("messages.god-disabled");
        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + message));
        return true;
    }

    private boolean handleHeal(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.heal")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        Player target;
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(colorize(getConfig().getString("prefix") + " &cYou must specify a player."));
                return true;
            }
            target = (Player) sender;
        } else {
            target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.player-not-found")));
                return true;
            }
        }

        target.setHealth(target.getMaxHealth());
        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.healed")));
        return true;
    }

    private boolean handleFeed(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.feed")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        Player target;
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(colorize(getConfig().getString("prefix") + " &cYou must specify a player."));
                return true;
            }
            target = (Player) sender;
        } else {
            target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.player-not-found")));
                return true;
            }
        }

        target.setFoodLevel(20);
        target.setSaturation(20);
        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.fed")));
        return true;
    }

    private boolean handleTp(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.tp")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /tp <player>"));
            return true;
        }

        Player player = (Player) sender;
        Player target = Bukkit.getPlayer(args[0]);

        if (target == null) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.player-not-found")));
            return true;
        }

        lastLocations.put(player.getUniqueId(), player.getLocation());
        player.teleport(target.getLocation());
        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.teleport-success")));
        return true;
    }

    private boolean handleTphere(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.tphere")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /tphere <player>"));
            return true;
        }

        Player player = (Player) sender;
        Player target = Bukkit.getPlayer(args[0]);

        if (target == null) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.player-not-found")));
            return true;
        }

        lastLocations.put(target.getUniqueId(), target.getLocation());
        target.teleport(player.getLocation());
        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.teleport-success")));
        return true;
    }

    private boolean handleBack(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.back")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        Player player = (Player) sender;
        UUID playerId = player.getUniqueId();

        if (!lastLocations.containsKey(playerId)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.back-no-location")));
            return true;
        }

        Location lastLoc = lastLocations.get(playerId);
        lastLocations.put(playerId, player.getLocation());
        player.teleport(lastLoc);
        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.teleport-success")));
        return true;
    }

    private boolean handleSpawn(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.spawn")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        Player player = (Player) sender;

        if (!spawnConfig.contains("spawn")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cSpawn not set."));
            return true;
        }

        Location spawn = deserializeLocation(spawnConfig.getString("spawn"));
        if (spawn != null) {
            lastLocations.put(player.getUniqueId(), player.getLocation());
            player.teleport(spawn);
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.spawn-teleport")));
        }
        return true;
    }

    private boolean handleSetSpawn(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.setspawn")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        Player player = (Player) sender;
        spawnConfig.set("spawn", serializeLocation(player.getLocation()));
        saveConfig(spawnConfig, spawnFile);

        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.spawn-set")));
        return true;
    }

    private boolean handleMsg(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.msg")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /msg <player> <message>"));
            return true;
        }

        Player player = (Player) sender;
        Player target = Bukkit.getPlayer(args[0]);

        if (target == null) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.player-not-found")));
            return true;
        }

        if (ignoreList.contains(target.getUniqueId())) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.ignore-blocked")));
            return true;
        }

        String message = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        String formattedMsg = getConfig().getString("messages.msg-format")
                .replace("{sender}", player.getName())
                .replace("{receiver}", target.getName())
                .replace("{message}", message);

        player.sendMessage(colorize(formattedMsg));
        target.sendMessage(colorize(formattedMsg));

        lastMessaged.put(player.getUniqueId(), target.getUniqueId());
        lastMessaged.put(target.getUniqueId(), player.getUniqueId());

        for (UUID spyId : socialSpyEnabled) {
            Player spy = Bukkit.getPlayer(spyId);
            if (spy != null && !spy.equals(player) && !spy.equals(target)) {
                spy.sendMessage(colorize(getConfig().getString("messages.socialspy-format").replace("{message}", formattedMsg)));
            }
        }

        return true;
    }

    private boolean handleReply(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.reply")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /r <message>"));
            return true;
        }

        Player player = (Player) sender;
        UUID playerId = player.getUniqueId();

        if (!lastMessaged.containsKey(playerId)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.msg-reply-none")));
            return true;
        }

        UUID targetId = lastMessaged.get(playerId);
        Player target = Bukkit.getPlayer(targetId);

        if (target == null) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.player-offline")));
            return true;
        }

        String message = String.join(" ", args);
        String formattedMsg = getConfig().getString("messages.msg-format")
                .replace("{sender}", player.getName())
                .replace("{receiver}", target.getName())
                .replace("{message}", message);

        player.sendMessage(colorize(formattedMsg));
        target.sendMessage(colorize(formattedMsg));

        for (UUID spyId : socialSpyEnabled) {
            Player spy = Bukkit.getPlayer(spyId);
            if (spy != null && !spy.equals(player) && !spy.equals(target)) {
                spy.sendMessage(colorize(getConfig().getString("messages.socialspy-format").replace("{message}", formattedMsg)));
            }
        }

        return true;
    }

    private boolean handleIgnore(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.ignore")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /ignore <player>"));
            return true;
        }

        Player player = (Player) sender;
        Player target = Bukkit.getPlayer(args[0]);

        if (target == null) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.player-not-found")));
            return true;
        }

        UUID targetId = target.getUniqueId();
        boolean nowIgnoring = !ignoreList.contains(targetId);

        if (nowIgnoring) {
            ignoreList.add(targetId);
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.ignore-added").replace("{player}", target.getName())));
        } else {
            ignoreList.remove(targetId);
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.ignore-removed").replace("{player}", target.getName())));
        }

        return true;
    }

    private boolean handleSocialSpy(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.socialspy")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        Player player = (Player) sender;
        UUID playerId = player.getUniqueId();
        boolean newState = !socialSpyEnabled.contains(playerId);

        if (newState) {
            socialSpyEnabled.add(playerId);
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.socialspy-enabled")));
        } else {
            socialSpyEnabled.remove(playerId);
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.socialspy-disabled")));
        }

        return true;
    }

    private boolean handleRtp(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.rtp")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        Player player = (Player) sender;
        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.rtp-searching")));

        int minDist = getConfig().getInt("rtp.min-distance");
        int maxDist = getConfig().getInt("rtp.max-distance");
        int maxAttempts = getConfig().getInt("rtp.max-attempts");
        String worldName = getConfig().getString("rtp.world");
        World world = Bukkit.getWorld(worldName);

        if (world == null) {
            world = player.getWorld();
        }

        Random random = new Random();
        Location safeLoc = null;

        for (int i = 0; i < maxAttempts; i++) {
            int x = random.nextInt(maxDist - minDist) + minDist;
            int z = random.nextInt(maxDist - minDist) + minDist;
            if (random.nextBoolean()) x = -x;
            if (random.nextBoolean()) z = -z;

            int y = world.getHighestBlockYAt(x, z);
            Location loc = new Location(world, x + 0.5, y, z + 0.5);

            if (isSafeLocation(loc)) {
                safeLoc = loc;
                break;
            }
        }

        if (safeLoc != null) {
            lastLocations.put(player.getUniqueId(), player.getLocation());
            player.teleport(safeLoc);
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.rtp-success")));
        } else {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.rtp-failed")));
        }

        return true;
    }

    private boolean handleHat(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.hat")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        Player player = (Player) sender;
        ItemStack hand = player.getInventory().getItemInMainHand();

        if (hand == null || hand.getType() == Material.AIR) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.hat-empty")));
            return true;
        }

        ItemStack helmet = player.getInventory().getHelmet();
        player.getInventory().setHelmet(hand);
        player.getInventory().setItemInMainHand(helmet);

        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.hat-equipped")));
        return true;
    }

    private boolean handleNick(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.nick")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        Player player = (Player) sender;

        if (args.length == 0) {
            nicknames.remove(player.getName());
            player.setDisplayName(player.getName());
            player.setPlayerListName(player.getName());
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.nick-reset")));
            return true;
        }

        String nickname = colorize(String.join(" ", args));
        nicknames.put(player.getName(), nickname);
        player.setDisplayName(nickname);
        player.setPlayerListName(nickname);

        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.nick-changed").replace("{nickname}", nickname)));
        return true;
    }

    private boolean handleRealname(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.realname")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /realname <nickname>"));
            return true;
        }

        String nickname = colorize(String.join(" ", args));
        String realName = null;

        for (Map.Entry<String, String> entry : nicknames.entrySet()) {
            if (entry.getValue().equals(nickname)) {
                realName = entry.getKey();
                break;
            }
        }

        if (realName != null) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.realname-result").replace("{nickname}", nickname).replace("{realname}", realName)));
        } else {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cNo player found with that nickname."));
        }

        return true;
    }

    private boolean handleSeen(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.seen")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /seen <player>"));
            return true;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);

        if (target.isOnline()) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.seen-online").replace("{player}", target.getName())));
            return true;
        }

        try {
            PreparedStatement stmt = connection.prepareStatement("SELECT last_seen FROM seen WHERE uuid = ?");
            stmt.setString(1, target.getUniqueId().toString());
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                long lastSeen = rs.getLong("last_seen");
                long timeDiff = System.currentTimeMillis() - lastSeen;
                String timeAgo = formatTime(timeDiff / 1000);
                sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.seen-offline").replace("{player}", target.getName()).replace("{time}", timeAgo)));
            } else {
                sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.seen-never").replace("{player}", target.getName())));
            }

            rs.close();
            stmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return true;
    }

    private boolean handlePing(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.ping")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        Player target;
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(colorize(getConfig().getString("prefix") + " &cYou must specify a player."));
                return true;
            }
            target = (Player) sender;
        } else {
            target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.player-not-found")));
                return true;
            }
        }

        try {
            int ping = target.getPing();
            String message = args.length == 0 ? getConfig().getString("messages.ping-self") : getConfig().getString("messages.ping-other");
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + message.replace("{ping}", String.valueOf(ping)).replace("{player}", target.getName())));
        } catch (Exception e) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cCould not retrieve ping."));
        }

        return true;
    }

    private boolean handleAfk(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cOnly players can use this command."));
            return true;
        }
        if (!sender.hasPermission("essentialx.afk")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        Player player = (Player) sender;
        UUID playerId = player.getUniqueId();
        boolean nowAfk = !afkPlayers.contains(playerId);

        if (nowAfk) {
            afkPlayers.add(playerId);
            player.setPlayerListName(colorize("&7[AFK] " + player.getName()));
            Bukkit.broadcastMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.afk-enabled").replace("{player}", player.getName())));
        } else {
            afkPlayers.remove(playerId);
            player.setPlayerListName(player.getName());
            Bukkit.broadcastMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.afk-disabled").replace("{player}", player.getName())));
        }

        return true;
    }

    private boolean handleBroadcast(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.broadcast")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /broadcast <message>"));
            return true;
        }

        String message = String.join(" ", args);
        Bukkit.broadcastMessage(colorize(getConfig().getString("messages.broadcast-format").replace("{message}", message)));
        return true;
    }

    private boolean handleAlert(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.alert")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /alert <message>"));
            return true;
        }

        String message = String.join(" ", args);
        String title = colorize(getConfig().getString("messages.alert-title"));
        String subtitle = colorize(getConfig().getString("messages.alert-subtitle").replace("{message}", message));

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendTitle(title, subtitle, 10, 70, 20);
        }

        return true;
    }

    private boolean handleMotd(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.motd")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /motd <message>"));
            return true;
        }

        String motd = String.join(" ", args);
        getConfig().set("server-motd", motd);
        saveConfig();

        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.motd-set")));
        return true;
    }

    private boolean handleWhois(CommandSender sender, String[] args) {
        if (!sender.hasPermission("essentialx.whois")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " &cUsage: /whois <player>"));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.player-not-found")));
            return true;
        }

        sender.sendMessage(colorize("&e&lPlayer Info: &a" + target.getName()));
        sender.sendMessage(colorize("&eUUID: &a" + target.getUniqueId()));
        sender.sendMessage(colorize("&eHealth: &a" + target.getHealth() + "/" + target.getMaxHealth()));
        sender.sendMessage(colorize("&eFood: &a" + target.getFoodLevel()));
        sender.sendMessage(colorize("&eGamemode: &a" + target.getGameMode()));
        sender.sendMessage(colorize("&eLocation: &a" + target.getLocation().getBlockX() + ", " + target.getLocation().getBlockY() + ", " + target.getLocation().getBlockZ()));
        sender.sendMessage(colorize("&eBalance: &a$" + economy.getBalance(target)));

        return true;
    }

    private boolean handleList(CommandSender sender) {
        if (!sender.hasPermission("essentialx.list")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        List<String> playerNames = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            playerNames.add(player.getName());
        }

        String message = getConfig().getString("messages.list-format")
                .replace("{online}", String.valueOf(Bukkit.getOnlinePlayers().size()))
                .replace("{max}", String.valueOf(Bukkit.getMaxPlayers()))
                .replace("{players}", String.join(", ", playerNames));

        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + message));
        return true;
    }

    private boolean handleUptime(CommandSender sender) {
        if (!sender.hasPermission("essentialx.uptime")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        long uptime = (System.currentTimeMillis() - serverStartTime) / 1000;
        String message = getConfig().getString("messages.uptime-format").replace("{uptime}", formatTime(uptime));

        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + message));
        return true;
    }

    private boolean handleTps(CommandSender sender) {
        if (!sender.hasPermission("essentialx.tps")) {
            sender.sendMessage(colorize(getConfig().getString("prefix") + " " + getConfig().getString("messages.no-permission")));
            return true;
        }

        double tps = getTPS();
        String message = getConfig().getString("messages.tps-format").replace("{tps}", new DecimalFormat("#.##").format(tps));

        sender.sendMessage(colorize(getConfig().getString("prefix") + " " + message));
        return true;
    }

    private double getTPS() {
        try {
            Object server = Bukkit.getServer().getClass().getMethod("getServer").invoke(Bukkit.getServer());
            Object[] recentTps = (Object[]) server.getClass().getField("recentTps").get(server);
            return (double) recentTps[0];
        } catch (Exception e) {
            return 20.0;
        }
    }

    public boolean isBanned(UUID uuid) {
        try {
            PreparedStatement stmt = connection.prepareStatement("SELECT * FROM bans WHERE uuid = ?");
            stmt.setString(1, uuid.toString());
            ResultSet rs = stmt.executeQuery();
            boolean banned = rs.next();
            rs.close();
            stmt.close();
            return banned;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean isMuted(UUID uuid) {
        try {
            PreparedStatement stmt = connection.prepareStatement("SELECT * FROM mutes WHERE uuid = ?");
            stmt.setString(1, uuid.toString());
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                long timestamp = rs.getLong("timestamp");
                long duration = rs.getLong("duration");
                long elapsed = System.currentTimeMillis() - timestamp;
                
                if (elapsed < duration) {
                    rs.close();
                    stmt.close();
                    return true;
                } else {
                    rs.close();
                    stmt.close();
                    PreparedStatement deleteStmt = connection.prepareStatement("DELETE FROM mutes WHERE uuid = ?");
                    deleteStmt.setString(1, uuid.toString());
                    deleteStmt.executeUpdate();
                    deleteStmt.close();
                }
            }
            
            rs.close();
            stmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public String getBanReason(UUID uuid) {
        try {
            PreparedStatement stmt = connection.prepareStatement("SELECT reason FROM bans WHERE uuid = ?");
            stmt.setString(1, uuid.toString());
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                String reason = rs.getString("reason");
                rs.close();
                stmt.close();
                return reason;
            }
            rs.close();
            stmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "Unknown reason";
    }

    public void updateLastSeen(UUID uuid, String playerName) {
        try {
            PreparedStatement stmt = connection.prepareStatement("INSERT OR REPLACE INTO seen (uuid, player, last_seen) VALUES (?, ?, ?)");
            stmt.setString(1, uuid.toString());
            stmt.setString(2, playerName);
            stmt.setLong(3, System.currentTimeMillis());
            stmt.executeUpdate();
            stmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean isInGodMode(UUID uuid) {
        return godMode.contains(uuid);
    }

    public boolean isAfk(UUID uuid) {
        return afkPlayers.contains(uuid);
    }

    public void removeAfk(UUID uuid) {
        afkPlayers.remove(uuid);
    }

    private String serializeLocation(Location loc) {
        return loc.getWorld().getName() + "," + loc.getX() + "," + loc.getY() + "," + loc.getZ() + "," + loc.getYaw() + "," + loc.getPitch();
    }

    private Location deserializeLocation(String str) {
        if (str == null) return null;
        String[] parts = str.split(",");
        if (parts.length != 6) return null;
        World world = Bukkit.getWorld(parts[0]);
        if (world == null) return null;
        return new Location(world, Double.parseDouble(parts[1]), Double.parseDouble(parts[2]), Double.parseDouble(parts[3]), Float.parseFloat(parts[4]), Float.parseFloat(parts[5]));
    }

    private void saveConfig(FileConfiguration config, File file) {
        try {
            config.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private int getMaxHomes(Player player) {
        if (player.hasPermission("essentialx.home.max.unlimited")) return Integer.MAX_VALUE;
        if (player.hasPermission("essentialx.home.max.10")) return 10;
        if (player.hasPermission("essentialx.home.max.5")) return 5;
        if (player.hasPermission("essentialx.home.max.3")) return 3;
        return 1;
    }

    private long parseDuration(String input) {
        long total = 0;
        StringBuilder number = new StringBuilder();
        
        for (char c : input.toCharArray()) {
            if (Character.isDigit(c)) {
                number.append(c);
            } else {
                if (number.length() > 0) {
                    long value = Long.parseLong(number.toString());
                    switch (c) {
                        case 's': total += value * 1000; break;
                        case 'm': total += value * 60 * 1000; break;
                        case 'h': total += value * 60 * 60 * 1000; break;
                        case 'd': total += value * 24 * 60 * 60 * 1000; break;
                    }
                    number = new StringBuilder();
                }
            }
        }
        
        if (number.length() > 0) {
            total += Long.parseLong(number.toString()) * 1000;
        }
        
        return total;
    }

    private String formatTime(long seconds) {
        long days = TimeUnit.SECONDS.toDays(seconds);
        long hours = TimeUnit.SECONDS.toHours(seconds) % 24;
        long minutes = TimeUnit.SECONDS.toMinutes(seconds) % 60;
        long secs = seconds % 60;

        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("d ");
        if (hours > 0) sb.append(hours).append("h ");
        if (minutes > 0) sb.append(minutes).append("m ");
        if (secs > 0) sb.append(secs).append("s");
        
        return sb.toString().trim();
    }

    private boolean isSafeLocation(Location loc) {
        Material blockType = loc.getBlock().getType();
        Material above = loc.clone().add(0, 1, 0).getBlock().getType();
        Material below = loc.clone().add(0, -1, 0).getBlock().getType();

        return below.isSolid() && 
               (blockType == Material.AIR || !blockType.isSolid()) && 
               (above == Material.AIR || !above.isSolid()) &&
               blockType != Material.LAVA && blockType != Material.WATER;
    }

    private void saveEconomyData() {
        for (OfflinePlayer player : Bukkit.getOfflinePlayers()) {
            economyConfig.set("balances." + player.getUniqueId().toString(), economy.getBalance(player));
        }
        saveConfig(economyConfig, economyFile);
    }

    private String colorize(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }

    public Economy getEconomy() {
        return economy;
    }
}