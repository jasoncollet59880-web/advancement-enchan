package com.example.advenchant.mixin;

import com.example.advenchant.AdvancementEnchants;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Item.onCraftedBy est appelé quand un joueur récupère un objet crafté
 * (clic normal ET shift-clic, avant que l'objet n'aille dans l'inventaire).
 *
 * Deux versions de la signature sont gérées (avec ou sans Level) ; celle qui n'existe pas
 * dans ta version du jeu est simplement ignorée (require = 0).
 */
@Mixin(Item.class)
public abstract class ItemMixin {

    @Inject(
            method = "onCraftedBy(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;)V",
            at = @At("HEAD"),
            require = 0)
    private void advench$onCraftedBy(ItemStack stack, Player player, CallbackInfo ci) {
        AdvancementEnchants.onCrafted(stack, player);
    }

    @Inject(
            method = "onCraftedBy(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;)V",
            at = @At("HEAD"),
            require = 0)
    private void advench$onCraftedByWithLevel(ItemStack stack, Level level, Player player, CallbackInfo ci) {
        AdvancementEnchants.onCrafted(stack, player);
    }
}
