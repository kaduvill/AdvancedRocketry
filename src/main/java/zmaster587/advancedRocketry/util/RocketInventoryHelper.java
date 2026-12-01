package zmaster587.advancedRocketry.util;

import com.google.common.collect.MapMaker;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import zmaster587.advancedRocketry.entity.EntityRocket;

import java.util.concurrent.ConcurrentMap;

public class RocketInventoryHelper {

    // Keep one association per player instance without retaining either entity.
    private static final ConcurrentMap<EntityPlayer, EntityRocket> inventoryBypasses = new MapMaker().weakKeys().weakValues().makeMap();
    private static final ConcurrentMap<EntityPlayer, Long> inventoryTimingMap = new MapMaker().weakKeys().makeMap();
    private static final ConcurrentMap<EntityPlayer, BlockPos> inventoryDismapping = new MapMaker().weakKeys().makeMap();

    // TODO: Scope the bypass to the active rocket-backed container, including nested inventories.
    public static boolean allowAccess(Object tile) {
        return !canPlayerBypassInvChecks((EntityPlayer) tile);
    }

    public static boolean canPlayerBypassInvChecks(EntityPlayer player) {
        EntityRocket rocket = inventoryBypasses.get(player);
        if (rocket == null) return false;

        // A dismantled rocket must let vanilla validate and close its containers.
        if (rocket.isDead) {
            removePlayerFromInventoryBypass(player, rocket);
            return false;
        }

        //If a small amount of time is passed since interfacing with the rocket and the player has moved then assume the player is no longer accessing the rocket
        //and possibly trying to abuse AR to circumvent inv checks
        Long lastTime = inventoryTimingMap.get(player);
        if (lastTime != null && lastTime + 10 < player.world.getTotalWorldTime()) {
            BlockPos lastPosition = inventoryDismapping.get(player);
            BlockPos position = player.getPosition();
            if (lastPosition != null && lastPosition.getDistance(position.getX(), position.getY(), position.getZ()) > 3) {
                removePlayerFromInventoryBypass(player, rocket);
                return false;
            }
        }
        return true;
    }

    public static void removePlayerFromInventoryBypass(EntityPlayer player, EntityRocket rocket) {
        if (inventoryBypasses.remove(player, rocket) && rocket.isDead) {
            inventoryTimingMap.remove(player);
            inventoryDismapping.remove(player);
        }
    }

    public static void addPlayerToInventoryBypass(EntityPlayer player, EntityRocket rocket) {
        if (inventoryBypasses.get(player) != rocket)
            inventoryBypasses.put(player, rocket);
    }

    public static void updateTime(EntityPlayer entity, long worldTime) {
        inventoryTimingMap.put(entity, worldTime);
        inventoryDismapping.put(entity, entity.getPosition());
    }
}
