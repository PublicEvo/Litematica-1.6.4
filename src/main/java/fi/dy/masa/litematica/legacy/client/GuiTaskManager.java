package fi.dy.masa.litematica.legacy.client;

import org.lwjgl.input.Keyboard;
import net.minecraft.client.gui.GuiScreen;

/** Placeholder page kept available while the task manager is being ported. */
public final class GuiTaskManager extends GuiScreen {
    private final GuiScreen parent; public GuiTaskManager(GuiScreen parent){this.parent=parent;}
    @Override public void initGui(){buttonList.clear();}
    @Override public void drawScreen(int mx,int my,float tick){drawWorldBackground(0);drawString(fontRenderer,"Litematica => Диспетчер задач",22,10,0xFFFFFF);}
    @Override protected void keyTyped(char c,int k){if(k==Keyboard.KEY_ESCAPE){mc.displayGuiScreen(parent);return;}super.keyTyped(c,k);}
    @Override public boolean doesGuiPauseGame(){return false;}
}
