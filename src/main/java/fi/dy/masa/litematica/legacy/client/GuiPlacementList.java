package fi.dy.masa.litematica.legacy.client;

import java.util.List;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ResourceLocation;
import fi.dy.masa.litematica.legacy.LegacyLitematica;
import fi.dy.masa.litematica.legacy.Placement;

/**
 * Forge-1.6 reproduction of GuiSchematicPlacementsList/WidgetSchematicPlacement.
 * Rows own Configure, enabled-state and Remove controls just like the original.
 */
public final class GuiPlacementList extends GuiScreen {
    private static final ResourceLocation WIDGETS = new ResourceLocation("litematica", "textures/gui/gui_widgets.png");
    private static final int LIST_X = 14, LIST_Y = 55, ROW_HEIGHT = 33;
    private final GuiScreen parent;
    private int page;
    private int rows;

    public GuiPlacementList() { this(null); }
    public GuiPlacementList(GuiScreen parent) { this.parent = parent; }

    @Override public void initGui() {
        this.buttonList.clear();
        this.rows = Math.max(1, (this.height - 92 - LIST_Y) / ROW_HEIGHT);
        List<Placement> placements = LegacyLitematica.placements.getPlacements();
        if (this.page * this.rows >= placements.size() && this.page > 0) this.page--;

        int first = this.page * this.rows;
        for (int row = 0; row < this.rows && first + row < placements.size(); row++) {
            Placement placement = placements.get(first + row);
            int y = LIST_Y + row * ROW_HEIGHT;
            int right = this.width - 18;
            int removeWidth = this.fontRenderer.getStringWidth("Удалить") + 12;
            int toggleWidth = this.fontRenderer.getStringWidth("Голограмма: Выкл") + 12;
            int configWidth = this.fontRenderer.getStringWidth("Настроить") + 12;
            right -= removeWidth;
            this.buttonList.add(new GuiButton(300 + row, right, y + 6, removeWidth, 20, "Удалить"));
            right -= toggleWidth + 3;
            this.buttonList.add(new ToggleButton(200 + row, right, y + 6, toggleWidth, placement.enabled));
            right -= configWidth + 3;
            this.buttonList.add(new GuiButton(100 + row, right, y + 6, configWidth, 20, "Настроить"));
        }
        String loaded = "Загруженные схемы";
        this.buttonList.add(new FooterButton(1, 12, this.height - 26, this.fontRenderer.getStringWidth(loaded) + 30, loaded, 102, 14));
        String main = "Главное меню";
        this.buttonList.add(new GuiButton(2, this.width - this.fontRenderer.getStringWidth(main) - 30, this.height - 26, this.fontRenderer.getStringWidth(main) + 20, 20, main));
    }

    @Override protected void actionPerformed(GuiButton button) {
        List<Placement> placements = LegacyLitematica.placements.getPlacements();
        int first = this.page * this.rows;
        if (button.id == 1) { this.mc.displayGuiScreen(new GuiLoadedSchematics(this.parent == null ? new GuiMainMenuLegacy() : this.parent)); return; }
        if (button.id == 2) { this.mc.displayGuiScreen(this.parent == null ? new GuiMainMenuLegacy() : this.parent); return; }
        int index = first + (button.id % 100);
        if (index < 0 || index >= placements.size()) return;
        if (button.id >= 100 && button.id < 200) {
            LegacyLitematica.placements.setSelectedIndex(index);
            this.mc.displayGuiScreen(new GuiPlacementSettings(this, placements.get(index)));
            return;
        }
        if (button.id >= 200 && button.id < 300) {
            LegacyLitematica.placements.select(placements.get(index));
            placements.get(index).enabled = !placements.get(index).enabled;
            LegacyLitematica.placements.save();
        } else if (button.id >= 300 && button.id < 400) {
            if (!placements.get(index).locked || isShiftKeyDown()) LegacyLitematica.placements.remove(index);
        }
        this.initGui();
    }

    @Override protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseX < buttonStartX()) {
            int row = (mouseY - LIST_Y) / ROW_HEIGHT;
            int index = this.page * this.rows + row;
            if (mouseY >= LIST_Y && row >= 0 && row < this.rows && index < LegacyLitematica.placements.getPlacements().size()) {
                LegacyLitematica.placements.setSelectedIndex(index);
            }
        }
    }
    @Override public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            int pages = pageCount();
            if (wheel < 0 && this.page + 1 < pages) this.page++;
            if (wheel > 0 && this.page > 0) this.page--;
            this.initGui();
        }
    }
    private int pageCount() { return Math.max(1, (LegacyLitematica.placements.getPlacements().size() + this.rows - 1) / this.rows); }
    private int buttonStartX() {
        int remove = this.fontRenderer.getStringWidth("Удалить") + 12;
        int toggle = this.fontRenderer.getStringWidth("Голограмма: Выкл") + 12;
        int config = this.fontRenderer.getStringWidth("Настроить") + 12;
        return this.width - 18 - remove - 3 - toggle - 3 - config;
    }

    @Override public void drawScreen(int mouseX, int mouseY, float tick) {
        this.drawWorldBackground(0);
        this.drawString(this.fontRenderer, "Litematica v0.1.0 => Управление голограммами", 22, 10, 0xFFFFFF);
        List<Placement> placements = LegacyLitematica.placements.getPlacements();
        int first = this.page * this.rows;
        int rowWidth = this.width - LIST_X - 14;
        for (int row = 0; row < this.rows && first + row < placements.size(); row++) {
            int index = first + row, y = LIST_Y + row * ROW_HEIGHT;
            Placement placement = placements.get(index);
            int color = (row & 1) == 0 ? 0xB0303030 : 0xB0101010;
            if (LegacyLitematica.placements.getSelectedIndex() == index || mouseY >= y && mouseY < y + ROW_HEIGHT) color = 0xB0707070;
            drawRect(LIST_X, y, LIST_X + rowWidth, y + ROW_HEIGHT - 1, color);
            if (LegacyLitematica.placements.getSelectedIndex() == index) {
                drawRect(LIST_X, y, LIST_X + rowWidth, y + 1, 0xFFE0E0E0);
                drawRect(LIST_X, y + ROW_HEIGHT - 2, LIST_X + rowWidth, y + ROW_HEIGHT - 1, 0xFFE0E0E0);
            }
            this.mc.renderEngine.bindTexture(WIDGETS);
            // Icons.FILE_ICON_LITEMATIC / FILE_ICON_SCHEMATIC from source.
            GL11.glColor4f(1.0F,1.0F,1.0F,1.0F);
            drawTexturedModalRect(LIST_X + 4, y + 10, 144, SchematicGuiIcons.fileIconV(placement.file), 12, 12);
            int textColor = placement.enabled ? 0xFF55FF55 : 0xFFFF5555;
            this.drawString(this.fontRenderer, placement.getDisplayName(), LIST_X + 22, y + 13, textColor);
        }
        drawScrollbar();
        super.drawScreen(mouseX, mouseY, tick);
    }
    private void drawScrollbar() {
        int pages = pageCount();
        if (pages <= 1) return;
        int x = this.width - 11, y = LIST_Y, h = this.rows * ROW_HEIGHT - 1;
        drawRect(x, y, x + 6, y + h, 0xFF555555);
        int thumb = Math.max(16, h / pages);
        int top = y + (h - thumb) * this.page / Math.max(1, pages - 1);
        drawRect(x + 1, top, x + 5, top + thumb, 0xFFE0E0E0);
    }

    @Override protected void keyTyped(char character, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) { this.mc.displayGuiScreen(this.parent == null ? new GuiMainMenuLegacy() : this.parent); return; }
        super.keyTyped(character, keyCode);
    }
    @Override public boolean doesGuiPauseGame() { return false; }

    private static final class ToggleButton extends GuiButton {
        private final boolean enabledPlacement;
        ToggleButton(int id, int x, int y, int width, boolean enabledPlacement) {
            super(id, x, y, width, 20, ""); this.enabledPlacement = enabledPlacement;
        }
        @Override public void drawButton(Minecraft minecraft, int mouseX, int mouseY) {
            super.drawButton(minecraft, mouseX, mouseY);
            if (!this.drawButton) return;
            String pre = "Голограмма: ";
            int x = this.xPosition + 5;
            minecraft.fontRenderer.drawStringWithShadow(pre, x, this.yPosition + 6, 0xFFFFFF);
            minecraft.fontRenderer.drawStringWithShadow(this.enabledPlacement ? "Вкл" : "Выкл", x + minecraft.fontRenderer.getStringWidth(pre), this.yPosition + 6, this.enabledPlacement ? 0xFF55FF55 : 0xFFFF5555);
        }
    }
    private static final class FooterButton extends GuiButton {
        private final String label; private final int u, v;
        FooterButton(int id, int x, int y, int width, String label, int u, int v) { super(id, x, y, width, 20, ""); this.label=label; this.u=u; this.v=v; }
        @Override public void drawButton(Minecraft minecraft, int mouseX, int mouseY) {
            super.drawButton(minecraft, mouseX, mouseY);
            minecraft.renderEngine.bindTexture(WIDGETS);
            drawTexturedModalRect(this.xPosition + 6, this.yPosition + 3, this.u + 14, this.v, 14, 14);
            minecraft.fontRenderer.drawStringWithShadow(this.label, this.xPosition + 25, this.yPosition + 6, 0xFFFFFF);
        }
    }
}
