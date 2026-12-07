package com.ytvideo.inverse;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public class InversePlugin extends JavaPlugin implements CommandExecutor {

    private Player player1;
    private Player player2;
    private int secondsElapsed = 0;
    private final int MAX_SECONDS = 300; // 5 minutes = 300 secondes
    private BukkitTask gameTask;
    private boolean isRunning = false;

    @Override
    public void onEnable() {
        // Enregistrement des commandes
        getCommand("inverse").setExecutor(this);
        getCommand("inversestop").setExecutor(this);
        getCommand("ytvideo1").setExecutor(this);
        getCommand("adminpause").setExecutor(this);
        getLogger().info("Plugin Inverse active !");
    }

    @Override
    public void onDisable() {
        stopGame();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase();

        // Commande /ytvideo1 : Aide et commandes
        if (cmd.equals("ytvideo1")) {
            sender.sendMessage(ChatColor.GOLD + "=== " + ChatColor.YELLOW + "Concept : Inversion (5 min)" + ChatColor.GOLD + " ===");
            sender.sendMessage(ChatColor.GRAY + "Deux joueurs jouent ensemble. Toutes les 5 minutes, leurs positions sont échangées à l'infini !");
            sender.sendMessage("");
            sender.sendMessage(ChatColor.AQUA + "/inverse <joueur1> <joueur2>" + ChatColor.WHITE + " : Lance la partie.");
            sender.sendMessage(ChatColor.AQUA + "/inversestop" + ChatColor.WHITE + " : Arrête la partie en cours.");
            sender.sendMessage(ChatColor.AQUA + "/adminpause" + ChatColor.WHITE + " : Met le chrono à 4m59 pour tester.");
            sender.sendMessage(ChatColor.AQUA + "/ytvideo1" + ChatColor.WHITE + " : Affiche ce menu d'aide.");
            return true;
        }

        // Commande /inverse <joueur1> <joueur2>
        if (cmd.equals("inverse")) {
            if (args.length != 2) {
                sender.sendMessage(ChatColor.RED + "Utilisation : /inverse <nom_de_joueur1> <nom_de_joueur2>");
                return true;
            }

            Player p1 = Bukkit.getPlayer(args[0]);
            Player p2 = Bukkit.getPlayer(args[1]);

            if (p1 == null || !p1.isOnline() || p2 == null || !p2.isOnline()) {
                sender.sendMessage(ChatColor.RED + "Erreur : Les deux joueurs doivent être connectés sur le serveur !");
                return true;
            }

            if (p1.equals(p2)) {
                sender.sendMessage(ChatColor.RED + "Erreur : Tu dois choisir deux joueurs différents !");
                return true;
            }

            startGame(p1, p2);
            Bukkit.broadcastMessage(ChatColor.GREEN + "La partie d'inversion commence entre " + ChatColor.YELLOW + p1.getName() + ChatColor.GREEN + " et " + ChatColor.YELLOW + p2.getName() + ChatColor.GREEN + " !");
            return true;
        }

        // Commande /inversestop
        if (cmd.equals("inversestop")) {
            if (!isRunning) {
                sender.sendMessage(ChatColor.RED + "Aucune partie n'est en cours.");
                return true;
            }
            stopGame();
            Bukkit.broadcastMessage(ChatColor.RED + "La partie d'inversion a été arrêtée !");
            return true;
        }

        // Commande /adminpause
        if (cmd.equals("adminpause")) {
            if (!isRunning) {
                sender.sendMessage(ChatColor.RED + "Aucune partie n'est en cours. Lance d'abord /inverse !");
                return true;
            }
            secondsElapsed = 299; // 4 minutes et 59 secondes
            sender.sendMessage(ChatColor.LIGHT_PURPLE + "[Admin] Chrono réglé sur 04:59 ! Inversion dans 1 seconde...");
            updateActionBar();
            return true;
        }

        return false;
    }

    private void startGame(Player p1, Player p2) {
        stopGame(); // Sécurité si une partie tournait déjà
        this.player1 = p1;
        this.player2 = p2;
        this.secondsElapsed = 0;
        this.isRunning = true;

        gameTask = new BukkitRunnable() {
            @Override
            public void run() {
                // Vérifie si un joueur s'est déconnecté
                if (!player1.isOnline() || !player2.isOnline()) {
                    Bukkit.broadcastMessage(ChatColor.RED + "Un des joueurs s'est déconnecté. Arrêt de la partie.");
                    stopGame();
                    return;
                }

                secondsElapsed++;

                // Quand on atteint 5 minutes (300 secondes)
                if (secondsElapsed >= MAX_SECONDS) {
                    swapPlayers();
                    secondsElapsed = 0; // Remet à 0 pour répéter à l'infini
                }

                updateActionBar();
            }
        }.runTaskTimer(this, 20L, 20L); // Exécuté toutes les 20 ticks (1 seconde)
    }

    private void stopGame() {
        if (gameTask != null) {
            gameTask.cancel();
            gameTask = null;
        }
        isRunning = false;
        secondsElapsed = 0;
    }

    private void swapPlayers() {
        Location loc1 = player1.getLocation().clone();
        Location loc2 = player2.getLocation().clone();

        // Téléportation croisée
        player1.teleport(loc2);
        player2.teleport(loc1);

        // Effets visuels et sonores
        player1.playSound(player1.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
        player2.playSound(player2.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);

        Bukkit.broadcastMessage(ChatColor.GOLD + "⚡ INVERSION ! " + ChatColor.YELLOW + player1.getName() + ChatColor.WHITE + " et " + ChatColor.YELLOW + player2.getName() + ChatColor.WHITE + " ont échangé leurs positions !");
    }

    private void updateActionBar() {
        int minutes = secondsElapsed / 60;
        int seconds = secondsElapsed % 60;
        String timeFormatted = String.format("%02d:%02d / 05:00", minutes, seconds);

        ChatColor color = (secondsElapsed >= 290) ? ChatColor.RED : ChatColor.AQUA;
        String message = ChatColor.BOLD + "⏱ Chrono Inversion : " + color + timeFormatted;

        // Affiche le petit chrono juste au-dessus de l'inventaire des deux joueurs
        player1.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(message));
        player2.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(message));
    }
}
