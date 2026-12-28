package fi.dy.masa.litematica.legacy;

/** Modern identifiers for numeric pre-flattening schematic blocks and their metadata variants. */
public final class LegacyBlockNames {
    private static final String[] COLORS = {
        "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
        "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"
    };
    private static final String[] WOODS = { "oak", "spruce", "birch", "jungle" };
    private static final String[] SLABS = { "stone", "sandstone", "oak", "cobblestone", "brick", "stone_brick", "nether_brick", "quartz" };

    private LegacyBlockNames() {}
    public static String name(int id, int meta) {
        int variant = meta & 7;
        switch (id) {
        case 1: return "minecraft:" + one(new String[] { "stone", "granite", "polished_granite", "diorite", "polished_diorite", "andesite", "polished_andesite" }, variant);
        case 3: return "minecraft:" + one(new String[] { "dirt", "coarse_dirt", "podzol" }, variant);
        case 5: return "minecraft:" + wood(variant) + "_planks";
        case 6: return "minecraft:" + wood(variant) + "_sapling";
        case 12: return variant == 1 ? "minecraft:red_sand" : "minecraft:sand";
        case 17: return "minecraft:" + wood(variant) + "_log";
        case 18: return "minecraft:" + wood(variant) + "_leaves";
        case 24: return "minecraft:" + one(new String[] { "sandstone", "chiseled_sandstone", "cut_sandstone" }, variant);
        case 35: return "minecraft:" + color(meta) + "_wool";
        case 43: case 44: return "minecraft:" + one(SLABS, variant) + "_slab";
        case 98: return "minecraft:" + one(new String[] { "stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "chiseled_stone_bricks" }, variant);
        case 125: case 126: return "minecraft:" + wood(variant) + "_slab";
        case 155: return "minecraft:" + one(new String[] { "quartz_block", "chiseled_quartz_block", "quartz_pillar" }, variant);
        case 159: return "minecraft:" + color(meta) + "_terracotta";
        case 171: return "minecraft:" + color(meta) + "_carpet";
        default: return base(id);
        }
    }
    private static String base(int id) {
        switch (id) {
        case 1: return "minecraft:stone"; case 2: return "minecraft:grass_block"; case 3: return "minecraft:dirt";
        case 4: return "minecraft:cobblestone"; case 7: return "minecraft:bedrock"; case 8: case 9: return "minecraft:water";
        case 10: case 11: return "minecraft:lava"; case 13: return "minecraft:gravel"; case 14: return "minecraft:gold_ore";
        case 15: return "minecraft:iron_ore"; case 16: return "minecraft:coal_ore"; case 19: return "minecraft:sponge";
        case 20: return "minecraft:glass"; case 21: return "minecraft:lapis_ore"; case 22: return "minecraft:lapis_block";
        case 23: return "minecraft:dispenser"; case 25: return "minecraft:note_block"; case 26: return "minecraft:red_bed"; case 30: return "minecraft:cobweb";
        case 31: return "minecraft:short_grass"; case 32: return "minecraft:dead_bush"; case 33: case 34: return "minecraft:piston"; case 37: return "minecraft:dandelion";
        case 38: return "minecraft:poppy"; case 39: return "minecraft:brown_mushroom"; case 40: return "minecraft:red_mushroom";
        case 41: return "minecraft:gold_block"; case 42: return "minecraft:iron_block"; case 45: return "minecraft:bricks";
        case 46: return "minecraft:tnt"; case 47: return "minecraft:bookshelf"; case 48: return "minecraft:mossy_cobblestone";
        case 49: return "minecraft:obsidian"; case 50: return "minecraft:torch"; case 51: return "minecraft:fire";
        case 52: return "minecraft:spawner"; case 53: return "minecraft:oak_stairs"; case 54: return "minecraft:chest"; case 55: return "minecraft:redstone_wire";
        case 56: return "minecraft:diamond_ore"; case 57: return "minecraft:diamond_block"; case 58: return "minecraft:crafting_table";
        case 60: return "minecraft:farmland"; case 61: case 62: return "minecraft:furnace"; case 63: case 68: return "minecraft:oak_sign"; case 64: return "minecraft:oak_door";
        case 65: return "minecraft:ladder"; case 67: return "minecraft:cobblestone_stairs";
        case 69: return "minecraft:lever"; case 70: return "minecraft:stone_pressure_plate"; case 71: return "minecraft:iron_door";
        case 72: return "minecraft:oak_pressure_plate"; case 73: case 74: return "minecraft:redstone_ore";
        case 75: case 76: return "minecraft:redstone_torch"; case 77: return "minecraft:stone_button"; case 78: return "minecraft:snow";
        case 79: return "minecraft:ice"; case 80: return "minecraft:snow_block"; case 81: return "minecraft:cactus";
        case 82: return "minecraft:clay"; case 83: return "minecraft:sugar_cane"; case 84: return "minecraft:jukebox";
        case 85: return "minecraft:oak_fence"; case 86: return "minecraft:carved_pumpkin"; case 87: return "minecraft:netherrack";
        case 88: return "minecraft:soul_sand"; case 89: return "minecraft:glowstone"; case 91: return "minecraft:jack_o_lantern"; case 93: case 94: return "minecraft:repeater";
        case 95: return "minecraft:white_stained_glass"; case 96: return "minecraft:oak_trapdoor"; case 101: return "minecraft:iron_bars"; case 102: return "minecraft:glass_pane";
        case 103: return "minecraft:melon"; case 106: return "minecraft:vine"; case 107: return "minecraft:oak_fence_gate";
        case 108: return "minecraft:brick_stairs"; case 109: return "minecraft:stone_brick_stairs"; case 110: return "minecraft:mycelium";
        case 111: return "minecraft:lily_pad"; case 112: return "minecraft:nether_bricks"; case 113: return "minecraft:nether_brick_fence";
        case 114: return "minecraft:nether_brick_stairs"; case 116: return "minecraft:enchanting_table"; case 117: return "minecraft:brewing_stand";
        case 118: return "minecraft:cauldron"; case 119: return "minecraft:end_portal"; case 120: return "minecraft:end_portal_frame";
        case 121: return "minecraft:end_stone"; case 122: return "minecraft:dragon_egg"; case 123: case 124: return "minecraft:redstone_lamp";
        case 127: return "minecraft:cocoa"; case 128: return "minecraft:sandstone_stairs"; case 129: return "minecraft:emerald_ore";
        case 130: return "minecraft:ender_chest"; case 131: return "minecraft:tripwire_hook"; case 133: return "minecraft:emerald_block";
        case 134: return "minecraft:spruce_stairs"; case 135: return "minecraft:birch_stairs"; case 136: return "minecraft:jungle_stairs";
        case 138: return "minecraft:beacon"; case 139: return "minecraft:cobblestone_wall"; case 140: return "minecraft:flower_pot";
        case 141: return "minecraft:carrots"; case 142: return "minecraft:potatoes"; case 143: return "minecraft:oak_button";
        case 144: return "minecraft:skeleton_skull"; case 145: return "minecraft:anvil"; case 146: return "minecraft:trapped_chest";
        case 147: return "minecraft:light_weighted_pressure_plate"; case 148: return "minecraft:heavy_weighted_pressure_plate";
        case 149: case 150: return "minecraft:comparator"; case 151: return "minecraft:daylight_detector";
        case 152: return "minecraft:redstone_block"; case 153: return "minecraft:nether_quartz_ore"; case 154: return "minecraft:hopper";
        case 156: return "minecraft:quartz_stairs"; case 157: return "minecraft:activator_rail"; case 158: return "minecraft:dropper";
        case 172: return "minecraft:terracotta"; case 173: return "minecraft:coal_block"; case 174: return "minecraft:packed_ice";
        case 175: return "minecraft:sunflower";
        default: return null;
        }
    }
    private static String wood(int meta) { return WOODS[meta & 3]; }
    private static String color(int meta) { return COLORS[meta & 15]; }
    private static String one(String[] values, int index) { return values[index >= 0 && index < values.length ? index : 0]; }
}
