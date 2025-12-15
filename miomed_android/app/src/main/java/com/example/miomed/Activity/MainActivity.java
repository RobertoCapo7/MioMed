package com.example.miomed.Activity;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.graphics.drawable.Drawable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;
import android.content.SharedPreferences;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;
import java.security.GeneralSecurityException;
import java.io.IOException;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import com.example.miomed.Api.BackendApiService;
import com.example.miomed.Api.BackendClient;
import com.example.miomed.RequestResponse.KeycloakTokenResponse;
import com.example.miomed.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public class MainActivity extends AppCompatActivity {
    EditText editTextEmail, editTextPassword;
    Button buttonLogin;
    TextView textViewRegister, textViewNewDoctor;
    BackendApiService keycloakService;
    private static final String PREFS_FILE = "AUTH_PREFS_SECURE";
    private static final String KEY_ACCESS_TOKEN = "AUTH_TOKEN";
    private static final String KEY_REFRESH_TOKEN = "REFRESH_TOKEN";
    private static final String KEYCLOAK_CLIENT_ID = "mio_med_android_client";
    private String tempEmail;
    private String tempPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        keycloakService = BackendClient.getKeycloakService(this);

        editTextEmail = findViewById(R.id.editTextEmail);
        editTextPassword = findViewById(R.id.editTextPassword);
        buttonLogin = findViewById(R.id.buttonLogin);
        textViewRegister = findViewById(R.id.textViewRegister);
        textViewNewDoctor = findViewById(R.id.textViewNewDoctor);

        checkForExistingSession();

        buttonLogin.setOnClickListener(v -> attemptLogin());

        textViewRegister.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, RegisterActivity.class)));
        textViewNewDoctor.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, RequestNewDoctorActivity.class)));
    }

    private void attemptLogin() {
        tempEmail = editTextEmail.getText().toString().trim();
        tempPassword = editTextPassword.getText().toString().trim();

        if (tempEmail.isEmpty() || tempPassword.isEmpty()) {
            Toast.makeText(this, "Inserisci email e password", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(tempEmail).matches()) {
            editTextEmail.setError("Inserisci un'email valida");
            editTextEmail.requestFocus();
            return;
        }

        String passwordRegex = "^(?=.*[0-9])(?=.*[A-Z]).{8,}$";
        if (!tempPassword.matches(passwordRegex)) {
            editTextPassword.setError("Password non valida (Min 8 car, 1 Maiusc, 1 Num)");
            editTextPassword.requestFocus();
            return;
        }

        performKeycloakLogin(null);
    }

    private void performKeycloakLogin(String otpCode) {
        Call<KeycloakTokenResponse> call = keycloakService.loginWithKeycloak(
                KEYCLOAK_CLIENT_ID,
                tempEmail,
                tempPassword,
                "password",
                otpCode
        );

        call.enqueue(new Callback<KeycloakTokenResponse>() {
            @Override
            public void onResponse(Call<KeycloakTokenResponse> call, Response<KeycloakTokenResponse> response) {
                if (response.isSuccessful() && response.body() != null) {

                    String accessToken = response.body().getAccessToken();
                    String refreshToken = response.body().getRefreshToken();

                    saveTokens(accessToken, refreshToken);
                    checkRoleAndNavigate(accessToken);

                } else {
                    handleLoginError(response, otpCode);
                }
            }

            @Override
            public void onFailure(Call<KeycloakTokenResponse> call, Throwable t) {
                Toast.makeText(MainActivity.this, "Errore di rete: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void handleLoginError(Response<KeycloakTokenResponse> response, String otpCode) {
        String errorBodyString = "";
        try {
            if (response.errorBody() != null) {
                errorBodyString = response.errorBody().string();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        Log.e("LOGIN_ERROR", "Code: " + response.code() + " Body: " + errorBodyString);

        if (errorBodyString.contains("Account is not fully set up")) {
            Intent intent = new Intent(MainActivity.this, InformationActivity.class);
            startActivity(intent);
            return;
        }

        if (otpCode == null) {
            showOtpDialog();
        } else {
            Toast.makeText(MainActivity.this, "Credenziali o OTP non validi", Toast.LENGTH_SHORT).show();
        }
    }

    private void checkRoleAndNavigate(String token) {
        try {
            String[] split = token.split("\\.");
            if (split.length < 2) {
                goToPatientHome();
                return;
            }

            String payload = new String(Base64.decode(split[1], Base64.URL_SAFE), "UTF-8");
            JsonObject jsonObject = new Gson().fromJson(payload, JsonObject.class);

            boolean isAdmin = false;
            boolean isDoctor = false;

            if (jsonObject.has("realm_access")) {
                JsonObject realmAccess = jsonObject.getAsJsonObject("realm_access");
                if (realmAccess.has("roles")) {
                    JsonArray roles = realmAccess.getAsJsonArray("roles");
                    for (JsonElement role : roles) {
                        String roleName = role.getAsString();
                        if ("admin".equals(roleName)) isAdmin = true;
                        if ("dottore".equals(roleName)) isDoctor = true;
                    }
                }
            }

            if (isAdmin) {
                goToAdminHome();
            } else if (isDoctor) {
                goToDoctorHome();
            } else {
                goToPatientHome();
            }

        } catch (Exception e) {
            Log.e("JWT_DECODE", "Errore decodifica: " + e.getMessage());
            goToPatientHome();
        }
    }

    private void goToPatientHome() {
        startActivity(new Intent(MainActivity.this, PazienteActivity.class));
        finish();
    }

    private void goToDoctorHome() {
        startActivity(new Intent(MainActivity.this, DottoreActivity.class));
        finish();
    }

    private void goToAdminHome() {
        startActivity(new Intent(MainActivity.this, AdminActivity.class));
        finish();
    }

    private void showOtpDialog() {
        LayoutInflater inflater = this.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_otp, null);
        TextInputEditText otpInput = dialogView.findViewById(R.id.otpEditText);

        Drawable icon = ContextCompat.getDrawable(this, android.R.drawable.ic_dialog_info);
        if (icon != null) {
            icon = DrawableCompat.wrap(icon);
            DrawableCompat.setTint(icon, ContextCompat.getColor(this, R.color.miomed));
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Verifica a 2 Fattori")
                .setView(dialogView)
                .setIcon(icon)
                .setCancelable(false)
                .setPositiveButton("VERIFICA", (dialog, which) -> {
                    String code = otpInput.getText().toString().trim();
                    if (code.length() == 6) {
                        performKeycloakLogin(code);
                    } else {
                        Toast.makeText(MainActivity.this, "Codice non valido", Toast.LENGTH_SHORT).show();
                        showOtpDialog();
                    }
                })
                .setNegativeButton("ANNULLA", (dialog, which) -> {
                    dialog.dismiss();
                    tempEmail = null;
                    tempPassword = null;
                })
                .show();
    }

    private void saveTokens(String accessToken, String refreshToken) {
        try {
            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            SharedPreferences prefs = EncryptedSharedPreferences.create(
                    PREFS_FILE,
                    masterKeyAlias,
                    getApplicationContext(),
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
            SharedPreferences.Editor editor = prefs.edit();
            editor.putString(KEY_ACCESS_TOKEN, accessToken);
            if (refreshToken != null) {
                editor.putString(KEY_REFRESH_TOKEN, refreshToken);
            }
            editor.apply();
        } catch (GeneralSecurityException | IOException e) {
            e.printStackTrace();
        }
    }

    private void checkForExistingSession() {
        String token = getToken();
        if (token != null && !isTokenExpired(token)) {
            Log.d("AUTO_LOGIN", "Sessione valida trovata.");
            checkRoleAndNavigate(token);
        } else {
            clearToken();
        }
    }

    private String getToken() {
        try {
            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            SharedPreferences prefs = EncryptedSharedPreferences.create(
                    PREFS_FILE,
                    masterKeyAlias,
                    getApplicationContext(),
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
            return prefs.getString(KEY_ACCESS_TOKEN, null);
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isTokenExpired(String token) {
        try {
            String[] split = token.split("\\.");
            if (split.length < 2) return true;
            String payload = new String(Base64.decode(split[1], Base64.URL_SAFE), "UTF-8");
            JsonObject jsonObject = new Gson().fromJson(payload, JsonObject.class);
            if (jsonObject.has("exp")) {
                long exp = jsonObject.get("exp").getAsLong();
                long now = System.currentTimeMillis() / 1000;
                return exp < (now - 10);
            }
        } catch (Exception e) {
            return true;
        }
        return false;
    }

    private void clearToken() {
        try {
            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            SharedPreferences prefs = EncryptedSharedPreferences.create(
                    PREFS_FILE,
                    masterKeyAlias,
                    getApplicationContext(),
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
            prefs.edit().clear().apply();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}