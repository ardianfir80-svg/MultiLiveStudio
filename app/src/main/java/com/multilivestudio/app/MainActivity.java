package com.multilivestudio.app;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.media.MediaPlayer;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {

    VideoView video;
    MediaPlayer music;
    TextView status;
    Uri videoUri;
    Button musicButton;

    static final int PICK_VIDEO = 101;
    static final int PICK_MUSIC = 102;

    public void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(20,20,20,20);
        root.setBackgroundColor(0xFF101827);

        TextView title = new TextView(this);
        title.setText("MULTI LIVE STUDIO");
        title.setTextColor(0xFF00D9FF);
        title.setTextSize(25);
        title.setGravity(17);
        root.addView(title);

        status = new TextView(this);
        status.setText("Studio siap digunakan");
        status.setTextColor(-1);
        status.setGravity(17);
        root.addView(status);

        FrameLayout videoFrame = new FrameLayout(this);
        videoFrame.setBackgroundColor(0xFF000000);

        video = new VideoView(this);
        FrameLayout.LayoutParams videoParams = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT,
            Gravity.CENTER
        );
        videoFrame.addView(video, videoParams);

        int previewHeight = (int)(240 * getResources().getDisplayMetrics().density);
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            previewHeight
        );
        previewParams.setMargins(0, 16, 0, 16);
        root.addView(videoFrame, previewParams);

        addButton(root,"PILIH VIDEO DARI GALERI",()->pick(PICK_VIDEO,"video/*"));
        addButton(root,"PUTAR VIDEO",()->{
            if(videoUri != null) video.start();
            else status.setText("Pilih video terlebih dahulu");
        });
        addButton(root,"JEDA VIDEO",()->video.pause());

        addButton(root,"PILIH MUSIK",()->pick(PICK_MUSIC,"audio/*"));

        musicButton = addButton(root,"PUTAR MUSIK",()->playMusic());
        addButton(root,"JEDA MUSIK",()->{
            if(music != null && music.isPlaying()) music.pause();
        });
        addButton(root,"MATIKAN MUSIK",()->stopMusic());

        addButton(root,"PERSIAPAN LIVE",()->prepareLive());

        TextView note = new TextView(this);
        note.setText("Video dan musik memiliki kontrol terpisah.");
        note.setTextColor(0xFFAAAAAA);
        note.setGravity(17);
        root.addView(note);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }


    void prepareLive() {
        final String[] platforms = {"YouTube", "TikTok", "Facebook"};
        final boolean[] selected = {false, false, false};

        new AlertDialog.Builder(this)
            .setTitle("PERSIAPAN MULTI LIVE")
            .setMultiChoiceItems(platforms, selected, (dialog, which, checked) -> {
                selected[which] = checked;
            })
            .setNegativeButton("BATAL", (dialog, which) -> dialog.dismiss())
            .setPositiveButton("LANJUTKAN", (dialog, which) -> {
                StringBuilder chosen = new StringBuilder();
                for (int i = 0; i < platforms.length; i++) {
                    if (selected[i]) {
                        if (chosen.length() > 0) chosen.append(", ");
                        chosen.append(platforms[i]);
                    }
                }

                if (chosen.length() == 0) {
                    status.setText("Pilih minimal satu platform LIVE");
                    return;
                }

                status.setText("Platform dipilih: " + chosen);
                new AlertDialog.Builder(this)
                    .setTitle("Platform LIVE dipilih")
                    .setMessage("Pilihan: " + chosen + "\\n\\nPemutar video galeri sudah tersedia. Koneksi siaran langsung ke platform yang dipilih masih perlu integrasi resmi dan pengaturan server/stream key. Belum ada siaran yang dimulai.")
                    .setPositiveButton("MENGERTI", (d, w) -> d.dismiss())
                    .show();
            })
            .show();
    }

    Button addButton(LinearLayout root,String label,Runnable action) {
        Button button = new Button(this);
        button.setText(label);
        button.setOnClickListener(v->action.run());
        root.addView(button);
        return button;
    }

    void pick(int code,String type) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType(type);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent,code);
    }

    protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);

        if(resultCode != RESULT_OK || data == null) return;

        Uri uri = data.getData();

        if(requestCode == PICK_VIDEO) {
            videoUri = uri;
            video.setVideoURI(uri);
            status.setText("Video berhasil dipilih");
        }

        if(requestCode == PICK_MUSIC) {
            stopMusic();
            music = new MediaPlayer();
            try {
                music.setDataSource(this,uri);
                music.setOnPreparedListener(mp->{
                    status.setText("Musik siap diputar");
                    mp.start();
                });
                music.setOnErrorListener((mp,what,extra)->{
                    status.setText("Musik gagal diputar");
                    return true;
                });
                music.prepareAsync();
            } catch(Exception e) {
                status.setText("Gagal membuka musik");
            }
        }
    }

    void playMusic() {
        if(music != null) {
            if(!music.isPlaying()) music.start();
        } else {
            status.setText("Pilih musik terlebih dahulu");
        }
    }

    void stopMusic() {
        if(music != null) {
            music.stop();
            music.release();
            music = null;
            status.setText("Musik dimatikan");
        }
    }

    protected void onDestroy() {
        if(music != null) {
            music.release();
            music = null;
        }
        super.onDestroy();
    }
}
