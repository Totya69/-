package com.example.project_chikatilo;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import android.view.View;
import com.google.android.material.textfield.TextInputLayout;
import android.os.Handler;
public class MainActivity extends AppCompatActivity {

    private EditText etUsername, etEmail, etPassword;
    private Button btnLogin, btnRegister;
    private TextView tvToggleAuth;
    private boolean isLoginMode = true;
    private DatabaseHelper dbHelper;
    private TextInputLayout usernameLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DatabaseHelper(this);

        initializeViews();
        setupClickListeners();

        setLoginMode(true);
    }
    private void initializeViews() {
        usernameLayout = findViewById(R.id.usernameLayout);
        etUsername = findViewById(R.id.etUsername);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnRegister = findViewById(R.id.btnRegister);
        tvToggleAuth = findViewById(R.id.tvToggleAuth);
    }

    private void setupClickListeners() {
        btnLogin.setOnClickListener(v -> {
            if (validateInputs()) {
                loginUser();
            }
        });

        btnRegister.setOnClickListener(v -> {
            if (validateInputs()) {
                registerUser();
            }
        });

        tvToggleAuth.setOnClickListener(v -> {
            isLoginMode = !isLoginMode;
            setLoginMode(isLoginMode);
        });
    }

    private void setLoginMode(boolean loginMode) {
        isLoginMode = loginMode;

        if (loginMode) {
            // Режим входа
            usernameLayout.setVisibility(View.GONE);
            btnLogin.setVisibility(View.VISIBLE);
            btnRegister.setVisibility(View.GONE);
            tvToggleAuth.setText("Нет аккаунта? Зарегистрируйтесь");
        } else {
            // Режим регистрации
            usernameLayout.setVisibility(View.VISIBLE);
            btnLogin.setVisibility(View.GONE);
            btnRegister.setVisibility(View.VISIBLE);
            tvToggleAuth.setText("Уже есть аккаунт? Войдите");
        }

        // Очищаем поля
        etUsername.setText("");
        etEmail.setText("");
        etPassword.setText("");
    }

    private boolean validateInputs() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Заполните все поля", Toast.LENGTH_SHORT).show();
            return false;
        }

        if (!isLoginMode) {
            String username = etUsername.getText().toString().trim();
            if (username.isEmpty()) {
                Toast.makeText(this, "Введите имя пользователя", Toast.LENGTH_SHORT).show();
                return false;
            }

            if (username.length() < 3) {
                Toast.makeText(this, "Имя пользователя должно быть не менее 3 символов", Toast.LENGTH_SHORT).show();
                return false;
            }
        }

        if (password.length() < 4) {
            Toast.makeText(this, "Пароль должен быть не менее 4 символов", Toast.LENGTH_SHORT).show();
            return false;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Введите корректный email", Toast.LENGTH_SHORT).show();
            return false;
        }

        return true;
    }

    private void loginUser() {
        try {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            Log.d("LoginDebug", "Attempting login with email: " + email);

            // Получаем username по email
            String username = dbHelper.getUsernameByEmail(email);
            Log.d("LoginDebug", "Found username: " + username);

            if (username == null) {
                // Пробуем войти по username
                username = email;
                Log.d("LoginDebug", "Using email as username: " + username);
            }

            boolean loginResult = dbHelper.loginUser(username, password);
            Log.d("LoginDebug", "Login result: " + loginResult);

            if (loginResult) {
                Toast.makeText(this, "Успешный вход!", Toast.LENGTH_SHORT).show();
                navigateToGenreList(username);
            } else {
                Toast.makeText(this, "Неверный email/username или пароль", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e("MainActivity", "Login error: " + e.getMessage(), e);
            Toast.makeText(this, "Ошибка входа: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void registerUser() {
        try {
            String username = etUsername.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            Log.d("RegisterDebug", "Attempting registration: " + username + ", " + email);

            if (dbHelper.registerUser(username, email, password)) {
                Toast.makeText(this, "Регистрация успешна!", Toast.LENGTH_SHORT).show();
                navigateToGenreList(username);
            } else {
                Toast.makeText(this, "Пользователь с таким именем или email уже существует", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e("MainActivity", "Registration error: " + e.getMessage(), e);
            Toast.makeText(this, "Ошибка регистрации: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void navigateToGenreList(String username) {
        Intent intent = new Intent(MainActivity.this, GenreListActivity.class);
        intent.putExtra("username", username);
        startActivity(intent);
        overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (dbHelper != null) {
            dbHelper.close();
        }
    }
}