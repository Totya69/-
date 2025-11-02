package com.example.project_chikatilo;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import java.util.List;
import java.util.Map;

public class ProfileActivity extends AppCompatActivity {

    private String username;
    private String currentSection;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        try {
            // Получаем данные из Intent
            username = getIntent().getStringExtra("username");
            currentSection = getIntent().getStringExtra("section");

            if (username == null) {
                username = "Гость";
            }
            if (currentSection == null) {
                currentSection = "profile";
            }

            // Инициализируем базу данных
            dbHelper = new DatabaseHelper(this);

            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                getSupportActionBar().setTitle(getSectionTitle(currentSection));
            }

            setupUIForSection(currentSection);

        } catch (Exception e) {
            Toast.makeText(this, "Ошибка загрузки профиля", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private String getSectionTitle(String section) {
        switch (section) {
            case "profile": return "Профиль";
            case "history": return "История просмотров";
            case "favorites": return "Избранное";
            case "comments": return "Мои комментарии";
            case "statistics": return "Статистика просмотров";
            default: return "Профиль";
        }
    }

    private void setupUIForSection(String section) {
        LinearLayout container = findViewById(R.id.profileContainer);
        container.removeAllViews();

        try {
            switch (section) {
                case "profile":
                    setupProfileSection();
                    break;
                case "history":
                    setupHistorySection();
                    break;
                case "favorites":
                    setupFavoritesSection();
                    break;
                case "comments":
                    setupCommentsSection();
                    break;
                case "statistics":
                    setupStatisticsSection();
                    break;
                default:
                    setupProfileSection();
            }
        } catch (Exception e) {
            showErrorMessage("Ошибка загрузки раздела");
        }
    }

    private void setupProfileSection() {
        LinearLayout container = findViewById(R.id.profileContainer);

        try {
            // Получаем реальные данные из БД
            int totalMovies = dbHelper.getTotalWatchedMovies(username);
            int daysInApp = dbHelper.getDaysInApp(username);
            String joinDate = dbHelper.getUserJoinDate(username);

            CardView profileCard = createCard();
            LinearLayout cardContent = createCardContent();

            TextView tvWelcome = createTextView("Добро пожаловать, " + username + "!", 20, R.color.text_primary);
            tvWelcome.setPadding(0, 0, 0, 30);

            TextView tvStats = createTextView(
                    "🎬 Всего просмотрено: " + totalMovies + " фильмов\n" +
                            "⭐ Ваш рейтинг: 4.3/5\n" +
                            "🏆 Дней в приложении: " + daysInApp + "\n" +
                            "📅 Дата регистрации: " + (joinDate != null ? joinDate : "Неизвестно"),
                    16, R.color.text_secondary
            );
            tvStats.setPadding(0, 0, 0, 20);

            TextView tvAchievements = createTextView(
                    "🎯 Достижения:\n" +
                            (totalMovies >= 40 ? "• Киноман (просмотрено 40+ фильмов)\n" : "• Начинающий зритель\n") +
                            (totalMovies >= 10 ? "• Активный зритель (10+ фильмов)\n" : "") +
                            "• Исследователь (все жанры)",
                    14, R.color.text_secondary
            );

            cardContent.addView(tvWelcome);
            cardContent.addView(tvStats);
            cardContent.addView(tvAchievements);
            profileCard.addView(cardContent);
            container.addView(profileCard);

        } catch (Exception e) {
            showErrorMessage("Ошибка загрузки профиля");
        }
    }

    private void setupStatisticsSection() {
        LinearLayout container = findViewById(R.id.profileContainer);

        try {
            CardView statsCard = createCard();
            LinearLayout cardContent = createCardContent();
            TextView tvFirebaseStatus = createTextView(
                    "• Синхронизация: " + (dbHelper.isFirebaseConnected() ? "Активна ✅" : "Не доступна ❌"),
                    14, R.color.text_secondary
            );
            cardContent.addView(tvFirebaseStatus);
            TextView tvTitle = createTextView("📊 Статистика просмотров", 20, R.color.text_primary);
            tvTitle.setPadding(0, 0, 0, 30);
            cardContent.addView(tvTitle);

            TextView tvLoading = createTextView("Загрузка данных...", 14, R.color.text_secondary);
            cardContent.addView(tvLoading);

            // Используем гибридный метод для получения статистики
            dbHelper.getHybridStatistics(username, new DatabaseHelper.StatisticsCallback() {
                @Override
                public void onStatisticsLoaded(Map<String, Integer> statistics) {
                    runOnUiThread(() -> {
                        try {
                            cardContent.removeView(tvLoading);

                            int totalMovies = dbHelper.getTotalWatchedMovies(username);

                            if (statistics != null && !statistics.isEmpty()) {
                                for (Map.Entry<String, Integer> entry : statistics.entrySet()) {
                                    String genre = entry.getKey();
                                    int count = entry.getValue();
                                    int percentage = totalMovies > 0 ? (count * 100) / totalMovies : 0;

                                    TextView genreStat = createTextView(
                                            String.format("• %s: %d фильмов (%d%%)", genre, count, percentage),
                                            14, R.color.text_secondary
                                    );
                                    genreStat.setPadding(0, 0, 0, 10);
                                    cardContent.addView(genreStat);
                                }
                            } else {
                                TextView noData = createTextView("Нет данных о просмотрах", 14, R.color.text_secondary);
                                cardContent.addView(noData);
                            }

                            // Общая статистика
                            double averagePerDay = dbHelper.getDaysInApp(username) > 0 ?
                                    (double) totalMovies / dbHelper.getDaysInApp(username) : 0;

                            String favoriteGenre = getFavoriteGenre(statistics);

                            TextView tvAdditional = createTextView(
                                    "\n📈 Общая статистика:\n" +
                                            "• Всего фильмов: " + totalMovies + "\n" +
                                            "• Среднее в день: " + String.format("%.1f", averagePerDay) + " фильма\n" +
                                            "• Любимый жанр: " + (favoriteGenre != null ? favoriteGenre : "Неизвестно") + "\n" +
                                            "• Синхронизация: " + (dbHelper.isFirebaseConnected() ? "Активна ✅" : "Локальная 📱"),
                                    14, R.color.text_secondary
                            );
                            tvAdditional.setPadding(0, 20, 0, 0);
                            cardContent.addView(tvAdditional);

                        } catch (Exception e) {
                            showErrorMessage("Ошибка загрузки статистики");
                        }
                    });
                }
            });

            statsCard.addView(cardContent);
            container.addView(statsCard);

        } catch (Exception e) {
            showErrorMessage("Ошибка загрузки статистики");
        }
    }

    private void setupHistorySection() {
        LinearLayout container = findViewById(R.id.profileContainer);

        try {
            List<String> watchHistory = dbHelper.getWatchHistory(username);

            CardView historyCard = createCard();
            LinearLayout cardContent = createCardContent();

            TextView tvTitle = createTextView("📺 История просмотров", 20, R.color.text_primary);
            tvTitle.setPadding(0, 0, 0, 20);
            cardContent.addView(tvTitle);

            if (watchHistory != null && !watchHistory.isEmpty()) {
                StringBuilder historyText = new StringBuilder();
                for (String history : watchHistory) {
                    historyText.append("• ").append(history).append("\n");
                }

                TextView tvHistory = createTextView(historyText.toString(), 14, R.color.text_secondary);
                cardContent.addView(tvHistory);
            } else {
                TextView noHistory = createTextView("История просмотров пуста", 14, R.color.text_secondary);
                cardContent.addView(noHistory);
            }

            historyCard.addView(cardContent);
            container.addView(historyCard);

        } catch (Exception e) {
            showErrorMessage("Ошибка загрузки истории");
        }
    }

    private void setupFavoritesSection() {
        LinearLayout container = findViewById(R.id.profileContainer);

        try {
            List<String> favorites = dbHelper.getFavorites(username);

            CardView favoritesCard = createCard();
            LinearLayout cardContent = createCardContent();

            TextView tvTitle = createTextView("⭐ Избранные фильмы", 20, R.color.text_primary);
            tvTitle.setPadding(0, 0, 0, 20);
            cardContent.addView(tvTitle);

            if (favorites != null && !favorites.isEmpty()) {
                StringBuilder favoritesText = new StringBuilder();
                for (String favorite : favorites) {
                    favoritesText.append("• ").append(favorite).append("\n");
                }

                TextView tvFavorites = createTextView(favoritesText.toString(), 14, R.color.text_secondary);
                cardContent.addView(tvFavorites);
            } else {
                TextView noFavorites = createTextView("Нет избранных фильмов", 14, R.color.text_secondary);
                cardContent.addView(noFavorites);
            }

            favoritesCard.addView(cardContent);
            container.addView(favoritesCard);

        } catch (Exception e) {
            showErrorMessage("Ошибка загрузки избранного");
        }
    }

    private void setupCommentsSection() {
        LinearLayout container = findViewById(R.id.profileContainer);

        try {
            List<String> comments = dbHelper.getComments(username);

            CardView commentsCard = createCard();
            LinearLayout cardContent = createCardContent();

            TextView tvTitle = createTextView("💬 Мои комментарии", 20, R.color.text_primary);
            tvTitle.setPadding(0, 0, 0, 20);
            cardContent.addView(tvTitle);

            if (comments != null && !comments.isEmpty()) {
                StringBuilder commentsText = new StringBuilder();
                for (String comment : comments) {
                    commentsText.append(comment).append("\n\n");
                }

                TextView tvComments = createTextView(commentsText.toString(), 14, R.color.text_secondary);
                cardContent.addView(tvComments);
            } else {
                TextView noComments = createTextView("Нет комментариев", 14, R.color.text_secondary);
                cardContent.addView(noComments);
            }

            commentsCard.addView(cardContent);
            container.addView(commentsCard);

        } catch (Exception e) {
            showErrorMessage("Ошибка загрузки комментариев");
        }
    }

    // Вспомогательные методы
    private CardView createCard() {
        CardView card = new CardView(this);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        layoutParams.setMargins(0, 0, 0, 20);
        card.setLayoutParams(layoutParams);
        card.setCardBackgroundColor(getColor(R.color.surface_dark));
        card.setCardElevation(8);
        card.setRadius(16);
        return card;
    }

    private LinearLayout createCardContent() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 50, 50, 50);
        return layout;
    }

    private TextView createTextView(String text, int textSize, int colorRes) {
        TextView textView = new TextView(this);
        textView.setText(text);
        textView.setTextSize(textSize);
        textView.setTextColor(getColor(colorRes));
        return textView;
    }

    private String getFavoriteGenre(Map<String, Integer> genreStats) {
        if (genreStats == null || genreStats.isEmpty()) return null;

        String favoriteGenre = null;
        int maxCount = 0;

        for (Map.Entry<String, Integer> entry : genreStats.entrySet()) {
            if (entry.getValue() > maxCount) {
                maxCount = entry.getValue();
                favoriteGenre = entry.getKey();
            }
        }

        return favoriteGenre;
    }

    private void showErrorMessage(String message) {
        LinearLayout container = findViewById(R.id.profileContainer);
        container.removeAllViews();

        CardView errorCard = createCard();
        LinearLayout cardContent = createCardContent();

        TextView errorText = createTextView(message, 16, R.color.text_primary);
        cardContent.addView(errorText);
        errorCard.addView(cardContent);
        container.addView(errorCard);

        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (dbHelper != null) {
            dbHelper.close();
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
}