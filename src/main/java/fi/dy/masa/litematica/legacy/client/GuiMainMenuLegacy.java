package fi.dy.masa.litematica.legacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import fi.dy.masa.litematica.legacy.LegacyConfig;

/**
 * Uses the original GuiMainMenu geometry and the original gui_widgets.png
 * icon sheet. This keeps the menu stable at every Minecraft GUI scale.
 */
public final class GuiMainMenuLegacy extends GuiScreen {
    private static final ResourceLocation WIDGETS = new ResourceLocation("litematica", "textures/gui/gui_widgets.png");
    private static final String[] LABELS = {
        "Размещённые голограммы", "Загруженные схемы", "Загрузить схему", "Настройки",
        "Редактор региона", "Менеджер регионов", "Режим выделения: Простой",
        "Менеджер схем", "Диспетчер задач"
    };

    @Override public void initGui() {
        this.buttonList.clear();
        int x = 12, y = 30, width = getButtonWidth();
        add(1, x, y, width, LABELS[0], Icon.SCHEMATIC_PLACEMENTS); y += 22;
        add(2, x, y, width, LABELS[1], Icon.LOADED_SCHEMATICS); y += 22;
        add(3, x, y, width, LABELS[2], Icon.SCHEMATIC_BROWSER); y += 44;
        add(5, x, y, width, LABELS[4], Icon.AREA_EDITOR); y += 22;
        add(6, x, y, width, LABELS[5], Icon.AREA_SELECTION); y += 22;
        add(7, x, y, width, LABELS[6], Icon.NONE);

        x += width + 20;
        y = 30;
        add(4, x, y, width, LABELS[3], Icon.CONFIGURATION); y += 88;
        add(8, x, y, width, LABELS[7], Icon.SCHEMATIC_MANAGER); y += 22;
        add(9, x, y, width, LABELS[8], Icon.TASK_MANAGER);
        String mode = "Режим инструмента: " + toolModeName();
        this.buttonList.add(new ModeButton(10, 12, this.height - 26, this.fontRenderer.getStringWidth(mode) + 10, mode));
    }
    private int getButtonWidth() {
        int width = 0;
        for (int i = 0; i < LABELS.length; i++) width = Math.max(width, this.fontRenderer.getStringWidth(LABELS[i]) + 30);
        return width;
    }
    private void add(int id, int x, int y, int width, String label, Icon icon) {
        this.buttonList.add(new IconButton(id, x, y, width, label, icon));
    }
    @Override protected void actionPerformed(GuiButton button) {
        // The selection-mode label is intentionally informational for now.
        if (button.id == 10 || button.id == 7) return;
        switch (button.id) {
        case 1: this.mc.displayGuiScreen(new GuiPlacementList(this)); return;
        case 2: this.mc.displayGuiScreen(new GuiLoadedSchematics(this)); return;
        case 3: this.mc.displayGuiScreen(new GuiSchematicBrowser(this)); return;
        case 4: this.mc.displayGuiScreen(new GuiLegacyConfig(this)); return;
        case 5: this.mc.displayGuiScreen(new GuiAreaSelectionEditor(this)); return;
        case 6: this.mc.displayGuiScreen(new GuiAreaSelectionManager(this)); return;
        case 7: return;
        case 8: this.mc.displayGuiScreen(new GuiSchematicManager(this)); return;
        case 9: this.mc.displayGuiScreen(new GuiTaskManager(this)); return;
        default: return;
        }
    }
    private static String toolModeName() {
        return PlacementToolController.modeName(LegacyConfig.toolMode);
    }
    @Override public void drawScreen(int mouseX, int mouseY, float tick) {
        // Modern Litematica keeps the world visible but deliberately dimmed.
        this.drawWorldBackground(0);
        this.drawString(this.fontRenderer, "Litematica v0.1.0", 18, 8, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, tick);
    }
    @Override protected void keyTyped(char character, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) { this.mc.displayGuiScreen(null); return; }
        super.keyTyped(character, keyCode);
    }
    @Override public boolean doesGuiPauseGame() { return false; }

    private enum Icon {
        AREA_EDITOR(102,70), AREA_SELECTION(102,0), CONFIGURATION(102,84), LOADED_SCHEMATICS(102,14),
        SCHEMATIC_BROWSER(102,28), SCHEMATIC_MANAGER(102,56), SCHEMATIC_PLACEMENTS(102,42), TASK_MANAGER(102,112), NONE(0,0);
        final int u, v;
        Icon(int u, int v) { this.u = u; this.v = v; }
    }

    /** Original GuiButton height (20) prevents the shifted blue strip. */
    private static class IconButton extends GuiButton {
        final String label; final Icon icon;
        IconButton(int id, int x, int y, int width, String label, Icon icon) {
            super(id, x, y, width, 20, "");
            this.label = label; this.icon = icon;
        }
        @Override public void drawButton(Minecraft minecraft, int mouseX, int mouseY) {
            super.drawButton(minecraft, mouseX, mouseY);
            if (!this.drawButton) return;
            if (this.icon != Icon.NONE) {
                minecraft.renderEngine.bindTexture(WIDGETS);
                // ButtonIcons.renderAt(): +14 is its enabled icon column.
                drawTexturedModalRect(this.xPosition + 7, this.yPosition + 3, this.icon.u + 14, this.icon.v, 14, 14);
            }
            FontRenderer font = minecraft.fontRenderer;
            int textX = this.xPosition + (this.icon == Icon.NONE ? 15 : 27);
            font.drawStringWithShadow(this.label, textX, this.yPosition + 6, this.enabled ? 0xFFFFFF : 0xA0A0A0);
        }
    }
    private static final class ModeButton extends IconButton {
        private final String modeLabel;
        ModeButton(int id, int x, int y, int width, String label) { super(id, x, y, width, "", Icon.NONE); this.modeLabel = label; }
        @Override public void drawButton(Minecraft minecraft, int mouseX, int mouseY) {
            super.drawButton(minecraft, mouseX, mouseY);
            // The original tool-mode control is text only.
            minecraft.fontRenderer.drawStringWithShadow(this.modeLabel, this.xPosition + 5, this.yPosition + 6, 0xFFFFFF);
        }
    }
}
