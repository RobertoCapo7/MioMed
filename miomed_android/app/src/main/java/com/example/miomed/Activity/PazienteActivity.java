package com.example.miomed.Activity;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.view.WindowManager;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;

import com.example.miomed.Fragment.PazienteCartellaFragment;
import com.example.miomed.Fragment.PazienteHomeFragment;
import com.example.miomed.Fragment.PazienteProfiloFragment;
import com.example.miomed.Fragment.PazienteVisiteFragment;
import com.example.miomed.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

public class PazienteActivity extends AppCompatActivity {
    private static final String PREFS_FILE = "AUTH_PREFS_SECURE";
    private static final String TOKEN_KEY = "AUTH_TOKEN";
    private String currentUserName = "Paziente";


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_paziente);
        loadUserName();

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation_bar);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN);
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int id = item.getItemId();

            if (id == R.id.bottom_navigation_bar) {
                selectedFragment = PazienteHomeFragment.newInstance(currentUserName, false);
            }
            else if (id == R.id.nav_cerca) {
                selectedFragment = PazienteHomeFragment.newInstance(currentUserName, false);
            }
            else if (id == R.id.nav_visite) {
                selectedFragment = new PazienteVisiteFragment();
            } else if (id == R.id.nav_cartella) {
                selectedFragment = new PazienteCartellaFragment();
            } else if (id == R.id.nav_profilo) {
                selectedFragment = new PazienteProfiloFragment();
            }

            if (selectedFragment != null) {
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, selectedFragment)
                        .commit();
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, PazienteHomeFragment.newInstance(currentUserName, false))
                    .commit();
            bottomNav.setSelectedItemId(R.id.bottom_navigation_bar);
        }
    }

    private void loadUserName() {
        try {
            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            SharedPreferences prefs = EncryptedSharedPreferences.create(
                    PREFS_FILE,
                    masterKeyAlias,
                    getApplicationContext(),
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );

            String token = prefs.getString(TOKEN_KEY, null);

            if (token != null) {
                String[] split = token.split("\\.");
                if (split.length > 1) {
                    String payload = new String(Base64.decode(split[1], Base64.URL_SAFE), "UTF-8");
                    JsonObject json = new Gson().fromJson(payload, JsonObject.class);

                    if (json.has("given_name")) {
                        currentUserName = json.get("given_name").getAsString();
                    } else if (json.has("name")) {
                        currentUserName = json.get("name").getAsString();
                    } else if (json.has("preferred_username")) {
                        currentUserName = json.get("preferred_username").getAsString();
                    }
                }
            }
        } catch (Exception e) {
            Log.e("HOME_ACTIVITY", "Errore recupero nome utente dal token", e);
        }
    }
}