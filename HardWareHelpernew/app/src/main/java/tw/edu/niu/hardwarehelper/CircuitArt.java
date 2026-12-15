package tw.edu.niu.hardwarehelper;

import android.graphics.*;

/** Self-contained, resolution-independent component drawings rendered to bitmaps. */
final class CircuitArt {
    private static final int INK=0xFF303030, BLUE=0xFF54789C, METAL=0xFFA4A4A4;
    private static final String[] NAMES={"電阻","可變電阻","電解電容","整流二極體","發光二極體","NPN電晶體","指撥開關","電池"};
    private final Canvas c;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private CircuitArt(Canvas canvas){c=canvas;p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
    private void fill(int color){p.setColor(color);p.setStyle(Paint.Style.FILL);p.setPathEffect(null);}
    private void stroke(int color,float w){p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w);p.setPathEffect(null);}
    private void line(float... xy){Path path=new Path();path.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);c.drawPath(path,p);}
    private void rect(float l,float t,float r,float b,float rad,int color){fill(color);c.drawRoundRect(l,t,r,b,rad,rad,p);}
    private void oval(float l,float t,float r,float b,int color){fill(color);c.drawOval(l,t,r,b,p);}
    private void text(String t,float x,float y,float size,int color){fill(color);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));p.setTextSize(size);c.drawText(t,x,y,p);}
    private void arrow(float x,float y,float ex,float ey){line(x,y,ex,ey);double a=Math.atan2(ey-y,ex-x);line(ex-8*(float)Math.cos(a-.55),ey-8*(float)Math.sin(a-.55),ex,ey,ex-8*(float)Math.cos(a+.55),ey-8*(float)Math.sin(a+.55));}
    private void zig(){line(12,70,36,70,42,57,54,83,66,57,78,83,90,57,102,83,114,57,120,70,148,70);}
    static Bitmap face(int id,boolean physical){Bitmap b=Bitmap.createBitmap(480,640,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.scale(2,2);CircuitArt a=new CircuitArt(c);a.rect(0,0,240,320,22,Color.WHITE);a.stroke(0xFFB8BFC5,1.5f);c.drawRoundRect(1,1,239,319,22,22,a.p);c.save();c.translate(8,physical?54:62);c.scale(1.4f,1.4f);if(physical)a.component(id);else a.symbol(id);c.restore();if(physical)a.text(NAMES[id],120,264,21,INK);return b;}
    static Bitmap back(){Bitmap b=Bitmap.createBitmap(480,640,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.scale(2,2);CircuitArt a=new CircuitArt(c);a.rect(0,0,240,320,22,0xFFDFEAF5);a.stroke(0xFF94AEC8,2.5f);c.drawRoundRect(14,14,226,306,13,13,a.p);a.mark();return b;}
    static Bitmap icon(){Bitmap b=Bitmap.createBitmap(480,360,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.scale(2,2);c.translate(0,-83);new CircuitArt(c).mark();return b;}
    private void mark(){stroke(BLUE,3);line(48,100,76,100,82,90,94,110,106,90,118,110,130,90,142,110,148,100,192,100,192,200,132,200);line(108,200,48,200,48,100);line(108,180,108,220);line(132,180,132,220);text("CIRCUIT",120,258,17,BLUE);}
    private void symbol(int id){stroke(INK,2.3f);switch(id){
        case 0: zig();break;
        case 1: zig();arrow(78,18,78,76);break;
        case 2: line(12,70,72,70);line(72,43,72,97);Path cap=new Path();cap.moveTo(90,43);cap.quadTo(76,70,90,97);c.drawPath(cap,p);line(83,70,148,70);line(49,44,61,44);line(55,38,55,50);break;
        case 3: case 4: line(12,70,58,70);line(58,50,94,70,58,90,58,50);line(94,50,94,90);line(94,70,148,70);if(id==4){arrow(74,42,94,22);arrow(94,44,114,24);}break;
        case 5: c.drawCircle(82,70,43,p);line(12,70,61,70);line(61,40,61,100);line(61,54,105,30,105,12);line(61,86,105,110,105,128);arrow(78,95,99,107);break;
        case 6: p.setPathEffect(new DashPathEffect(new float[]{4,4},0));c.drawRoundRect(30,15,130,125,3,3,p);p.setPathEffect(null);for(int y:new int[]{30,57,84,111}){line(12,y,49,y);line(111,y,148,y);line(55,y,103,y-12);c.drawCircle(52,y,3,p);c.drawCircle(108,y,3,p);}break;
        case 7: line(12,70,49,70);for(int x:new int[]{49,80,111}){line(x,40,x,100);line(x+15,53,x+15,87);}line(126,70,148,70);line(25,43,35,43);line(30,38,30,48);line(135,43,145,43);break;
    }}
    private void component(int id){switch(id){
        case 0: stroke(METAL,3);line(10,65,150,65);rect(35,50,125,80,10,0xFFD9C29C);int[] bands={0xFF854525,0xFF262626,0xFFC43D36,0xFFB49B49};for(int i=0;i<4;i++)rect(45+i*21,50,52+i*21,80,0,bands[i]);break;
        case 1: stroke(METAL,5);for(int x:new int[]{55,80,105})line(x,83,x,109);rect(40,53,120,88,5,0xFF986A43);oval(40,39,120,67,0xFFB8B9B9);rect(66,15,94,55,3,0xFFBFC1C3);stroke(0xFF8B8B8B,1);for(int x:new int[]{71,77,83,89})line(x,19,x,49);oval(66,10,94,20,0xFFD9DADB);break;
        case 2: stroke(METAL,3);line(69,92,69,119);line(92,92,92,110);rect(51,26,109,98,5,0xFF30343A);rect(92,30,104,93,0,0xFFB6B9BE);for(int y:new int[]{44,63,82})text("−",98,y,12,0xFF555555);oval(51,16,109,36,0xFFC8CBCF);stroke(0xFF92959A,1);line(65,26,95,26);line(80,20,80,32);text("100µF",70,59,10,Color.WHITE);text("25V",70,73,10,Color.WHITE);break;
        case 3: stroke(METAL,3);line(10,65,150,65);rect(37,50,123,80,4,INK);rect(105,50,115,80,0,0xFFC6C8CA);text("1N4007",70,69,11,Color.WHITE);break;
        case 4: stroke(METAL,4);line(69,82,69,121);line(91,82,91,107);fill(0xFFD84848);Path led=new Path();led.moveTo(53,77);led.lineTo(53,48);led.arcTo(53,21,107,75,180,180,false);led.lineTo(107,77);led.close();c.drawPath(led,p);rect(47,75,113,85,3,0xFFC83838);stroke(0xFFF19A9A,5);Path shine=new Path();shine.moveTo(62,49);shine.quadTo(63,33,76,29);c.drawPath(shine,p);break;
        case 5: stroke(METAL,3);for(int x:new int[]{59,80,101})line(x,81,x,116);fill(0xFF343434);Path tr=new Path();tr.moveTo(48,38);tr.quadTo(80,9,112,38);tr.lineTo(112,85);tr.lineTo(48,85);tr.close();c.drawPath(tr,p);rect(48,38,112,85,0,0xFF444444);text("2N3904",80,64,11,0xFFDDDDDD);break;
        case 6: for(int x:new int[]{35,65,95,125}){stroke(METAL,6);line(x,26,x,13);line(x,103,x,116);}rect(16,25,144,104,4,0xFFBC3838);text("ON",29,39,10,Color.WHITE);for(int i=0;i<4;i++){int x=35+30*i;rect(x-9,45,x+9,81,2,0xFF752323);rect(x-8,63,x+8,80,1,0xFFF6F3E9);text(String.valueOf(i+1),x,95,11,Color.WHITE);}break;
        case 7: rect(48,19,67,30,3,0xFFB9BBBE);rect(90,15,114,30,4,0xFFB9BBBE);rect(36,29,124,122,6,0xFF34373C);rect(36,29,124,53,4,0xFFC5A16A);text("+",58,46,13,INK);text("−",102,46,13,INK);text("9V",80,91,28,Color.WHITE);break;
    }}
}
