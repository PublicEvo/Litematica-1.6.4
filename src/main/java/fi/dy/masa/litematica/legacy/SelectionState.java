package fi.dy.masa.litematica.legacy;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Properties;

/** Persistent two-corner area selection used by the 1.6 tool and area GUIs. */
public final class SelectionState {
    private final File file;
    public boolean firstSet, secondSet;
    public int x1, y1, z1, x2, y2, z2;
    public SelectionState(File file) { this.file = file; }
    public void load() {
        if (!file.isFile()) return;
        Properties p=new Properties();
        try { FileInputStream in=new FileInputStream(file);p.load(in);in.close();
            firstSet=Boolean.parseBoolean(p.getProperty("firstSet","false"));secondSet=Boolean.parseBoolean(p.getProperty("secondSet","false"));
            x1=value(p,"x1");y1=value(p,"y1");z1=value(p,"z1");x2=value(p,"x2");y2=value(p,"y2");z2=value(p,"z2");
        } catch(Exception ignored) { }
    }
    public void save() { Properties p=new Properties();p.setProperty("firstSet",String.valueOf(firstSet));p.setProperty("secondSet",String.valueOf(secondSet));p.setProperty("x1",String.valueOf(x1));p.setProperty("y1",String.valueOf(y1));p.setProperty("z1",String.valueOf(z1));p.setProperty("x2",String.valueOf(x2));p.setProperty("y2",String.valueOf(y2));p.setProperty("z2",String.valueOf(z2));try{FileOutputStream out=new FileOutputStream(file);p.store(out,"Litematica Legacy area selection");out.close();}catch(Exception ignored){} }
    public void setFirst(int x,int y,int z){x1=x;y1=y;z1=z;firstSet=true;save();}
    public void setSecond(int x,int y,int z){x2=x;y2=y;z2=z;secondSet=true;save();}
    public void clear(){firstSet=false;secondSet=false;save();}
    public int minX(){return Math.min(x1,x2);} public int minY(){return Math.min(y1,y2);} public int minZ(){return Math.min(z1,z2);}
    public int maxX(){return Math.max(x1,x2);} public int maxY(){return Math.max(y1,y2);} public int maxZ(){return Math.max(z1,z2);}
    private static int value(Properties p,String key){try{return Integer.parseInt(p.getProperty(key,"0"));}catch(Exception e){return 0;}}
}
