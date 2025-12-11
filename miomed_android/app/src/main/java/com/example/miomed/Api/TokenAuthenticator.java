package com.example.miomed.Api;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;
import com.example.miomed.Activity.MainActivity;
import com.example.miomed.RequestResponse.KeycloakTokenResponse;
import java.io.IOException;
import okhttp3.Authenticator;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.Route;
import retrofit2.Call;

public class TokenAuthenticator implements Authenticator {
    private final Context context;
    private final BackendApiService keycloakService;
    private static final String PREFS_FILE = "AUTH_PREFS_SECURE";
    private static final String KEY_ACCESS_TOKEN = "AUTH_TOKEN";
    private static final String KEY_REFRESH_TOKEN = "REFRESH_TOKEN";

    public TokenAuthenticator(Context context) {
        this.context = context;
        this.keycloakService = BackendClient.getKeycloakService(context);
    }

    @Override
    public Request authenticate(Route route, Response response) throws IOException {
        if (responseCount(response) > 1) {
            forceLogout();
            return null;
        }

        String refreshToken = getRefreshToken();

        if (refreshToken == null) {
            forceLogout();
            return null;
        }

        Call<KeycloakTokenResponse> call = keycloakService.refreshToken(
                "refresh_token",
                "mio_med_android_client",
                refreshToken
        );

        try {
            retrofit2.Response<KeycloakTokenResponse> tokenResponse = call.execute();

            if (tokenResponse.isSuccessful() && tokenResponse.body() != null) {
                String newAccessToken = tokenResponse.body().getAccessToken();
                String newRefreshToken = tokenResponse.body().getRefreshToken();

                saveTokens(newAccessToken, newRefreshToken);

                return response.request().newBuilder()
                        .header("Authorization", "Bearer " + newAccessToken)
                        .build();
            } else {
                forceLogout();
                return null;
            }
        } catch (Exception e) {
            e.printStackTrace();
            forceLogout();
            return null;
        }
    }

    private int responseCount(Response response) {
        int result = 1;
        while ((response = response.priorResponse()) != null) {
            result++;
        }
        return result;
    }

    private String getRefreshToken() {
        try {
            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            SharedPreferences prefs = EncryptedSharedPreferences.create(
                    PREFS_FILE, masterKeyAlias, context,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
            return prefs.getString(KEY_REFRESH_TOKEN, null);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private void saveTokens(String access, String refresh) {
        try {
            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            SharedPreferences prefs = EncryptedSharedPreferences.create(
                    PREFS_FILE, masterKeyAlias, context,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
            prefs.edit()
                    .putString(KEY_ACCESS_TOKEN, access)
                    .putString(KEY_REFRESH_TOKEN, refresh)
                    .apply();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void clearEncryptedPrefs() {
        try {
            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            SharedPreferences prefs = EncryptedSharedPreferences.create(
                    PREFS_FILE, masterKeyAlias, context,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
            prefs.edit().clear().apply();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void forceLogout() {
        clearEncryptedPrefs();

        Intent intent = new Intent(context, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        context.startActivity(intent);
    }
}