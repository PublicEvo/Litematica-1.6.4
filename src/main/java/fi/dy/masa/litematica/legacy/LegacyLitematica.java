package fi.dy.masa.litematica.legacy;

import java.io.File;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

@Mod(modid = LegacyLitematica.MOD_ID, name = "Litematica Legacy", version = "0.1.0")
public class LegacyLitematica {
    public static final String MOD_ID = "litematica";

    @SidedProxy(clientSide = "fi.dy.masa.litematica.legacy.client.ClientProxy", serverSide = "fi.dy.masa.litematica.legacy.CommonProxy")
    public static CommonProxy proxy;

    public static PlacementManager placements;
    public static File schematicDirectory;
    public static SelectionState selection;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        File root = new File(event.getModConfigurationDirectory(), "litematica-legacy");
        if (!root.exists()) root.mkdirs();
        // Match Litematica/Schematica convention: .minecraft/schematics.
        schematicDirectory = new File(FMLClientHandler.instance().getClient().mcDataDir, "schematics");
        if (!schematicDirectory.exists()) schematicDirectory.mkdirs();
        LegacyConfig.initialize(new File(root, "settings.properties"));
        selection = new SelectionState(new File(root, "selection.properties"));
        selection.load();
        placements = new PlacementManager(new File(root, "placements.properties"));
        placements.load();
        proxy.preInit();
    }

    @EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit();
    }
}
