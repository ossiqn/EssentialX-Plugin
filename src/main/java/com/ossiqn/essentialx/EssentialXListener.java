package com.ossiqn.essentialx;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class EssentialXListener implements Listener {

    private final EssentialX plugin;

    public EssentialXListener(EssentialX plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerLogin(PlayerLoginEvent event) {
        Player player = event.getPlayer();
        
        if (plugin.isBanned(player.getUniqueId())) {
            String reason = plugin.getBanReason(player.getUniqueId());
            event.disallow(PlayerLoginEvent.Result.KICK_BANNED, 
                ChatColor.translateAlternateColorCodes('&', 
                    plugin.getConfig().getString("messages.ban-message").replace("{reason}", reason)));
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        
        if (plugin.getConfig().getBoolean("spawn.teleport-on-first-join") && !player.hasPlayedBefore()) {
            teleportToSpawn(player);
        } else if (plugin.getConfig().getBoolean("spawn.teleport-on-join")) {
            teleportToSpawn(player);
        }

        if (!player.hasPlayedBefore() && plugin.getEconomy() != null) {
            double startingBalance = plugin.getConfig().getDouble("economy.starting-balance");
            plugin.getEconomy().depositPlayer(player, startingBalance);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        plugin.updateLastSeen(player.getUniqueId(), player.getName());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        
        if (plugin.isMuted(player.getUniqueId())) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', 
                plugin.getConfig().getString("prefix") + " " + 
                plugin.getConfig().getString("messages.muted-chat")));
        }
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        
        if (plugin.isAfk(player.getUniqueId())) {
            if (event.getFrom().getX() != event.getTo().getX() || 
                event.getFrom().getZ() != event.getTo().getZ()) {
                plugin.removeAfk(player.getUniqueId());
                player.setPlayerListName(player.getName());
                player.getServer().broadcastMessage(ChatColor.translateAlternateColorCodes('&', 
                    plugin.getConfig().getString("prefix") + " " + 
                    plugin.getConfig().getString("messages.afk-disabled").replace("{player}", player.getName())));
            }
        }
    }

    @EventHandler
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player) {
            Player player = (Player) event.getEntity();
            
            if (plugin.isInGodMode(player.getUniqueId())) {
                event.setCancelled(true);
            }
        }
    }

    private void teleportToSpawn(Player player) {
        if (plugin.spawnConfig.contains("spawn")) {
            org.bukkit.Location spawn = deserializeLocation(plugin.spawnConfig.getString("spawn"));
            if (spawn != null) {
                player.teleport(spawn);
            }
        }
    }

    private org.bukkit.Location deserializeLocation(String str) {
        if (str == null) return null;
        String[] parts = str.split(",");
        if (parts.length != 6) return null;
        org.bukkit.World world = org.bukkit.Bukkit.getWorld(parts[0]);
        if (world == null) return null;
        return new org.bukkit.Location(world, Double.parseDouble(parts[1]), Double.parseDouble(parts[2]), 
            Double.parseDouble(parts[3]), Float.parseFloat(parts[4]), Float.parseFloat(parts[5]));
    }
}