package ru.seekblock.seekblocks;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import ru.seekblock.seekblocks.managers.DisguiseManager;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DisguiseListener implements Listener {
    private static final long INTERACT_DEBOUNCE_MS = 250L;

    private final DisguiseManager disguiseManager;
    private final Map<UUID, Long> lastInteract = new HashMap<>();

    public DisguiseListener(SeekBlocks plugin) {
        this.disguiseManager = plugin.getDisguiseManager();
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = false)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        if (!player.isSneaking()) return;

        Block clickedBlock = event.getClickedBlock();
        if (clickedBlock == null || clickedBlock.getType() == Material.AIR) return;

        UUID id = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long last = lastInteract.get(id);
        if (last != null && now - last < INTERACT_DEBOUNCE_MS) {
            event.setCancelled(true);
            return;
        }
        lastInteract.put(id, now);

        event.setCancelled(true);
        disguiseManager.startDisguise(player, clickedBlock);
    }

    @EventHandler
    public void onPlayerToggleSneak(PlayerToggleSneakEvent event) {
        Player player = event.getPlayer();

        if (event.isSneaking()) {
            if (disguiseManager.isDisguised(player)) {
                disguiseManager.removeDisguise(player, true);
            } else if (disguiseManager.hasActiveDisguise(player)) {
                disguiseManager.centerBlock(player);
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        lastInteract.remove(player.getUniqueId());

        if (disguiseManager.hasActiveDisguise(player)) {
            disguiseManager.forceRemoveDisguise(player);
        }
    }
}