package fi.dy.masa.litematica.legacy.client;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ResourceLocation;
import fi.dy.masa.litematica.legacy.LegacyLitematica;
import fi.dy.masa.litematica.legacy.Placement;

/** Counterpart of the modern loaded-schematic manager, backed by legacy placement source files. */
public final class GuiLoadedSchematics extends GuiScreen {
    private static final ResourceLocation WIDGETS = new ResourceLocation("litematica", "textures/gui/gui_widgets.png");
    private static final int LIST_Y = 55, ROW_H = 33;
    private final GuiScreen parent;
    private final List<File> files = new ArrayList<File>();
    private int page, rows;

    public GuiLoadedSchematics(GuiScreen parent) { this.parent = parent; }
    @Override public void initGui() {
        refreshFiles();
        buttonList.clear();
        rows = Math.max(1, (height - LIST_Y - 42) / ROW_H);
        if (page * rows >= files.size() && page > 0) page--;
        int first = page * rows;
        for (int row = 0; row < rows && first + row < files.size(); ++row) {
            int y = LIST_Y + row * ROW_H, right = width - 28;
            right = addRowButton(400 + row, right, y, "Выгрузить");
            right = addRowButton(300 + row, right, y, "Перезагрузить");
            right = addRowButton(200 + row, right, y, "Сохранить в файл");
            addRowButton(100 + row, right, y, "Создать голограмму");
        }
        buttonList.add(new FooterIconButton(1, 12, height - 26, "Загрузить схему", 102, 28));
        buttonList.add(new FooterIconButton(2, 142, height - 26, "Размещённые голограммы", 102, 42));
        buttonList.add(new GuiButton(3, width - 135, height - 26, 125, 20, "Главное меню"));
    }
    private int addRowButton(int id, int right, int y, String text) {
        int w = fontRenderer.getStringWidth(text) + 14;
        right -= w; buttonList.add(new GuiButton(id, right, y + 6, w, 20, text));
        return right - 3;
    }
    private void refreshFiles() {
        files.clear();
        for (Placement placement : LegacyLitematica.placements.getPlacements()) if (!files.contains(placement.file)) files.add(placement.file);
    }
    @Override protected void actionPerformed(GuiButton button) {
        if (button.id == 1) { mc.displayGuiScreen(new GuiSchematicBrowser(this)); return; }
        if (button.id == 2) { mc.displayGuiScreen(new GuiPlacementList(parent)); return; }
        if (button.id == 3) { mc.displayGuiScreen(parent == null ? new GuiMainMenuLegacy() : parent); return; }
        int index = page * rows + button.id % 100;
        if (index < 0 || index >= files.size()) return;
        File file = files.get(index);
        try {
            if (button.id >= 100 && button.id < 200) {
                Placement placement = LegacyLitematica.placements.add(file);
                if (mc.thePlayer != null) { placement.x=(int)Math.floor(mc.thePlayer.posX); placement.y=(int)Math.floor(mc.thePlayer.posY); placement.z=(int)Math.floor(mc.thePlayer.posZ); LegacyLitematica.placements.save(); }
            } else if (button.id >= 200 && button.id < 300) {
                mc.displayGuiScreen(new GuiLoadedSchematicSave(this, file)); return;
            } else if (button.id >= 300 && button.id < 400) {
                LegacyLitematica.placements.load();
            } else if (button.id >= 400) {
                for (int i = LegacyLitematica.placements.getPlacements().size() - 1; i >= 0; --i)
                    if (LegacyLitematica.placements.getPlacements().get(i).file.equals(file)) LegacyLitematica.placements.remove(i);
            }
        } catch (IOException ignored) {}
        initGui();
    }
    @Override public void drawScreen(int mouseX, int mouseY, float partialTick) {
        drawWorldBackground(0);
        drawString(fontRenderer, "Litematica v0.1.0 => Управление загруженными схемами", 22, 10, 0xFFFFFF);
        int first = page * rows;
        for (int row = 0; row < rows && first + row < files.size(); ++row) {
            File file = files.get(first + row); int y = LIST_Y + row * ROW_H;
            int color = (row & 1) == 0 ? 0xA8303030 : 0xA8101010;
            if (mouseY >= y && mouseY < y + ROW_H) color = 0xA8606060;
            drawRect(14, y, width - 14, y + ROW_H - 1, color);
            GL11.glColor4f(1F,1F,1F,1F); mc.renderEngine.bindTexture(WIDGETS);
            drawTexturedModalRect(19, y + 10, 144, SchematicGuiIcons.fileIconV(file), 12, 12);
            drawString(fontRenderer, baseName(file), 37, y + 13, 0xFFFFFF);
        }
        if (files.isEmpty()) drawCenteredString(fontRenderer, "Нет загруженных схем. Нажмите «Загрузить схему».", width / 2, 75, 0xA0A0A0);
        drawScrollbar();
        super.drawScreen(mouseX, mouseY, partialTick);
    }
    private String baseName(File file) { String n=file.getName(); int dot=n.lastIndexOf('.'); return dot > 0 ? n.substring(0,dot) : n; }
    private void drawScrollbar() {
        int pages=Math.max(1,(files.size()+rows-1)/rows); if(pages<=1)return;
        int x=width-11, h=rows*ROW_H-1; drawRect(x,LIST_Y,x+6,LIST_Y+h,0xFF555555);
        int thumb=Math.max(16,h/pages), top=LIST_Y+(h-thumb)*page/Math.max(1,pages-1); drawRect(x+1,top,x+5,top+thumb,0xFFE0E0E0);
    }
    @Override public void handleMouseInput() {
        super.handleMouseInput(); int wheel=Mouse.getEventDWheel(), pages=Math.max(1,(files.size()+rows-1)/rows);
        if(wheel<0&&page+1<pages){page++;initGui();} if(wheel>0&&page>0){page--;initGui();}
    }
    @Override protected void keyTyped(char c,int key){if(key==Keyboard.KEY_ESCAPE){mc.displayGuiScreen(parent);return;}super.keyTyped(c,key);}
    @Override public boolean doesGuiPauseGame(){return false;}

    private static final class FooterIconButton extends GuiButton {
        private final String label; private final int u,v;
        FooterIconButton(int id,int x,int y,String label,int u,int v){super(id,x,y,0,20,"");this.label=label;this.u=u;this.v=v;this.width=net.minecraft.client.Minecraft.getMinecraft().fontRenderer.getStringWidth(label)+30;}
        @Override public void drawButton(net.minecraft.client.Minecraft m,int mx,int my){super.drawButton(m,mx,my);if(!drawButton)return;GL11.glColor4f(1F,1F,1F,1F);m.renderEngine.bindTexture(WIDGETS);drawTexturedModalRect(xPosition+7,yPosition+3,u+14,v,14,14);m.fontRenderer.drawStringWithShadow(label,xPosition+27,yPosition+6,0xFFFFFF);}
    }
}
