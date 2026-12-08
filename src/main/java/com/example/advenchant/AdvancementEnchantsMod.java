package com.example.advenchant;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AdvancementEnchantsMod implements ModInitializer {
    public static final String MOD_ID = "advancement_enchants";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        // Toutes les secondes : on regarde si un joueur a gagné un nouveau succès.
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % EnchantSettings.CHECK_INTERVAL_TICKS != 0) {
                return;
            }
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                AdvancementEnchants.tickPlayer(server, player);
            }
        });

        checkCraftHook();
        LOGGER.info("Advancement Enchants chargé (x{} par succès, niveau max {}).",
                EnchantSettings.LEVEL_MULTIPLIER, EnchantSettings.MAX_LEVEL);
    }

    /** Vérifie que la méthode vanilla visée par le mixin existe bien dans cette version du jeu. */
    private static void checkCraftHook() {
        boolean found = hasOnCraftedBy(ItemStack.class, Player.class)
                || hasOnCraftedBy(ItemStack.class, Level.class, Player.class);
        if (!found) {
            LOGGER.error("Item.onCraftedBy est introuvable avec une signature connue : "
                    + "les objets craftés ne seront PAS enchantés. Le mixin doit être adapté à cette version.");
        }
    }

    private static boolean hasOnCraftedBy(Class<?>... params) {
        try {
            Item.class.getMethod("onCraftedBy", params);
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }
}
