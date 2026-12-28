package fi.dy.masa.litematica.legacy.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import fi.dy.masa.litematica.legacy.LegacyConfig;
import fi.dy.masa.litematica.legacy.LegacyLitematica;
import fi.dy.masa.litematica.legacy.Placement;

public final class GuiVerifier extends GuiScreen {
    private final GuiScreen parent;
    public GuiVerifier(GuiScreen parent){this.parent=parent;}
    @Override public void initGui(){this.buttonList.clear();int x=this.width/2-150;this.buttonList.add(new GuiButton(1,x,70,300,20,"Verifier overlay: "+(LegacyConfig.verifierOverlay?"ON":"OFF")));this.buttonList.add(new GuiButton(2,x,94,300,20,"Configure colours and rendering"));this.buttonList.add(new GuiButton(3,x,130,145,20,"Show correct: "+(LegacyConfig.verifierCorrectBlocks?"ON":"OFF")));this.buttonList.add(new GuiButton(4,x+155,130,145,20,"Done"));}
    @Override protected void actionPerformed(GuiButton b){if(b.id==1){LegacyConfig.verifierOverlay=!LegacyConfig.verifierOverlay;LegacyConfig.save();this.initGui();}else if(b.id==2)this.mc.displayGuiScreen(new GuiLegacyConfig(this));else if(b.id==3){LegacyConfig.verifierCorrectBlocks=!LegacyConfig.verifierCorrectBlocks;LegacyConfig.save();this.initGui();}else this.mc.displayGuiScreen(this.parent);}
    @Override public void drawScreen(int mx,int my,float tick){this.drawDefaultBackground();this.drawCenteredString(this.fontRenderer,"Schematic Verifier",this.width/2,15,0xFFFFFF);int y=38,total=0,enabled=0;for(Placement p:LegacyLitematica.placements.getPlacements()){total+=p.data.blocks.size();if(p.enabled)enabled++;}this.drawCenteredString(this.fontRenderer,"Enabled placements: "+enabled+"    Expected non-air blocks: "+total,this.width/2,y,0xA0A0A0);this.drawCenteredString(this.fontRenderer,"Blue = missing, red = wrong; optional green = correct",this.width/2,y+14,0xA0A0A0);super.drawScreen(mx,my,tick);}
    @Override public boolean doesGuiPauseGame(){return false;}
    @Override protected void keyTyped(char character,int keyCode){if(keyCode==Keyboard.KEY_ESCAPE){this.mc.displayGuiScreen(this.parent);return;}super.keyTyped(character,keyCode);}
}
