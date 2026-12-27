package ru.myclans.command;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import ru.myclans.data.ClanManager;
import ru.myclans.model.Clan;

import java.util.*;
import java.util.stream.Collectors;

public final class ClanCommand implements CommandExecutor, TabCompleter {

    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private static final Map<String, String> COLORS = Map.ofEntries(
            Map.entry("black", "#000000"), Map.entry("dark_blue", "#0000AA"),
            Map.entry("dark_green", "#00AA00"), Map.entry("dark_aqua", "#00AAAA"),
            Map.entry("dark_red", "#AA0000"), Map.entry("dark_purple", "#AA00AA"),
            Map.entry("gold", "#FFAA00"), Map.entry("gray", "#AAAAAA"),
            Map.entry("dark_gray", "#555555"), Map.entry("blue", "#5555FF"),
            Map.entry("green", "#55FF55"), Map.entry("aqua", "#55FFFF"),
            Map.entry("red", "#FF5555"), Map.entry("light_purple", "#FF55FF"),
            Map.entry("yellow", "#FFFF55"), Map.entry("white", "#FFFFFF")
    );

    private final JavaPlugin plugin;
    private final ClanManager clans;

    public ClanCommand(JavaPlugin plugin, ClanManager clans) {
        this.plugin = plugin;
        this.clans = clans;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Эту команду может использовать только игрок.");
            return true;
        }

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "create" -> create(player, args);
            case "invite" -> invite(player, args);
            case "accept" -> accept(player);
            case "leave" -> leave(player);
            case "disband" -> disband(player);
            case "color" -> color(player, args);
            default -> sendHelp(player);
        }
        return true;
    }

    private void create(Player player, String[] args) {
        if (args.length != 2) {
            message(player, "<red>Использование: /clan create <название>");
            return;
        }
        String name = args[1];
        if (!name.matches("[A-Za-zА-Яа-яЁё0-9_]{3,16}")) {
            message(player, "<red>Название: 3–16 символов, только буквы, цифры и _.");
            return;
        }
        if (clans.getClan(player.getUniqueId()) != null) {
            message(player, "<red>Ты уже состоишь в клане.");
            return;
        }
        if (!clans.createClan(player.getUniqueId(), name)) {
            message(player, "<red>Клан с таким названием уже существует.");
            return;
        }
        message(player, "<green>Клан <white>" + name + "</white> успешно создан!");
    }

    private void invite(Player player, String[] args) {
        if (args.length != 2) {
            message(player, "<red>Использование: /clan invite <игрок>");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            message(player, "<red>Игрок должен быть онлайн.");
            return;
        }
        if (target.equals(player)) {
            message(player, "<red>Нельзя пригласить самого себя.");
            return;
        }
        if (!clans.invite(player.getUniqueId(), target.getUniqueId())) {
            message(player, "<red>Приглашать может только владелец клана. Игрок уже может состоять в клане.");
            return;
        }
        Clan clan = clans.getClan(player.getUniqueId());
        message(player, "<green>Приглашение отправлено игроку " + target.getName() + ".");
        target.sendMessage(MINI.deserialize("<green>Тебя пригласили в клан <white>" + clan.getName()
                + "</white>. Напиши <yellow>/clan accept</yellow> в течение 5 минут."));
    }

    private void accept(Player player) {
        Clan clan = clans.acceptInvite(player.getUniqueId());
        if (clan == null) {
            message(player, "<red>Нет действующего приглашения или ты уже в клане.");
            return;
        }
        message(player, "<green>Ты вступил в клан <white>" + clan.getName() + "</white>!");
    }

    private void leave(Player player) {
        Clan clan = clans.getClan(player.getUniqueId());
        if (clan == null) {
            message(player, "<red>Ты не состоишь в клане.");
            return;
        }
        if (clan.getOwner().equals(player.getUniqueId())) {
            message(player, "<red>Владелец не может выйти. Используй /clan disband для роспуска клана.");
            return;
        }
        clans.leave(player.getUniqueId());
        message(player, "<yellow>Ты покинул клан.");
    }

    private void disband(Player player) {
        if (!clans.disband(player.getUniqueId())) {
            message(player, "<red>Распустить клан может только его владелец.");
            return;
        }
        message(player, "<yellow>Клан распущен.");
    }

    private void color(Player player, String[] args) {
        if (args.length != 2) {
            message(player, "<red>Использование: /clan color <#HEX или название_цвета>");
            return;
        }
        Clan clan = clans.getClan(player.getUniqueId());
        if (clan == null) {
            message(player, "<red>Сначала вступи в клан.");
            return;
        }
        String input = args[1].toLowerCase(Locale.ROOT);
        String hex = COLORS.get(input);
        if (hex == null && input.matches("#[0-9a-f]{6}")) {
            hex = input;
        }
        if (hex == null) {
            message(player, "<red>Неизвестный цвет. Пример: #BB55FF или red, aqua, gold.");
            return;
        }
        if (!clans.setColor(player.getUniqueId(), hex)) {
            message(player, "<red>Изменять цвет может только владелец клана.");
            return;
        }
        message(player, "<green>Цвет тега изменён: <" + hex + ">[" + clan.getName() + "]</" + hex + ">");
    }

    private void sendHelp(Player player) {
        message(player, """
                <gradient:#8B5CF6:#EC4899><bold>MyClans</bold></gradient>
                <yellow>/clan create <название></yellow> <gray>— создать клан
                <yellow>/clan invite <игрок></yellow> <gray>— пригласить игрока
                <yellow>/clan accept</yellow> <gray>— принять приглашение
                <yellow>/clan leave</yellow> <gray>— выйти из клана
                <yellow>/clan disband</yellow> <gray>— распустить клан
                <yellow>/clan color <цвет></yellow> <gray>— изменить цвет тега
                <dark_gray>Цвета: #BB55FF, red, aqua, gold и другие.</dark_gray>
                """);
    }

    private void message(Player player, String miniMessage) {
        player.sendMessage(MINI.deserialize(miniMessage));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("create", "invite", "accept", "leave", "disband", "color").stream()
                    .filter(value -> value.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .collect(Collectors.toList());
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("invite")) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix))
                    .collect(Collectors.toList());
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("color")) {
            List<String> suggestions = new ArrayList<>(COLORS.keySet());
            suggestions.add("#BB55FF");
            return suggestions.stream().filter(value -> value.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        }
        return Collections.emptyList();
    }
}
