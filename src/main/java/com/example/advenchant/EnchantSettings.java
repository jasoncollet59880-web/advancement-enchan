package com.example.advenchant;

import java.util.List;

/** Tous les réglages du mod au même endroit : modifie ici, puis recompile. */
public final class EnchantSettings {
    private EnchantSettings() {}

    /** À chaque succès, les niveaux d'enchantement sont multipliés par ce nombre. */
    public static final int LEVEL_MULTIPLIER = 2;

    /** Niveau maximum (255 = limite technique de Minecraft). Baisse-le si le jeu devient ingérable. */
    public static final int MAX_LEVEL = 255;

    /** Enchantements jamais donnés aux objets crafté (nom sans "minecraft:"). Ajoute-en d'autres si tu veux. */
    public static final List<String> EXCLUDED_ENCHANTMENTS = List.of("silk_touch");

    /**
     * Nombre maximum d'enchantements sur un objet crafté.
     * 100 = tous les enchantements compatibles. Mets 3 ou 5 si tu veux limiter.
     */
    public static final int MAX_ENCHANTS_PER_ITEM = 100;

    /** Nombre d'enchantements sur les objets qui n'en acceptent normalement aucun (bâtons, planches...). */
    public static final int ENCHANTS_ON_UNENCHANTABLE_ITEMS = 5;

    /**
     * false = un même type d'objet reçoit toujours le même enchantement (les piles restent empilables).
     * true  = enchantement aléatoire à chaque craft (les piles ne fusionnent plus).
     */
    public static final boolean RANDOM_ENCHANT_PER_CRAFT = false;

    /** Multiplier aussi le contenu du coffre de l'Ender. */
    public static final boolean INCLUDE_ENDER_CHEST = true;

    /** Affiche en permanence le multiplicateur actuel au-dessus de la barre d'objets. */
    public static final boolean SHOW_MULTIPLIER_ACTION_BAR = true;

    /** Fréquence de vérification des succès (20 ticks = 1 seconde). */
    public static final int CHECK_INTERVAL_TICKS = 20;
}
