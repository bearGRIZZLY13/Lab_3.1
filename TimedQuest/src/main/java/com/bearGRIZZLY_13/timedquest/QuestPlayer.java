package com.bearGRIZZLY_13.timedquest;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public class QuestPlayer {

    private Player player;           // сам игрок
    private Location startLoc;       // точка старта
    private Location targetLoc;      // точка назначения (куда бежать)
    private int totalTimeSeconds;    // всего времени на квест (300 сек = 5 минут)
    private int timeLeftSeconds;     // сколько осталось секунд
    private boolean reachedTarget;   // дошёл ли до цели?
    private BukkitTask timerTask;    // задача таймера (чтобы можно было остановить)
    private long startTimeMillis;    // время начала квеста (для замера)

    // Конструктор - вызывается когда игрок начинает квест
    public QuestPlayer(Player player, Location startLoc, Location targetLoc, int totalTimeSeconds) {
        this.player = player;
        this.startLoc = startLoc;
        this.targetLoc = targetLoc;
        this.totalTimeSeconds = totalTimeSeconds;
        this.timeLeftSeconds = totalTimeSeconds;
        this.reachedTarget = false;
        this.startTimeMillis = System.currentTimeMillis();
    }

    // Запускает таймер, который каждую секунду уменьшает оставшееся время
    public void startTimer() {
        timerTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (timeLeftSeconds <= 0) {
                    // Время вышло!
                    Main.getInstance().failQuest(player, "Время вышло!");
                    this.cancel();
                } else {
                    timeLeftSeconds--;

                    // Показываем время каждые 5 секунд и когда осталось 10 секунд
                    if (timeLeftSeconds % 5 == 0 || timeLeftSeconds <= 10) {
                        int minutes = timeLeftSeconds / 60;
                        int seconds = timeLeftSeconds % 60;
                        player.sendMessage("§e⏰ Осталось времени: " + minutes + ":" +
                                (seconds < 10 ? "0" + seconds : seconds));
                    }
                }
            }
        }.runTaskTimer(Main.getInstance(), 0L, 20L); // 20 тиков = 1 секунда
    }

    // Останавливает таймер (когда квест завершён или провален)
    public void cancelTimer() {
        if (timerTask != null && !timerTask.isCancelled()) {
            timerTask.cancel();
        }
    }

    // Игрок достиг целевой точки
    public void setReachedTarget() {
        this.reachedTarget = true;
        player.sendMessage("§a✓ Ты достиг цели! Теперь возвращайся на старт!");
    }

    // Проверяет, достиг ли игрок цели
    public boolean hasReachedTarget() {
        return reachedTarget;
    }

    // Возвращает точку старта
    public Location getStartLoc() {
        return startLoc;
    }

    // Возвращает целевую точку
    public Location getTargetLoc() {
        return targetLoc;
    }

    // Сколько секунд игрок потратил на квест
    public int getTimeTakenSeconds() {
        return (int)((System.currentTimeMillis() - startTimeMillis) / 1000);
    }

    // Возвращает самого игрока
    public Player getPlayer() {
        return player;
    }
}