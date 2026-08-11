package work.djsoft;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.view.*;
import android.widget.Toast;
import java.io.IOException;
import java.util.Locale;

public class MainActivity extends Activity {
    private DJView view;
    private MediaPlayer player;
    private Uri currentUri;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(5,8,11));
        getWindow().setNavigationBarColor(Color.rgb(5,8,11));
        view = new DJView();
        setContentView(view);
    }

    private void pickAudio() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("audio/*");
        startActivityForResult(i, 900);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 900 && resultCode == RESULT_OK && data != null) {
            currentUri = data.getData();
            loadAudio(currentUri);
        }
    }

    private void loadAudio(Uri uri) {
        if (player != null) {
            try { player.release(); } catch(Exception ignored) {}
        }
        player = new MediaPlayer();
        try {
            player.setDataSource(this, uri);
            player.setOnPreparedListener(mp -> {
                view.durationMs = mp.getDuration();
                view.loaded = true;
                applyPlayback();
                view.invalidate();
                Toast.makeText(this, "Audio loaded", Toast.LENGTH_SHORT).show();
            });
            player.setOnCompletionListener(mp -> { view.playing=false; view.invalidate(); });
            player.prepareAsync();
        } catch(IOException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void togglePlay() {
        if (player == null || !view.loaded) { pickAudio(); return; }
        if (player.isPlaying()) { player.pause(); view.playing=false; }
        else { player.start(); view.playing=true; }
        view.invalidate();
    }

    private void applyPlayback() {
        if (player == null || !view.loaded) return;
        try {
            float pitchFactor = (float)Math.pow(2.0, view.pitchSemitones/12.0);
            PlaybackParams p = new PlaybackParams()
                    .setSpeed((float)view.speed)
                    .setPitch(pitchFactor)
                    .setAudioFallbackMode(PlaybackParams.AUDIO_FALLBACK_MODE_DEFAULT);
            player.setPlaybackParams(p);
        } catch(Exception ignored) {}
    }

    private void zeroPoint() {
        view.pitchSemitones = 0;
        view.speed = 1.0;
        view.grain = 80;
        view.body = 0;
        applyPlayback();
        view.invalidate();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if(player != null) player.release();
    }

    class DJView extends View {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint thin = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean loaded=false, playing=false, frozen=false;
        long durationMs=0;
        double pitchSemitones=0, speed=1.0;
        double grain=80, body=0;
        int sensitivity=1;
        RectF xy = new RectF(), phase = new RectF(), spectrum = new RectF(), wave = new RectF();
        RectF grainR = new RectF(), bodyR = new RectF(), zeroR = new RectF(), freezeR = new RectF();
        RectF openR = new RectF(), playR = new RectF(), fineR = new RectF(), normalR = new RectF(), fastR = new RectF();
        float lastX,lastY;
        int active=0;

        DJView() {
            super(MainActivity.this);
            setBackground(new ColorDrawable(Color.rgb(4,7,10)));
            p.setTypeface(Typeface.create("sans", Typeface.NORMAL));
            thin.setStrokeWidth(1f);
            thin.setColor(Color.rgb(25,45,55));
            setKeepScreenOn(true);
        }

        int C(String hex){ return Color.parseColor(hex); }
        void txt(Canvas c,String s,float x,float y,float size,int color){
            p.setStyle(Paint.Style.FILL); p.setColor(color); p.setTextSize(size); p.setTypeface(Typeface.create("sans",Typeface.NORMAL));
            c.drawText(s,x,y,p);
        }
        void box(Canvas c,RectF r,int fill,int stroke){
            p.setStyle(Paint.Style.FILL); p.setColor(fill); c.drawRoundRect(r,12,12,p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.5f); p.setColor(stroke); c.drawRoundRect(r,12,12,p);
        }
        void line(Canvas c,float x1,float y1,float x2,float y2,int color,float sw){
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sw); p.setColor(color); c.drawLine(x1,y1,x2,y2,p);
        }

        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            float W=getWidth(), H=getHeight();
            float pad=14, top=58, bottom=86;
            txt(c,"DJ SOFT",20,36,25,C("#E5E9EC"));
            txt(c,"v0.1  native UI",126,36,13,C("#6F7F87"));

            openR.set(W*.23f,10,W*.30f,52);
            playR.set(W*.37f,10,W*.44f,52);
            zeroR.set(W*.64f,10,W*.76f,52);
            freezeR.set(W*.77f,10,W*.88f,52);
            button(c,openR,"OPEN",false);
            button(c,playR,playing ? "PAUSE":"PLAY",playing);
            button(c,zeroR,"ZERO POINT",false);
            button(c,freezeR,frozen ? "FROZEN":"FREEZE",frozen);

            float leftW=W*.22f;
            xy.set(pad,top,leftW,H-bottom-170);
            box(c,xy,C("#071014"),C("#24343B"));
            txt(c,"PITCH / SPEED",xy.left+14,xy.top+26,14,C("#B5C2C8"));
            float cx=xy.centerX(), cy=xy.centerY()+10;
            for(int i=1;i<6;i++){
                float x=xy.left+i*xy.width()/6, y=xy.top+42+i*(xy.height()-56)/6;
                line(c,x,xy.top+42,x,xy.bottom-14,C("#12242A"),1);
                line(c,xy.left+14,y,xy.right-14,y,C("#12242A"),1);
            }
            line(c,cx,xy.top+42,cx,xy.bottom-14,C("#52636A"),1);
            line(c,xy.left+14,cy,xy.right-14,cy,C("#52636A"),1);

            float py=(float)(cy - (pitchSemitones/12.0)*(xy.height()*.42));
            float sx=(float)(xy.left+14 + ((speed-.25)/(2.5-.25))*(xy.width()-28));
            dot(c,cx,py,C("#FFD62E"),14);
            dot(c,sx,cy,C("#E6EBEE"),14);
            txt(c,String.format(Locale.US,"PITCH  %+.1f st",pitchSemitones),xy.left+14,xy.bottom-34,14,C("#FFD62E"));
            txt(c,String.format(Locale.US,"SPEED  %.2fx",speed),xy.left+14,xy.bottom-14,14,C("#00D7E8"));

            grainR.set(pad,H-bottom-158,leftW,H-bottom-92);
            bodyR.set(pad,H-bottom-82,leftW,H-bottom-16);
            endless(c,grainR,"GRAIN",String.format(Locale.US,"%.0f ms",grain),C("#B778FF"));
            endless(c,bodyR,"BODY",String.format(Locale.US,"%+.0f",body),C("#00D7E8"));

            phase.set(leftW+12,top,W*.56f,H-bottom-112);
            spectrum.set(W*.57f,top,W*.86f,H-bottom-112);
            box(c,phase,C("#050C10"),C("#26373F"));
            box(c,spectrum,C("#050C10"),C("#26373F"));
            txt(c,"PHASE SCOPE",phase.left+16,phase.top+25,14,C("#B5C2C8"));
            txt(c,"SPECTRUM",spectrum.left+16,spectrum.top+25,14,C("#B5C2C8"));
            drawPhase(c);
            drawSpectrum(c);

            RectF meter=new RectF(W*.87f,top,W-pad,H-bottom-112);
            box(c,meter,C("#050C10"),C("#26373F"));
            txt(c,"OUTPUT",meter.left+12,meter.top+25,13,C("#B5C2C8"));
            drawMeter(c,meter);

            wave.set(leftW+12,H-bottom-98,W-pad,H-bottom-16);
            box(c,wave,C("#050C10"),C("#26373F"));
            drawWave(c);

            txt(c,"SENSITIVITY",20,H-49,12,C("#83939B"));
            fineR.set(110,H-72,185,H-30); normalR.set(190,H-72,285,H-30); fastR.set(290,H-72,365,H-30);
            chip(c,fineR,"FINE",sensitivity==0);
            chip(c,normalR,"NORMAL",sensitivity==1);
            chip(c,fastR,"FAST",sensitivity==2);

            txt(c,loaded ? "AUDIO READY" : "OPEN AUDIO FILE",W-260,H-46,14,loaded?C("#00D7E8"):C("#83939B"));
            txt(c,"Pitch/Speed are active via Android PlaybackParams",W-420,H-20,11,C("#5F7078"));

            if(playing && player!=null) postInvalidateDelayed(33);
        }

        void button(Canvas c,RectF r,String s,boolean on){
            box(c,r,on?C("#11241B"):C("#091116"),on?C("#43E06F"):C("#26373F"));
            p.setTextSize(13); float tw=p.measureText(s);
            txt(c,s,r.centerX()-tw/2,r.centerY()+5,13,on?C("#43E06F"):C("#D4DBDF"));
        }
        void chip(Canvas c,RectF r,String s,boolean on){
            box(c,r,on?C("#09201A"):C("#081015"),on?C("#00D98E"):C("#24343B"));
            p.setTextSize(12); float tw=p.measureText(s);
            txt(c,s,r.centerX()-tw/2,r.centerY()+4,12,on?C("#00E0A0"):C("#B5C2C8"));
        }
        void dot(Canvas c,float x,float y,int color,float rad){
            p.setStyle(Paint.Style.FILL); p.setColor(color); c.drawCircle(x,y,rad,p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); p.setColor(C("#10181C")); c.drawCircle(x,y,rad,p);
        }
        void endless(Canvas c,RectF r,String name,String val,int color){
            box(c,r,C("#071014"),C("#203039"));
            txt(c,name,r.left+14,r.top+24,14,color);
            txt(c,val,r.right-72,r.top+24,13,C("#D6DEE2"));
            line(c,r.left+18,r.centerY()+12,r.right-18,r.centerY()+12,C("#26373F"),3);
            for(int i=0;i<3;i++){
                float x=r.centerX()+(i-1)*13;
                dot(c,x,r.centerY()+12,color,4+i*1.5f);
            }
            txt(c,"∞",r.left+14,r.bottom-10,16,color);
            txt(c,"∞",r.right-28,r.bottom-10,16,color);
        }

        void drawPhase(Canvas c){
            float cx=phase.centerX(), cy=phase.centerY()+10;
            float R=Math.min(phase.width(),phase.height())*.39f;
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1); p.setColor(C("#135665"));
            c.drawCircle(cx,cy,R,p); line(c,cx-R,cy,cx+R,cy,C("#135665"),1); line(c,cx,cy-R,cx,cy+R,C("#135665"),1);
            Path path=new Path();
            double t0=(player!=null?player.getCurrentPosition():0)/350.0;
            for(int i=0;i<520;i++){
                double a=i*.055+t0;
                double amp=.52+.22*Math.sin(a*.071+pitchSemitones*.1);
                float x=(float)(cx+R*amp*Math.sin(a*1.03));
                float y=(float)(cy+R*amp*Math.sin(a*1.31+speed));
                if(i==0) path.moveTo(x,y); else path.lineTo(x,y);
            }
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.2f); p.setColor(C("#00C9F2")); p.setAlpha(125);
            c.drawPath(path,p); p.setAlpha(255);
        }

        void drawSpectrum(Canvas c){
            float left=spectrum.left+25,right=spectrum.right-20,base=spectrum.bottom-28,top=spectrum.top+42;
            int bars=48; double tt=(player!=null?player.getCurrentPosition():0)/180.0;
            for(int i=0;i<bars;i++){
                double envelope=Math.exp(-i/32.0);
                double mod=.28+.72*Math.abs(Math.sin(tt*.07+i*.63+pitchSemitones*.08));
                float h=(float)((base-top)*envelope*mod);
                float x=left+i*(right-left)/bars;
                int col=i<18?C("#00D9F2"):(i<34?C("#A84BFF"):C("#417DFF"));
                line(c,x,base,x,base-h,col,3);
            }
        }

        void drawMeter(Canvas c,RectF r){
            float bottom=r.bottom-35;
            for(int ch=0; ch<2; ch++){
                float x=r.left+25+ch*34;
                for(int i=0;i<18;i++){
                    float y=bottom-i*10;
                    int col=i<10?C("#20D98C"):(i<15?C("#FFD62E"):C("#FF5B41"));
                    line(c,x,y,x+12,y,col,6);
                }
            }
        }

        void drawWave(Canvas c){
            float mid=wave.centerY(), left=wave.left+14,right=wave.right-14;
            Path path=new Path();
            for(int i=0;i<400;i++){
                float x=left+i*(right-left)/399;
                double a=i*.31;
                double env=.25+.65*Math.abs(Math.sin(i*.017)*Math.cos(i*.033));
                float y=(float)(mid + Math.sin(a)*env*(wave.height()*.32));
                if(i==0)path.moveTo(x,y);else path.lineTo(x,y);
            }
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1); p.setColor(C("#8A959A")); c.drawPath(path,p);
            if(player!=null && durationMs>0){
                float pos=left+(right-left)*(player.getCurrentPosition()/(float)durationMs);
                line(c,pos,wave.top+7,pos,wave.bottom-7,C("#FFD62E"),2);
                txt(c,String.format(Locale.US,"%d:%02d",(player.getCurrentPosition()/1000)/60,(player.getCurrentPosition()/1000)%60),wave.left+12,wave.bottom-9,11,C("#C8D0D4"));
            }
        }

        double sens(){ return sensitivity==0?0.35:(sensitivity==1?1.0:2.4); }

        @Override public boolean onTouchEvent(MotionEvent e){
            float x=e.getX(),y=e.getY();
            if(e.getAction()==MotionEvent.ACTION_DOWN){
                lastX=x;lastY=y;
                if(openR.contains(x,y)){ pickAudio(); return true; }
                if(playR.contains(x,y)){ togglePlay(); return true; }
                if(zeroR.contains(x,y)){ zeroPoint(); return true; }
                if(freezeR.contains(x,y)){ frozen=!frozen; invalidate(); return true; }
                if(fineR.contains(x,y)){ sensitivity=0; invalidate(); return true; }
                if(normalR.contains(x,y)){ sensitivity=1; invalidate(); return true; }
                if(fastR.contains(x,y)){ sensitivity=2; invalidate(); return true; }
                if(frozen) return true;
                if(grainR.contains(x,y)){ active=3; return true; }
                if(bodyR.contains(x,y)){ active=4; return true; }
                if(wave.contains(x,y)){ active=5; seekTo(x); return true; }
                if(xy.contains(x,y)){
                    float cx=xy.centerX(),cy=xy.centerY()+10;
                    float py=(float)(cy-(pitchSemitones/12.0)*(xy.height()*.42));
                    float sx=(float)(xy.left+14+((speed-.25)/(2.5-.25))*(xy.width()-28));
                    double dp=Math.hypot(x-cx,y-py), ds=Math.hypot(x-sx,y-cy);
                    active=dp<=ds?1:2;
                    return true;
                }
            } else if(e.getAction()==MotionEvent.ACTION_MOVE && !frozen){
                float dx=x-lastX, dy=y-lastY;
                if(active==1){
                    pitchSemitones=Math.max(-12,Math.min(12,pitchSemitones-dy*.045*sens()));
                    applyPlayback();
                } else if(active==2){
                    speed=Math.max(.25,Math.min(2.5,speed+dx*.0045*sens()));
                    applyPlayback();
                } else if(active==3){
                    grain=Math.max(5,Math.min(200,grain-dy*.7*sens()));
                } else if(active==4){
                    body=Math.max(-100,Math.min(100,body-dy*.55*sens()));
                } else if(active==5){
                    seekTo(x);
                }
                lastX=x;lastY=y; invalidate(); return true;
            } else if(e.getAction()==MotionEvent.ACTION_UP || e.getAction()==MotionEvent.ACTION_CANCEL){
                active=0; invalidate(); return true;
            }
            return true;
        }

        void seekTo(float x){
            if(player==null || durationMs<=0)return;
            float q=Math.max(0,Math.min(1,(x-wave.left)/wave.width()));
            player.seekTo((int)(durationMs*q));
        }
    }
}
