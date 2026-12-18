import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.zip.GZIPInputStream;

public final class Hannya extends JPanel {
    private static final int GRID = 128, CELL = 8, SIZE = GRID * CELL;
    private static final int SCENES = 12, FPS = 30;
    private static final double DURATION = 13.0;
    private static final double STORY_DURATION = 21.5;
    private static final double[] SCENE_TIME = {0,1.8,3.5,5.25,7.15,9.05,11.0,12.85,14.2,15.65,17.15,18.8};
    private static final double[] FAST_TIME = {0,0.65,1.38,2.18,3.05,3.85,4.75,5.65,6.50,7.45,8.45,9.75};
    private static final String RAMP = "  .,:;-=+*#%@";
    private static final Color BG = new Color(5, 4, 8);
    private static final Font FONT = new Font(Font.MONOSPACED, Font.BOLD, 10);
    private static final int[] GOLD = {244,174,58};

    private enum Style { ASCII, POINTILLISM, SAND }
    private final byte[][] scenes = new byte[SCENES][];
    private Style style = Style.ASCII;
    private boolean colored = true, paused = false;
    private long started = System.nanoTime(), pausedNanos = 0;
    private JFrame window;
    private boolean fullScreen = false;
    private int screenshots = 0;
    private BufferedImage lastFrame;
    private int lastFrameId = -1;
    private volatile boolean exporting = false;

    public Hannya() throws IOException {
        setBackground(BG);
        setOpaque(true);
        setFocusable(true);
        setPreferredSize(new Dimension(SIZE, SIZE));
        for (int i = 0; i < SCENES; ++i) {
            String resource = String.format("/assets/frame_%02d.rgb.gz", i);
            try (InputStream stream = getClass().getResourceAsStream(resource)) {
                if (stream == null) throw new IOException("Recurso não encontrado: " + resource + " — recompile usando compilar.ps1");
                try (GZIPInputStream gz = new GZIPInputStream(stream)) {
                    scenes[i] = gz.readAllBytes();
                    if (scenes[i].length != GRID * GRID * 3)
                        throw new IOException("Mapa incompleto: " + resource);
                }
            }
        }
        action("1", "ascii", () -> setStyle(Style.ASCII));
        action("2", "points", () -> setStyle(Style.POINTILLISM));
        action("3", "sand", () -> setStyle(Style.SAND));
        action("C", "colors", () -> { colored = !colored; invalidateFrame(); updateTitle(); repaint(); });
        action("SPACE", "pause", () -> { if (paused) { started = System.nanoTime() - pausedNanos; paused = false; }
            else { pausedNanos = System.nanoTime() - started; paused = true; } repaint(); });
        action("R", "restart", () -> { started = System.nanoTime(); paused = false; invalidateFrame(); });
        action("S", "save", () -> saveScreenshot());
        action("E", "export", () -> exportFromWindow());
        action("F11", "fullscreen", () -> toggleFullscreen());
        action("ESCAPE", "exitfullscreen", () -> { if (fullScreen) toggleFullscreen(); });
    }
    private void action(String stroke, String name, Runnable run) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(stroke), name);
        getActionMap().put(name, new AbstractAction() { @Override public void actionPerformed(ActionEvent e) { run.run(); } });
    }
    private void setStyle(Style value) { style = value; invalidateFrame(); updateTitle(); repaint(); }
    private void invalidateFrame() { lastFrameId = -1; lastFrame = null; }
    private void updateTitle() { if (window != null) window.setTitle("HANNYA — The Shape of Sorrow | " + style.name()
        + (colored ? " • Color" : " • Monochrome") + " | 1/2/3 style • C color • S PNG • E export"); }
    private static double clamp(double v) { return Math.max(0, Math.min(1, v)); }
    private static double ease(double x) { x = clamp(x); return x*x*(3-2*x); }
    private static int u(byte b) { return b & 255; }
    private static double hash(double v) { double n = Math.sin(v*127.1+78.233)*43758.5453; return n-Math.floor(n); }
    private double time() { return (paused ? pausedNanos : System.nanoTime()-started)/1_000_000_000.0; }

    private static double narrativeTime(double playbackSeconds) {
        double t=Math.max(0,Math.min(DURATION-0.00001,playbackSeconds));
        for(int i=0;i<SCENES;i++) {
            double end=i==SCENES-1?DURATION:FAST_TIME[i+1];
            if(t<=end || i==SCENES-1) {
                double startStory=SCENE_TIME[i];
                double endStory=i==SCENES-1?STORY_DURATION:SCENE_TIME[i+1];
                return startStory+(endStory-startStory)*((t-FAST_TIME[i])/(end-FAST_TIME[i]));
            }
        }
        return STORY_DURATION;
    }

    public BufferedImage render(double inputSeconds, Style chosen, boolean inColor) {
        double t = narrativeTime(inputSeconds);
        int a = 0;
        for (int i = 0; i < SCENES-1; i++) { if (t >= SCENE_TIME[i+1]) a=i+1; }
        int b = Math.min(SCENES-1, a+1);
        double mix = (a == b) ? 0 : ease((t-SCENE_TIME[a])/(SCENE_TIME[b]-SCENE_TIME[a]));
        byte[] srcA = scenes[a], srcB = scenes[b];
        double visibility = (0.30+0.70*ease(t / 0.75)) * (1.0-ease((t-20.05)/1.42));
        BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(BG);
        g.fillRect(0,0,SIZE,SIZE);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(FONT);
        for (int y = 0; y < GRID; y++) {
            for (int x = 0; x < GRID; x++) {
                int idx = 3*(y*GRID+x);
                int r=(int)((u(srcA[idx])*(1-mix)+u(srcB[idx])*mix)*visibility);
                int gg=(int)((u(srcA[idx+1])*(1-mix)+u(srcB[idx+1])*mix)*visibility);
                int bl=(int)((u(srcA[idx+2])*(1-mix)+u(srcB[idx+2])*mix)*visibility);
                int v=Math.max(r,Math.max(gg,bl));
                if (v < 13) continue;
                if (!inColor) { int gray=(int)(0.28*r+0.60*gg+0.12*bl); r=gg=bl=gray; }
                int x0=x*CELL, y0=y*CELL;
                if (chosen != Style.ASCII) {
                    double lift = chosen == Style.SAND ? 1.45 : 1.15;
                    r=(int)Math.min(255,r*lift); gg=(int)Math.min(255,gg*lift); bl=(int)Math.min(255,bl*lift);
                }
                g.setColor(new Color(Math.min(255,r),Math.min(255,gg),Math.min(255,bl)));
                if (chosen == Style.ASCII) {
                    double power = Math.pow(clamp(v / 255.0), 0.69);
                    int which=(int)Math.min(RAMP.length()-1, Math.round(power*(RAMP.length()-1)));
                    char c=RAMP.charAt(which);
                    if (c!=' ') g.drawString(String.valueOf(c), x0, y0+8);
                } else if (chosen == Style.POINTILLISM) {
                    double chance=clamp((v-12.0)/170.0);
                    if (hash(x*11+y*349+17) < chance) {
                        double radius=1.15+2.45*Math.pow(v/255.0,0.85);
                        int cx=x0+4+(int)(2.0*(hash(x*41+y*13)-0.5));
                        int cy=y0+4+(int)(2.0*(hash(x*33+y*29)-0.5));
                        int d=(int)Math.max(2,Math.round(radius*2));
                        g.fillOval(cx-d/2,cy-d/2,d,d);
                        if (v>170 && hash(x*75+y*17)>.4) g.fillOval(cx+3,cy-2,2,2);
                    }
                } else {
                    int count=(int)Math.round(1+5.0*clamp((v-10.0)/220.0));
                    for (int j=0;j<count;j++) {
                        double h=hash(x*21.7+y*156.1+j*67.3);
                        double k=hash(x*171.2+y*17.9+j*11.4);
                        int px=x0+Math.min(7,(int)(h*8));
                        int py=y0+Math.min(7,(int)(k*8));
                        int d=v>185 && j%3==0?2:1;
                        g.fillRect(px,py,d,d);
                    }
                }
            }
        }
        ambient(g,t,chosen,inColor,visibility);
        g.dispose();
        return image;
    }

    private void mark(Graphics2D g, Style chosen, int x, int y, Color color, int power, char c) {
        g.setColor(color);
        if (chosen==Style.ASCII) {
            g.drawString(String.valueOf(c),x,y);
        } else if (chosen==Style.POINTILLISM) {
            g.fillOval(x,y,Math.max(2,power),Math.max(2,power));
        } else {
            g.fillRect(x,y,1,1); g.fillRect(x+2,y+1,1,1); if (power>3)g.fillRect(x-2,y-1,1,1);
        }
    }
    private void ambient(Graphics2D g,double t,Style chosen,boolean inColor,double visibility) {
        for (int p=0;p<28;p++) {
            double phase=hash(p*11.78);
            double sx=(p%4==0?780:75)+hash(p*27.3)*185;
            double sy=(phase*1010 + t*(7.5+hash(p*41)*12))%1035;
            double x=sx+24*Math.sin(0.55*t+p*0.94);
            if(p%4==0) x=760+110*Math.sin(p*0.91+t*0.2);
            double strength=(0.35+0.55*hash(p*17+14))*visibility;
            int r=(int)(176*strength),gr=(int)(44*strength),bl=(int)(54*strength);
            if(!inColor)gr=r=bl=(int)(100*strength);
            Color c=new Color(Math.min(255,r),Math.min(255,gr),Math.min(255,bl));
            mark(g,chosen,(int)x,(int)sy,c,2+(p%3),p%4==0?'+':'.');
        }
        if(t>=15.8 && t<=20.7) {
            double k=clamp((t-15.8)/2.4);
            int x=710, y=(int)(576+178*k);
            int r=inColor?236:225, gr=inColor?216:225, bl=inColor?187:225;
            Color white=new Color((int)(r*visibility),(int)(gr*visibility),(int)(bl*visibility));
            for(int i=0;i<5;i++) {
                int yy=y-i*8;
                mark(g,chosen,x,yy,white,2,i==0?'*':':');
            }
        }
        if (t > 10.4 && t < 16.1) {
            double strength=ease((t-10.4)/1.3)*(1-ease((t-15.3)/.8));
            for (int eye=0;eye<2;eye++) {
                int x=eye==0?413:635;int y=501;
                double glow=0.55+0.45*Math.sin(t*2.7+eye*0.4);
                Color color=inColor?new Color((int)(245*strength*glow), (int)(186*strength*glow), (int)(75*strength*glow))
                    :new Color((int)(230*strength*glow),(int)(230*strength*glow),(int)(230*strength*glow));
                mark(g,chosen,x,y,color,3,'*');
            }
        }
    }

    private void toggleFullscreen() {
        if(window==null)return;
        fullScreen=!fullScreen;
        window.dispose();window.setUndecorated(fullScreen);
        if(fullScreen)window.setExtendedState(JFrame.MAXIMIZED_BOTH);
        else {window.setExtendedState(JFrame.NORMAL);window.setSize(940,940);window.setLocationRelativeTo(null);}
        window.setVisible(true);requestFocusInWindow();
    }
    private void saveScreenshot() {
        try {
            Files.createDirectories(Path.of("captures"));
            Path dest=Path.of("captures",String.format("HANNYA_%03d.png",++screenshots));
            ImageIO.write(render(time()%DURATION,style,colored),"png",dest.toFile());
            if(window!=null)JOptionPane.showMessageDialog(window,"Captura salva: "+dest.toAbsolutePath());
        }catch(Exception e){ if(window!=null)JOptionPane.showMessageDialog(window,e.toString()); }
    }
    private void exportFromWindow() {
        if(exporting)return;
        exporting=true;
        Style selected=style;boolean color=colored;
        new Thread(()->{
            try { export(Path.of("saida"),selected,color,FPS); }
            catch(Exception e) { SwingUtilities.invokeLater(()->JOptionPane.showMessageDialog(window,e.toString())); }
            finally {exporting=false;}
        },"HannyaExporter").start();
    }
    private static String styleName(Style mode){return switch(mode){case ASCII->"ASCII";case POINTILLISM->"Pontilhismo";case SAND->"Areia";};}
    private void export(Path dir,Style mode,boolean isColored,int fps) throws Exception {
        Files.createDirectories(dir);
        String base="HANNYA_"+styleName(mode)+(isColored?"_Color":"_Mono");
        Path png=dir.resolve(base+".png"),mp4=dir.resolve(base+".mp4"),gif=dir.resolve(base+".gif");
        ImageIO.write(render(6.3,mode,isColored),"png",png.toFile());
        ProcessBuilder pb=new ProcessBuilder("ffmpeg","-hide_banner","-loglevel","error","-y","-f","rawvideo",
            "-pix_fmt","rgb24","-s",SIZE+"x"+SIZE,"-r",Integer.toString(fps),"-i","pipe:0",
            "-an","-c:v","libx264","-preset","veryfast","-crf","21","-pix_fmt","yuv420p",mp4.toString());
        pb.redirectError(dir.resolve("ffmpeg.log").toFile());
        Process proc=pb.start();
        try(OutputStream stream=new BufferedOutputStream(proc.getOutputStream(),SIZE*3*2)) {
            byte[] rgb=new byte[SIZE*SIZE*3];
            int frames=(int)Math.round(DURATION*fps);
            for(int f=0;f<frames;f++) {
                BufferedImage image=render(f/(double)fps,mode,isColored);
                int n=0;
                for(int yy=0;yy<SIZE;yy++) for(int xx=0;xx<SIZE;xx++){
                    int pixel=image.getRGB(xx,yy);rgb[n++]=(byte)(pixel>>16);rgb[n++]=(byte)(pixel>>8);rgb[n++]=(byte)pixel;
                }
                stream.write(rgb);
                if(f%40==0)System.out.println("Exportando "+base+": "+f+"/"+frames);
            }
        }
        int result=proc.waitFor();
        if(result!=0)throw new IOException("FFmpeg retornou "+result+"; consulte "+dir.resolve("ffmpeg.log"));
        List<String> gifCmd=List.of("ffmpeg","-hide_banner","-loglevel","error","-y","-i",mp4.toString(),
            "-vf","fps=10,scale=640:-1:flags=lanczos,split[s0][s1];[s0]palettegen=max_colors=128[p];[s1][p]paletteuse=dither=bayer:bayer_scale=4",
            "-loop","0",gif.toString());
        Process gifProc=new ProcessBuilder(gifCmd).redirectError(dir.resolve("ffmpeg_gif.log").toFile()).start();
        if(gifProc.waitFor()!=0)throw new IOException("Erro ao converter GIF; o MP4 foi salvo em "+mp4);
        System.out.println("Concluído: "+png+", "+mp4+", "+gif);
    }
    private static Style parseStyle(String[] args) {
        for(int i=0;i<args.length-1;i++)if(args[i].equals("--style")) {
            return switch(args[i+1].toLowerCase(Locale.ROOT)) {
                case "ascii" -> Style.ASCII;
                case "dots","pontos","pontilhismo" -> Style.POINTILLISM;
                case "sand","areia" -> Style.SAND;
                default -> throw new IllegalArgumentException("Use ascii, pontilhismo ou areia");
            };
        }
        return Style.ASCII;
    }
    private static String option(String[] args,String name,String fallback){for(int i=0;i<args.length-1;i++)if(args[i].equals(name))return args[i+1];return fallback;}
    private void runWindow() {
        SwingUtilities.invokeLater(()->{
            window=new JFrame();window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            window.setContentPane(this);updateTitle();
            window.setSize(940,940);window.setLocationRelativeTo(null);window.setVisible(true);
            new javax.swing.Timer(33,event->repaint()).start();requestFocusInWindow();
        });
    }
    @Override protected void paintComponent(Graphics raw) {
        super.paintComponent(raw);
        Graphics2D g=(Graphics2D)raw.create();
        double ratio=Math.min(getWidth()/(double)SIZE,getHeight()/(double)SIZE);
        g.translate((getWidth()-SIZE*ratio)/2,(getHeight()-SIZE*ratio)/2);g.scale(ratio,ratio);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int frameId=(int)(Math.max(0,time()%DURATION)*FPS);
        if(lastFrame==null||lastFrameId!=frameId){lastFrame=render(frameId/(double)FPS,style,colored);lastFrameId=frameId;}
        g.drawImage(lastFrame,0,0,null);g.dispose();
    }
    public static void main(String[] args) throws Exception {
        boolean cli=Arrays.asList(args).contains("--preview")||Arrays.asList(args).contains("--all");
        if(cli)System.setProperty("java.awt.headless","true");
        Hannya app=new Hannya();
        Style mode=parseStyle(args);boolean color=!Arrays.asList(args).contains("--mono");
        if(Arrays.asList(args).contains("--preview")) {
            double t=Double.parseDouble(option(args,"--seconds","6.3"));
            Path dest=Path.of(option(args,"--out","preview.png"));
            if(dest.getParent()!=null)Files.createDirectories(dest.getParent());
            ImageIO.write(app.render(t,mode,color),"png",dest.toFile());
            System.out.println("Preview: "+dest.toAbsolutePath());
        }else if(Arrays.asList(args).contains("--all")) {
            int fps=Integer.parseInt(option(args,"--fps",Integer.toString(FPS)));
            app.export(Path.of(option(args,"--out","saida")),mode,color,fps);
        }else {app.style=mode;app.colored=color;app.runWindow();}
    }
}
