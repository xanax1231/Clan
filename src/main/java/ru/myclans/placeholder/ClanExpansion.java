package ru.myclans.placeholder;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.myclans.data.ClanManager;
import ru.myclans.MyClansPlugin;

public final class ClanExpansion extends PlaceholderExpansion {

    private final MyClansPlugin plugin;
    private final ClanManager clans;

    public ClanExpansion(MyClansPlugin plugin, ClanManager clans) {
        this.plugin = plugin;
        this.clans = clans;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "myclans";
    }

    @Override
    public @NotNull String getAuthor() {
        return "MyClans";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null || !"tag".equalsIgnoreCase(params)) {
            return null;
        }
        return clans.getMiniMessageTag(player.getUniqueId());
    }
}
