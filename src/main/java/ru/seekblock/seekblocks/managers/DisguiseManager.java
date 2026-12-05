package ru.seekblock.seekblocks.managers;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import ru.seekblock.seekblocks.SeekBlocks;
import ru.seekblock.seekblocks.utils.LanguageUtil;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class DisguiseManager {
    private final SeekBlocks plugin;
    private final Map<UUID, Material> playerBlocks;
    private final Map<UUID, FallingBlock> playerFallingBlocks;
    private final Map<UUID, Location> lastPlayerLocation;
    private final Map<UUID, Location> originalBlockLocations;
    private final Map<UUID, Boolean> isDisguised;
    private final Random random;

    public DisguiseManager(SeekBlocks plugin) {
        this.plugin = plugin;
        this.playerBlocks = new HashMap<>();
        this.playerFallingBlocks = new HashMap<>();
        this.lastPlayerLocation = new HashMap<>();
        this.originalBlockLocations = new HashMap<>();
        this.isDisguised = new HashMap<>();
        this.random = new Random();
    }

    public boolean canDisguiseAs(Material material) {
        return plugin.getConfigManager().isAllowedBlock(material);
    }

    public int getMaxDisguises() {
        return plugin.getConfigManager().getMaxDisguises();
    }

    public boolean isDisguised(Player player) {
        return Boolean.TRUE.equals(isDisguised.get(player.getUniqueId()));
    }

    public boolean hasActiveDisguise(Player player) {
        return playerBlocks.containsKey(player.getUniqueId());
    }

    public void startDisguise(Player player, Block clickedBlock) {
        UUID playerId = player.getUniqueId();
        Material blockType = clickedBlock.getType();

        if (!canDisguiseAs(blockType)) {
            LanguageUtil.send(plugin, player, "cannot-disguise");
            return;
        }

        if (hasActiveDisguise(player)) {
            removeDisguise(player, false);
        }

        Location blockLocation = clickedBlock.getLocation();
        originalBlockLocations.put(playerId, blockLocation);
        playerBlocks.put(playerId, blockType);
        isDisguised.put(playerId, true);
        clickedBlock.setType(Material.AIR);
        player.playSound(blockLocation, Sound.BLOCK_STONE_BREAK, 1.0F, 1.0F);

        LanguageUtil.send(plugin, player, "disguise-success");
        disguiseAsBlock(player, blockType, blockLocation);
    }

    private void disguiseAsBlock(Player player, Material blockType, Location blockLocation) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, Integer.MAX_VALUE, 0, false, false));
        player.playSound(player.getLocation(), Sound.BLOCK_STONE_PLACE, 1.0F, 1.0F);

        float yaw = player.getLocation().getYaw();
        float pitch = player.getLocation().getPitch();

        Location targetLocation = blockLocation.clone().add(0.5, 0.0, 0.5);
        targetLocation.setYaw(yaw);
        targetLocation.setPitch(pitch);

        player.teleport(targetLocation);
        spawnExplosionParticles(player.getLocation(), 2.0);

        new BukkitRunnable() {
            @Override
            public void run() {
                if (player.isOnline()
                        && playerBlocks.containsKey(player.getUniqueId())
                        && playerBlocks.get(player.getUniqueId()) == blockType) {
                    moveBlockToFeet(player, blockType);
                    lastPlayerLocation.put(player.getUniqueId(), player.getLocation());
                } else {
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void moveBlockToFeet(Player player, Material blockType) {
        UUID playerId = player.getUniqueId();

        FallingBlock old = playerFallingBlocks.remove(playerId);
        if (old != null) {
            old.remove();
        }

        Location playerLocation = player.getLocation();
        BlockData blockData = blockType.createBlockData();

        if (blockType == Material.SEA_PICKLE && blockData instanceof Waterlogged) {
            ((Waterlogged) blockData).setWaterlogged(false);
        }

        FallingBlock fallingBlock = player.getWorld().spawnFallingBlock(playerLocation, blockData);
        fallingBlock.setDropItem(false);
        fallingBlock.setGravity(false);
        fallingBlock.setInvulnerable(true);
        fallingBlock.setPersistent(false);
        fallingBlock.setVelocity(new Vector(0, 0, 0));
        playerFallingBlocks.put(playerId, fallingBlock);
        fallingBlock.teleport(playerLocation);
    }

    public void centerBlock(Player player) {
        Location playerLocation = player.getLocation();

        float yaw = playerLocation.getYaw();
        float pitch = playerLocation.getPitch();

        Location centeredLocation = new Location(
                playerLocation.getWorld(),
                Math.floor(playerLocation.getX()) + 0.5,
                Math.floor(playerLocation.getY()),
                Math.floor(playerLocation.getZ()) + 0.5
        );
        centeredLocation.setYaw(yaw);
        centeredLocation.setPitch(pitch);

        player.teleport(centeredLocation);
        player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0F, 1.0F);
    }

    public void removeDisguise(Player player, boolean placeBlock) {
        UUID playerId = player.getUniqueId();

        player.removePotionEffect(PotionEffectType.INVISIBILITY);
        player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0F, 1.0F);

        LanguageUtil.send(plugin, player, "disguise-removed");

        Material disguiseMaterial = playerBlocks.get(playerId);

        FallingBlock fb = playerFallingBlocks.remove(playerId);
        if (fb != null) {
            fb.remove();
        }

        if (placeBlock && disguiseMaterial != null) {
            Location spawnLocation = lastPlayerLocation.get(playerId);
            if (spawnLocation == null) {
                spawnLocation = originalBlockLocations.get(playerId);
            }
            if (spawnLocation != null) {
                setDisguiseBlock(spawnLocation.getBlock(), disguiseMaterial);
            }
        }
        clearState(playerId);
    }

    public void forceRemoveDisguise(Player player) {
        removeDisguise(player, false);
    }

    private void setDisguiseBlock(Block block, Material material) {
        if (material == Material.SEA_PICKLE) {
            BlockData data = Material.SEA_PICKLE.createBlockData();
            if (data instanceof Waterlogged) {
                ((Waterlogged) data).setWaterlogged(false);
            }
            block.setBlockData(data);
        } else {
            block.setType(material);
        }
    }

    private void clearState(UUID playerId) {
        playerBlocks.remove(playerId);
        isDisguised.remove(playerId);
        lastPlayerLocation.remove(playerId);
        originalBlockLocations.remove(playerId);
    }

    public void removeAllDisguises() {
        for (FallingBlock fallingBlock : playerFallingBlocks.values()) {
            if (fallingBlock != null) {
                fallingBlock.remove();
            }
        }
        playerFallingBlocks.clear();
        playerBlocks.clear();
        lastPlayerLocation.clear();
        originalBlockLocations.clear();
        isDisguised.clear();
    }

    private void spawnExplosionParticles(Location location, double radius) {
        for (int i = 0; i < 50; i++) {
            double x = random.nextDouble() * 2 * radius - radius;
            double y = random.nextDouble() * 2 * radius - radius;
            double z = random.nextDouble() * 2 * radius - radius;
            Location particleLocation = location.clone().add(x, y, z);
            location.getWorld().spawnParticle(Particle.POOF, particleLocation, 1, 0.0, 0.0, 0.0, 0.01);
        }
    }
}