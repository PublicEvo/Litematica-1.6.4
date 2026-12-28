package fi.dy.masa.litematica.legacy.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;

public final class GuiToolHelp extends GuiScreen {
    private final GuiScreen parent;
    public GuiToolHelp(GuiScreen parent){this.parent=parent;}
    @Override public void initGui(){this.buttonList.clear();this.buttonList.add(new GuiButton(1,this.width/2-75,this.height-35,150,20,"Back"));}
    @Override protected void actionPerformed(GuiButton b){this.mc.displayGuiScreen(this.parent);}
    @Override public void drawScreen(int mx,int my,float tick){this.drawDefaultBackground();this.drawCenteredString(this.fontRenderer,"Litematica Tool",this.width/2,24,0xFFFFFF);this.drawCenteredString(this.fontRenderer,"Hold a stick and right-click a block to move the selected placement.",this.width/2,55,0xFFFFFF);this.drawCenteredString(this.fontRenderer,"Sneak + right-click: rotate selected placement. Control + right-click: mirror it.",this.width/2,70,0xFFFFFF);this.drawCenteredString(this.fontRenderer,"M then P = placements; M then V = verifier; M then C = configuration.",this.width/2,100,0xA0A0A0);super.drawScreen(mx,my,tick);}
    @Override public boolean doesGuiPauseGame(){return false;}
    @Override protected void keyTyped(char character,int keyCode){if(keyCode==Keyboard.KEY_ESCAPE){this.mc.displayGuiScreen(this.parent);return;}super.keyTyped(character,keyCode);}
}
