package com.example.miomed.Activity;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.util.Log;
import android.util.Patterns;
import android.widget.Button;
import android.widget.Toast;
import com.example.miomed.Api.BackendApiService;
import com.example.miomed.Api.BackendClient;
import com.example.miomed.R;
import com.google.android.material.textfield.TextInputEditText;
import com.example.miomed.Api.AuthInterceptor;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RequestNewDoctorActivity extends AppCompatActivity {
    private static final int REQUEST_CODE_DOCUMENTO = 101;
    private static final int REQUEST_CODE_CURRICULUM = 102;
    private static final int REQUEST_CODE_PHOTO = 103;

    private TextInputEditText editTextNome, editTextCognome, editTextSpecial;
    private TextInputEditText editTextEmail, editTextNumeroOrdine, editTextProvincia, editTextIndirizzo;
    private TextInputEditText editTextDocumento, editTextCurriculum;
    private TextInputEditText editTextPhoto;
    private Button buttonUpload;

    private Uri uriDocumento = null;
    private Uri uriCurriculum = null;
    private Uri uriPhoto = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_newdoctor);

        editTextNome = findViewById(R.id.editTextNome);
        editTextCognome = findViewById(R.id.editTextCognome);
        editTextSpecial = findViewById(R.id.editTextSpecial);

        editTextEmail = findViewById(R.id.editTextEmail);
        editTextNumeroOrdine = findViewById(R.id.editTextNumeroOrdine);
        editTextProvincia = findViewById(R.id.editTextProvincia);
        editTextIndirizzo = findViewById(R.id.editTextIndirizzo);

        editTextDocumento = findViewById(R.id.editTextDocumento);
        editTextCurriculum = findViewById(R.id.editTextCurriculum);
        editTextPhoto = findViewById(R.id.editTextPhoto);

        buttonUpload = findViewById(R.id.buttonUpload);

        editTextDocumento.setOnClickListener(v -> openFileChooser(REQUEST_CODE_DOCUMENTO, "application/pdf"));
        editTextCurriculum.setOnClickListener(v -> openFileChooser(REQUEST_CODE_CURRICULUM, "application/pdf"));
        editTextPhoto.setOnClickListener(v -> openFileChooser(REQUEST_CODE_PHOTO, "image/*"));

        buttonUpload.setOnClickListener(v -> uploadRequest());
    }

    private void openFileChooser(int requestCode, String mimeType) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(mimeType);
        startActivityForResult(intent, requestCode);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri selectedUri = data.getData();
            String fileName = getFileName(selectedUri);
            String mimeType = getContentResolver().getType(selectedUri);

            if (requestCode == REQUEST_CODE_DOCUMENTO || requestCode == REQUEST_CODE_CURRICULUM) {
                if (mimeType == null || !mimeType.equalsIgnoreCase("application/pdf")) {
                    Toast.makeText(this, "Errore: Devi selezionare un file PDF!", Toast.LENGTH_LONG).show();
                    return;
                }

                if (requestCode == REQUEST_CODE_DOCUMENTO) {
                    uriDocumento = selectedUri;
                    editTextDocumento.setText(fileName);
                    editTextDocumento.setError(null);
                } else {
                    uriCurriculum = selectedUri;
                    editTextCurriculum.setText(fileName);
                    editTextCurriculum.setError(null);
                }

            } else if (requestCode == REQUEST_CODE_PHOTO) {
                String lowerCaseMimeType = mimeType != null ? mimeType.toLowerCase() : "";

                if (lowerCaseMimeType.equals("image/jpeg") ||
                        lowerCaseMimeType.equals("image/jpg") ||
                        lowerCaseMimeType.equals("image/png")) {

                    uriPhoto = selectedUri;
                    editTextPhoto.setText(fileName);
                    editTextPhoto.setError(null);

                } else {
                    Toast.makeText(this, "Errore: Devi selezionare un file immagine JPG o PNG!", Toast.LENGTH_LONG).show();
                    return;
                }
            }
        }
    }

    private void uploadRequest() {
        String nome = editTextNome.getText().toString().trim();
        String cognome = editTextCognome.getText().toString().trim();
        String specializzazione = editTextSpecial.getText().toString().trim();
        String email = editTextEmail.getText().toString().trim();
        String numeroOrdine = editTextNumeroOrdine.getText().toString().trim();
        String provincia = editTextProvincia.getText().toString().trim().toUpperCase();
        String indirizzo = editTextIndirizzo.getText().toString().trim().toUpperCase();

        boolean hasError = false;

        if (nome.isEmpty()) {
            editTextNome.setError("Campo obbligatorio");
            hasError = true;
        } else {
            editTextNome.setError(null);
        }

        if (cognome.isEmpty()) {
            editTextCognome.setError("Campo obbligatorio");
            hasError = true;
        } else {
            editTextCognome.setError(null);
        }

        if (specializzazione.isEmpty()) {
            editTextSpecial.setError("Campo obbligatorio");
            hasError = true;
        } else {
            editTextSpecial.setError(null);
        }

        if (email.isEmpty()) {
            editTextEmail.setError("Campo obbligatorio");
            hasError = true;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            editTextEmail.setError("Email non valida");
            hasError = true;
        } else {
            editTextEmail.setError(null);
        }

        if (numeroOrdine.isEmpty()) {
            editTextNumeroOrdine.setError("Campo obbligatorio");
            hasError = true;
        } else {
            editTextNumeroOrdine.setError(null);
        }

        if (provincia.isEmpty()) {
            editTextProvincia.setError("Campo obbligatorio");
            hasError = true;
        } else if (!provincia.matches("[A-Z]{2}")) {
            editTextProvincia.setError("Inserire sigla 2 lettere (es. RM)");
            hasError = true;
        } else {
            editTextProvincia.setError(null);
        }

        if (indirizzo.isEmpty()) {
            editTextIndirizzo.setError("Campo obbligatorio");
            hasError = true;
        } else {
            editTextIndirizzo.setError(null);
        }


        if (uriDocumento == null) {
            editTextDocumento.setError("Seleziona il file");
            Toast.makeText(this, "Manca il Documento di Identità (PDF)", Toast.LENGTH_SHORT).show();
            hasError = true;
        }

        if (uriCurriculum == null) {
            editTextCurriculum.setError("Seleziona il file");
            Toast.makeText(this, "Manca il Curriculum (PDF)", Toast.LENGTH_SHORT).show();
            hasError = true;
        }

        if (uriPhoto == null) {
            editTextPhoto.setError("Seleziona il file");
            Toast.makeText(this, "Manca la Foto Profilo", Toast.LENGTH_SHORT).show();
            hasError = true;
        }

        if (hasError) {
            return;
        }

        AuthInterceptor authInterceptor = new AuthInterceptor(this);
        authInterceptor.deleteToken(this);

        try {
            RequestBody nomePart = RequestBody.create(MediaType.parse("text/plain"), nome);
            RequestBody cognomePart = RequestBody.create(MediaType.parse("text/plain"), cognome);
            RequestBody specialPart = RequestBody.create(MediaType.parse("text/plain"), specializzazione);
            RequestBody emailPart = RequestBody.create(MediaType.parse("text/plain"), email);
            RequestBody numeroPart = RequestBody.create(MediaType.parse("text/plain"), numeroOrdine);
            RequestBody provinciaPart = RequestBody.create(MediaType.parse("text/plain"), provincia);
            RequestBody indirizzoPart = RequestBody.create(MediaType.parse("text/plain"), indirizzo);

            MultipartBody.Part docPart = prepareFilePart("documento", uriDocumento, "application/pdf");
            MultipartBody.Part cvPart = prepareFilePart("curriculum", uriCurriculum, "application/pdf");

            String photoMimeType = getContentResolver().getType(uriPhoto);
            MultipartBody.Part photoPart = prepareFilePart("photo", uriPhoto, photoMimeType != null ? photoMimeType : "image/*");

            BackendApiService service = BackendClient.getApiService(this);

            Call<Void> call = service.uploadDoctorRequest(
                    nomePart, cognomePart, specialPart, indirizzoPart,
                    emailPart, numeroPart, provinciaPart,
                    docPart, cvPart,
                    photoPart
            );

            buttonUpload.setEnabled(false);
            buttonUpload.setText("Invio in corso...");

            call.enqueue(new Callback<Void>() {
                @Override
                public void onResponse(Call<Void> call, Response<Void> response) {
                    buttonUpload.setEnabled(true);
                    buttonUpload.setText("Invia");

                    if (response.isSuccessful()) {
                        Toast.makeText(RequestNewDoctorActivity.this, "Richiesta inviata con successo!", Toast.LENGTH_LONG).show();
                        finish();
                    } else {
                        String msg = "Errore server: " + response.code();
                        try { if (response.errorBody() != null) msg = response.errorBody().string(); } catch (Exception e) {}
                        Toast.makeText(RequestNewDoctorActivity.this, msg, Toast.LENGTH_LONG).show();
                    }
                }

                @Override
                public void onFailure(Call<Void> call, Throwable t) {
                    buttonUpload.setEnabled(true);
                    buttonUpload.setText("Invia");
                    Toast.makeText(RequestNewDoctorActivity.this, "Errore di connessione: " + t.getMessage(), Toast.LENGTH_LONG).show();
                    Log.e("UPLOAD_ERR", t.getMessage());
                }
            });

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Errore lettura file: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private MultipartBody.Part prepareFilePart(String partName, Uri fileUri, String mimeType) throws IOException {
        InputStream inputStream = getContentResolver().openInputStream(fileUri);
        byte[] bytes = getBytes(inputStream);
        RequestBody requestFile = RequestBody.create(MediaType.parse(mimeType), bytes);
        String fileName = getFileName(fileUri);
        return MultipartBody.Part.createFormData(partName, fileName, requestFile);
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
            Cursor cursor = getContentResolver().query(uri, null, null, null, null);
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