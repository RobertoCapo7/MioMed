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
import com.example.miomed.Listener.RichiestaActionListener;
import com.example.miomed.Adapter.RichiestaDottoriAdapter;
import com.example.miomed.Model.RichiestaVisitaDottore;
import com.example.miomed.Model.RichiestaVisitaPaziente;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DottoreRichiesteFragment extends Fragment implements RichiestaActionListener {

    private static final String ARG_USER_NAME = "USER_NAME";
    private String userName;

    private RecyclerView recyclerViewRichieste;
    private TextView textNoRichieste;
    private TextView textUserName;
    private ProgressBar progressBar;

    private RichiestaDottoriAdapter adapter;
    private BackendApiService apiService;

    public static DottoreRichiesteFragment newInstance(String userName) {
        DottoreRichiesteFragment fragment = new DottoreRichiesteFragment();
        Bundle args = new Bundle();
        args.putString(ARG_USER_NAME, userName);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            userName = getArguments().getString(ARG_USER_NAME);
        }

        try {
            apiService = BackendClient.getApiService(requireContext());
        } catch (Exception e) {
            Log.e("DottoreRichieste", "Errore inizializzazione ApiService", e);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_homedottore, container, false);

        recyclerViewRichieste = view.findViewById(R.id.recyclerViewRichieste);
        textNoRichieste = view.findViewById(R.id.textNoRichieste);
        progressBar = view.findViewById(R.id.progressBarLoading);
        textUserName = view.findViewById(R.id.textUserName);
        textUserName.setText("Benvenuto, Dott. " + userName);
        adapter = new RichiestaDottoriAdapter(Collections.emptyList(), this);
        recyclerViewRichieste.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerViewRichieste.setAdapter(adapter);

        caricaRichieste();

        return view;
    }


    private void caricaRichieste() {
        if (apiService == null || getContext() == null) {
            handleError("Errore: Servizio di rete non inizializzato.");
            return;
        }

        Log.d("RichiesteFragment", "Avvio caricamento richieste per: " + userName);

        progressBar.setVisibility(View.VISIBLE);
        textNoRichieste.setVisibility(View.GONE);
        recyclerViewRichieste.setVisibility(View.GONE);

        apiService.getRichiesteVisite().enqueue(new Callback<List<RichiestaVisitaDottore>>() {
            @Override
            public void onResponse(@NonNull Call<List<RichiestaVisitaDottore>> call, @NonNull Response<List<RichiestaVisitaDottore>> response) {
                progressBar.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null) {
                    List<RichiestaVisitaDottore> tutteLeRichieste = response.body();
                    List<RichiestaVisitaDottore> richiesteFiltrate = new ArrayList<>();

                    for (RichiestaVisitaDottore rich : tutteLeRichieste) {
                        String stato = rich.getStato();

                        if (stato != null && (stato.equalsIgnoreCase("IN_ATTESA") || stato.equalsIgnoreCase("PENDING"))) {
                            richiesteFiltrate.add(rich);
                        }
                    }

                    if (richiesteFiltrate.isEmpty()) {
                        textNoRichieste.setText("Non ci sono richieste di visita in attesa.");
                        textNoRichieste.setVisibility(View.VISIBLE);
                        recyclerViewRichieste.setVisibility(View.GONE);
                    } else {
                        adapter.setRichieste(richiesteFiltrate);
                        recyclerViewRichieste.setVisibility(View.VISIBLE);
                        textNoRichieste.setVisibility(View.GONE);
                    }
                } else {
                    handleError("Errore nel recupero delle richieste: Codice " + response.code());
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<RichiestaVisitaDottore>> call, @NonNull Throwable t) {
                progressBar.setVisibility(View.GONE);
                Log.e("DottoreRichieste", "Errore di connessione o I/O", t);
                handleError("Errore di rete. Controlla la tua connessione.");
            }
        });
    }

    private void handleError(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_LONG).show();
        }
        textNoRichieste.setText(message);
        textNoRichieste.setVisibility(View.VISIBLE);
        recyclerViewRichieste.setVisibility(View.GONE);
        if (adapter != null) {
            adapter.setRichieste(Collections.emptyList());
        }
    }

    @Override
    public void onAcceptClicked(Long richiestaId) {
        updateRichiestaStatus(richiestaId, "ACCETTATA");
    }

    @Override
    public void onRejectClicked(Long richiestaId) {
        updateRichiestaStatus(richiestaId, "RIFIUTATA");
    }

    private void updateRichiestaStatus(Long richiestaId, String status) {
        if (apiService == null || getContext() == null) return;

        Map<String, String> body = new HashMap<>();
        body.put("action", status);

        apiService.updateRichiestaStatus(richiestaId, body).enqueue(new Callback<RichiestaVisitaPaziente>() {
            @Override
            public void onResponse(@NonNull Call<RichiestaVisitaPaziente> call, @NonNull Response<RichiestaVisitaPaziente> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(getContext(), "Richiesta " + status.toLowerCase() + " con successo.", Toast.LENGTH_SHORT).show();

                    if (adapter != null) {
                        adapter.removeRichiestaById(richiestaId);
                    }

                    if (adapter.getItemCount() == 0) {
                        textNoRichieste.setText("Non ci sono richieste di visita pendenti.");
                        textNoRichieste.setVisibility(View.VISIBLE);
                        recyclerViewRichieste.setVisibility(View.GONE);
                    }

                } else {
                    Toast.makeText(getContext(), "Fallimento nell'aggiornamento dello stato: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<RichiestaVisitaPaziente> call, @NonNull Throwable t) {
                Toast.makeText(getContext(), "Errore di rete nell'aggiornamento.", Toast.LENGTH_SHORT).show();
            }
        });
    }
}