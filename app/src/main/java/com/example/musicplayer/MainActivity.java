package com.example.musicplayer;

import android.Manifest;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    RecyclerView recyclerView;
    List<MusicModel> musicList = new ArrayList<>();
    MusicAdapter adapter;

    ImageView ivAlbumArt;
    TextView tvCurrentSong;
    SeekBar seekBar;
    ImageButton btnPlayPause, btnNext, btnPrev;

    MediaPlayer mediaPlayer;
    int currentSongIndex = 0;
    Handler handler = new Handler();

    Runnable updateSeekBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ivAlbumArt = findViewById(R.id.ivAlbumArt);
        tvCurrentSong = findViewById(R.id.tvCurrentSong);
        seekBar = findViewById(R.id.seekBar);
        btnPlayPause = findViewById(R.id.btnPlayPause);
        btnNext = findViewById(R.id.btnNext);
        btnPrev = findViewById(R.id.btnPrev);
        recyclerView = findViewById(R.id.recyclerView);

        adapter = new MusicAdapter(this, musicList, position -> {
            currentSongIndex = position;
            playMusic(currentSongIndex);
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        btnPlayPause.setOnClickListener(v -> {
            if (mediaPlayer != null) {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.pause();
                    btnPlayPause.setImageResource(android.R.drawable.ic_media_play);
                } else {
                    mediaPlayer.start();
                    btnPlayPause.setImageResource(android.R.drawable.ic_media_pause);
                }
            }
        });

        btnNext.setOnClickListener(v -> nextSong());
        btnPrev.setOnClickListener(v -> prevSong());

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (mediaPlayer != null && fromUser) {
                    mediaPlayer.seekTo(progress);
                }
            }

            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, 1);
        } else {
            loadMusicFiles();
        }
    }

    private void loadMusicFiles() {
        Uri uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        String[] projection = {
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.DATA,
                MediaStore.Audio.Media.ALBUM_ID
        };

        Cursor cursor = getContentResolver().query(uri, projection, null, null, null);

        if (cursor != null) {
            while (cursor.moveToNext()) {
                String title = cursor.getString(0);
                String path = cursor.getString(1);
                musicList.add(new MusicModel(title, path));
            }
            cursor.close();
            adapter.notifyDataSetChanged();
        }
    }

    private void playMusic(int index) {
        MusicModel song = musicList.get(index);
        tvCurrentSong.setText(song.getTitle());

        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.release();
        }

        mediaPlayer = new MediaPlayer();
        try {
            mediaPlayer.setDataSource(song.getPath());
            mediaPlayer.prepare();
            mediaPlayer.start();

            btnPlayPause.setImageResource(android.R.drawable.ic_media_pause);
            seekBar.setMax(mediaPlayer.getDuration());

            loadAlbumArt(song.getPath());

            updateSeekBar = new Runnable() {
                @Override
                public void run() {
                    if (mediaPlayer != null) {
                        seekBar.setProgress(mediaPlayer.getCurrentPosition());
                        handler.postDelayed(this, 500);
                    }
                }
            };
            handler.post(updateSeekBar);

            mediaPlayer.setOnCompletionListener(mp -> nextSong());

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void loadAlbumArt(String path) {
        try (MediaMetadataRetriever retriever = new MediaMetadataRetriever()) {
            retriever.setDataSource(path);
            byte[] art = retriever.getEmbeddedPicture();

            if (art != null) {
                Bitmap bitmap = BitmapFactory.decodeByteArray(art, 0, art.length);
                ivAlbumArt.setImageBitmap(bitmap);
            } else {
                ivAlbumArt.setImageResource(R.drawable.ic_music_placeholder);
            }

        } catch (Exception e) {
            e.printStackTrace();
            ivAlbumArt.setImageResource(R.drawable.ic_music_placeholder); // جایگزین پیش‌فرض در صورت خطا
        }
    }

    private void nextSong() {
        currentSongIndex = (currentSongIndex + 1) % musicList.size();
        playMusic(currentSongIndex);
    }

    private void prevSong() {
        currentSongIndex = (currentSongIndex - 1 + musicList.size()) % musicList.size();
        playMusic(currentSongIndex);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mediaPlayer != null) {
            handler.removeCallbacks(updateSeekBar);
            mediaPlayer.stop();
            mediaPlayer.release();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        if (requestCode == 1 && grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            loadMusicFiles();
        } else {
            Toast.makeText(this, "اجازه دسترسی لازم است", Toast.LENGTH_SHORT).show();
        }
    }
}