
package com.miftah.equalizerpro;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.audiofx.Visualizer;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.content.res.ColorStateList;
import java.util.*;

public class MainActivity extends Activity {
    static final String PREF="miftah_eq";
    static final int BG=0xFF080E1B, PANEL=0xFF121D31, PANEL2=0xFF1A2942;
    static final int CYAN=0xFF20D9E8, PURPLE=0xFF9275FF, MUTED=0xFF91A2BC;
    static final String[] FREQ={"31","62","125","250","500","1","2","4","8","16"};
    static final int[] DEFAULTS={0,0,0,0,0,0,0,0,0,0};
    static final String[] PRESETS={"Custom","Flat","Deep Bass","Bass & Vocal","Pop","Rock","Jazz","Classical","Dance","Vocal"};
    static final int[][] PRESET_DB={
        {0,0,0,0,0,0,0,0,0,0},
        {0,0,0,0,0,0,0,0,0,0},
        {7,6,5,3,1,0,1,2,3,3},
        {5,4,2,1,2,4,5,3,1,0},
        {-2,1,3,4,2,0,1,2,3,2},
        {5,4,2,0,-2,1,3,4,5,5},
        {0,2,3,2,-1,-1,1,2,3,2},
        {3,2,1,0,-1,-1,0,1,2,3},
        {5,3,0,0,1,2,3,4,4,3},
        {-3,-2,0,3,5,6,5,3,1,-1}
    };

    android.content.SharedPreferences prefs;
    LinearLayout page, bandList;
    TextView engineState, backgroundButton, presetName;
    SeekBar bassSeek, wideSeek;
    Visualizer visualizer;
    SpectrumView spectrum;
    boolean resumed=false;
    int[] currentDb=DEFAULTS.clone();

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs=getSharedPreferences(PREF,MODE_PRIVATE);
        for(int i=0;i<10;i++) currentDb[i]=prefs.getInt("eq"+i,0);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(true);
        getWindow().getDecorView().setSystemUiVisibility(0);
        buildScreen();
        updateServiceStatus();

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},78);
        }
    }

    GradientDrawable bg(int color,int radius) {
        GradientDrawable d=new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    int dp(float n){
        return (int)(n*getResources().getDisplayMetrics().density+.5f);
    }

    LinearLayout vertical(){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(1);
        return l;
    }

    LinearLayout horizontal(){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(0);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    TextView label(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if(bold)t.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);
        return t;
    }

    void gap(LinearLayout parent,int height){
        View v=new View(this);
        parent.addView(v,new LinearLayout.LayoutParams(1,dp(height)));
    }

    void section(String name,String sub){
        TextView h=label(name.toUpperCase(Locale.US),12,CYAN,true);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.topMargin=dp(22);
        p.bottomMargin=dp(5);
        page.addView(h,p);
        if(sub!=null){
            TextView s=label(sub,12,MUTED,false);
            page.addView(s);
        }
    }

    void buildScreen(){
        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);

        page=vertical();
        page.setPadding(dp(18),dp(18),dp(18),dp(28));
        page.setBackgroundColor(BG);
        scroll.addView(page);
        setContentView(scroll);

        TextView eyebrow=label("MIFTAH  /  AUDIO LAB",11,CYAN,true);
        page.addView(eyebrow);

        TextView title=label("Equalizer Pro",32,Color.WHITE,true);
        LinearLayout.LayoutParams titleP=new LinearLayout.LayoutParams(-1,-2);
        titleP.topMargin=dp(3);
        page.addView(title,titleP);

        TextView tagline=label("Deep bass. Clear mids. Natural vocals.",14,MUTED,false);
        page.addView(tagline);

        FrameLayout hero=new FrameLayout(this);
        hero.setBackground(bg(PANEL2,22));
        hero.setClipToOutline(true);

        LinearLayout.LayoutParams heroP=new LinearLayout.LayoutParams(-1,dp(155));
        heroP.topMargin=dp(18);
        page.addView(hero,heroP);

        ImageView cover=new ImageView(this);
        cover.setImageResource(R.drawable.cover);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cover.setAlpha(.52f);
        hero.addView(cover,new FrameLayout.LayoutParams(-1,-1));

        View overlay=new View(this);
        overlay.setBackground(new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{0xEE08101F,0x88304760,0x22304760}
        ));
        hero.addView(overlay,new FrameLayout.LayoutParams(-1,-1));

        LinearLayout heroText=vertical();
        heroText.setGravity(Gravity.CENTER_VERTICAL);
        heroText.setPadding(dp(18),dp(12),dp(12),dp(12));
        heroText.addView(label("YOUR SOUND. YOUR STYLE.",11,CYAN,true));

        TextView claim=label("Deep bass.\nClear vocals.",25,Color.WHITE,true);
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);
        cp.topMargin=dp(7);
        heroText.addView(claim,cp);
        hero.addView(heroText);

        LinearLayout engine=horizontal();
        engine.setPadding(dp(14),dp(13),dp(14),dp(13));
        engine.setBackground(bg(PANEL,16));

        LinearLayout engineText=vertical();
        engineText.addView(label("AUDIO ENGINE",10,MUTED,true));

        engineState=label("Checking device support…",13,Color.WHITE,true);
        engineText.addView(engineState);
        engine.addView(engineText,new LinearLayout.LayoutParams(0,-2,1));

        backgroundButton=label("START",11,BG,true);
        backgroundButton.setGravity(Gravity.CENTER);
        backgroundButton.setPadding(dp(16),dp(11),dp(16),dp(11));
        backgroundButton.setBackground(bg(CYAN,30));
        engine.addView(backgroundButton);
        backgroundButton.setOnClickListener(v->toggleService());

        LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,-2);
        ep.topMargin=dp(14);
        page.addView(engine,ep);

        section("Quick presets","Choose a sound profile or fine-tune every band.");

        HorizontalScrollView hsv=new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout chips=horizontal();
        chips.setPadding(0,dp(4),0,dp(2));

        for(int i=0;i<PRESETS.length;i++){
            final int index=i;
            TextView chip=label(PRESETS[i],12,Color.WHITE,true);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(14),dp(10),dp(14),dp(10));
            chip.setBackground(bg(i==0?0xFF25445A:PANEL2,22));

            LinearLayout.LayoutParams c=new LinearLayout.LayoutParams(-2,-2);
            c.rightMargin=dp(8);
            chips.addView(chip,c);
            chip.setOnClickListener(v->applyPreset(index));
        }

        hsv.addView(chips);
        page.addView(hsv);

        section("10-band equalizer","Geser setiap band ke atas atau bawah. Scroll untuk melihat semua 10 band.");

        HorizontalScrollView bandsScroll=new HorizontalScrollView(this);
        bandsScroll.setHorizontalScrollBarEnabled(false);
        bandsScroll.setFillViewport(false);

        bandList=horizontal();
        bandList.setGravity(Gravity.CENTER_VERTICAL);
        bandList.setPadding(dp(12),dp(12),dp(12),dp(12));
        bandList.setBackground(bg(PANEL,18));

        bandsScroll.addView(bandList,new HorizontalScrollView.LayoutParams(-2,-2));

        LinearLayout.LayoutParams blp=new LinearLayout.LayoutParams(-1,-2);
        blp.topMargin=dp(8);
        page.addView(bandsScroll,blp);

        for(int i=0;i<10;i++) addBand(i);

        section("Bass boost","Add weight without losing definition.");
        bassSeek=effectCard("BASS BOOST","Punch and low-end impact","bass",75);

        section("3D surround","Widen the stereo image when supported.");
        wideSeek=effectCard("SPATIAL WIDTH","Wider and more immersive sound","wide",60);

        section("Live visualizer","Animated spectrum while this screen is open.");

        spectrum=new SpectrumView(this);
        spectrum.setBackground(bg(0xFF0E192B,18));

        LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(-1,dp(116));
        vp.topMargin=dp(8);
        page.addView(spectrum,vp);

        TextView tip=label(
            "Audio effects depend on Android and device support. Background mode keeps the audio engine active; visualizer pauses when minimized.",
            11,MUTED,false
        );

        LinearLayout.LayoutParams tipP=new LinearLayout.LayoutParams(-1,-2);
        tipP.topMargin=dp(12);
        page.addView(tip,tipP);

        TextView copyright=label("© COPYRIGHT BY MIFTAH   ·   WHATSAPP",11,CYAN,true);
        copyright.setGravity(Gravity.CENTER);
        copyright.setPadding(0,dp(22),0,dp(10));
        page.addView(copyright);

        copyright.setOnClickListener(v->{
            Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse(
                "https://wa.me/6281546514561?text=Halo%20Miftah%2C%20saya%20menghubungi%20dari%20Miftah%20Equalizer%20Pro."
            ));
            startActivity(i);
        });
    }

    void addBand(int index){
        LinearLayout col=vertical();
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(4),dp(2),dp(4),dp(2));

        LinearLayout.LayoutParams colP=new LinearLayout.LayoutParams(dp(58),-2);
        colP.rightMargin=dp(3);
        bandList.addView(col,colP);

        String unit=index<5?"Hz":"kHz";

        TextView value=label(formatDb(currentDb[index]),10,CYAN,true);
        value.setGravity(Gravity.CENTER);
        col.addView(value,new LinearLayout.LayoutParams(-1,dp(22)));

        VerticalSeekBar seek=new VerticalSeekBar(this);
        seek.setMax(24);
        seek.setProgress(currentDb[index]+12);
        seek.setProgressTintList(ColorStateList.valueOf(index<3?CYAN:PURPLE));
        seek.setThumbTintList(ColorStateList.valueOf(Color.WHITE));

        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(dp(42),dp(172));
        sp.gravity=Gravity.CENTER;
        col.addView(seek,sp);

        // PERBAIKAN: Kode frekuensi hanya satu kali.
        TextView freq=label(FREQ[index]+"\n"+unit,11,Color.WHITE,true);
        freq.setGravity(Gravity.CENTER);
        col.addView(freq,new LinearLayout.LayoutParams(-1,dp(34)));

        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int progress,boolean from){
                int val=progress-12;
                currentDb[index]=val;
                value.setText(formatDb(val));
                if(from)saveAndUpdate();
            }
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
        });
    }

    // A real vertical slider; no rotation of the whole screen or layout.
    class VerticalSeekBar extends SeekBar {
        VerticalSeekBar(Context context){
            super(context);
            setRotation(0);
        }

        @Override protected synchronized void onMeasure(int widthMeasureSpec,int heightMeasureSpec){
            super.onMeasure(widthMeasureSpec,heightMeasureSpec);
            setMeasuredDimension(getMeasuredHeight(),getMeasuredWidth());
        }

        @Override protected void onDraw(Canvas canvas){
            canvas.rotate(-90);
            canvas.translate(-getHeight(),0);
            super.onDraw(canvas);
        }

        @Override public boolean onTouchEvent(android.view.MotionEvent event){
            if(!isEnabled())return false;

            switch(event.getAction()){
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_MOVE:
                case MotionEvent.ACTION_UP:
                    float y=event.getX();
                    setProgress(getMax()-(int)(getMax()*y/Math.max(1,getWidth())));
                    onSizeChanged(getWidth(),getHeight(),0,0);

                    if(event.getAction()==MotionEvent.ACTION_UP){
                        setPressed(false);
                        performClick();
                    }else{
                        setPressed(true);
                    }
                    return true;

                case MotionEvent.ACTION_CANCEL:
                    setPressed(false);
                    return true;
            }
            return true;
        }

        @Override public boolean performClick(){
            super.performClick();
            return true;
        }
    }

    String formatDb(int v){
        return (v>0?"+":"")+v+" dB";
    }

    SeekBar effectCard(String title,String desc,String key,int initial){
        LinearLayout card=vertical();
        card.setPadding(dp(14),dp(12),dp(14),dp(10));
        card.setBackground(bg(PANEL,18));

        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.topMargin=dp(8);
        page.addView(card,p);

        LinearLayout top=horizontal();
        LinearLayout titles=vertical();
        titles.addView(label(title,12,Color.WHITE,true));
        titles.addView(label(desc,10,MUTED,false));

        top.addView(titles,new LinearLayout.LayoutParams(0,-2,1));

        TextView val=label(prefs.getInt(key,0)+"%",12,CYAN,true);
        top.addView(val);
        card.addView(top);

        SeekBar bar=new SeekBar(this);
        bar.setMax(100);
        bar.setProgress(prefs.getInt(key,0));
        bar.setProgressTintList(ColorStateList.valueOf(CYAN));
        bar.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
        card.addView(bar);

        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int n,boolean from){
                val.setText(n+"%");
                if(from){
                    prefs.edit().putInt(key,n).apply();
                    sendUpdate();
                }
            }
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
        });

        return bar;
    }

    void applyPreset(int n){
        for(int i=0;i<10;i++){
            currentDb[i]=PRESET_DB[n][i];
            prefs.edit().putInt("eq"+i,currentDb[i]).apply();
        }

        for(int i=0;i<10;i++){
            LinearLayout col=(LinearLayout)bandList.getChildAt(i);
            VerticalSeekBar b=(VerticalSeekBar)col.getChildAt(1);
            b.setProgress(currentDb[i]+12);
            ((TextView)col.getChildAt(0)).setText(formatDb(currentDb[i]));
        }

        if(n==2||n==3){
            prefs.edit().putInt("bass",n==2?85:60).apply();
            if(bassSeek!=null)bassSeek.setProgress(n==2?85:60);
        }

        if(n==9){
            prefs.edit().putInt("wide",35).apply();
            if(wideSeek!=null)wideSeek.setProgress(35);
        }

        prefs.edit().putString("preset",PRESETS[n]).apply();
        sendUpdate();
        Toast.makeText(this,PRESETS[n]+" preset applied",Toast.LENGTH_SHORT).show();
    }

    void saveAndUpdate(){
        for(int i=0;i<10;i++){
            prefs.edit().putInt("eq"+i,currentDb[i]).apply();
        }
        prefs.edit().putString("preset","Custom").apply();
        sendUpdate();
    }

    void sendUpdate(){
        if(!prefs.getBoolean("active",false)) return;

        Intent i=new Intent(this,AudioFxService.class);
        i.setAction(AudioFxService.ACTION_UPDATE);
        startService(i);
    }

    void toggleService(){
        boolean active=prefs.getBoolean("active",false);

        if(active){
            Intent stopIntent=new Intent(this,AudioFxService.class);
            stopIntent.setAction(AudioFxService.ACTION_STOP);
            startService(stopIntent);
            prefs.edit().putBoolean("active",false).apply();
        }else{
            Intent i=new Intent(this,AudioFxService.class);
            i.setAction(AudioFxService.ACTION_START);

            if(Build.VERSION.SDK_INT>=26)
                startForegroundService(i);
            else
                startService(i);

            prefs.edit().putBoolean("active",true).apply();
        }

        updateServiceStatus();
    }

    void updateServiceStatus(){
        boolean active=prefs.getBoolean("active",false);

        if(backgroundButton!=null){
            backgroundButton.setText(active?"STOP":"START");
            backgroundButton.setTextColor(active?Color.WHITE:BG);
            backgroundButton.setBackground(bg(active?0xFFE45D75:CYAN,30));
        }

        if(engineState!=null)
            engineState.setText(active?"Running in background":"Ready · Tap START to enable");
    }

    @Override protected void onResume(){
        super.onResume();
        resumed=true;
        updateServiceStatus();
        startVisualizer();
    }

    @Override protected void onPause(){
        resumed=false;
        stopVisualizer();
        super.onPause();
    }

    void startVisualizer(){
        if(!resumed)return;

        if(Build.VERSION.SDK_INT>=23&&
            checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},77);
            return;
        }

        try{
            visualizer=new Visualizer(0);
            visualizer.setEnabled(false);

            int[] captureRange=Visualizer.getCaptureSizeRange();
            visualizer.setCaptureSize(Math.min(256,captureRange[1]));

            visualizer.setDataCaptureListener(new Visualizer.OnDataCaptureListener(){
                public void onWaveFormDataCapture(Visualizer v,byte[] data,int rate){}
                public void onFftDataCapture(Visualizer v,byte[] data,int rate){
                    if(spectrum!=null)spectrum.setFft(data);
                }
            },Math.max(1000,Visualizer.getMaxCaptureRate()/8),false,true);

            visualizer.setEnabled(true);
        }catch(Exception ignored){
            if(spectrum!=null)spectrum.setFallback(true);
        }
    }

    void stopVisualizer(){
        try{
            if(visualizer!=null){
                visualizer.setEnabled(false);
                visualizer.release();
                visualizer=null;
            }
        }catch(Exception ignored){}
    }

    @Override public void onRequestPermissionsResult(int request,String[] perms,int[] results){
        super.onRequestPermissionsResult(request,perms,results);
        if(request==77&&results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)
            startVisualizer();
    }

    public class SpectrumView extends View{
        Paint paint=new Paint(3);
        byte[] fft=new byte[0];
        boolean fallback=false;
        long frame=0;

        SpectrumView(Context c){
            super(c);
        }

        void setFft(byte[] d){
            fft=d.clone();
            postInvalidate();
        }

        void setFallback(boolean b){
            fallback=b;
            invalidate();
        }

        @Override protected void onDraw(Canvas c){
            super.onDraw(c);

            float w=getWidth(),h=getHeight();
            int count=42;
            float gap=dp(3),bw=(w-gap*(count+1))/count;

            for(int i=0;i<count;i++){
                int raw=fft.length>i*2+2
                    ?Math.abs((int)fft[i*2+2])
                    :(fallback?(int)(8+Math.abs(Math.sin(frame*.16+i*.55))*15):5);

                float bh=Math.max(dp(5),Math.min(h-dp(15),raw*1.0f));

                paint.setShader(new LinearGradient(
                    0,h-bh,0,h,CYAN,PURPLE,Shader.TileMode.CLAMP
                ));

                c.drawRoundRect(
                    gap+i*(bw+gap),h-bh,
                    gap+i*(bw+gap)+bw,h-dp(5),
                    bw,bw,paint
                );
            }

            frame++;

            if(isShown()&&resumed)
                postInvalidateDelayed(100);
        }
    }
}
