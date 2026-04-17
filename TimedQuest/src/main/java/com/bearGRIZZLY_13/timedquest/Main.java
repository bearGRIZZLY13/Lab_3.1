package com.bearGRIZZLY_13.timedquest;

import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Main extends JavaPlugin {

    private static Main instance;                    // ссылка на плагин (для доступа из других классов)
    private Map<UUID, QuestPlayer> activeQuests;    // список игроков в квесте
    private Location startLocation;                  // точка старта (из конфига)
    private Location endLocation;                    // точка назначения (из конфига)
    private int questTimeSeconds;                    // время на квест (из конфига)

    @Override
    public void onEnable() {
        instance = this;
        activeQuests = new HashMap<>();

        // Сохраняем конфиг по умолчанию, если его нет
        saveDefaultConfig();

        // Загружаем настройки из config.yml
        loadConfig();

        // Регистрируем команду /quest
        registerCommands();

        // Регистрируем слушатель событий
        getServer().getPluginManager().registerEvents(new QuestListener(), this);

        getLogger().info("=========================================");
        getLogger().info("TimedQuest Plugin ВКЛЮЧЁН!");
        getLogger().info("Время на квест: " + questTimeSeconds + " секунд");
        getLogger().info("=========================================");
    }

    @Override
    public void onDisable() {
        // Отменяем все активные квесты при выключении
        for (QuestPlayer qp : activeQuests.values()) {
            qp.cancelTimer();
        }
        activeQuests.clear();

        getLogger().info("TimedQuest Plugin ВЫКЛЮЧЁН!");
    }

    private void loadConfig() {
        FileConfiguration config = getConfig();
        questTimeSeconds = config.getInt("quest-time-seconds", 300);

        // Загружаем точки из конфига (если они там есть)
        if (config.contains("start-location")) {
            String world = config.getString("start-location.world");
            double x = config.getDouble("start-location.x");
            double y = config.getDouble("start-location.y");
            double z = config.getDouble("start-location.z");
            startLocation = new Location(getServer().getWorld(world), x, y, z);
        }

        if (config.contains("end-location")) {
            String world = config.getString("end-location.world");
            double x = config.getDouble("end-location.x");
            double y = config.getDouble("end-location.y");
            double z = config.getDouble("end-location.z");
            endLocation = new Location(getServer().getWorld(world), x, y, z);
        }
    }

    private void registerCommands() {
        getCommand("quest").setExecutor((sender, command, label, args) -> {
            if (!(sender instanceof Player)) {
                sender.sendMessage("Эта команда только для игроков!");
                return true;
            }

            Player player = (Player) sender;

            if (args.length == 0) {
                player.sendMessage("§6===== КОМАНДЫ КВЕСТА =====");
                player.sendMessage("§e/quest start §7- начать квест");
                player.sendMessage("§e/quest cancel §7- отменить квест");
                player.sendMessage("§e/quest setstart §7- установить точку старта (админ)");
                player.sendMessage("§e/quest setend §7- установить точку финиша (админ)");
                return true;
            }

            switch (args[0].toLowerCase()) {
                case "start":
                    startQuest(player);
                    break;
                case "cancel":
                    cancelQuest(player);
                    break;
                case "setstart":
                    setStartLocation(player);
                    break;
                case "setend":
                    setEndLocation(player);
                    break;
                default:
                    player.sendMessage("§cНеизвестная команда! Используй /quest");
            }
            return true;
        });
    }

    // Начинаем квест
    public void startQuest(Player player) {
        UUID uuid = player.getUniqueId();

        // Проверка: не в квесте ли уже
        if (activeQuests.containsKey(uuid)) {
            player.sendMessage("§cТы уже в квесте! Используй /quest cancel чтобы отменить");
            return;
        }

        // Проверка: установлены ли точки?
        if (startLocation == null || endLocation == null) {
            player.sendMessage("§cТочки квеста не установлены! Сообщи администратору.");
            return;
        }

        // Создаём участника квеста
        QuestPlayer qp = new QuestPlayer(player, startLocation, endLocation, questTimeSeconds);
        activeQuests.put(uuid, qp);

        // Телепортируем на старт
        player.teleport(startLocation);

        // Запускаем таймер
        qp.startTimer();

        // Отправляем красивое сообщение
        player.sendMessage("§a====================================");
        player.sendMessage("§a            КВЕСТ НАЧАЛСЯ!");
        player.sendMessage("§a====================================");
        player.sendMessage("§eДобеги до указанной точки и вернись обратно!");
        player.sendMessage("§eУ тебя есть " + (questTimeSeconds / 60) + " минут!");
        player.sendMessage("§cЕсли умрёшь или выйдешь — квест провален!");
        player.sendMessage("§a====================================");
    }

    // Завершаем квест успешно
    public void completeQuest(Player player) {
        UUID uuid = player.getUniqueId();
        QuestPlayer qp = activeQuests.get(uuid);

        if (qp == null) return;

        // Загружаем награду из конфига
        int rewardMoney = getConfig().getInt("reward.money", 100);
        String rewardItem = getConfig().getString("reward.item", "DIAMOND");
        int rewardAmount = getConfig().getInt("reward.amount", 1);

        player.sendMessage("§a====================================");
        player.sendMessage("§a         КВЕСТ ВЫПОЛНЕН!");
        player.sendMessage("§a====================================");
        player.sendMessage("§aТы справился за " + qp.getTimeTakenSeconds() + " секунд!");
        player.sendMessage("§6Награда: " + rewardAmount + " алмазов и " + rewardMoney + " монет");
        player.sendMessage("§a====================================");

        // Выдаём предмет (алмаз)
        org.bukkit.Material material = org.bukkit.Material.getMaterial(rewardItem);
        if (material != null) {
            player.getInventory().addItem(new org.bukkit.inventory.ItemStack(material, rewardAmount));
        }

        // Удаляем из списка активных квестов
        qp.cancelTimer();
        activeQuests.remove(uuid);
    }

    // Проваливаем квест
    public void failQuest(Player player, String reason) {
        UUID uuid = player.getUniqueId();
        QuestPlayer qp = activeQuests.get(uuid);

        if (qp == null) return;

        qp.cancelTimer();
        activeQuests.remove(uuid);

        player.sendMessage("§c====================================");
        player.sendMessage("§c           КВЕСТ ПРОВАЛЕН!");
        player.sendMessage("§c====================================");
        player.sendMessage("§cПричина: " + reason);
        player.sendMessage("§c====================================");
    }

    // Отмена квеста по желанию игрока
    public void cancelQuest(Player player) {
        UUID uuid = player.getUniqueId();
        if (activeQuests.containsKey(uuid)) {
            activeQuests.get(uuid).cancelTimer();
            activeQuests.remove(uuid);
            player.sendMessage("§eКвест отменён.");
        } else {
            player.sendMessage("§cТы не в квесте.");
        }
    }

    // Установка точки старта (только для администратора)
    private void setStartLocation(Player player) {
        if (!player.hasPermission("timedquest.admin")) {
            player.sendMessage("§cНет прав!");
            return;
        }
        startLocation = player.getLocation();
        getConfig().set("start-location.world", startLocation.getWorld().getName());
        getConfig().set("start-location.x", startLocation.getX());
        getConfig().set("start-location.y", startLocation.getY());
        getConfig().set("start-location.z", startLocation.getZ());
        saveConfig();
        player.sendMessage("§aТочка старта установлена!");
    }

    // Установка точки финиша (только для администратора)
    private void setEndLocation(Player player) {
        if (!player.hasPermission("timedquest.admin")) {
            player.sendMessage("§cНет прав!");
            return;
        }
        endLocation = player.getLocation();
        getConfig().set("end-location.world", endLocation.getWorld().getName());
        getConfig().set("end-location.x", endLocation.getX());
        getConfig().set("end-location.y", endLocation.getY());
        getConfig().set("end-location.z", endLocation.getZ());
        saveConfig();
        player.sendMessage("§aТочка финиша установлена!");
    }

    // Проверяет, находится ли игрок в квесте
    public boolean isInQuest(Player player) {
        return activeQuests.containsKey(player.getUniqueId());
    }

    // Возвращает объект QuestPlayer по игроку
    public QuestPlayer getActiveQuest(Player player) {
        return activeQuests.get(player.getUniqueId());
    }

    // Статический метод для доступа к плагину из других классов
    public static Main getInstance() {
        return instance;
    }
}