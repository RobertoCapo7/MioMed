package com.example.miomed.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.miomed.Api.AuthInterceptor;
import com.example.miomed.Api.BackendApiService;
import com.example.miomed.Api.BackendClient;
import com.example.miomed.R;
import com.example.miomed.RequestResponse.RegisterRequest;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.textfield.TextInputEditText;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterActivity extends AppCompatActivity {

    TextInputEditText editTextNome, editTextCognome, editTextCF, editTextDataNascita;
    TextInputEditText editTextEmail, editTextPassword, editTextVerificaPassword;
    Button buttonRegister;

    BackendApiService backendService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        backendService = BackendClient.getApiService(this);

        editTextNome = findViewById(R.id.editTextNome);
        editTextCognome = findViewById(R.id.editTextCognome);
        editTextCF = findViewById(R.id.editTextCF);
        editTextDataNascita = findViewById(R.id.editTextDataNascita);
        editTextEmail = findViewById(R.id.editTextEmail);
        editTextPassword = findViewById(R.id.editTextPassword);
        editTextVerificaPassword = findViewById(R.id.editTextVerificaPassword);
        buttonRegister = findViewById(R.id.buttonRegister);

        editTextDataNascita.setOnClickListener(v -> {
            MaterialDatePicker<Long> datePicker = MaterialDatePicker.Builder.datePicker()
                    .setTitleText("Seleziona data di nascita")
                    .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
                    .build();

            datePicker.show(getSupportFragmentManager(), "DATE_PICKER");

            datePicker.addOnPositiveButtonClickListener(selection -> {
                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                String data = sdf.format(new Date(selection));
                editTextDataNascita.setText(data);
            });
        });

        buttonRegister.setOnClickListener(v -> registerUser());
    }

    private void registerUser() {
        String nome = editTextNome.getText().toString().trim().toUpperCase();
        String cognome = editTextCognome.getText().toString().trim().toUpperCase();
        String cf = editTextCF.getText().toString().trim().toUpperCase();
        String dataNascita = editTextDataNascita.getText().toString().trim();
        String email = editTextEmail.getText().toString().trim();
        String password = editTextPassword.getText().toString().trim();
        String verifyPassword = editTextVerificaPassword.getText().toString().trim();

        boolean hasError = false;

        if (nome.isEmpty()) {
            editTextNome.setError("Campo obbligatorio");
            hasError = true;
        }

        if (cognome.isEmpty()) {
            editTextCognome.setError("Campo obbligatorio");
            hasError = true;
        }

        String cfRegex = "^[A-Z]{6}[0-9]{2}[A-Z][0-9]{2}[A-Z][0-9]{3}[A-Z]$";
        if (cf.isEmpty()) {
            editTextCF.setError("Campo obbligatorio");
            hasError = true;
        } else if (!cf.matches(cfRegex)) {
            editTextCF.setError("Formato Codice Fiscale non valido");
            hasError = true;
        }

        if (dataNascita.isEmpty()) {
            editTextDataNascita.setError("Seleziona una data");
            hasError = true;
        }

        if (!hasError) {
            String coherenceError = checkCodiceFiscaleCoherence(cf, nome, cognome, dataNascita);
            if (coherenceError != null) {
                editTextCF.setError(coherenceError);
                Toast.makeText(this, coherenceError, Toast.LENGTH_LONG).show();
                hasError = true;
            }
        }

        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            editTextEmail.setError("Email non valida");
            hasError = true;
        }

        String passwordRegex = "^(?=.*[0-9])(?=.*[A-Z]).{8,}$";
        if (password.isEmpty() || !password.matches(passwordRegex)) {
            editTextPassword.setError("Min 8 caratteri, 1 maiuscola, 1 numero");
            hasError = true;
        }

        if (!password.equals(verifyPassword)) {
            editTextVerificaPassword.setError("Le password non corrispondono");
            hasError = true;
        }

        if (hasError) return;

        AuthInterceptor authInterceptor = new AuthInterceptor(this);
        authInterceptor.deleteToken(this);

        RegisterRequest request = new RegisterRequest(
                editTextNome.getText().toString().trim(),
                editTextCognome.getText().toString().trim(),
                email,
                password,
                cf,
                dataNascita
        );

        Call<Void> call = backendService.registerUser(request);
        call.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(RegisterActivity.this, "Registrazione OK!", Toast.LENGTH_LONG).show();
                    goToInformation();
                } else {
                    Toast.makeText(RegisterActivity.this, "Errore: " + response.code(), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Toast.makeText(RegisterActivity.this, "Errore connessione: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void goToInformation() {
        Intent intent = new Intent(RegisterActivity.this, InformationActivity.class);
        startActivity(intent);
        finish();
    }

    private String checkCodiceFiscaleCoherence(String cf, String nome, String cognome, String dataNascita) {
        try {
            String calcCognome = calcolaCodiceCognome(cognome);
            if (!cf.startsWith(calcCognome)) {
                return "Il CF non corrisponde al Cognome inserito (Atteso: " + calcCognome + ")";
            }

            String calcNome = calcolaCodiceNome(nome);
            if (!cf.substring(3, 6).equals(calcNome)) {
                return "Il CF non corrisponde al Nome inserito (Atteso: " + calcNome + ")";
            }

            String[] parts = dataNascita.split("/");
            String giornoStr = parts[0];
            String meseStr = parts[1];
            String annoStr = parts[2];
            String annoCF = cf.substring(6, 8);
            String annoAtteso = annoStr.substring(2);
            if (!annoCF.equals(annoAtteso)) {
                return "L'anno nel CF non corrisponde alla data di nascita";
            }

            char meseCF = cf.charAt(8);
            char meseAtteso = getLetteraMese(Integer.parseInt(meseStr));
            if (meseCF != meseAtteso) {
                return "Il mese nel CF non corrisponde alla data di nascita";
            }

            int giornoCF = Integer.parseInt(cf.substring(9, 11));
            int giornoNascita = Integer.parseInt(giornoStr);

            boolean isMaschio = (giornoCF == giornoNascita);
            boolean isFemmina = (giornoCF == (giornoNascita + 40));

            if (!isMaschio && !isFemmina) {
                return "Il giorno nel CF non corrisponde alla data di nascita";
            }

            return null;

        } catch (Exception e) {
            return "Errore durante la verifica del CF";
        }
    }

    private String calcolaCodiceCognome(String cognome) {
        String cons = getConsonanti(cognome);
        String vocs = getVocali(cognome);
        String result = (cons + vocs + "XXX").substring(0, 3);
        return result;
    }

    private String calcolaCodiceNome(String nome) {
        String cons = getConsonanti(nome);
        String vocs = getVocali(nome);

        if (cons.length() >= 4) {
            return "" + cons.charAt(0) + cons.charAt(2) + cons.charAt(3);
        } else {
            return (cons + vocs + "XXX").substring(0, 3);
        }
    }

    private String getConsonanti(String s) {
        return s.replaceAll("[^BCDFGHJKLMNPQRSTVWXYZ]", "");
    }

    private String getVocali(String s) {
        return s.replaceAll("[^AEIOU]", "");
    }

    private char getLetteraMese(int mese) {
        char[] codiciMese = {'A', 'B', 'C', 'D', 'E', 'H', 'L', 'M', 'P', 'R', 'S', 'T'};

        if (mese >= 1 && mese <= 12) {
            return codiciMese[mese - 1];
        }
        return 'X';
    }
}