package com.example.miomed.Api;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;
import java.io.IOException;
import java.security.GeneralSecurityException;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

public class AuthInterceptor implements Interceptor {
    private static final String PREFS_FILE = "AUTH_PREFS_SECURE";
    private static final String TOKEN_KEY = "AUTH_TOKEN";

    private final Context context;

    public AuthInterceptor(Context context) {
        this.context = context.getApplicationContext();
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request originalRequest = chain.request();

        String token = getTokenFromPrefs();

        if (token == null) {
            Log.d("AuthInterceptor", "Token non trovato, richiesta in chiaro.");
            return chain.proceed(originalRequest);
        }

        Log.d("AuthInterceptor", "Token trovato, aggiungo header Authorization.");
        Request newRequest = originalRequest.newBuilder()
                .header("Authorization", "Bearer " + token)
                .build();

        return chain.proceed(newRequest);
    }

    private String getTokenFromPrefs() {
        try {
            SharedPreferences prefs = getEncryptedPrefs(context);
            return prefs.getString(TOKEN_KEY, null);
        } catch (GeneralSecurityException | IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    private SharedPreferences getEncryptedPrefs(Context context) throws GeneralSecurityException, IOException {
        String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);

        return EncryptedSharedPreferences.create(
                PREFS_FILE,
                masterKeyAlias,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        );
    }

    public void deleteToken(Context context) {
        try {
            SharedPreferences prefs = getEncryptedPrefs(context);
            SharedPreferences.Editor editor = prefs.edit();

            editor.remove(TOKEN_KEY);

            editor.apply();

        } catch (GeneralSecurityException | IOException e) {
            e.printStackTrace();
        }
    }
}