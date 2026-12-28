package fi.dy.masa.litematica.legacy.client;

import org.lwjgl.input.Keyboard;
import net.minecraft.client.gui.GuiScreen;

/** Placeholder page kept available while the region manager is being ported. */
public final class GuiAreaSelectionManager extends GuiScreen {
    private final GuiScreen parent;
    public GuiAreaSelectionManager(GuiScreen parent){this.parent=parent;}
    @Override public void initGui(){this.buttonList.clear();}
    @Override public void drawScreen(int mx,int my,float tick){this.drawWorldBackground(0);this.drawString(this.fontRenderer,"Litematica => Менеджер регионов",22,10,0xFFFFFF);}
    @Override protected void keyTyped(char c,int k){if(k==Keyboard.KEY_ESCAPE){this.mc.displayGuiScreen(this.parent);return;}super.keyTyped(c,k);}
    @Override public boolean doesGuiPauseGame(){return false;}
}
