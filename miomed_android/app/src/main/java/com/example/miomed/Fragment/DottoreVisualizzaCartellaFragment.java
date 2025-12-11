package com.example.miomed.Fragment;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.miomed.Api.BackendClient;
import com.example.miomed.Model.Clinical;
import com.example.miomed.R;
import com.example.miomed.Adapter.RefertiAdapter;
import com.example.miomed.Model.Referto;
import com.google.android.material.textfield.TextInputEditText;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DottoreVisualizzaCartellaFragment extends Fragment {
    private static final String ARG_CF = "codice_fiscale";
    private static final String ARG_NOME = "nome_paziente";
    private static final String ARG_DATA = "data_nascita";

    private String codiceFiscalePaziente;
    private String nomePaziente;
    private String dataDiNascita;
    private TextInputEditText editNome, editCF, editNascita, editAltezza, editPeso, editGruppo, editAllergie, editFarmaci;
    private TextInputEditText editFileName;
    private Button btnSelectFile, btnUploadDocument;
    private RecyclerView recyclerFiles;
    private RefertiAdapter filesAdapter;
    private Uri selectedFileUri;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<String> filePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    String mimeType = requireContext().getContentResolver().getType(uri);

                    if (mimeType != null && mimeType.equalsIgnoreCase("application/pdf")) {
                        selectedFileUri = uri;
                        String realName = getFileName(uri);
                        editFileName.setText(realName);
                        Toast.makeText(getContext(), "PDF selezionato: " + realName, Toast.LENGTH_SHORT).show();
                    } else {
                        selectedFileUri = null;
                        editFileName.setText("Seleziona PDF...");
                        Toast.makeText(getContext(), "Errore: Devi selezionare un file PDF!", Toast.LENGTH_LONG).show();
                    }
                }
            }
    );

    public static DottoreVisualizzaCartellaFragment newInstance(String cf, String nome, String dataNascita) {
        DottoreVisualizzaCartellaFragment fragment = new DottoreVisualizzaCartellaFragment();
        Bundle args = new Bundle();
        args.putString(ARG_CF, cf);
        args.putString(ARG_NOME, nome);
        args.putString(ARG_DATA, dataNascita);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            codiceFiscalePaziente = getArguments().getString(ARG_CF);
            nomePaziente = getArguments().getString(ARG_NOME);
            dataDiNascita = getArguments().getString(ARG_DATA);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_dottorecartellaclinica, container, false);
        initViews(view);
        setupRecyclerView();

        editNome.setText(nomePaziente);
        editCF.setText(codiceFiscalePaziente);
        editNascita.setText(dataDiNascita);

        loadClinicalData();
        loadRefertiList();

        btnSelectFile.setOnClickListener(v -> filePickerLauncher.launch("application/pdf"));
        btnUploadDocument.setOnClickListener(v -> {
            if (selectedFileUri != null) uploadFile();
            else Toast.makeText(getContext(), "Seleziona un file", Toast.LENGTH_SHORT).show();
        });

        return view;
    }

    private void initViews(View view) {
        editNome = view.findViewById(R.id.editNomeCognome);
        editCF = view.findViewById(R.id.editCodiceFiscale);
        editNascita = view.findViewById(R.id.editDataNascita);
        editAltezza = view.findViewById(R.id.editAltezza);
        editPeso = view.findViewById(R.id.editPeso);
        editGruppo = view.findViewById(R.id.editGruppoSanguigno);
        editAllergie = view.findViewById(R.id.editAllergie);
        editFarmaci = view.findViewById(R.id.editFarmaci);
        editFileName = view.findViewById(R.id.editFileName);
        btnSelectFile = view.findViewById(R.id.btnSelectFile);
        btnUploadDocument = view.findViewById(R.id.btnUploadDocument);
        recyclerFiles = view.findViewById(R.id.recyclerViewFiles);
    }

    private void setupRecyclerView() {
        filesAdapter = new RefertiAdapter(new ArrayList<>(), referto -> {
            downloadAndOpenFile(referto);
        });
        recyclerFiles.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerFiles.setAdapter(filesAdapter);
    }

    private void downloadAndOpenFile(Referto referto) {
        Toast.makeText(getContext(), "Download in corso...", Toast.LENGTH_SHORT).show();

        BackendClient.getApiService(getContext()).downloadRefertoDottore(referto.getId().toString())
                .enqueue(new Callback<ResponseBody>() {
                    @Override
                    public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            saveFileBackground(response.body(), referto.getNomeFile());
                        } else {
                            Toast.makeText(getContext(), "Errore download", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ResponseBody> call, Throwable t) {
                        Toast.makeText(getContext(), "Errore rete", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void saveFileBackground(ResponseBody body, String fileName) {
        executor.execute(() -> {
            File file = new File(requireContext().getCacheDir(), fileName);
            boolean success = false;

            try (InputStream is = body.byteStream();
                 OutputStream os = new FileOutputStream(file)) {

                byte[] buffer = new byte[4096];
                int read;
                while ((read = is.read(buffer)) != -1) {
                    os.write(buffer, 0, read);
                }
                os.flush();
                success = true;
            } catch (Exception e) {
                e.printStackTrace();
            }

            boolean finalSuccess = success;
            mainHandler.post(() -> {
                if (finalSuccess) {
                    openFile(file);
                } else {
                    Toast.makeText(getContext(), "Errore salvataggio file", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void openFile(File file) {
        try {
            Uri uri = FileProvider.getUriForFile(requireContext(), requireContext().getPackageName() + ".provider", file);

            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/pdf");
            intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NO_HISTORY);

            startActivity(Intent.createChooser(intent, "Apri file con..."));
        } catch (Exception e) {
            Toast.makeText(getContext(), "Nessuna app per aprire questo file", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadClinicalData() {
        Clinical data = new Clinical(codiceFiscalePaziente);
        BackendClient.getApiService(getContext()).getCartellaByPaziente(data)
                .enqueue(new Callback<Clinical>() {
                    @Override
                    public void onResponse(Call<Clinical> call, Response<Clinical> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            Clinical data = response.body();
                            if(data.getDataNascita() != null) editNascita.setText(data.getDataNascita());
                            editAltezza.setText(data.getAltezza());
                            editPeso.setText(data.getPeso());
                            editGruppo.setText(data.getGruppoSanguigno());
                            editAllergie.setText(data.getAllergie());
                            editFarmaci.setText(data.getFarmaci());
                        }
                    }
                    @Override
                    public void onFailure(Call<Clinical> call, Throwable t) {}
                });
    }

    private void loadRefertiList() {
        Clinical data = new Clinical(codiceFiscalePaziente);
        BackendClient.getApiService(getContext()).getRefertiByPaziente(data)
                .enqueue(new Callback<List<Referto>>() {
                    @Override
                    public void onResponse(Call<List<Referto>> call, Response<List<Referto>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            filesAdapter.setReferti(response.body());
                        }
                    }
                    @Override
                    public void onFailure(Call<List<Referto>> call, Throwable t) {}
                });
    }

    private void uploadFile() {
        try {
            InputStream inputStream = getContext().getContentResolver().openInputStream(selectedFileUri);
            byte[] fileBytes = new byte[inputStream.available()];
            inputStream.read(fileBytes);
            inputStream.close();

            RequestBody requestFile = RequestBody.create(MediaType.parse("application/octet-stream"), fileBytes);
            String realName = editFileName.getText().toString();
            if(realName.isEmpty()) realName = "referto.pdf";

            MultipartBody.Part body = MultipartBody.Part.createFormData("file", realName, requestFile);
            RequestBody cfPart = RequestBody.create(MediaType.parse("text/plain"), codiceFiscalePaziente);
            BackendClient.getApiService(getContext()).uploadRefertoDottore(body, cfPart).enqueue(new Callback<Void>() {
                @Override
                public void onResponse(Call<Void> call, Response<Void> response) {
                    if (response.isSuccessful()) {
                        Toast.makeText(getContext(), "Caricato!", Toast.LENGTH_SHORT).show();
                        editFileName.setText("Nessun file");
                        selectedFileUri = null;
                        loadRefertiList();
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
                    Toast.makeText(getContext(), "Errore rete", Toast.LENGTH_SHORT).show();
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String getFileName(Uri uri) {
        String result = null;
        if (uri.getScheme().equals("content")) {
            try (android.database.Cursor cursor = getContext().getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                    if (index >= 0) {
                        result = cursor.getString(index);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        if (result == null) {
            result = uri.getLastPathSegment();
        }
        return result;
    }
}