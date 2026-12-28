package fi.dy.masa.litematica.legacy;

import java.util.HashMap;
import java.util.Map;

/** Maps flattened modern block IDs to usable 1.6.4 preview blocks. */
public final class BlockResolver {
    private static final Map<String, Integer> COMPAT = new HashMap<String, Integer>();
    static {
        put("air", 0); put("cave_air", 0); put("void_air", 0);
        put("water", 9); put("lava", 11); put("stone",1); put("bedrock",7);
        put("granite", 1); put("diorite", 1); put("andesite", 1); put("deepslate", 4);
        put("cobbled_deepslate", 4); put("tuff", 1); put("calcite", 155);
        put("copper_block", 42); put("cut_copper", 42); put("oxidized_copper", 57);
        put("amethyst_block", 22); put("budding_amethyst", 22); put("obsidian", 49);
        put("blackstone", 49); put("basalt", 1); put("smooth_basalt", 1);
        put("mangrove_planks", 5); put("cherry_planks", 5); put("bamboo_planks", 5);
        put("mangrove_log", 17); put("cherry_log", 17); put("bamboo_block", 17);
        put("white_concrete", 172); put("black_concrete", 172); put("concrete", 172);
        put("terracotta", 172); put("white_terracotta", 172); put("glazed_terracotta", 172);
        put("sea_lantern", 89); put("shroomlight", 89); put("froglight", 89);
        put("barrel", 54); put("lectern", 47); put("smithing_table", 58); put("cartography_table", 58);
        put("blast_furnace", 61); put("smoker", 61); put("lantern", 50); put("soul_lantern", 50);
        put("scaffolding", 85); put("chain", 101); put("iron_bars", 101);
        put("glass_pane", 102); put("tinted_glass", 20); put("glass", 20);
        put("grass_block", 2); put("dirt", 3); put("coarse_dirt",3); put("podzol",3); put("rooted_dirt",3); put("mud",3); put("cobblestone", 4); put("sand", 12); put("red_sand", 12); put("gravel", 13);
        put("gold_ore",14); put("iron_ore",15); put("coal_ore",16); put("lapis_ore",21); put("diamond_ore",56); put("emerald_ore",129); put("redstone_ore",73);
        put("sponge",19); put("wet_sponge",19); put("sandstone",24); put("bookshelf",47); put("bricks",45); put("tnt",46); put("crafting_table",58); put("farmland",60);
        put("snow",78); put("ice",79); put("packed_ice",79); put("blue_ice",79); put("snow_block",80); put("clay",82); put("jukebox",84); put("pumpkin",86); put("carved_pumpkin",86); put("netherrack",87); put("soul_sand",88); put("soul_soil",88); put("glowstone",89);
        put("short_grass", 31); put("grass", 31); put("fern", 31); put("dead_bush", 32); put("dandelion", 37); put("poppy", 38);
        put("brown_mushroom",39); put("red_mushroom",40); put("wheat",59); put("sugar_cane",83); put("cactus",81);
        put("cobweb",30); put("lily_pad",111); put("mossy_cobblestone",48); put("stone_bricks",98); put("mossy_stone_bricks",98); put("cracked_stone_bricks",98); put("chiseled_stone_bricks",98); put("melon",103); put("mycelium",110); put("nether_bricks",112); put("enchanting_table",116); put("brewing_stand",117); put("cauldron",118); put("end_stone",121); put("end_stone_bricks",121); put("dragon_egg",122); put("beacon",138); put("redstone_block",152); put("nether_quartz_ore",153); put("quartz_block",155); put("smooth_quartz",155); put("hay_block",170); put("coal_block",173); put("flower_pot",140); put("cake",92);
    }

    private BlockResolver() {}
    private static void put(String name, int id) { COMPAT.put("minecraft:" + name, Integer.valueOf(id)); }

    public static ResolvedBlock resolve(String id) { return resolve(id, null); }
    public static ResolvedBlock resolve(String id, Map<String, String> properties) {
        if (id == null || id.length() == 0 || "minecraft:air".equals(id)) return new ResolvedBlock(0, 0);
        String name = id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
        ResolvedBlock vanilla = resolveVanillaSpecial(name, properties);
        if (vanilla != null) return vanilla;
        ResolvedBlock coloured = resolveColoured(name, properties);
        if (coloured != null) return coloured;
        if ("chiseled_sandstone".equals(name) || "chiseled_red_sandstone".equals(name)) return new ResolvedBlock(24, 1);
        if ("cut_sandstone".equals(name) || "smooth_sandstone".equals(name) || "cut_red_sandstone".equals(name) || "smooth_red_sandstone".equals(name)) return new ResolvedBlock(24, 2);
        if ("red_sandstone".equals(name)) return new ResolvedBlock(24, 0);
        ResolvedBlock simple = resolvePlantAndLegacy(name, properties);
        if (simple != null) return simple;
        ResolvedBlock shaped = resolveLegacyShape(id, properties);
        if (shaped != null) return shaped;
        ResolvedBlock substitute = resolveModernSubstitute(name, properties);
        if (substitute != null) return substitute;
        Integer direct = COMPAT.get(id);
        if (direct != null) return new ResolvedBlock(direct.intValue(), 0);
        if (id.indexOf("leaves") >= 0) return new ResolvedBlock(18, leafMeta(id, properties));
        if (id.indexOf("log") >= 0 || id.indexOf("wood") >= 0 || id.indexOf("stem") >= 0) return new ResolvedBlock(17, logMeta(id, properties));
        if (id.indexOf("planks") >= 0) return new ResolvedBlock(5, 0);
        if (id.indexOf("stairs") >= 0) return new ResolvedBlock(67, 0);
        if (id.indexOf("slab") >= 0) return new ResolvedBlock(44, 0);
        if (id.indexOf("wool") >= 0 || id.indexOf("carpet") >= 0) return new ResolvedBlock(35, 0);
        if (id.indexOf("glass") >= 0) return new ResolvedBlock(20, 0);
        if (id.indexOf("ore") >= 0) return new ResolvedBlock(56, 0);
        return new ResolvedBlock(1, 0);
    }

    private static ResolvedBlock resolveLegacyShape(String id, Map<String, String> p) {
        int stair = stairId(id);
        if (stair != 0) return new ResolvedBlock(stair, stairMeta(p));
        // Check wall signs before generic "_wall". Otherwise
        // minecraft:oak_wall_sign is mistaken for a cobblestone wall.
        if (id.endsWith("_wall_sign") || id.endsWith("_wall_hanging_sign")) return new ResolvedBlock(68, sideMeta(p));
        if (id.endsWith("_sign") || id.endsWith("_hanging_sign")) return new ResolvedBlock(63, number(value(p,"rotation"), 0) & 15);
        if (id.endsWith("_fence_gate")) return new ResolvedBlock(107, gateMeta(p));
        if (id.indexOf("_fence") >= 0) return new ResolvedBlock(id.indexOf("nether_brick") >= 0 ? 113 : 85, 0);
        if (id.indexOf("_wall") >= 0) return new ResolvedBlock(139, id.indexOf("mossy") >= 0 ? 1 : 0);
        if (id.indexOf("_slab") >= 0) return slab(id, p);
        if (id.indexOf("_door") >= 0) return new ResolvedBlock(id.indexOf("iron") >= 0 ? 71 : 64, doorMeta(p));
        if (id.indexOf("_trapdoor") >= 0) return new ResolvedBlock(96, trapdoorMeta(p));
        if (id.indexOf("_pane") >= 0) return new ResolvedBlock(102, 0);
        if (id.endsWith("_bed") || id.equals("minecraft:bed")) return new ResolvedBlock(26, bedMeta(p));
        if (id.endsWith("_button")) return new ResolvedBlock(id.indexOf("stone_") >= 0 ? 77 : 143, buttonMeta(p));
        if (id.endsWith("_pressure_plate")) return new ResolvedBlock(id.indexOf("stone_") >= 0 ? 70 : 72, "true".equals(value(p,"powered")) ? 1 : 0);
        if (id.equals("minecraft:lever")) return new ResolvedBlock(69, leverMeta(p));
        if (id.equals("minecraft:repeater")) return new ResolvedBlock("true".equals(value(p,"powered")) ? 94 : 93, repeaterMeta(p));
        if (id.equals("minecraft:comparator")) return new ResolvedBlock(149, redstoneFacing(p));
        if (id.equals("minecraft:redstone_lamp")) return new ResolvedBlock("true".equals(value(p,"lit")) ? 124 : 123, 0);
        if (id.endsWith("_wool")) return new ResolvedBlock(35, colorMeta(id));
        if (id.endsWith("_carpet")) return new ResolvedBlock(171, colorMeta(id));
        return null;
    }
    private static ResolvedBlock resolvePlantAndLegacy(String name, Map<String,String> p) {
        if ("short_grass".equals(name) || "grass".equals(name) || "seagrass".equals(name) || "tall_seagrass".equals(name)) return new ResolvedBlock(31,1);
        if ("fern".equals(name) || "large_fern".equals(name) || "hanging_roots".equals(name)) return new ResolvedBlock(31,2);
        if ("dandelion".equals(name)) return new ResolvedBlock(37,0);
        if (name.indexOf("flower") >= 0 || "allium".equals(name) || name.indexOf("tulip") >= 0 || name.indexOf("daisy") >= 0 || name.indexOf("poppy") >= 0) return new ResolvedBlock(38,0);
        if (name.endsWith("_leaves")) return new ResolvedBlock(18,leafMeta(name,p));
        if (name.endsWith("_log") || name.endsWith("_wood")) return new ResolvedBlock(17,logMeta(name,p));
        if (name.endsWith("_planks")) return new ResolvedBlock(5,woodMeta(name));
        if (name.endsWith("_sapling")) return new ResolvedBlock(6,woodMeta(name));
        if ("chest".equals(name) || "trapped_chest".equals(name)) return new ResolvedBlock("trapped_chest".equals(name)?146:54,sideMeta(p));
        if ("furnace".equals(name)) return new ResolvedBlock("true".equals(value(p,"lit"))?62:61,sideMeta(p));
        if ("ladder".equals(name)) return new ResolvedBlock(65,sideMeta(p));
        if ("torch".equals(name) || name.endsWith("_torch") && name.indexOf("redstone") < 0 && name.indexOf("wall") < 0) return new ResolvedBlock(50,5);
        if ("wall_torch".equals(name) || name.endsWith("_wall_torch")) return new ResolvedBlock(name.indexOf("redstone") >= 0 ? ("true".equals(value(p,"lit")) ? 76 : 75) : 50,torchMeta(p));
        if ("piston".equals(name) || "sticky_piston".equals(name)) return new ResolvedBlock("sticky_piston".equals(name)?29:33,pistonMeta(p));
        if ("piston_head".equals(name)) return new ResolvedBlock(34,pistonMeta(p));
        if ("dispenser".equals(name) || "dropper".equals(name)) return new ResolvedBlock("dropper".equals(name)?158:23,pistonMeta(p));
        if ("hopper".equals(name)) return new ResolvedBlock(154,pistonMeta(p));
        if ("end_rod".equals(name) || "sea_pickle".equals(name)) return new ResolvedBlock(50,5);
        if ("vine".equals(name) || "glow_lichen".equals(name) || "kelp".equals(name) || "kelp_plant".equals(name)) return new ResolvedBlock(106,0);
        return null;
    }
    /** Exact mappings for pre-1.7 blocks that must not fall back to stone. */
    private static ResolvedBlock resolveVanillaSpecial(String name, Map<String,String> p) {
        if ("iron_block".equals(name)) return new ResolvedBlock(42, 0);
        if ("note_block".equals(name)) return new ResolvedBlock(25, 0);
        if ("gold_block".equals(name)) return new ResolvedBlock(41, 0);
        if ("lapis_block".equals(name)) return new ResolvedBlock(22, 0);
        if ("diamond_block".equals(name)) return new ResolvedBlock(57, 0);
        if ("emerald_block".equals(name)) return new ResolvedBlock(133, 0);
        if ("mossy_stone_bricks".equals(name)) return new ResolvedBlock(98, 1);
        if ("cracked_stone_bricks".equals(name)) return new ResolvedBlock(98, 2);
        if ("chiseled_stone_bricks".equals(name)) return new ResolvedBlock(98, 3);
        if ("heavy_weighted_pressure_plate".equals(name)) return new ResolvedBlock(148, 0);
        if ("light_weighted_pressure_plate".equals(name)) return new ResolvedBlock(147, 0);
        // 1.6.4 stores a cauldron's fluid height in metadata. Meta 3 is the
        // full water surface; meta 0 rendered the modern water cauldron as an
        // empty, transparent vessel.
        if ("water_cauldron".equals(name) || "lava_cauldron".equals(name)) return new ResolvedBlock(118, 3);
        if ("redstone_wire".equals(name)) return new ResolvedBlock(55, 0);
        if ("jack_o_lantern".equals(name)) return new ResolvedBlock(91, pumpkinMeta(p));
        if ("carved_pumpkin".equals(name) || "pumpkin".equals(name)) return new ResolvedBlock(86, pumpkinMeta(p));
        if ("tripwire".equals(name)) return new ResolvedBlock(132, tripwireMeta(p));
        if ("daylight_detector".equals(name)) return new ResolvedBlock(151, 0);
        if ("brown_mushroom_block".equals(name)) return new ResolvedBlock(99, 0);
        if ("red_mushroom_block".equals(name)) return new ResolvedBlock(100, 0);
        if ("tripwire_hook".equals(name)) return new ResolvedBlock(131, sideMeta(p));
        if ("fire".equals(name) || "soul_fire".equals(name)) return new ResolvedBlock(51, 0);
        if ("redstone_torch".equals(name)) return new ResolvedBlock("true".equals(value(p,"lit")) ? 76 : 75, 5);
        if ("redstone_wall_torch".equals(name)) return new ResolvedBlock("true".equals(value(p,"lit")) ? 76 : 75, torchMeta(p));
        if ("rail".equals(name)) return new ResolvedBlock(66, railMeta(p));
        if ("powered_rail".equals(name)) return new ResolvedBlock(27, railMeta(p) | ("true".equals(value(p,"powered")) ? 8 : 0));
        if ("detector_rail".equals(name)) return new ResolvedBlock(28, railMeta(p) | ("true".equals(value(p,"powered")) ? 8 : 0));
        if ("activator_rail".equals(name)) return new ResolvedBlock(157, railMeta(p) | ("true".equals(value(p,"powered")) ? 8 : 0));
        if ("anvil".equals(name) || "chipped_anvil".equals(name) || "damaged_anvil".equals(name)) return new ResolvedBlock(145, anvilMeta(name, p));
        if (name.startsWith("potted_")) return new ResolvedBlock(140, 0);
        if ("comparator".equals(name)) return new ResolvedBlock("true".equals(value(p,"powered")) ? 150 : 149, redstoneFacing(p) | ("subtract".equals(value(p,"mode")) ? 4 : 0));
        return null;
    }
    /** Broad modern-to-1.6 substitutions from the Converter mapping. They
     * deliberately run only after shape/state-sensitive blocks were handled. */
    private static ResolvedBlock resolveModernSubstitute(String name, Map<String,String> p) {
        if ("red_sandstone".equals(name) || "smooth_red_sandstone".equals(name) || "cut_red_sandstone".equals(name) || "chiseled_red_sandstone".equals(name)) return new ResolvedBlock(24, "chiseled_red_sandstone".equals(name)?1:("smooth_red_sandstone".equals(name)||"cut_red_sandstone".equals(name)?2:0));
        if (name.indexOf("deepslate") >= 0) return new ResolvedBlock(name.indexOf("brick")>=0||name.indexOf("tile")>=0?98:(name.indexOf("cobble")>=0?4:1), 0);
        if (name.indexOf("blackstone") >= 0 || name.indexOf("basalt") >= 0 || "ancient_debris".equals(name) || "respawn_anchor".equals(name) || name.indexOf("sculk") >= 0) return new ResolvedBlock(name.indexOf("brick")>=0?112:49, 0);
        if (name.indexOf("copper") >= 0) return new ResolvedBlock(name.indexOf("ore")>=0?15:45, 0);
        if (name.indexOf("prismarine") >= 0) return new ResolvedBlock(name.indexOf("brick")>=0?45:(name.indexOf("dark")>=0?49:4), 0);
        if (name.indexOf("purpur") >= 0 || name.indexOf("quartz") >= 0 || name.indexOf("bone_block") >= 0 || name.indexOf("calcite") >= 0) return new ResolvedBlock(155, name.indexOf("pillar")>=0?2:0);
        if ("magma_block".equals(name)) return new ResolvedBlock(87, 0);
        if ("moss_block".equals(name) || "pale_moss_block".equals(name)) return new ResolvedBlock(2, 0);
        if ("moss_carpet".equals(name) || name.indexOf("carpet")>=0) return new ResolvedBlock(171, 5);
        if ("honey_block".equals(name) || "slime_block".equals(name)) return new ResolvedBlock(20, 0);
        if ("honeycomb_block".equals(name) || "dried_kelp_block".equals(name)) return new ResolvedBlock(170, 0);
        if ("netherite_block".equals(name) || "raw_iron_block".equals(name)) return new ResolvedBlock(42, 0);
        if ("raw_gold_block".equals(name)) return new ResolvedBlock(41, 0);
        if ("amethyst_block".equals(name) || "budding_amethyst".equals(name)) return new ResolvedBlock(22, 0);
        if ("lantern".equals(name) || "soul_lantern".equals(name) || "end_rod".equals(name) || "sea_pickle".equals(name)) return new ResolvedBlock(50, 5);
        if ("barrel".equals(name) || "vault".equals(name)) return new ResolvedBlock(54, 2);
        if ("smoker".equals(name) || "blast_furnace".equals(name)) return new ResolvedBlock(61, 2);
        if ("loom".equals(name) || "lectern".equals(name) || "stonecutter".equals(name) || "smithing_table".equals(name) || "cartography_table".equals(name) || "fletching_table".equals(name) || "crafter".equals(name)) return new ResolvedBlock(58, 0);
        if ("grindstone".equals(name)) return new ResolvedBlock(145,0);
        if ("composter".equals(name) || "snow_cauldron".equals(name) || "powder_snow_cauldron".equals(name)) return new ResolvedBlock(118,0);
        if (name.indexOf("coral")>=0) return new ResolvedBlock(name.indexOf("fan")>=0?38:35, name.indexOf("fan")>=0?0:14);
        if (name.indexOf("shulker")>=0) return new ResolvedBlock(54,2);
        if (name.indexOf("head")>=0 || name.indexOf("skull")>=0) return new ResolvedBlock(144,1);
        if (name.indexOf("candle")>=0 || name.indexOf("torchflower")>=0 || name.indexOf("flower")>=0 || name.indexOf("blossom")>=0 || name.indexOf("petals")>=0) return new ResolvedBlock(38,0);
        if (name.indexOf("sapling")>=0 || name.indexOf("propagule")>=0 || name.indexOf("fungus")>=0 || name.indexOf("roots")>=0 || name.indexOf("sprouts")>=0 || name.indexOf("seagrass")>=0 || name.indexOf("vines")>=0 || name.indexOf("bush")>=0) return new ResolvedBlock(31,1);
        return null;
    }
    private static ResolvedBlock resolveColoured(String name, Map<String,String> p) {
        int colour = colorMeta(name);
        if (name.endsWith("_wool")) return new ResolvedBlock(35, colour);
        if (name.endsWith("_carpet")) return new ResolvedBlock(171, colour);
        if (name.endsWith("_terracotta")) return new ResolvedBlock(159, colour);
        if (name.endsWith("_concrete") || name.endsWith("_glazed_terracotta")) return new ResolvedBlock(159, colour);
        if (name.endsWith("_concrete_powder") || name.endsWith("_shulker_box")) return new ResolvedBlock(35, colour);
        if (name.endsWith("_stained_glass")) return new ResolvedBlock(20, 0);
        if (name.endsWith("_stained_glass_pane")) return new ResolvedBlock(102, 0);
        if (name.endsWith("_bed")) return new ResolvedBlock(26, bedMeta(p));
        return null;
    }
    private static ResolvedBlock slab(String id,Map<String,String> p){
        int top=("top".equals(value(p,"type"))||"top".equals(value(p,"half")))?8:0;
        boolean dbl="double".equals(value(p,"type"));
        String n=id.startsWith("minecraft:")?id.substring(10):id;
        if(n.indexOf("oak_")>=0||n.indexOf("spruce_")>=0||n.indexOf("birch_")>=0||n.indexOf("jungle_")>=0||n.indexOf("acacia_")>=0||n.indexOf("dark_oak_")>=0||n.indexOf("mangrove_")>=0||n.indexOf("cherry_")>=0||n.indexOf("bamboo_")>=0) return new ResolvedBlock(dbl?125:126,woodMeta(n)|(dbl?0:top));
        int type=n.indexOf("sandstone")>=0?1:n.indexOf("cobblestone")>=0||n.indexOf("blackstone")>=0||n.indexOf("prismarine")>=0?3:n.indexOf("stone_brick")>=0||n.indexOf("deepslate_brick")>=0?5:n.equals("brick_slab")?4:n.indexOf("nether")>=0?6:n.indexOf("quartz")>=0||n.indexOf("purpur")>=0?7:0;
        return new ResolvedBlock(dbl?43:44,type|(dbl?0:top));
    }
    private static int woodMeta(String id){return id.indexOf("spruce")>=0||id.indexOf("dark_oak")>=0||id.indexOf("crimson")>=0?1:id.indexOf("birch")>=0||id.indexOf("cherry")>=0||id.indexOf("bamboo")>=0||id.indexOf("warped")>=0||id.indexOf("pale_oak")>=0?2:id.indexOf("jungle")>=0||id.indexOf("acacia")>=0||id.indexOf("mangrove")>=0?3:0;}
    private static int leafMeta(String id,Map<String,String> p){int meta=woodMeta(id);if("true".equals(value(p,"persistent")))meta|=4;return meta;}
    private static int sideMeta(Map<String,String> p){String f=value(p,"facing");return "south".equals(f)?3:"west".equals(f)?4:"east".equals(f)?5:2;}
    private static int torchMeta(Map<String,String> p){String f=value(p,"facing");return "east".equals(f)?1:"west".equals(f)?2:"south".equals(f)?3:4;}
    private static int pistonMeta(Map<String,String> p){String f=value(p,"facing");int v="down".equals(f)?0:"up".equals(f)?1:"north".equals(f)?2:"south".equals(f)?3:"west".equals(f)?4:5;return "true".equals(value(p,"extended"))?v|8:v;}
    /** BlockFenceGate 1.6.4 data values: south=0, west=1, north=2, east=3. */
    private static int gateMeta(Map<String,String> p){String f=value(p,"facing");int v="west".equals(f)?1:"north".equals(f)?2:"east".equals(f)?3:0;return "true".equals(value(p,"open"))?v|4:v;}
    private static int bedMeta(Map<String,String> p){int v="west".equals(value(p,"facing"))?1:"north".equals(value(p,"facing"))?2:"east".equals(value(p,"facing"))?3:0;return "head".equals(value(p,"part"))?v|8:v;}
    private static int buttonMeta(Map<String,String> p){if("floor".equals(value(p,"face")))return "true".equals(value(p,"powered"))?13:5;int v=torchMeta(p);return "true".equals(value(p,"powered"))?v|8:v;}
    private static int redstoneFacing(Map<String,String> p){String f=value(p,"facing");return "east".equals(f)?1:"south".equals(f)?2:"west".equals(f)?3:0;}
    private static int repeaterMeta(Map<String,String> p){return redstoneFacing(p)|((Math.max(1,number(value(p,"delay"),1))-1)&3)<<2;}
    private static int railMeta(Map<String,String> p){String s=value(p,"shape");return "east_west".equals(s)?1:"ascending_east".equals(s)?2:"ascending_west".equals(s)?3:"ascending_north".equals(s)?4:"ascending_south".equals(s)?5:"south_east".equals(s)?6:"south_west".equals(s)?7:"north_west".equals(s)?8:"north_east".equals(s)?9:0;}
    private static int tripwireMeta(Map<String,String> p){int meta=0;if("true".equals(value(p,"powered")))meta|=1;if("true".equals(value(p,"attached")))meta|=4;if("true".equals(value(p,"disarmed")))meta|=8;return meta;}
    /** Pumpkin/Jack-o-lantern data: south=0, west=1, north=2, east=3. */
    private static int pumpkinMeta(Map<String,String> p){String f=value(p,"facing");return "west".equals(f)?1:"north".equals(f)?2:"east".equals(f)?3:0;}
    private static int anvilMeta(String name,Map<String,String> p){int damage="chipped_anvil".equals(name)?4:"damaged_anvil".equals(name)?8:0;String facing=value(p,"facing");return damage|("east".equals(facing)||"west".equals(facing)?1:0);}
    /**
     * Floor levers have two legacy orientations: north/south=5 and
     * east/west=6. Treating all floor levers as 5 made half of them point the
     * wrong way even before a placement was rotated.
     */
    private static int leverMeta(Map<String,String> p){
        String face=value(p,"face"), facing=value(p,"facing");
        int v="floor".equals(face)?(("east".equals(facing)||"west".equals(facing))?6:5):"ceiling".equals(face)?0:torchMeta(p);
        return "true".equals(value(p,"powered"))?v|8:v;
    }
    private static int number(String value,int fallback){try{return Integer.parseInt(value);}catch(Exception ignored){return fallback;}}
    private static int stairId(String id) {
        if (id.indexOf("_stairs") < 0) return 0;
        if (id.indexOf("cobblestone") >= 0) return 67; if (id.indexOf("brick") >= 0 && id.indexOf("stone_brick") < 0 && id.indexOf("nether") < 0) return 108;
        if (id.indexOf("stone_brick") >= 0) return 109; if (id.indexOf("nether_brick") >= 0) return 114;
        if (id.indexOf("sandstone") >= 0) return 128; if (id.indexOf("spruce") >= 0) return 134;
        if (id.indexOf("birch") >= 0) return 135; if (id.indexOf("jungle") >= 0) return 136;
        if (id.indexOf("quartz") >= 0) return 156; return 53;
    }
    private static int stairMeta(Map<String, String> p) {
        String facing = value(p, "facing"); int meta = "west".equals(facing) ? 1 : "south".equals(facing) ? 2 : "north".equals(facing) ? 3 : 0;
        return "top".equals(value(p, "half")) ? meta | 4 : meta;
    }
    /** 1.6 door metadata uses a different direction order from stairs. */
    private static int doorMeta(Map<String, String> p) {
        if ("upper".equals(value(p, "half"))) {
            return 8 | ("right".equals(value(p, "hinge")) ? 1 : 0) |
                   ("true".equals(value(p, "powered")) ? 2 : 0);
        }
        String facing = value(p, "facing");
        int meta = "north".equals(facing) ? 1 : "east".equals(facing) ? 2 : "south".equals(facing) ? 3 : 0;
        return "true".equals(value(p, "open")) ? meta | 4 : meta;
    }
    /**
     * 1.6 trapdoor metadata: north=0, south=1, west=2, east=3,
     * bit 4=open and bit 8=top half.  Using stair metadata here used to put
     * modern trapdoors on the wrong hinge and at the wrong height.
     */
    private static int trapdoorMeta(Map<String, String> p) {
        String facing = value(p, "facing");
        int meta = "south".equals(facing) ? 1 : "west".equals(facing) ? 2 : "east".equals(facing) ? 3 : 0;
        if ("true".equals(value(p, "open"))) meta |= 4;
        if ("top".equals(value(p, "half"))) meta |= 8;
        return meta;
    }
    private static int logMeta(String id, Map<String, String> p) {
        int type = woodMeta(id);
        String axis = value(p, "axis"); return type | ("x".equals(axis) ? 4 : "z".equals(axis) ? 8 : 0);
    }
    private static int colorMeta(String id) {
        // "light_gray" also contains "gray"; test it before the generic
        // gray entry so light-gray carpet does not become ordinary gray.
        if (id.indexOf("light_gray_") >= 0) return 8;
        String[] colors = { "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black" };
        for (int i = 0; i < colors.length; i++) if (id.indexOf(colors[i] + "_") >= 0) return i;
        return 0;
    }
    private static String value(Map<String, String> p, String key) { return p == null ? "" : p.containsKey(key) ? p.get(key) : ""; }

    public static final class ResolvedBlock {
        public final int id, meta;
        public ResolvedBlock(int id, int meta) { this.id = id; this.meta = meta; }
    }
}
