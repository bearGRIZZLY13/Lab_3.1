package com.bearGRIZZLY_13.timedquest;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class QuestListener implements Listener {

    // Этот метод срабатывает, когда игрок двигается
    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        QuestPlayer qp = Main.getInstance().getActiveQuest(player);

        // Если игрок не в квесте — ничего не делаем
        if (qp == null) return;

        Location to = event.getTo();

        // Проверка: достиг ли игрок целевой точки?
        if (!qp.hasReachedTarget() && isNear(to, qp.getTargetLoc(), 2.0)) {
            qp.setReachedTarget();
        }

        // Проверка: если уже был у цели и вернулся на старт
        if (qp.hasReachedTarget() && isNear(to, qp.getStartLoc(), 2.0)) {
            Main.getInstance().completeQuest(player);
            qp.cancelTimer();
        }
    }

    // Этот метод срабатывает, когда игрок умирает
    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (Main.getInstance().isInQuest(player)) {
            Main.getInstance().failQuest(player, "Ты умер!");
        }
    }

    // Этот метод срабатывает, когда игрок выходит с сервера
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (Main.getInstance().isInQuest(player)) {
            Main.getInstance().failQuest(player, "Ты вышел с сервера!");
        }
    }

    // Вспомогательный метод: проверяет, находится ли игрок рядом с точкой
    private boolean isNear(Location loc1, Location loc2, double distance) {
        // Сначала проверяем, что игрок в том же мире
        if (!loc1.getWorld().equals(loc2.getWorld())) return false;
        // Потом проверяем расстояние
        return loc1.distance(loc2) <= distance;
    }
}