package fi.dy.masa.litematica.legacy.client;

import java.util.EnumSet;

import org.lwjgl.input.Keyboard;

import cpw.mods.fml.client.registry.KeyBindingRegistry;
import cpw.mods.fml.common.ITickHandler;
import cpw.mods.fml.common.TickType;
import cpw.mods.fml.common.registry.TickRegistry;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.common.MinecraftForge;
import fi.dy.masa.litematica.legacy.CommonProxy;

public final class ClientProxy extends CommonProxy {
    private static final KeyBinding OPEN_MENU = new KeyBinding("Litematica menu", Keyboard.KEY_M);

    @Override public void preInit() {
        MinecraftForge.EVENT_BUS.register(new SchematicRenderer());
        MinecraftForge.EVENT_BUS.register(new VerifierOverlayRenderer());
        MinecraftForge.EVENT_BUS.register(new PlacementBoundaryRenderer());
        MinecraftForge.EVENT_BUS.register(new SelectionOverlayRenderer());
        MinecraftForge.EVENT_BUS.register(new PlacementToolController());
        MinecraftForge.EVENT_BUS.register(new ToolHudRenderer());
        MinecraftForge.EVENT_BUS.register(new ToolMouseController());
        KeyBindingRegistry.registerKeyBinding(new MenuKeyHandler());
        // Some 1.6.4 launchers don't upload custom key bindings registered by
        // third-party mods. Keep a raw-key fallback so the documented M key is
        // always available even in those clients.
        TickRegistry.registerTickHandler(new RawMenuKeyHandler(), Side.CLIENT);
    }

    private static final class MenuKeyHandler extends KeyBindingRegistry.KeyHandler {
        private MenuKeyHandler() { super(new KeyBinding[] { OPEN_MENU }, new boolean[] { false }); }
        @Override public void keyDown(EnumSet<TickType> types, KeyBinding key, boolean tickEnd, boolean isRepeat) {
            // RawMenuKeyHandler below implements release-to-open M plus the
            // original M+<key> chords. This registration keeps the key visible
            // to Forge's controls screen without firing a second GUI open.
        }
        @Override public void keyUp(EnumSet<TickType> types, KeyBinding key, boolean tickEnd) { }
        @Override public EnumSet<TickType> ticks() { return EnumSet.of(TickType.CLIENT); }
        @Override public String getLabel() { return "LitematicaLegacyMenu"; }
    }

    private static final class RawMenuKeyHandler implements ITickHandler {
        private boolean menuWasHeld;
        private boolean menuConsumed;
        @Override public void tickStart(EnumSet<TickType> types, Object... data) { }
        @Override public void tickEnd(EnumSet<TickType> types, Object... data) {
            Minecraft minecraft = Minecraft.getMinecraft();
            if (minecraft.currentScreen == null) {
                boolean layerModeNext = HotkeyManager.pressed("layerModeNext", "M + PAGE_UP");
                boolean layerModePrevious = HotkeyManager.pressed("layerModePrevious", "M + PAGE_DOWN");
                if (layerModeNext) { fi.dy.masa.litematica.legacy.LegacyConfig.layerMode=(fi.dy.masa.litematica.legacy.LegacyConfig.layerMode+1)%5; fi.dy.masa.litematica.legacy.LegacyConfig.save(); }
                else if (layerModePrevious) { fi.dy.masa.litematica.legacy.LegacyConfig.layerMode=(fi.dy.masa.litematica.legacy.LegacyConfig.layerMode+4)%5; fi.dy.masa.litematica.legacy.LegacyConfig.save(); }
                else {
                    if (HotkeyManager.pressed("layerNext", "PAGE_UP")) changeLayer(1);
                    if (HotkeyManager.pressed("layerPrevious", "PAGE_DOWN")) changeLayer(-1);
                }

                boolean handled = layerModeNext || layerModePrevious;
                if (HotkeyManager.pressed("openGuiSchematicPlacements", "M + P")) { open(minecraft, new GuiPlacementList()); handled=true; }
                else if (HotkeyManager.pressed("openGuiLoadedSchematics", "NONE")) { open(minecraft, new GuiLoadedSchematics(null)); handled=true; }
                else if (HotkeyManager.pressed("openGuiSchematicVerifier", "M + V")) { open(minecraft, new GuiVerifier(null)); handled=true; }
                else if (HotkeyManager.pressed("openGuiSettings", "M + C")) { open(minecraft, new GuiLegacyConfig(null)); handled=true; }
                else if (HotkeyManager.pressed("openGuiMaterialList", "M + L")) { fi.dy.masa.litematica.legacy.Placement p=fi.dy.masa.litematica.legacy.LegacyLitematica.placements.getSelected(); if(p!=null)open(minecraft,new GuiMaterialList(null,p)); handled=true; }
                else if (HotkeyManager.pressed("toggleSchematicRendering", "M + G")) { fi.dy.masa.litematica.legacy.LegacyConfig.schematicRendering = !fi.dy.masa.litematica.legacy.LegacyConfig.schematicRendering; fi.dy.masa.litematica.legacy.LegacyConfig.save(); handled=true; }
                else if (HotkeyManager.pressed("toggleAllRendering", "NONE")) { fi.dy.masa.litematica.legacy.LegacyConfig.schematicRendering = !fi.dy.masa.litematica.legacy.LegacyConfig.schematicRendering; fi.dy.masa.litematica.legacy.LegacyConfig.save(); handled=true; }
                else if (HotkeyManager.pressed("toggleVerifierOverlayRendering", "NONE")) { fi.dy.masa.litematica.legacy.LegacyConfig.verifierOverlay = !fi.dy.masa.litematica.legacy.LegacyConfig.verifierOverlay; fi.dy.masa.litematica.legacy.LegacyConfig.save(); handled=true; }
                else if (HotkeyManager.pressed("toolEnabledToggle", "M + T")) { fi.dy.masa.litematica.legacy.LegacyConfig.toolEnabled = !fi.dy.masa.litematica.legacy.LegacyConfig.toolEnabled; fi.dy.masa.litematica.legacy.LegacyConfig.save(); handled=true; }

                String menuBinding = fi.dy.masa.litematica.legacy.LegacyConfig.hotkey("openGuiMainMenu", "M");
                boolean menuHeld = HotkeyManager.isDown(menuBinding);
                if (menuHeld && !menuWasHeld) menuConsumed=false;
                if (handled) menuConsumed=true;
                if (!menuHeld && menuWasHeld && !menuConsumed) minecraft.displayGuiScreen(new GuiMainMenuLegacy());
                menuWasHeld=menuHeld;
            } else {
                menuWasHeld=false;
                menuConsumed=false;
            }
        }
        private void open(Minecraft minecraft, net.minecraft.client.gui.GuiScreen screen) { if (minecraft.currentScreen == null) minecraft.displayGuiScreen(screen); }
        private void changeLayer(int delta) {
            fi.dy.masa.litematica.legacy.LegacyConfig.layerMode=fi.dy.masa.litematica.legacy.LegacyConfig.layerMode==0?1:fi.dy.masa.litematica.legacy.LegacyConfig.layerMode;
            if(fi.dy.masa.litematica.legacy.LegacyConfig.layerMode==1&&Minecraft.getMinecraft().thePlayer!=null&&fi.dy.masa.litematica.legacy.LegacyConfig.layerMin==0)fi.dy.masa.litematica.legacy.LegacyConfig.layerMin=(int)Math.floor(Minecraft.getMinecraft().thePlayer.posY);
            fi.dy.masa.litematica.legacy.LegacyConfig.layerMin+=delta;
            if(fi.dy.masa.litematica.legacy.LegacyConfig.layerMode==2)fi.dy.masa.litematica.legacy.LegacyConfig.layerMax+=delta;
            fi.dy.masa.litematica.legacy.LegacyConfig.save();
        }
        @Override public EnumSet<TickType> ticks() { return EnumSet.of(TickType.CLIENT); }
        @Override public String getLabel() { return "LitematicaLegacyRawMenu"; }
    }
}
