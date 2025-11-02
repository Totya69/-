package com.example.project_chikatilo;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;
import androidx.annotation.NonNull;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String TAG = "DatabaseHelper";
    private static final String DATABASE_NAME = "CinemaDB";
    private static final int DATABASE_VERSION = 3;

    // Firebase
    private FirebaseFirestore firestore;
    private FirebaseAuth firebaseAuth;
    private String currentUserId;

    // Таблицы
    private static final String TABLE_USERS = "users";
    private static final String TABLE_WATCH_HISTORY = "watch_history";
    private static final String TABLE_FAVORITES = "favorites";
    private static final String TABLE_COMMENTS = "comments";
    private static final String TABLE_AUTH = "user_auth";

    // Колонки
    private static final String COLUMN_USER_ID = "user_id";
    private static final String COLUMN_USERNAME = "username";
    private static final String COLUMN_EMAIL = "email";
    private static final String COLUMN_JOIN_DATE = "join_date";
    private static final String COLUMN_FIREBASE_UID = "firebase_uid";
    private static final String COLUMN_HISTORY_ID = "history_id";
    private static final String COLUMN_MOVIE_TITLE = "movie_title";
    private static final String COLUMN_GENRE = "genre";
    private static final String COLUMN_WATCH_DATE = "watch_date";
    private static final String COLUMN_FAVORITE_ID = "favorite_id";
    private static final String COLUMN_COMMENT_ID = "comment_id";
    private static final String COLUMN_COMMENT_TEXT = "comment_text";
    private static final String COLUMN_COMMENT_DATE = "comment_date";
    private static final String COLUMN_AUTH_ID = "auth_id";
    private static final String COLUMN_PASSWORD_HASH = "password_hash";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        initializeFirebase();
    }

    private void initializeFirebase() {
        try {
            firestore = FirebaseFirestore.getInstance();
            firebaseAuth = FirebaseAuth.getInstance();

            FirebaseUser currentUser = firebaseAuth.getCurrentUser();
            if (currentUser != null) {
                currentUserId = currentUser.getUid();
                Log.d(TAG, "Firebase initialized with user: " + currentUser.getEmail());
            } else {
                // Анонимная аутентификация для работы Firebase
                firebaseAuth.signInAnonymously()
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                currentUserId = firebaseAuth.getCurrentUser().getUid();
                                Log.d(TAG, "Firebase anonymous auth successful");
                                // Синхронизируем существующих пользователей после аутентификации
                                syncExistingUsersToFirebase();
                            } else {
                                Log.e(TAG, "Firebase anonymous auth failed", task.getException());
                                // Продолжаем работу без Firebase
                            }
                        });
            }
        } catch (Exception e) {
            Log.e(TAG, "Error initializing Firebase", e);
            // Продолжаем работу даже если Firebase не доступен
        }
    }


    @Override
    public void onCreate(SQLiteDatabase db) {
        createTables(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        Log.d(TAG, "Upgrading database from version " + oldVersion + " to " + newVersion);

        try {
            if (oldVersion < 2) {
                // Для версий ниже 2 - создаем все таблицы с нуля
                createTables(db);
            } else if (oldVersion < 3) {
                // Для версии 2 -> 3: пересоздаем таблицу аутентификации если нужно
                db.execSQL("DROP TABLE IF EXISTS " + TABLE_AUTH);
                String CREATE_AUTH_TABLE = "CREATE TABLE " + TABLE_AUTH + "("
                        + COLUMN_AUTH_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                        + COLUMN_USERNAME + " TEXT UNIQUE,"
                        + COLUMN_EMAIL + " TEXT UNIQUE,"
                        + COLUMN_PASSWORD_HASH + " TEXT" + ")";
                db.execSQL(CREATE_AUTH_TABLE);
                Log.d(TAG, "Recreated auth table for version 3");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error during database upgrade: " + e.getMessage(), e);
            // Если что-то пошло не так, пересоздаем все таблицы
            dropAllTables(db);
            createTables(db);
        }
    }

    // Добавьте этот вспомогательный метод
    private void dropAllTables(SQLiteDatabase db) {
        try {
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_AUTH);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_WATCH_HISTORY);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_FAVORITES);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_COMMENTS);
            Log.d(TAG, "Dropped all tables");
        } catch (Exception e) {
            Log.e(TAG, "Error dropping tables: " + e.getMessage(), e);
        }
    }

    private void createTables(SQLiteDatabase db) {
        // Таблица пользователей
        String CREATE_USERS_TABLE = "CREATE TABLE " + TABLE_USERS + "("
                + COLUMN_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + COLUMN_USERNAME + " TEXT UNIQUE,"
                + COLUMN_EMAIL + " TEXT UNIQUE,"
                + COLUMN_JOIN_DATE + " TEXT,"
                + COLUMN_FIREBASE_UID + " TEXT" + ")";
        db.execSQL(CREATE_USERS_TABLE);

        // Таблица аутентификации
        String CREATE_AUTH_TABLE = "CREATE TABLE " + TABLE_AUTH + "("
                + COLUMN_AUTH_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + COLUMN_USERNAME + " TEXT UNIQUE,"
                + COLUMN_EMAIL + " TEXT UNIQUE,"
                + COLUMN_PASSWORD_HASH + " TEXT" + ")";
        db.execSQL(CREATE_AUTH_TABLE);

        // Таблица истории просмотров
        String CREATE_HISTORY_TABLE = "CREATE TABLE " + TABLE_WATCH_HISTORY + "("
                + COLUMN_HISTORY_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + COLUMN_USER_ID + " INTEGER,"
                + COLUMN_MOVIE_TITLE + " TEXT,"
                + COLUMN_GENRE + " TEXT,"
                + COLUMN_WATCH_DATE + " TEXT" + ")";
        db.execSQL(CREATE_HISTORY_TABLE);

        // Таблица избранного
        String CREATE_FAVORITES_TABLE = "CREATE TABLE " + TABLE_FAVORITES + "("
                + COLUMN_FAVORITE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + COLUMN_USER_ID + " INTEGER,"
                + COLUMN_MOVIE_TITLE + " TEXT,"
                + COLUMN_GENRE + " TEXT" + ")";
        db.execSQL(CREATE_FAVORITES_TABLE);

        // Таблица комментариев
        String CREATE_COMMENTS_TABLE = "CREATE TABLE " + TABLE_COMMENTS + "("
                + COLUMN_COMMENT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + COLUMN_USER_ID + " INTEGER,"
                + COLUMN_MOVIE_TITLE + " TEXT,"
                + COLUMN_COMMENT_TEXT + " TEXT,"
                + COLUMN_COMMENT_DATE + " TEXT" + ")";
        db.execSQL(CREATE_COMMENTS_TABLE);

        Log.d(TAG, "All tables created successfully");
    }

    // 🔐 МЕТОДЫ АУТЕНТИФИКАЦИИ

    public boolean registerUser(String username, String email, String password) {
        SQLiteDatabase db = this.getWritableDatabase();

        Log.d(TAG, "=== REGISTER USER START ===");
        Log.d(TAG, "Username: " + username + ", Email: " + email);

        try {
            // Проверяем, не существует ли уже пользователь
            boolean userExists = isUserExists(username, email);
            Log.d(TAG, "User exists check: " + userExists);

            if (userExists) {
                Log.d(TAG, "User already exists: " + username);
                return false;
            }

            // Хэшируем пароль
            String passwordHash = simpleHash(password);
            Log.d(TAG, "Password hash created");

            // Начинаем транзакцию
            db.beginTransaction();
            Log.d(TAG, "Transaction started");

            try {
                // Вставляем в таблицу аутентификации
                ContentValues authValues = new ContentValues();
                authValues.put(COLUMN_USERNAME, username);
                authValues.put(COLUMN_EMAIL, email);
                authValues.put(COLUMN_PASSWORD_HASH, passwordHash);

                long authResult = db.insert(TABLE_AUTH, null, authValues);
                Log.d(TAG, "Auth table insert result: " + authResult);

                if (authResult == -1) {
                    db.endTransaction();
                    Log.e(TAG, "Failed to insert into auth table");
                    return false;
                }

                // Создаем запись в таблице пользователей
                ContentValues userValues = new ContentValues();
                userValues.put(COLUMN_USERNAME, username);
                userValues.put(COLUMN_EMAIL, email);
                userValues.put(COLUMN_JOIN_DATE, getCurrentDateTime());

                if (currentUserId != null) {
                    userValues.put(COLUMN_FIREBASE_UID, currentUserId);
                }

                long userResult = db.insert(TABLE_USERS, null, userValues);
                Log.d(TAG, "Users table insert result: " + userResult);

                if (userResult == -1) {
                    // Откатываем запись аутентификации
                    db.delete(TABLE_AUTH, COLUMN_USERNAME + "=?", new String[]{username});
                    db.endTransaction();
                    Log.e(TAG, "Failed to create user record");
                    return false;
                }

                db.setTransactionSuccessful();
                Log.d(TAG, "=== REGISTER USER SUCCESS ===");
                return true;

            } finally {
                db.endTransaction();
                Log.d(TAG, "Transaction ended");
            }

        } catch (Exception e) {
            Log.e(TAG, "Error during registration: " + e.getMessage(), e);
            return false;
        }
    }
    public boolean loginUser(String usernameOrEmail, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;

        try {
            String query = "SELECT " + COLUMN_PASSWORD_HASH + ", " + COLUMN_USERNAME +
                    " FROM " + TABLE_AUTH +
                    " WHERE " + COLUMN_USERNAME + "=? OR " + COLUMN_EMAIL + "=?";

            cursor = db.rawQuery(query, new String[]{usernameOrEmail, usernameOrEmail});

            if (cursor != null && cursor.moveToFirst()) {
                String storedHash = cursor.getString(0);
                String username = cursor.getString(1);

                // Проверяем пароль
                if (simpleHash(password).equals(storedHash)) {
                    Log.d(TAG, "User logged in successfully: " + username);
                    return true;
                }
            }

            Log.d(TAG, "Login failed for: " + usernameOrEmail);
            return false;

        } catch (Exception e) {
            Log.e(TAG, "Error during login: " + e.getMessage(), e);
            return false;
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    public boolean isUserExists(String username, String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;

        try {
            String query = "SELECT " + COLUMN_AUTH_ID +
                    " FROM " + TABLE_AUTH +
                    " WHERE " + COLUMN_USERNAME + "=? OR " + COLUMN_EMAIL + "=?";

            Log.d(TAG, "Checking if user exists - Username: " + username + ", Email: " + email);
            Log.d(TAG, "SQL: " + query);

            cursor = db.rawQuery(query, new String[]{username, email});

            boolean exists = (cursor.getCount() > 0);
            Log.d(TAG, "User exists result: " + exists + " (found " + cursor.getCount() + " records)");

            // Если нашли записи, покажем какие именно
            if (exists && cursor.moveToFirst()) {
                do {
                    int foundId = cursor.getInt(0);
                    Log.d(TAG, "Found conflicting record with ID: " + foundId);
                } while (cursor.moveToNext());
            }

            return exists;
        } catch (Exception e) {
            Log.e(TAG, "Error in isUserExists: " + e.getMessage(), e);
            return false;
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }
    public String getUsernameByEmail(String email) {
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.query(TABLE_AUTH, new String[]{COLUMN_USERNAME},
                COLUMN_EMAIL + "=?", new String[]{email}, null, null, null);

        String username = null;
        if (cursor != null && cursor.moveToFirst()) {
            username = cursor.getString(0);
            cursor.close();
        }
        return username;
    }

    // 🔄 СИНХРОНИЗАЦИЯ С FIREBASE

    public void syncUserToFirebase(String username, String email, String joinDate) {
        if (currentUserId == null) {
            Log.d(TAG, "Cannot sync user: no Firebase user ID");
            return;
        }

        Map<String, Object> user = new HashMap<>();
        user.put("username", username);
        user.put("email", email);
        user.put("join_date", joinDate != null ? joinDate : getCurrentDateTime());
        user.put("last_sync", new Date());
        user.put("platform", "android");

        firestore.collection("users").document(currentUserId)
                .set(user)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "User successfully synced to Firebase: " + username);
                    // Обновляем Firebase UID в локальной базе
                    updateUserFirebaseUid(username, currentUserId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to sync user to Firebase: " + e.getMessage());
                });
    }

    public void syncUserToFirebase(String username, String email) {
        syncUserToFirebase(username, email, null);
    }

    // 📊 МЕТОДЫ ДЛЯ АНАЛИТИКИ ИЗ FIREBASE

    public void getFirebaseStatistics(String username, final StatisticsCallback callback) {
        if (currentUserId == null) {
            Log.d(TAG, "No Firebase user ID, returning empty statistics");
            callback.onStatisticsLoaded(new HashMap<>());
            return;
        }

        firestore.collection("users").document(currentUserId)
                .collection("watch_history")
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot queryDocumentSnapshots) {
                        Map<String, Integer> stats = new HashMap<>();
                        int totalMovies = queryDocumentSnapshots.size();

                        for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                            String genre = document.getString("genre");
                            if (genre != null) {
                                stats.put(genre, stats.getOrDefault(genre, 0) + 1);
                            }
                        }

                        Log.d(TAG, "Firebase statistics loaded: " + stats.size() + " genres found");
                        callback.onStatisticsLoaded(stats);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.e(TAG, "Failed to load Firebase statistics: " + e.getMessage());
                        callback.onStatisticsLoaded(new HashMap<>());
                    }
                });
    }

    public interface StatisticsCallback {
        void onStatisticsLoaded(Map<String, Integer> statistics);
    }

    // 📈 ГИБРИДНЫЕ МЕТОДЫ ДЛЯ СТАТИСТИКИ

    public void getHybridStatistics(String username, final StatisticsCallback callback) {
        Log.d(TAG, "Loading hybrid statistics for user: " + username);

        // Сначала проверяем Firebase
        getFirebaseStatistics(username, new StatisticsCallback() {
            @Override
            public void onStatisticsLoaded(Map<String, Integer> firebaseStats) {
                if (firebaseStats != null && !firebaseStats.isEmpty()) {
                    Log.d(TAG, "Using Firebase statistics");
                    callback.onStatisticsLoaded(firebaseStats);

                    // Синхронизируем локальные данные с Firebase
                    syncLocalStatisticsToFirebase(username);
                } else {
                    Log.d(TAG, "Using local SQLite statistics");
                    Map<String, Integer> localStats = getGenreStatistics(username);
                    callback.onStatisticsLoaded(localStats);

                    // Загружаем локальные данные в Firebase
                    if (currentUserId != null) {
                        uploadLocalStatisticsToFirebase(username, localStats);
                    }
                }
            }
        });
    }

    // 🎯 ОСНОВНЫЕ МЕТОДЫ РАБОТЫ С ДАННЫМИ

    public void addToWatchHistory(String username, String movieTitle, String genre) {
        SQLiteDatabase db = this.getWritableDatabase();

        int userId = getUserId(username);
        if (userId == -1) {
            Log.e(TAG, "User not found: " + username);
            return;
        }

        ContentValues values = new ContentValues();
        values.put(COLUMN_USER_ID, userId);
        values.put(COLUMN_MOVIE_TITLE, movieTitle);
        values.put(COLUMN_GENRE, genre);
        values.put(COLUMN_WATCH_DATE, getCurrentDateTime());

        long result = db.insert(TABLE_WATCH_HISTORY, null, values);
        if (currentUserId != null) {
            syncWatchHistoryToFirebase(username, movieTitle, genre);
        }
        if (result != -1) {
            Log.d(TAG, "Added to watch history: " + movieTitle);
            if (currentUserId != null) {
                syncWatchHistoryToFirebase(username, movieTitle, genre);
            }
        } else {
            Log.e(TAG, "Failed to add to watch history: " + movieTitle);
        }
    }

    public void addToFavorites(String username, String movieTitle, String genre) {
        SQLiteDatabase db = this.getWritableDatabase();

        int userId = getUserId(username);
        if (userId == -1) {
            Log.e(TAG, "User not found: " + username);
            return;
        }
        if (currentUserId != null) {
            syncFavoriteToFirebase(username, movieTitle, genre);
        }
        if (!isMovieInFavorites(userId, movieTitle)) {
            ContentValues values = new ContentValues();
            values.put(COLUMN_USER_ID, userId);
            values.put(COLUMN_MOVIE_TITLE, movieTitle);
            values.put(COLUMN_GENRE, genre);

            long result = db.insert(TABLE_FAVORITES, null, values);

            if (result != -1) {
                Log.d(TAG, "Added to favorites: " + movieTitle);
                if (currentUserId != null) {
                    syncFavoriteToFirebase(username, movieTitle, genre);
                }
            } else {
                Log.e(TAG, "Failed to add to favorites: " + movieTitle);
            }
        } else {
            Log.d(TAG, "Movie already in favorites: " + movieTitle);
        }
    }

    public void addComment(String username, String movieTitle, String commentText) {
        SQLiteDatabase db = this.getWritableDatabase();

        int userId = getUserId(username);
        if (userId == -1) {
            Log.e(TAG, "User not found: " + username);
            return;
        }

        ContentValues values = new ContentValues();
        values.put(COLUMN_USER_ID, userId);
        values.put(COLUMN_MOVIE_TITLE, movieTitle);
        values.put(COLUMN_COMMENT_TEXT, commentText);
        values.put(COLUMN_COMMENT_DATE, getCurrentDateTime());

        long result = db.insert(TABLE_COMMENTS, null, values);
        if (currentUserId != null) {
            syncCommentToFirebase(username, movieTitle, commentText);
        }
        if (result != -1) {
            Log.d(TAG, "Comment added for movie: " + movieTitle);
            if (currentUserId != null) {
                syncCommentToFirebase(username, movieTitle, commentText);
            }
        } else {
            Log.e(TAG, "Failed to add comment for movie: " + movieTitle);
        }
    }

    // 📖 МЕТОДЫ ДЛЯ ПОЛУЧЕНИЯ ДАННЫХ

    public List<String> getWatchHistory(String username) {
        List<String> history = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        int userId = getUserId(username);
        if (userId == -1) {
            return history;
        }

        String query = "SELECT " + COLUMN_MOVIE_TITLE + ", " + COLUMN_WATCH_DATE +
                " FROM " + TABLE_WATCH_HISTORY +
                " WHERE " + COLUMN_USER_ID + " = ?" +
                " ORDER BY " + COLUMN_HISTORY_ID + " DESC LIMIT 10";

        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(userId)});

        if (cursor.moveToFirst()) {
            do {
                String movieTitle = cursor.getString(0);
                String watchDate = cursor.getString(1);
                history.add(movieTitle + " (" + formatDateForDisplay(watchDate) + ")");
            } while (cursor.moveToNext());
        }
        cursor.close();

        return history;
    }
    private void syncLocalStatisticsToFirebase(String username) {
        if (currentUserId == null) return;

        Map<String, Integer> localStats = getGenreStatistics(username);
        uploadLocalStatisticsToFirebase(username, localStats);
    }

    private void uploadLocalStatisticsToFirebase(String username, Map<String, Integer> localStats) {
        if (currentUserId == null || localStats == null) return;

        for (Map.Entry<String, Integer> entry : localStats.entrySet()) {
            String genre = entry.getKey();
            int count = entry.getValue();

            // Для каждой записи в истории создаем документ в Firebase
            for (int i = 0; i < count; i++) {
                Map<String, Object> history = new HashMap<>();
                history.put("username", username);
                history.put("genre", genre);
                history.put("watch_date", new Date());
                history.put("sync_timestamp", System.currentTimeMillis());
                history.put("source", "local_sync");

                firestore.collection("users").document(currentUserId)
                        .collection("watch_history")
                        .add(history);
            }
        }
        Log.d(TAG, "Local statistics uploaded to Firebase");
    }
    public List<String> getFavorites(String username) {
        List<String> favorites = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        int userId = getUserId(username);
        if (userId == -1) {
            return favorites;
        }

        String query = "SELECT " + COLUMN_MOVIE_TITLE +
                " FROM " + TABLE_FAVORITES +
                " WHERE " + COLUMN_USER_ID + " = ?" +
                " ORDER BY " + COLUMN_FAVORITE_ID + " DESC";

        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(userId)});

        if (cursor.moveToFirst()) {
            do {
                favorites.add(cursor.getString(0));
            } while (cursor.moveToNext());
        }
        cursor.close();

        return favorites;
    }

    public List<String> getComments(String username) {
        List<String> comments = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        int userId = getUserId(username);
        if (userId == -1) {
            return comments;
        }

        String query = "SELECT " + COLUMN_MOVIE_TITLE + ", " + COLUMN_COMMENT_TEXT + ", " + COLUMN_COMMENT_DATE +
                " FROM " + TABLE_COMMENTS +
                " WHERE " + COLUMN_USER_ID + " = ?" +
                " ORDER BY " + COLUMN_COMMENT_ID + " DESC";

        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(userId)});

        if (cursor.moveToFirst()) {
            do {
                String movieTitle = cursor.getString(0);
                String commentText = cursor.getString(1);
                String commentDate = cursor.getString(2);
                comments.add("«" + movieTitle + "» (" + formatDateForDisplay(commentDate) + "):\n" + commentText);
            } while (cursor.moveToNext());
        }
        cursor.close();

        return comments;
    }

    public Map<String, Integer> getGenreStatistics(String username) {
        Map<String, Integer> stats = new HashMap<>();
        SQLiteDatabase db = this.getReadableDatabase();

        int userId = getUserId(username);
        if (userId == -1) {
            return stats;
        }

        String query = "SELECT " + COLUMN_GENRE + ", COUNT(*) as count" +
                " FROM " + TABLE_WATCH_HISTORY +
                " WHERE " + COLUMN_USER_ID + " = ?" +
                " GROUP BY " + COLUMN_GENRE;

        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(userId)});

        if (cursor.moveToFirst()) {
            do {
                String genre = cursor.getString(0);
                int count = cursor.getInt(1);
                stats.put(genre, count);
            } while (cursor.moveToNext());
        }
        cursor.close();

        return stats;
    }

    public int getTotalWatchedMovies(String username) {
        SQLiteDatabase db = this.getReadableDatabase();

        int userId = getUserId(username);
        if (userId == -1) {
            return 0;
        }

        String query = "SELECT COUNT(*) FROM " + TABLE_WATCH_HISTORY +
                " WHERE " + COLUMN_USER_ID + " = ?";

        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(userId)});

        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();

        return count;
    }

    public int getDaysInApp(String username) {
        String joinDate = getUserJoinDate(username);
        if (joinDate == null) {
            return 1;
        }

        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            Date join = sdf.parse(joinDate);
            long diff = System.currentTimeMillis() - join.getTime();
            int days = (int) (diff / (1000 * 60 * 60 * 24));
            return Math.max(days, 1);
        } catch (Exception e) {
            return 1;
        }
    }

    public String getUserJoinDate(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COLUMN_JOIN_DATE},
                COLUMN_USERNAME + "=?", new String[]{username}, null, null, null);

        String joinDate = null;
        if (cursor != null && cursor.moveToFirst()) {
            joinDate = cursor.getString(0);
            cursor.close();
        }
        return joinDate;
    }
    private void syncExistingUsersToFirebase() {
        if (currentUserId == null) return;

        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;

        try {
            // Получаем всех пользователей из локальной базы
            cursor = db.query(TABLE_USERS, new String[]{COLUMN_USERNAME, COLUMN_EMAIL, COLUMN_JOIN_DATE},
                    null, null, null, null, null);

            if (cursor != null && cursor.moveToFirst()) {
                do {
                    String username = cursor.getString(0);
                    String email = cursor.getString(1);
                    String joinDate = cursor.getString(2);

                    // Синхронизируем каждого пользователя с Firebase
                    syncUserToFirebase(username, email, joinDate);

                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error syncing existing users to Firebase: " + e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    public boolean isFirebaseConnected() {
        return currentUserId != null && firestore != null && firebaseAuth != null;
    }

    // 🔧 ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ

    private int getUserId(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COLUMN_USER_ID},
                COLUMN_USERNAME + "=?", new String[]{username}, null, null, null);

        int userId = -1;
        if (cursor != null && cursor.moveToFirst()) {
            userId = cursor.getInt(0);
            cursor.close();
        }
        return userId;
    }

    private boolean isMovieInFavorites(int userId, String movieTitle) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_FAVORITES, new String[]{COLUMN_FAVORITE_ID},
                COLUMN_USER_ID + "=? AND " + COLUMN_MOVIE_TITLE + "=?",
                new String[]{String.valueOf(userId), movieTitle}, null, null, null);

        boolean exists = (cursor.getCount() > 0);
        cursor.close();
        return exists;
    }

    private void updateUserFirebaseUid(String username, String firebaseUid) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_FIREBASE_UID, firebaseUid);

        db.update(TABLE_USERS, values, COLUMN_USERNAME + "=?", new String[]{username});
    }

    private String getCurrentDateTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        return sdf.format(new Date());
    }

    private String formatDateForDisplay(String dateString) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            Date date = sdf.parse(dateString);
            SimpleDateFormat displayFormat = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
            return displayFormat.format(date);
        } catch (Exception e) {
            return dateString;
        }
    }

    private String simpleHash(String password) {
        // Простой хэш для демонстрации (в реальном приложении используйте bcrypt или аналоги)
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes("UTF-8"));
            StringBuilder hexString = new StringBuilder();

            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }

            return hexString.toString();
        } catch (Exception e) {
            return Integer.toString(password.hashCode());
        }
    }

    // Методы синхронизации (остаются без изменений)
    public void syncWatchHistoryToFirebase(String username, String movieTitle, String genre) {
        if (currentUserId == null) {
            Log.d(TAG, "Firebase not available for sync");
            return;
        }

        try {
            Map<String, Object> history = new HashMap<>();
            history.put("username", username);
            history.put("movie_title", movieTitle);
            history.put("genre", genre);
            history.put("watch_date", new Date());
            history.put("sync_timestamp", System.currentTimeMillis());
            history.put("platform", "android");

            firestore.collection("users").document(currentUserId)
                    .collection("watch_history")
                    .add(history)
                    .addOnSuccessListener(documentReference -> {
                        Log.d(TAG, "Watch history synced to Firebase: " + movieTitle);
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Failed to sync watch history: " + e.getMessage());
                    });
        } catch (Exception e) {
            Log.e(TAG, "Error in syncWatchHistoryToFirebase: " + e.getMessage());
        }
    }

    public void syncFavoriteToFirebase(String username, String movieTitle, String genre) {
        if (currentUserId == null) return;

        Map<String, Object> favorite = new HashMap<>();
        favorite.put("username", username);
        favorite.put("movie_title", movieTitle);
        favorite.put("genre", genre);
        favorite.put("added_date", new Date());
        favorite.put("platform", "android");

        String documentId = movieTitle.replace(" ", "_").replace("/", "_").replace("\\", "_");

        firestore.collection("users").document(currentUserId)
                .collection("favorites")
                .document(documentId)
                .set(favorite);
    }
// В DatabaseHelper.java добавьте эти методы:

    // Метод для проверки, есть ли фильм в избранном
    public boolean isMovieInFavorites(String username, String movieTitle) {
        SQLiteDatabase db = this.getReadableDatabase();
        int userId = getUserId(username);
        if (userId == -1) return false;

        Cursor cursor = db.query(TABLE_FAVORITES, new String[]{COLUMN_FAVORITE_ID},
                COLUMN_USER_ID + "=? AND " + COLUMN_MOVIE_TITLE + "=?",
                new String[]{String.valueOf(userId), movieTitle}, null, null, null);

        boolean exists = (cursor.getCount() > 0);
        cursor.close();
        return exists;
    }

    // Метод для удаления из избранного
    public void removeFromFavorites(String username, String movieTitle) {
        SQLiteDatabase db = this.getWritableDatabase();
        int userId = getUserId(username);
        if (userId == -1) return;

        int deleted = db.delete(TABLE_FAVORITES,
                COLUMN_USER_ID + "=? AND " + COLUMN_MOVIE_TITLE + "=?",
                new String[]{String.valueOf(userId), movieTitle});

        if (deleted > 0) {
            Log.d(TAG, "Removed from favorites: " + movieTitle);
            if (currentUserId != null) {
                removeFavoriteFromFirebase(movieTitle);
            }
        }
    }

    // Метод для синхронизации удаления из избранного с Firebase
    private void removeFavoriteFromFirebase(String movieTitle) {
        if (currentUserId == null) return;

        String documentId = movieTitle.replace(" ", "_").replace("/", "_").replace("\\", "_");

        firestore.collection("users").document(currentUserId)
                .collection("favorites")
                .document(documentId)
                .delete()
                .addOnSuccessListener(aVoid -> Log.d(TAG, "Favorite removed from Firebase"))
                .addOnFailureListener(e -> Log.e(TAG, "Error removing favorite from Firebase", e));
    }
    public void syncCommentToFirebase(String username, String movieTitle, String commentText) {
        if (currentUserId == null) return;

        Map<String, Object> comment = new HashMap<>();
        comment.put("username", username);
        comment.put("movie_title", movieTitle);
        comment.put("comment_text", commentText);
        comment.put("comment_date", new Date());
        comment.put("sync_timestamp", System.currentTimeMillis());
        comment.put("platform", "android");

        firestore.collection("users").document(currentUserId)
                .collection("comments")
                .add(comment);
    }

    @Override
    public synchronized void close() {
        super.close();
        Log.d(TAG, "Database connection closed");
    }
    private boolean isTableExists(String tableName) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name=?", new String[]{tableName});
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        Log.d(TAG, "Table " + tableName + " exists: " + exists);
        return exists;
    }
    public void resetDatabase() {
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_AUTH);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_WATCH_HISTORY);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_FAVORITES);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_COMMENTS);

            createTables(db);
            Log.d(TAG, "Database reset successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error resetting database: " + e.getMessage(), e);
        }
    }
    public void debugPrintAllUsers() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;

        try {
            Log.d(TAG, "=== DEBUG: ALL USERS IN AUTH TABLE ===");
            cursor = db.rawQuery("SELECT * FROM " + TABLE_AUTH, null);
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    int id = cursor.getInt(cursor.getColumnIndex(COLUMN_AUTH_ID));
                    String username = cursor.getString(cursor.getColumnIndex(COLUMN_USERNAME));
                    String email = cursor.getString(cursor.getColumnIndex(COLUMN_EMAIL));
                    String hash = cursor.getString(cursor.getColumnIndex(COLUMN_PASSWORD_HASH));
                    Log.d(TAG, "ID: " + id + ", Username: " + username + ", Email: " + email + ", Hash: " + hash);
                } while (cursor.moveToNext());
            } else {
                Log.d(TAG, "AUTH table is EMPTY");
            }

            Log.d(TAG, "=== DEBUG: ALL USERS IN USERS TABLE ===");
            cursor = db.rawQuery("SELECT * FROM " + TABLE_USERS, null);
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    int id = cursor.getInt(cursor.getColumnIndex(COLUMN_USER_ID));
                    String username = cursor.getString(cursor.getColumnIndex(COLUMN_USERNAME));
                    String email = cursor.getString(cursor.getColumnIndex(COLUMN_EMAIL));
                    Log.d(TAG, "ID: " + id + ", Username: " + username + ", Email: " + email);
                } while (cursor.moveToNext());
            } else {
                Log.d(TAG, "USERS table is EMPTY");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in debugPrintAllUsers: " + e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

    }
}