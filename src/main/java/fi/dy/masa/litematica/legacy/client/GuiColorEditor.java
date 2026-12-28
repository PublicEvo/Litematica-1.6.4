package fi.dy.masa.litematica.legacy.client;

import org.lwjgl.input.Keyboard;
import java.awt.Color;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;

/** Compact RGBA/HEX color editor used by the configuration color page. */
public final class GuiColorEditor extends GuiScreen {
    public interface Listener { void set(String value); }
    private final GuiScreen parent; private final String title; private final Listener listener; private GuiTextField hex; private int color; private int dragging=-1;
    public GuiColorEditor(GuiScreen parent,String title,String value,Listener listener){this.parent=parent;this.title=title;this.listener=listener;try{color=(int)Long.parseLong(value.substring(1),16);}catch(Exception e){color=0xFFFFFFFF;}}
    @Override public void initGui(){buttonList.clear();int x=width/2-240,y=height/2-165;hex=new GuiTextField(fontRenderer,x+215,y+267,150,18);hex.setMaxStringLength(9);hex.setText(format());buttonList.add(new GuiButton(1,x+375,y+266,86,20,"Готово"));}
    @Override protected void actionPerformed(GuiButton b){if(b.id==1){apply();mc.displayGuiScreen(parent);}}
    private void apply(){String v=hex.getText().trim();if(v.startsWith("#"))v=v.substring(1);try{color=(int)Long.parseLong(v,16);listener.set(String.format("#%08X",color));}catch(Exception ignored){}}
    private String format(){return String.format("#%08X",color);}
    @Override public void drawScreen(int mx,int my,float tick){drawWorldBackground(0);int x=width/2-240,y=height/2-165;drawRect(x,y,x+480,y+310,0xFFB0B0B0);drawRect(x+3,y+3,x+477,y+307,0xF0000000);drawString(fontRenderer,"Color Editor",x+16,y+16,0xFFFFFF);drawString(fontRenderer,title,x+16,y+34,0xA0A0A0);for(int yy=0;yy<180;yy++){int a=255-yy*255/180;drawRect(x+16,y+58+yy,x+186,y+59+yy,(a<<24)|((color>>16)&255)<<16|((color>>8)&255)<<8|(color&255));}drawRect(x+16,y+246,x+76,y+296,color|0xFF000000);String[] labels={"H","S","V","R","G","B","A"};for(int i=0;i<labels.length;i++){int yy=y+58+i*27;drawString(fontRenderer,labels[i]+":",x+205,yy+3,0xFFFFFF);drawSlider(x+250,yy,i);int value=component(i);String text=String.valueOf(value);drawRect(x+440,yy,x+472,yy+16,0xFFAAAAAA);drawRect(x+442,yy+2,x+470,yy+14,0xFF000000);fontRenderer.drawStringWithShadow(text,x+456-fontRenderer.getStringWidth(text)/2,yy+4,0xFFFFFF);}drawString(fontRenderer,"HEX:",x+165,y+271,0xFFFFFF);hex.drawTextBox();super.drawScreen(mx,my,tick);}
    private void drawSlider(int x,int y,int channel){for(int i=0;i<180;i++)drawRect(x+i,y,x+i+1,y+16,sliderColor(channel,i));drawRect(x,y,x+180,y+1,0xFFFFFFFF);drawRect(x,y+15,x+180,y+16,0xFFFFFFFF);int pos=x+component(channel)*179/maximum(channel);drawRect(pos-1,y-2,pos+2,y+18,0xFFFFFFFF);}
    private int sliderColor(int channel,int position){int value=position*maximum(channel)/179;int old=color;setComponent(channel,value);int result=color|0xFF000000;color=old;return result;}
    private int maximum(int channel){return channel==0?360:(channel<3?100:255);}
    private int component(int channel){float[] hsb=Color.RGBtoHSB((color>>16)&255,(color>>8)&255,color&255,null);if(channel==0)return Math.round(hsb[0]*360);if(channel==1)return Math.round(hsb[1]*100);if(channel==2)return Math.round(hsb[2]*100);return channel==3?(color>>16)&255:channel==4?(color>>8)&255:channel==5?color&255:(color>>>24)&255;}
    private void setComponent(int channel,int value){value=Math.max(0,Math.min(maximum(channel),value));if(channel<3){float[] hsb=Color.RGBtoHSB((color>>16)&255,(color>>8)&255,color&255,null);if(channel==0)hsb[0]=value/360F;else if(channel==1)hsb[1]=value/100F;else hsb[2]=value/100F;color=(color&0xFF000000)|(Color.HSBtoRGB(hsb[0],hsb[1],hsb[2])&0xFFFFFF);return;}if(channel==3)color=(color&0xFF00FFFF)|(value<<16);else if(channel==4)color=(color&0xFFFF00FF)|(value<<8);else if(channel==5)color=(color&0xFFFFFF00)|value;else color=(color&0x00FFFFFF)|(value<<24);}
    private boolean sliderAt(int mx,int my){int baseY=height/2-165+58;if(mx<width/2+10||mx>width/2+190)return false;int i=(my-baseY)/27;if(i<0||i>6||my<baseY+i*27||my>baseY+i*27+16)return false;dragging=i;setComponent(i,(mx-(width/2+10))*maximum(i)/179);hex.setText(format());return true;}
    @Override protected void mouseClicked(int x,int y,int b){super.mouseClicked(x,y,b);if(b==0&&sliderAt(x,y))return;hex.mouseClicked(x,y,b);}
    @Override protected void mouseClickMove(int x,int y,int button,long time){super.mouseClickMove(x,y,button,time);if(dragging>=0){int left=width/2+10;setComponent(dragging,(x-left)*maximum(dragging)/179);hex.setText(format());}}
    @Override protected void mouseMovedOrUp(int x,int y,int button){super.mouseMovedOrUp(x,y,button);if(button==0)dragging=-1;}
    @Override public void updateScreen(){hex.updateCursorCounter();}
    @Override protected void keyTyped(char c,int key){if(key==Keyboard.KEY_ESCAPE){mc.displayGuiScreen(parent);return;}if(key==Keyboard.KEY_RETURN){apply();mc.displayGuiScreen(parent);return;}if(hex.textboxKeyTyped(c,key))return;super.keyTyped(c,key);}
    @Override public boolean doesGuiPauseGame(){return false;}
}
