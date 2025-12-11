package com.example.miomed.Fragment;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.miomed.Api.BackendApiService;
import com.example.miomed.Api.BackendClient;
import com.example.miomed.R;
import com.example.miomed.Model.Visita;
import com.example.miomed.Adapter.VisitaAdapter;
import java.util.Collections;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PazienteVisiteFragment extends Fragment {
    private BackendApiService apiService;
    private RecyclerView recyclerView;
    private VisitaAdapter adapter;
    private TextView textNoVisite;
    private ProgressBar progressBar;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            apiService = BackendClient.getApiService(requireContext());
        } catch (Exception e) {
            Log.e("PazienteVisite", "Errore inizializzazione ApiService", e);
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_pazientevisite, container, false);

        recyclerView = view.findViewById(R.id.recyclerViewVisite);
        textNoVisite = view.findViewById(R.id.textNoVisite);
        progressBar = view.findViewById(R.id.progressBarLoading);

        adapter = new VisitaAdapter(requireContext(), Collections.emptyList());
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        textNoVisite.setVisibility(View.GONE);
        recyclerView.setVisibility(View.GONE);

        fetchVisite();

        return view;
    }

    private void fetchVisite() {
        if (apiService == null) {
            progressBar.setVisibility(View.GONE);
            textNoVisite.setText("Errore: Servizio di rete non disponibile.");
            textNoVisite.setVisibility(View.VISIBLE);
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        textNoVisite.setVisibility(View.GONE);
        recyclerView.setVisibility(View.GONE);

        Call<List<Visita>> call = apiService.getVisitePaziente();

        call.enqueue(new Callback<List<Visita>>() {
            @Override
            public void onResponse(@NonNull Call<List<Visita>> call, @NonNull Response<List<Visita>> response) {
                progressBar.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null) {
                    List<Visita> visite = response.body();

                    if (visite.isEmpty()) {
                        textNoVisite.setText("Nessuna visita programmata trovata.");
                        textNoVisite.setVisibility(View.VISIBLE);
                        recyclerView.setVisibility(View.GONE);
                    } else {
                        adapter.setVisite(visite);
                        recyclerView.setVisibility(View.VISIBLE);
                        textNoVisite.setVisibility(View.GONE);
                    }
                } else {
                    handleError("Errore nel recupero delle visite: Codice " + response.code());
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Visita>> call, @NonNull Throwable t) {
                progressBar.setVisibility(View.GONE);
                Log.e("PazienteVisite", "Errore di connessione", t);
                handleError("Errore di rete. Controlla la tua connessione.");
            }

            private void handleError(String message) {
                if (getContext() != null) {
                    Toast.makeText(getContext(), message, Toast.LENGTH_LONG).show();
                }
                textNoVisite.setText("Errore di caricamento: " + message);
                textNoVisite.setVisibility(View.VISIBLE);
                recyclerView.setVisibility(View.GONE);
                adapter.setVisite(Collections.emptyList());
            }
        });
    }
}