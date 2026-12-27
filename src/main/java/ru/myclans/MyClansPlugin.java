package ru.myclans;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import ru.myclans.command.ClanCommand;
import ru.myclans.data.ClanManager;
import ru.myclans.placeholder.ClanExpansion;

import java.util.Objects;

public final class MyClansPlugin extends JavaPlugin {

    private ClanManager clanManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.clanManager = new ClanManager(this);
        this.clanManager.load();

        ClanCommand clanCommand = new ClanCommand(this, clanManager);
        Objects.requireNonNull(getCommand("clan"), "Команда clan отсутствует в plugin.yml")
                .setExecutor(clanCommand);
        Objects.requireNonNull(getCommand("clan")).setTabCompleter(clanCommand);

        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new ClanExpansion(this, clanManager).register();
            getLogger().info("PlaceholderAPI подключён: %myclans_tag%");
        } else {
            getLogger().warning("PlaceholderAPI не найден. Плейсхолдер %myclans_tag% будет недоступен.");
        }

        getLogger().info("MyClans включён для Paper 1.21.11 / Java 21.");
    }

    @Override
    public void onDisable() {
        if (clanManager != null) {
            clanManager.save();
        }
    }

    public ClanManager getClanManager() {
        return clanManager;
    }
}
