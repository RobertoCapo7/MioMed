package com.example.miomed.Fragment;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.core.content.FileProvider;
import com.example.miomed.Api.BackendApiService;
import com.example.miomed.Api.BackendClient;
import com.example.miomed.R;
import com.google.android.material.textfield.TextInputEditText;
import com.example.miomed.Adapter.FilesAdapter;
import com.example.miomed.Model.UploadedFile;
import com.example.miomed.Model.ClinicalData;
import com.example.miomed.Model.PatientProfileData;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PazienteCartellaFragment extends Fragment implements FilesAdapter.OnFileActionListener {

    private TextInputEditText editNomeCognome, editCodiceFiscale, editDataNascita;
    private TextInputEditText editAltezza, editPeso, editGruppoSanguigno, editAllergie, editFarmaci;
    private Button btnSaveData, btnSelectFile, btnUploadDocument;
    private TextInputEditText editFileName;
    private RecyclerView recyclerViewFiles;
    private FilesAdapter filesAdapter;
    private List<UploadedFile> uploadedFilesList;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private BackendApiService apiService;
    private Uri selectedFileUri = null;

    private static final int PICK_FILE_REQUEST = 3001;
    private String selectedFileName = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_pazientecartella, container, false);


        apiService = BackendClient.getApiService(requireContext());

        editNomeCognome = view.findViewById(R.id.editNomeCognome);
        editCodiceFiscale = view.findViewById(R.id.editCodiceFiscale);
        editDataNascita = view.findViewById(R.id.editDataNascita);
        editAltezza = view.findViewById(R.id.editAltezza);
        editPeso = view.findViewById(R.id.editPeso);
        editGruppoSanguigno = view.findViewById(R.id.editGruppoSanguigno);
        editAllergie = view.findViewById(R.id.editAllergie);
        editFarmaci = view.findViewById(R.id.editFarmaci);
        btnSaveData = view.findViewById(R.id.btnSaveData);
        btnSelectFile = view.findViewById(R.id.btnSelectFile);
        btnUploadDocument = view.findViewById(R.id.btnUploadDocument);
        editFileName = view.findViewById(R.id.editFileName);

        recyclerViewFiles = view.findViewById(R.id.recyclerViewFiles);

        uploadedFilesList = new ArrayList<>();
        filesAdapter = new FilesAdapter(uploadedFilesList, this);
        recyclerViewFiles.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerViewFiles.setAdapter(filesAdapter);

        btnSaveData.setOnClickListener(v -> saveClinicalData());
        btnSelectFile.setOnClickListener(v -> openFileChooser());
        btnUploadDocument.setOnClickListener(v -> uploadDocument());

        loadInitialData();
        loadUploadedFiles();

        return view;
    }

    private void loadInitialData() {
        apiService.getPatientProfile().enqueue(new Callback<PatientProfileData>() {
            @Override
            public void onResponse(Call<PatientProfileData> call, Response<PatientProfileData> response) {
                if (response.isSuccessful() && response.body() != null) {
                    PatientProfileData data = response.body();
                    editNomeCognome.setText(data.nome + " " + data.cognome);
                    editCodiceFiscale.setText(data.codiceFiscale);
                    editDataNascita.setText(data.dataNascita);
                } else {
                    Log.w("ANAGRAFICA", "Dati anagrafici non disponibili.");
                }
            }
            @Override
            public void onFailure(Call<PatientProfileData> call, Throwable t) { }
        });

        apiService.getClinicalData().enqueue(new Callback<ClinicalData>() {
            @Override
            public void onResponse(Call<ClinicalData> call, Response<ClinicalData> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ClinicalData data = response.body();
                    editAltezza.setText(data.altezza);
                    editPeso.setText(data.peso);
                    editGruppoSanguigno.setText(data.gruppoSanguigno);
                    editAllergie.setText(data.allergie);
                    editFarmaci.setText(data.farmaci);
                }
            }
            @Override
            public void onFailure(Call<ClinicalData> call, Throwable t) { }
        });
    }

    private void loadUploadedFiles() {
        apiService.getUploadedFiles().enqueue(new Callback<List<UploadedFile>>() {
            @Override
            public void onResponse(Call<List<UploadedFile>> call, Response<List<UploadedFile>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    uploadedFilesList.clear();
                    uploadedFilesList.addAll(response.body());
                    filesAdapter.notifyDataSetChanged();
                } else {
                    Log.w("FILE_LIST", "Errore nel caricamento referti: " + response.code());
                }
            }
            @Override
            public void onFailure(Call<List<UploadedFile>> call, Throwable t) {
                Log.e("FILE_LIST", "Errore rete caricamento file: " + t.getMessage());
            }
        });
    }

    @Override
    public void onDownloadClick(UploadedFile file) {
        if (file.getId() == null) {
            Toast.makeText(requireContext(), "Errore: ID file mancante.", Toast.LENGTH_SHORT).show();
            return;
        }

        Call<ResponseBody> call = apiService.downloadReferto(file.getId());

        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful() && response.body() != null) {
                    String contentDisposition = response.headers().get("Content-Disposition");
                    String suggestedFileName = extractFileNameFromHeader(contentDisposition, file.getFilename());
                    saveFileBackground(response.body(), suggestedFileName);
                } else if (response.code() == 404) {
                    Toast.makeText(requireContext(), "Referto non trovato sul server.", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(requireContext(), "Errore di accesso: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Toast.makeText(requireContext(), "Errore di rete download: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onDeleteClick(UploadedFile file) {
        if (file.getId() == null) {
            Toast.makeText(requireContext(), "Errore: ID file mancante.", Toast.LENGTH_SHORT).show();
            return;
        }

        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Conferma Eliminazione")
                .setMessage("Sei sicuro di voler eliminare il referto " + file.getFilename() + "?")
                .setPositiveButton("Elimina", (dialog, which) -> deleteFileFromBackend(file.getId()))
                .setNegativeButton("Annulla", null)
                .show();
    }

    private void deleteFileFromBackend(String fileId) {
        Call<Void> call = apiService.deleteReferto(fileId);

        call.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(requireContext(), "Referto eliminato con successo!", Toast.LENGTH_SHORT).show();
                    loadUploadedFiles();
                } else if (response.code() == 404) {
                    Toast.makeText(requireContext(), "Errore: Referto non trovato.", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(requireContext(), "Errore durante l'eliminazione: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Toast.makeText(requireContext(), "Errore di rete durante l'eliminazione.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveFileBackground(ResponseBody body, String fileName) {
        Toast.makeText(requireContext(), "Salvataggio in corso...", Toast.LENGTH_SHORT).show();
        executor.execute(() -> {
            boolean saved = saveFileToInternalCache(body, fileName);
            mainHandler.post(() -> {
                if (saved) {
                    Toast.makeText(requireContext(), "Download completato!", Toast.LENGTH_LONG).show();
                    openFile(fileName);
                } else {
                    Toast.makeText(requireContext(), "Impossibile salvare il file in locale.", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private boolean saveFileToInternalCache(ResponseBody body, String fileName) {
        File file = new File(requireContext().getCacheDir(), fileName);
        try (InputStream inputStream = body.byteStream();
             OutputStream outputStream = new FileOutputStream(file)) {

            byte[] fileReader = new byte[4096];
            int read;

            while ((read = inputStream.read(fileReader)) != -1) {
                outputStream.write(fileReader, 0, read);
            }
            outputStream.flush();
            return true;
        } catch (Exception e) {
            Log.e("FILE_SAVE", "Errore durante la scrittura del file: " + e.getMessage(), e);
            return false;
        }
    }

    private void openFile(String fileName) {
        File file = new File(requireContext().getCacheDir(), fileName);

        if (!file.exists()) {
            Toast.makeText(requireContext(), "File non trovato in cache.", Toast.LENGTH_SHORT).show();
            return;
        }

        Uri uri = FileProvider.getUriForFile(requireContext(), requireContext().getPackageName() + ".provider", file);

        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, "application/pdf");
        intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        try {
            startActivity(Intent.createChooser(intent, "Apri documento con..."));
        } catch (Exception e) {
            Log.e("FILE_OPEN", "Nessuna app per PDF", e);
            Toast.makeText(requireContext(), "Installa un visualizzatore PDF!", Toast.LENGTH_LONG).show();
        }
    }

    private String extractFileNameFromHeader(String contentDisposition, String fallback) {
        if (contentDisposition != null && contentDisposition.contains("filename=\"")) {
            Matcher matcher = Pattern.compile("filename\\*?=\"(.*?)\"").matcher(contentDisposition);
            if (matcher.find()) {
                return matcher.group(1);
            }
        }
        return fallback;
    }

    private void saveClinicalData() {
        ClinicalData data = new ClinicalData(
                editAltezza.getText().toString(),
                editPeso.getText().toString(),
                editGruppoSanguigno.getText().toString(),
                editAllergie.getText().toString(),
                editFarmaci.getText().toString()
        );

        apiService.saveClinicalData(data).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(requireContext(), "Dati clinici salvati con successo!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(requireContext(), "Errore salvataggio dati: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Toast.makeText(requireContext(), "Errore rete: impossibile salvare i dati.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void uploadDocument() {
        if (selectedFileUri == null) {
            Toast.makeText(requireContext(), "Seleziona un file da caricare.", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            MultipartBody.Part filePart = prepareFilePart("file", selectedFileUri);

            apiService.uploadReferto(filePart).enqueue(new Callback<Void>() {
                @Override
                public void onResponse(Call<Void> call, Response<Void> response) {
                    if (response.isSuccessful()) {
                        Toast.makeText(requireContext(), "Documento caricato con successo!", Toast.LENGTH_LONG).show();
                        loadUploadedFiles();
                        selectedFileUri = null;
                        editFileName.setText("Nessun file selezionato");
                    } else {
                        String messaggioErrore = "Errore sconosciuto";
                        try {
                            if (response.errorBody() != null) {
                                messaggioErrore = response.errorBody().string();
                            }
                        } catch (IOException e) {
                            e.printStackTrace();
                        }

                        Toast.makeText(requireContext(), "Errore: " + messaggioErrore, Toast.LENGTH_LONG).show();
                    }
                }

                @Override
                public void onFailure(Call<Void> call, Throwable t) {
                    Toast.makeText(requireContext(), "Errore rete durante l'upload.", Toast.LENGTH_LONG).show();
                }
            });

        } catch (IOException e) {
            Log.e("UPLOAD", "Errore lettura file: " + e.getMessage());
            Toast.makeText(requireContext(), "Errore: impossibile leggere il file per l'upload.", Toast.LENGTH_SHORT).show();
        }
    }

    private void openFileChooser() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/pdf");
        startActivityForResult(intent, PICK_FILE_REQUEST);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_FILE_REQUEST && resultCode == AppCompatActivity.RESULT_OK && data != null && data.getData() != null) {
            selectedFileUri = data.getData();
            String fileName = getFileName(selectedFileUri);

            if (!fileName.toLowerCase().endsWith(".pdf")) {
                Toast.makeText(requireContext(), "Errore: si prega di selezionare solo file PDF.", Toast.LENGTH_LONG).show();
                selectedFileUri = null;
                editFileName.setText("Nessun file selezionato");
            } else {
                selectedFileName = fileName;
                editFileName.setText(fileName);
            }
        }
    }

    private MultipartBody.Part prepareFilePart(String partName, Uri fileUri) throws IOException {
        InputStream inputStream = requireContext().getContentResolver().openInputStream(fileUri);
        byte[] bytes = getBytes(inputStream);

        RequestBody requestFile = RequestBody.create(MediaType.parse("application/pdf"), bytes);

        return MultipartBody.Part.createFormData(partName, selectedFileName, requestFile);
    }

    private byte[] getBytes(InputStream inputStream) throws IOException {
        ByteArrayOutputStream byteBuffer = new ByteArrayOutputStream();
        int bufferSize = 1024;
        byte[] buffer = new byte[bufferSize];
        int len;
        while ((len = inputStream.read(buffer)) != -1) {
            byteBuffer.write(buffer, 0, len);
        }
        return byteBuffer.toByteArray();
    }

    private String getFileName(Uri uri) {
        String result = null;
        if (uri.getScheme().equals("content")) {
            Cursor cursor = requireContext().getContentResolver().query(uri, null, null, null, null);
            try {
                if (cursor != null && cursor.moveToFirst()) {
                    int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if(index >= 0) {
                        result = cursor.getString(index);
                    }
                }
            } finally {
                if (cursor != null) cursor.close();
            }
        }
        if (result == null) {
            result = uri.getPath();
            int cut = result.lastIndexOf('/');
            if (cut != -1) {
                result = result.substring(cut + 1);
            }
        }
        return result;
    }
}