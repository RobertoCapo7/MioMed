package com.example.miomed.Fragment;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;
import com.example.miomed.Api.BackendApiService;
import com.example.miomed.Api.BackendClient;
import com.example.miomed.Activity.MainActivity;
import com.example.miomed.R;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PazienteProfiloFragment extends Fragment {

    private static final String PREFS_FILE = "AUTH_PREFS_SECURE";
    private static final String TOKEN_KEY = "AUTH_TOKEN";
    BackendApiService apiService;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_manage_profilo, container, false);

        apiService = BackendClient.getApiService(requireContext());

        Button btnLogout = view.findViewById(R.id.btnLogout);
        Button btnDelete = view.findViewById(R.id.btnDeleteAccount);
        Button btnChangePassword = view.findViewById(R.id.btnChangePassword);

        btnChangePassword.setOnClickListener(v -> sendResetPasswordEmail());
        btnLogout.setOnClickListener(v -> performLogout());
        btnDelete.setOnClickListener(v -> confirmDelete());

        return view;
    }

    private void sendResetPasswordEmail() {
        Toast.makeText(requireContext(), "Richiesta in corso...", Toast.LENGTH_SHORT).show();

        apiService.requestPasswordResetEmail().enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    new AlertDialog.Builder(requireContext())
                            .setTitle("Email Inviata")
                            .setMessage("Controlla la tua casella di posta. Abbiamo inviato un link per impostare la nuova password.")
                            .setPositiveButton("OK", null)
                            .setIcon(R.drawable.ic_check_circle)
                            .show();
                } else {
                    Toast.makeText(requireContext(), "Errore nella richiesta: " + response.code(), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Toast.makeText(requireContext(), "Errore di connessione. Riprova.", Toast.LENGTH_SHORT).show();
            }
        });
    }
    private void performLogout() {
        SharedPreferences prefs;
        try {
            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            prefs = EncryptedSharedPreferences.create(
                    PREFS_FILE,
                    masterKeyAlias,
                    requireContext(),
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (Exception e) {
            e.printStackTrace();
            startActivity(new Intent(requireActivity(), MainActivity.class));
            return;
        }

        final SharedPreferences finalPrefs = prefs;

        apiService.logoutUser().enqueue(new retrofit2.Callback<Void>() {
            @Override
            public void onResponse(retrofit2.Call<Void> call, retrofit2.Response<Void> response) {
                clearSessionAndExit(finalPrefs);
            }

            @Override
            public void onFailure(retrofit2.Call<Void> call, Throwable t) {
                clearSessionAndExit(finalPrefs);
            }
        });
    }

    private void clearSessionAndExit(SharedPreferences prefs) {
        try {
            prefs.edit().clear().apply();
            Intent intent = new Intent(requireActivity(), MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);

        } catch (Exception e) {
            e.printStackTrace();
            startActivity(new Intent(requireActivity(), MainActivity.class));
        }
    }

    private void confirmDelete() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Elimina Account")
                .setMessage("Sei sicuro? Questa azione è irreversibile. Tutti i tuoi dati verranno cancellati.")
                .setPositiveButton("ELIMINA", (dialog, which) -> deleteAccountApi())
                .setNegativeButton("Annulla", null)
                .show();
    }

    private void deleteAccountApi() {
        BackendApiService apiService = BackendClient.getApiService(requireContext());
        apiService.deleteMyAccount().enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(getContext(), "Account eliminato con successo.", Toast.LENGTH_LONG).show();
                    performLogout();
                } else {
                    Toast.makeText(getContext(), "Errore server: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Toast.makeText(getContext(), "Errore di connessione", Toast.LENGTH_SHORT).show();
            }
        });
    }
}