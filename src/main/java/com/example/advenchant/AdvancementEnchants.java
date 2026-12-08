package com.example.advenchant;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** Toute la logique du mod. */
public final class AdvancementEnchants {
    private AdvancementEnchants() {}

    /** Dernier nombre de succès connu pour chaque joueur (en mémoire, recalculé à la connexion). */
    private static final Map<UUID, Integer> KNOWN_COUNT = new HashMap<>();

    // ------------------------------------------------------------------
    // 1) Succès : on multiplie les enchantements de tous les objets du joueur
    // ------------------------------------------------------------------

    /** Appelé toutes les secondes pour chaque joueur. */
    static void tickPlayer(MinecraftServer server, ServerPlayer player) {
        int now = countAdvancements(server, player);
        Integer before = KNOWN_COUNT.put(player.getUUID(), now);

        // Affichage permanent du multiplicateur actuel (au-dessus de la barre d'objets).
        if (EnchantSettings.SHOW_MULTIPLIER_ACTION_BAR) {
            player.sendOverlayMessage(Component.literal(
                    "Multiplicateur : " + describeMultiplier(now) + "  (" + now + " succès)"));
        }

        // Première fois qu'on voit ce joueur : on mémorise sa base, sans rien multiplier.
        if (before == null || now <= before) {
            return;
        }

        long factor = multiplierFor(now - before);
        int touched = multiplyAll(player, factor);
        player.sendSystemMessage(Component.literal(
                "Succès accompli ! Multiplicateur total : " + describeMultiplier(now)
                        + " (" + touched + " objet(s) enchanté(s) multiplié(s))."));
    }

    /** Texte du multiplicateur total pour un nombre de succès donné, ex. "x8" ou "x255 (max)". */
    static String describeMultiplier(int advancements) {
        long total = multiplierFor(advancements);
        if (total >= EnchantSettings.MAX_LEVEL) {
            return "x" + EnchantSettings.MAX_LEVEL + " (max)";
        }
        return "x" + total;
    }

    /** Nombre de succès "visibles" (ceux qui ont une icône, donc pas les recettes) déjà accomplis. */
    static int countAdvancements(MinecraftServer server, ServerPlayer player) {
        PlayerAdvancements tracker = player.getAdvancements();
        int count = 0;
        for (AdvancementHolder holder : server.getAdvancements().getAllAdvancements()) {
            if (holder.value().display().isPresent() && tracker.getOrStartProgress(holder).isDone()) {
                count++;
            }
        }
        return count;
    }

    /** LEVEL_MULTIPLIER ^ steps, mais on arrête de grandir dès qu'on dépasse MAX_LEVEL (évite les débordements). */
    static long multiplierFor(int steps) {
        long result = 1;
        for (int i = 0; i < steps && result < EnchantSettings.MAX_LEVEL; i++) {
            result *= EnchantSettings.LEVEL_MULTIPLIER;
        }
        return result;
    }

    private static int multiplyAll(ServerPlayer player, long factor) {
        // Le "Inventory" couvre aussi l'armure et la main secondaire.
        int touched = multiplyContainer(player.getInventory(), factor);
        if (EnchantSettings.INCLUDE_ENDER_CHEST) {
            touched += multiplyContainer(player.getEnderChestInventory(), factor);
        }
        return touched;
    }

    private static int multiplyContainer(Container container, long factor) {
        int touched = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty() && multiplyStack(stack, factor)) {
                touched++;
            }
        }
        return touched;
    }

    /** Multiplie chaque enchantement de la pile (livres enchantés compris). */
    private static boolean multiplyStack(ItemStack stack, long factor) {
        boolean[] changed = {false};
        EnchantmentHelper.updateEnchantments(stack, enchants -> {
            for (Holder<Enchantment> enchantment : new ArrayList<>(enchants.keySet())) {
                int level = enchants.getLevel(enchantment);
                int newLevel = (int) Math.min(EnchantSettings.MAX_LEVEL, level * factor);
                if (newLevel != level) {
                    enchants.set(enchantment, newLevel);
                    changed[0] = true;
                }
            }
        });
        return changed[0];
    }

    // ------------------------------------------------------------------
    // 2) Craft : un enchantement se met sur l'objet crafté
    // ------------------------------------------------------------------

    /** Appelé par le mixin au moment où un joueur récupère un objet crafté. */
    public static void onCrafted(ItemStack stack, Player player) {
        if (!(player instanceof ServerPlayer serverPlayer) || stack.isEmpty()) {
            return;
        }
        // Seulement l'établi et la grille 2x2 (pas les fours, meules à pierre, etc.).
        if (!(player.containerMenu instanceof CraftingMenu || player.containerMenu instanceof InventoryMenu)) {
            return;
        }
        MinecraftServer server = serverPlayer.level().getServer();
        if (server == null) {
            return;
        }

        int advancements = KNOWN_COUNT.computeIfAbsent(serverPlayer.getUUID(),
                id -> countAdvancements(server, serverPlayer));
        int level = (int) Math.min(EnchantSettings.MAX_LEVEL, multiplierFor(advancements));

        List<Holder.Reference<Enchantment>> chosen = pickEnchantments(serverPlayer, stack);
        if (chosen.isEmpty()) {
            return;
        }

        EnchantmentHelper.updateEnchantments(stack, enchants -> {
            // Si l'objet a déjà des enchantements, on n'y touche pas (évite de l'appliquer deux fois).
            if (enchants.keySet().isEmpty()) {
                for (Holder.Reference<Enchantment> enchantment : chosen) {
                    enchants.set(enchantment, level);
                }
            }
        });
    }

    /** true si l'enchantement est dans la liste d'exclusion (ex. silk_touch). */
    private static boolean isExcluded(Holder.Reference<Enchantment> enchantment) {
        String key = enchantment.unwrapKey().map(Object::toString).orElse("");
        for (String name : EnchantSettings.EXCLUDED_ENCHANTMENTS) {
            if (key.contains(name)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Choisit les enchantements : tous ceux compatibles avec l'objet (jusqu'à MAX_ENCHANTS_PER_ITEM) ;
     * s'il n'y en a aucun (bâtons, planches...), quelques-uns parmi tous (l'objet brillera quand même).
     * Les malédictions sont exclues.
     */
    private static List<Holder.Reference<Enchantment>> pickEnchantments(ServerPlayer player, ItemStack stack) {
        var lookup = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);

        List<Holder.Reference<Enchantment>> all = lookup.listElements()
                .filter(e -> !e.is(EnchantmentTags.CURSE))
                .filter(e -> !isExcluded(e))
                .sorted(Comparator.comparing((Holder.Reference<Enchantment> e) ->
                        e.unwrapKey().map(Object::toString).orElse("")))
                .toList();

        List<Holder.Reference<Enchantment>> compatible = all.stream()
                .filter(e -> e.value().isSupportedItem(stack))
                .toList();

        boolean unenchantable = compatible.isEmpty();
        List<Holder.Reference<Enchantment>> pool = unenchantable ? all : compatible;
        if (pool.isEmpty()) {
            return List.of();
        }

        int count = Math.min(pool.size(), unenchantable
                ? EnchantSettings.ENCHANTS_ON_UNENCHANTABLE_ITEMS
                : EnchantSettings.MAX_ENCHANTS_PER_ITEM);

        List<Holder.Reference<Enchantment>> mixed = new ArrayList<>(pool);
        if (EnchantSettings.RANDOM_ENCHANT_PER_CRAFT) {
            Collections.shuffle(mixed);
        } else {
            // Même objet = même sélection, pour que les piles restent empilables.
            String itemName = String.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem()));
            Collections.rotate(mixed, -Math.floorMod(itemName.hashCode(), mixed.size()));
        }
        return new ArrayList<>(mixed.subList(0, count));
    }
}
