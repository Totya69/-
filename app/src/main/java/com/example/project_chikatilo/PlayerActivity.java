// PlayerActivity.java
package com.example.project_chikatilo;

import android.os.Bundle;
import android.media.AudioManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class PlayerActivity extends AppCompatActivity {

    private boolean isPlaying = false;
    private AudioManager audioManager;
    private String username;
    private String movieTitle;
    private String movieGenre;
    private DatabaseHelper dbHelper;
    private boolean isFavorite = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_player);

        // Получаем данные из Intent
        movieTitle = getIntent().getStringExtra("title");
        String description = getIntent().getStringExtra("description");
        movieGenre = getIntent().getStringExtra("genre");
        username = getIntent().getStringExtra("username");

        dbHelper = new DatabaseHelper(this);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(movieTitle);
        }

        TextView tvTitle = findViewById(R.id.tvPlayerTitle);
        tvTitle.setText(movieTitle);

        TextView tvDescription = findViewById(R.id.tvPlayerDescription);
        if (tvDescription != null) {
            tvDescription.setText(description);
        }

        // Проверяем, есть ли фильм в избранном
        isFavorite = dbHelper.isMovieInFavorites(username, movieTitle);
        updateFavoriteButton();

        // Кнопка избранного
        ImageView btnFavorite = findViewById(R.id.btnPlayerFavorite);
        if (btnFavorite != null) {
            btnFavorite.setOnClickListener(v -> toggleFavorite());
        }

        Button btnPlayPause = findViewById(R.id.btnPlayPause);
        btnPlayPause.setOnClickListener(v -> {
            isPlaying = !isPlaying;
            btnPlayPause.setText(isPlaying ? "⏸ Пауза" : "▶ Воспроизвести");
            Toast.makeText(this, isPlaying ? "Воспроизведение..." : "Пауза", Toast.LENGTH_SHORT).show();

            // Добавляем в историю просмотров при начале воспроизведения
            if (isPlaying) {
                dbHelper.addToWatchHistory(username, movieTitle, movieGenre);
            }
        });

        audioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
        SeekBar volumeControl = findViewById(R.id.seekBarVolume);
        int maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        int currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
        volumeControl.setMax(maxVolume);
        volumeControl.setProgress(currentVolume);

        volumeControl.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, progress, 0);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        EditText etComment = findViewById(R.id.etComment);
        Button btnSend = findViewById(R.id.btnSendComment);
        btnSend.setOnClickListener(v -> {
            String comment = etComment.getText().toString().trim();
            if (!comment.isEmpty()) {
                dbHelper.addComment(username, movieTitle, comment);
                Toast.makeText(this, "Комментарий отправлен!", Toast.LENGTH_SHORT).show();
                etComment.setText("");
            } else {
                Toast.makeText(this, "Введите комментарий", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void toggleFavorite() {
        isFavorite = !isFavorite;

        if (isFavorite) {
            dbHelper.addToFavorites(username, movieTitle, movieGenre);
            Toast.makeText(this, "Добавлено в избранное", Toast.LENGTH_SHORT).show();
        } else {
            dbHelper.removeFromFavorites(username, movieTitle);
            Toast.makeText(this, "Удалено из избранного", Toast.LENGTH_SHORT).show();
        }

        updateFavoriteButton();
    }

    private void updateFavoriteButton() {
        ImageView btnFavorite = findViewById(R.id.btnPlayerFavorite);
        if (btnFavorite != null) {
            if (isFavorite) {
                btnFavorite.setImageResource(R.drawable.ic_favorite_filled);
                btnFavorite.setColorFilter(getColor(R.color.slasher_primary));
            } else {
                btnFavorite.setImageResource(R.drawable.ic_favorite);
                btnFavorite.setColorFilter(getColor(R.color.text_secondary));
            }
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (dbHelper != null) {
            dbHelper.close();
        }
    }
}