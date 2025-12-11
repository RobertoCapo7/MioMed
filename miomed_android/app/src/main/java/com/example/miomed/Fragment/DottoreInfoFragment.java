package com.example.miomed.Fragment;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Environment;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CalendarView;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.miomed.Api.BackendApiService;
import com.example.miomed.Api.BackendClient;
import com.example.miomed.Model.Dottore;
import com.example.miomed.RequestResponse.EmailRequest;
import com.example.miomed.R;
import com.example.miomed.RequestResponse.VisitRequest;
import java.io.IOException;
import java.io.InputStream;
import java.util.Calendar;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DottoreInfoFragment extends Fragment {

    private static final String ARG_DOTTORE = "dottore_oggetto";

    private Dottore dottore;
    private Calendar selectedDate;
    private ImageView imageAvatarProfilo;
    private TextView textNomeProfilo;
    private TextView textSpecializzazioneProfilo;
    private TextView textIndirizzoProfilo;
    private TextView textEmailProfilo;
    private TextView textNumeroOrdineProfilo;
    private TextView textProvinciaProfilo;
    private CalendarView calendarViewPrenotazione;
    private TimePicker timePickerPrenotazione;
    private Button btnInviaRichiesta;
    private Button btnDownloadCV;
    private BackendApiService apiService;

    public DottoreInfoFragment() {
        selectedDate = Calendar.getInstance();
    }

    public static DottoreInfoFragment newInstance(Dottore dottore) {
        DottoreInfoFragment fragment = new DottoreInfoFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_DOTTORE, dottore);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            dottore = (Dottore) getArguments().getSerializable(ARG_DOTTORE);
        }
        try {
            apiService = BackendClient.getApiService(requireContext());
        } catch (Exception e) {
            Log.e("DottoreInfo", "Errore inizializzazione ApiService", e);
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_infodottore, container, false);

        imageAvatarProfilo = view.findViewById(R.id.imageAvatarProfilo);
        textNomeProfilo = view.findViewById(R.id.textNomeProfilo);
        textSpecializzazioneProfilo = view.findViewById(R.id.textSpecializzazioneProfilo);
        textEmailProfilo = view.findViewById(R.id.textEmailProfilo);
        textNumeroOrdineProfilo = view.findViewById(R.id.textNumeroOrdineProfilo);
        textProvinciaProfilo = view.findViewById(R.id.textProvinciaProfilo);
        textIndirizzoProfilo = view.findViewById(R.id.textIndirizzoProfilo);

        calendarViewPrenotazione = view.findViewById(R.id.calendarViewPrenotazione);
        timePickerPrenotazione = view.findViewById(R.id.timePickerPrenotazione);

        btnInviaRichiesta = view.findViewById(R.id.btnInviaRichiesta);
        btnDownloadCV = view.findViewById(R.id.btnDownloadCV);

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (dottore != null) {
            displayDottoreData();
            setupCalendarListener();
            setupTimePicker();
            setupActionButtons();
        } else {
            Toast.makeText(getContext(), "Errore: Dati dottore mancanti.", Toast.LENGTH_LONG).show();
        }
    }

    private void setupTimePicker() {
        if (timePickerPrenotazione == null) return;

        timePickerPrenotazione.setIs24HourView(true);
        timePickerPrenotazione.setHour(9);
        timePickerPrenotazione.setMinute(0);

        timePickerPrenotazione.setOnTimeChangedListener((view, hourOfDay, minute) -> {
            boolean isChanged = false;

            if (hourOfDay < 8) {
                view.setHour(8);
                isChanged = true;
            }

            else if (hourOfDay > 18) {
                view.setHour(18);
                view.setMinute(0);
                isChanged = true;
            }

            if (hourOfDay == 18 && minute > 0) {
                view.setMinute(0);
                isChanged = true;
            }

            if (isChanged) {
                Toast.makeText(getContext(), "Orario visite disponibile: 08:00 - 18:00", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void displayDottoreData() {
        if (textNomeProfilo != null) textNomeProfilo.setText(String.format("Dott. %s %s", dottore.getNome(), dottore.getCognome()));
        if (textSpecializzazioneProfilo != null) textSpecializzazioneProfilo.setText(dottore.getSpecializzazione());
        if (textEmailProfilo != null) textEmailProfilo.setText(String.format("Email: %s", dottore.getEmail()));
        if (textNumeroOrdineProfilo != null) textNumeroOrdineProfilo.setText(String.format("Numero Ordine: %s", dottore.getNumeroOrdine()));
        if (textProvinciaProfilo != null) textProvinciaProfilo.setText(String.format("Provincia: %s", dottore.getProvincia()));
        if (textIndirizzoProfilo != null) textIndirizzoProfilo.setText(String.format("Indirizzo: %s", dottore.getIndirizzo()));

        String photoBase64 = dottore.getPhotoData();
        if (imageAvatarProfilo != null && photoBase64 != null && !photoBase64.isEmpty()) {
            try {
                byte[] decodedString = Base64.decode(photoBase64, Base64.DEFAULT);
                Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                if (decodedByte != null) imageAvatarProfilo.setImageBitmap(decodedByte);
            } catch (Exception e) {
                Log.e("DottoreInfo", "Errore foto", e);
            }
        }
    }

    private void setupCalendarListener() {
        if (calendarViewPrenotazione == null) return;
        Calendar tomorrow = Calendar.getInstance();
        tomorrow.add(Calendar.DAY_OF_YEAR, 1);
        calendarViewPrenotazione.setMinDate(tomorrow.getTimeInMillis());
        calendarViewPrenotazione.setOnDateChangeListener((view, year, month, dayOfMonth) -> selectedDate.set(year, month, dayOfMonth));
        selectedDate = tomorrow;
    }

    private void sendVisitRequest() {
        if (apiService == null || dottore == null) return;

        int hour = timePickerPrenotazione.getHour();
        int minute = timePickerPrenotazione.getMinute();

        String dataOraRichiesta = String.format("%02d/%02d/%d %02d:%02d",
                selectedDate.get(Calendar.DAY_OF_MONTH),
                selectedDate.get(Calendar.MONTH) + 1,
                selectedDate.get(Calendar.YEAR),
                hour,
                minute);

        VisitRequest requestBody = new VisitRequest(dottore.getEmail(), dataOraRichiesta);

        Call<ResponseBody> call = apiService.sendVisitRequest(requestBody);
        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (isAdded()) {
                    if (response.isSuccessful()) {
                        Toast.makeText(getContext(), "Richiesta inviata per il " + dataOraRichiesta, Toast.LENGTH_LONG).show();
                        if (btnInviaRichiesta != null) btnInviaRichiesta.setEnabled(false);
                    } else {
                        String err = "Errore server";
                        try { if (response.errorBody() != null) err = response.errorBody().string(); } catch (IOException ignored) {}
                        Toast.makeText(getContext(), err, Toast.LENGTH_LONG).show();
                    }
                }
            }
            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                if (isAdded()) Toast.makeText(getContext(), "Errore connessione.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setupActionButtons() {
        if (btnDownloadCV != null) btnDownloadCV.setOnClickListener(v -> downloadCurriculum());
        if (btnInviaRichiesta != null) btnInviaRichiesta.setOnClickListener(v -> sendVisitRequest());
    }

    private void downloadCurriculum() {
        if (apiService == null || dottore == null) return;
        Toast.makeText(requireContext(), "Inizio download...", Toast.LENGTH_SHORT).show();
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            try {
                EmailRequest emailRequest = new EmailRequest(dottore.getEmail());
                Response<ResponseBody> response = apiService.downloadCurriculum(emailRequest).execute();
                if (response.isSuccessful() && response.body() != null) {
                    String fileName = "cv_" + dottore.getCognome() + ".pdf";
                    saveFileToDownloads(response.body().byteStream(), fileName);
                    requireActivity().runOnUiThread(() -> Toast.makeText(requireContext(), "CV salvato in Download", Toast.LENGTH_LONG).show());
                } else {
                    requireActivity().runOnUiThread(() -> Toast.makeText(requireContext(), "Errore download", Toast.LENGTH_SHORT).show());
                }
            } catch (Exception e) {
                Log.e("Download", "Errore", e);
                requireActivity().runOnUiThread(() -> Toast.makeText(requireContext(), "Errore rete", Toast.LENGTH_SHORT).show());
            } finally {
                executor.shutdown();
            }
        });
    }

    private void saveFileToDownloads(InputStream inputStream, String fileName) throws IOException {
        if (getContext() == null) return;
        android.content.ContentValues values = new android.content.ContentValues();
        values.put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, fileName);
        values.put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/pdf");
        values.put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

        android.net.Uri uri = getContext().getContentResolver().insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (uri != null) {
            try (java.io.OutputStream out = getContext().getContentResolver().openOutputStream(uri)) {
                byte[] buffer = new byte[4096];
                int read;
                while ((read = inputStream.read(buffer)) != -1) out.write(buffer, 0, read);
            } catch (IOException e) {
                getContext().getContentResolver().delete(uri, null, null);
                throw e;
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        imageAvatarProfilo = null;
        textNomeProfilo = null;
        textSpecializzazioneProfilo = null;
        textEmailProfilo = null;
        textNumeroOrdineProfilo = null;
        textProvinciaProfilo = null;
        calendarViewPrenotazione = null;
        timePickerPrenotazione = null;
        btnInviaRichiesta = null;
        btnDownloadCV = null;
    }
}