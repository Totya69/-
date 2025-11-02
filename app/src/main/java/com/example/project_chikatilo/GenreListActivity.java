package com.example.project_chikatilo;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;
import com.google.android.material.navigation.NavigationView;
import java.util.Arrays;
import java.util.List;

public class GenreListActivity extends AppCompatActivity {

    private static final List<String> GENRES = Arrays.asList(
            "Ужасы", "Слэшеры", "Детектив", "Боевик", "Драма"
    );

    private DrawerLayout drawerLayout;
    private ActionBarDrawerToggle drawerToggle;
    private NavigationView navigationView;
    private String username;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_genre_list_with_drawer);

        username = getIntent().getStringExtra("username");
        if (username == null) username = "Гость";

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Выберите жанр");
        }

        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.nav_view);

        View headerView = navigationView.getHeaderView(0);
        TextView tvUsername = headerView.findViewById(R.id.tvNavUsername);
        tvUsername.setText(username);

        navigationView.setNavigationItemSelectedListener(new NavigationView.OnNavigationItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int id = item.getItemId();
                Intent intent;

                if (id == R.id.nav_profile) {
                    intent = new Intent(GenreListActivity.this, ProfileActivity.class);
                    intent.putExtra("username", username);
                    intent.putExtra("section", "profile");
                } else if (id == R.id.nav_watch_history) {
                    intent = new Intent(GenreListActivity.this, ProfileActivity.class);
                    intent.putExtra("username", username);
                    intent.putExtra("section", "history");
                } else if (id == R.id.nav_favorites) {
                    intent = new Intent(GenreListActivity.this, ProfileActivity.class);
                    intent.putExtra("username", username);
                    intent.putExtra("section", "favorites");
                } else if (id == R.id.nav_comments) {
                    intent = new Intent(GenreListActivity.this, ProfileActivity.class);
                    intent.putExtra("username", username);
                    intent.putExtra("section", "comments");
                } else if (id == R.id.nav_statistics) {
                    intent = new Intent(GenreListActivity.this, ProfileActivity.class);
                    intent.putExtra("username", username);
                    intent.putExtra("section", "statistics");
                } else {
                    drawerLayout.closeDrawers();
                    return true;
                }

                startActivity(intent);
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
                drawerLayout.closeDrawers();
                return true;
            }
        });

        drawerToggle = new ActionBarDrawerToggle(this, drawerLayout, R.string.nav_open, R.string.nav_close);
        drawerLayout.addDrawerListener(drawerToggle);
        drawerToggle.syncState();

        ListView listView = findViewById(R.id.listViewGenres);
        GenreAdapter adapter = new GenreAdapter(this, GENRES);
        listView.setAdapter(adapter);

        listView.setOnItemClickListener((parent, view, position, id) -> {
            String selectedGenre = GENRES.get(position);
            Intent intent = new Intent(GenreListActivity.this, MovieListActivity.class);
            intent.putExtra("genre", selectedGenre);
            intent.putExtra("username", username);
            startActivity(intent);
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        });
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (drawerToggle.onOptionsItemSelected(item)) {
            return true;
        }
        return super.onOptionsItemSelected(item);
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
}