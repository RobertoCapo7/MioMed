package com.example.miomed.Activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;

import com.example.miomed.Api.BackendApiService;
import com.example.miomed.Api.BackendClient;
import com.example.miomed.RequestResponse.DoctorRequest;
import com.example.miomed.Adapter.DoctorRequestAdapter;
import com.example.miomed.RequestResponse.EmailRequest;
import com.example.miomed.R;
import com.example.miomed.RequestResponse.ResponseRequestDoctor;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminActivity extends AppCompatActivity {

    private static final String PREFS_FILE = "AUTH_PREFS_SECURE";

    private RecyclerView recyclerView;
    private DoctorRequestAdapter adapter;
    private BackendApiService apiService;
    private Button btnLogout;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_home);

        recyclerView = findViewById(R.id.recyclerViewRequests);
        btnLogout = findViewById(R.id.btnLogout);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        apiService = BackendClient.getApiService(this);

        btnLogout.setOnClickListener(v -> performLogout());

        adapter = new DoctorRequestAdapter(new ArrayList<>(), new DoctorRequestAdapter.OnRequestActionListener() {
            @Override
            public void onApprove(Long id) { processRequest(id, true); }

            @Override
            public void onReject(Long id) { processRequest(id, false); }

            @Override
            public void onViewDocument(String email) {
                downloadAndOpenFile(email, "documento.pdf", true);
            }

            @Override
            public void onViewCurriculum(String email) {
                downloadAndOpenFile(email, "curriculum.pdf", false);
            }

            @Override
            public void onViewPhoto(String photoData) {
                if (photoData != null && !photoData.isEmpty()) {
                    openBase64Photo(photoData);
                } else {
                    Toast.makeText(AdminActivity.this, "Nessuna foto disponibile", Toast.LENGTH_SHORT).show();
                }
            }
        });

        recyclerView.setAdapter(adapter);
        loadRequests();
    }

    private void performLogout() {
        SharedPreferences prefs;
        try {
            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            prefs = EncryptedSharedPreferences.create(
                    PREFS_FILE,
                    masterKeyAlias,
                    this,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (Exception e) {
            e.printStackTrace();
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        final SharedPreferences finalPrefs = prefs;

        apiService.logoutUser().enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                clearSessionAndExit(finalPrefs);
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                clearSessionAndExit(finalPrefs);
            }
        });
    }

    private void clearSessionAndExit(SharedPreferences prefs) {
        try {
            prefs.edit().clear().apply();
            Intent intent = new Intent(AdminActivity.this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadRequests() {
        apiService.getPendingRequests().enqueue(new Callback<List<DoctorRequest>>() {
            @Override
            public void onResponse(Call<List<DoctorRequest>> call, Response<List<DoctorRequest>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    adapter.updateList(response.body());
                } else {
                    if (response.code() == 401) performLogout();
                }
            }
            @Override
            public void onFailure(Call<List<DoctorRequest>> call, Throwable t) {
                Toast.makeText(AdminActivity.this, "Errore rete", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void processRequest(Long id, boolean approve) {
        ResponseRequestDoctor requestBody = new ResponseRequestDoctor(id, approve);
        apiService.response_request(requestBody).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    loadRequests();
                } else {
                    Toast.makeText(AdminActivity.this, "Errore Server: " + response.code(), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Toast.makeText(AdminActivity.this, "Errore di connessione", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void downloadAndOpenFile(String email, String fileName, boolean isDocumento) {
        Toast.makeText(this, "Scaricamento in corso...", Toast.LENGTH_SHORT).show();
        EmailRequest emailRequest = new EmailRequest(email);
        Call<ResponseBody> call = isDocumento ? apiService.downloadDocumento(emailRequest) : apiService.downloadCurriculumAdmin(emailRequest);

        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful() && response.body() != null) {
                    saveFileBackground(response.body(), fileName);
                } else {
                    Toast.makeText(AdminActivity.this, "Errore file: " + response.code(), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Toast.makeText(AdminActivity.this, "Errore rete download", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveFileBackground(ResponseBody body, String fileName) {
        executor.execute(() -> {
            boolean saved = saveFileToCache(body, fileName);
            mainHandler.post(() -> {
                if (saved) {
                    openFile(fileName, "application/pdf");
                } else {
                    Toast.makeText(AdminActivity.this, "Impossibile salvare il file", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private boolean saveFileToCache(ResponseBody body, String fileName) {
        try {
            File file = new File(getCacheDir(), fileName);
            try (InputStream inputStream = body.byteStream();
                 OutputStream outputStream = new FileOutputStream(file)) {
                byte[] fileReader = new byte[4096];
                while (true) {
                    int read = inputStream.read(fileReader);
                    if (read == -1) break;
                    outputStream.write(fileReader, 0, read);
                }
                outputStream.flush();
                return true;
            } catch (Exception e) {
                e.printStackTrace();
                return false;
            }
        } catch (Exception e) {
            return false;
        }
    }

    private void openBase64Photo(String base64Data) {
        executor.execute(() -> {
            try {
                String cleanBase64 = base64Data;
                if (cleanBase64.contains(",")) {
                    cleanBase64 = cleanBase64.split(",")[1];
                }

                byte[] decodedBytes = android.util.Base64.decode(cleanBase64, android.util.Base64.DEFAULT);
                String fileName = "doctor_profile.jpg";
                File file = new File(getCacheDir(), fileName);

                try (FileOutputStream os = new FileOutputStream(file)) {
                    os.write(decodedBytes);
                    os.flush();
                }

                mainHandler.post(() -> openFile(fileName, "image/jpeg"));

            } catch (Exception e) {
                e.printStackTrace();
                mainHandler.post(() -> Toast.makeText(AdminActivity.this, "Errore apertura foto", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void openFile(String fileName, String mimeType) {
        File file = new File(getCacheDir(), fileName);
        if (!file.exists()) {
            Toast.makeText(this, "File non trovato", Toast.LENGTH_SHORT).show();
            return;
        }

        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".provider", file);

        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, mimeType);
        intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NO_HISTORY);

        try {
            startActivity(intent);
        } catch (Exception e) {
            String msg = mimeType.contains("image") ? "Nessuna app per vedere foto!" : "Installa un visualizzatore PDF!";
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        }
    }
}