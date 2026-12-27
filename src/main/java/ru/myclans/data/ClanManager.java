package ru.myclans.data;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import ru.myclans.model.Clan;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class ClanManager {

    private static final long INVITE_LIFETIME_MILLIS = 5 * 60 * 1000L;

    private final JavaPlugin plugin;
    private final File file;
    private final Map<String, Clan> clans = new LinkedHashMap<>();
    private final Map<UUID, String> invitations = new HashMap<>();

    public ClanManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "clans.yml");
    }

    public synchronized void load() {
        clans.clear();
        if (!file.exists()) {
            plugin.getDataFolder().mkdirs();
            save();
            return;
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = yaml.getConfigurationSection("clans");
        if (section == null) return;

        for (String id : section.getKeys(false)) {
            ConfigurationSection data = section.getConfigurationSection(id);
            if (data == null) continue;

            String name = data.getString("name", id);
            String color = data.getString("color", "#55FFFF");
            String ownerRaw = data.getString("owner");
            if (ownerRaw == null) continue;

            try {
                UUID owner = UUID.fromString(ownerRaw);
                Set<UUID> members = new LinkedHashSet<>();
                for (String raw : data.getStringList("members")) {
                    try {
                        members.add(UUID.fromString(raw));
                    } catch (IllegalArgumentException ignored) {
                        plugin.getLogger().warning("Пропущен некорректный UUID участника в клане " + id);
                    }
                }
                clans.put(id.toLowerCase(Locale.ROOT), new Clan(id, name, color, owner, members));
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning("Пропущен клан с некорректным UUID владельца: " + id);
            }
        }
    }

    public synchronized void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Clan clan : clans.values()) {
            String path = "clans." + clan.getId();
            yaml.set(path + ".name", clan.getName());
            yaml.set(path + ".color", clan.getColor());
            yaml.set(path + ".owner", clan.getOwner().toString());
            yaml.set(path + ".members", clan.getMembers().stream().map(UUID::toString).toList());
        }
        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException exception) {
            plugin.getLogger().severe("Не удалось сохранить clans.yml: " + exception.getMessage());
        }
    }

    public synchronized Clan getClan(UUID playerId) {
        return clans.values().stream().filter(clan -> clan.isMember(playerId)).findFirst().orElse(null);
    }

    public synchronized Clan getClanById(String id) {
        return clans.get(id.toLowerCase(Locale.ROOT));
    }

    public synchronized boolean createClan(UUID owner, String name) {
        if (getClan(owner) != null || clans.containsKey(name.toLowerCase(Locale.ROOT))) return false;
        String id = name.toLowerCase(Locale.ROOT);
        clans.put(id, new Clan(id, name, "#55FFFF", owner, Set.of(owner)));
        save();
        return true;
    }

    public synchronized boolean invite(UUID inviter, UUID target) {
        Clan clan = getClan(inviter);
        if (clan == null || !clan.getOwner().equals(inviter) || getClan(target) != null) return false;
        invitations.put(target, clan.getId() + "|" + (System.currentTimeMillis() + INVITE_LIFETIME_MILLIS));
        return true;
    }

    public synchronized Clan acceptInvite(UUID player) {
        String invite = invitations.remove(player);
        if (invite == null) return null;

        String[] parts = invite.split("\\|", 2);
        if (parts.length != 2) return null;

        long expires;
        try {
            expires = Long.parseLong(parts[1]);
        } catch (NumberFormatException exception) {
            return null;
        }
        if (System.currentTimeMillis() > expires || getClan(player) != null) return null;

        Clan clan = getClanById(parts[0]);
        if (clan == null) return null;
        clan.addMember(player);
        save();
        return clan;
    }

    public synchronized boolean leave(UUID player) {
        Clan clan = getClan(player);
        if (clan == null || clan.getOwner().equals(player)) return false;
        clan.removeMember(player);
        save();
        return true;
    }

    public synchronized boolean disband(UUID owner) {
        Clan clan = getClan(owner);
        if (clan == null || !clan.getOwner().equals(owner)) return false;
        clans.remove(clan.getId().toLowerCase(Locale.ROOT));
        invitations.entrySet().removeIf(entry -> entry.getValue().startsWith(clan.getId() + "|"));
        save();
        return true;
    }

    public synchronized boolean setColor(UUID player, String color) {
        Clan clan = getClan(player);
        if (clan == null || !clan.getOwner().equals(player)) return false;
        clan.setColor(color);
        save();
        return true;
    }

    public synchronized String getMiniMessageTag(UUID player) {
        Clan clan = getClan(player);
        if (clan == null) return "";
        return "<" + clan.getColor() + ">[" + clan.getName() + "]</" + clan.getColor() + ">";
    }
}
