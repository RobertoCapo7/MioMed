package com.example.miomed.Fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.miomed.Api.BackendApiService;
import com.example.miomed.Api.BackendClient;
import com.example.miomed.Model.Paziente;
import com.example.miomed.Adapter.PazientiAdapter;
import com.example.miomed.R;
import java.util.ArrayList;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DottorePazientiFragment extends Fragment {

    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView textNoPazienti;
    private PazientiAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_dottorepazienti, container, false);

        recyclerView = view.findViewById(R.id.recyclerPazienti);
        progressBar = view.findViewById(R.id.progressPazienti);
        textNoPazienti = view.findViewById(R.id.textNoPazienti);
        adapter = new PazientiAdapter(new ArrayList<>(), new PazientiAdapter.OnPazienteClickListener() {
            @Override
            public void onPazienteClick(Paziente paziente) {
                apriCartellaClinicaPaziente(paziente);
            }
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        caricaPazienti();

        return view;
    }

    private void apriCartellaClinicaPaziente(Paziente paziente) {
        DottoreVisualizzaCartellaFragment fragment = DottoreVisualizzaCartellaFragment.newInstance(
                paziente.getCodiceFiscale(),
                paziente.getNome() + " " + paziente.getCognome(), paziente.getDataNascita()
        );

        FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
        transaction.replace(R.id.fragment_container, fragment);
        transaction.addToBackStack(null);
        transaction.commit();
    }

    private void caricaPazienti() {
        progressBar.setVisibility(View.VISIBLE);
        textNoPazienti.setVisibility(View.GONE);

        BackendApiService api = BackendClient.getApiService(getContext());
        api.getMyPazienti().enqueue(new Callback<List<Paziente>>() {
            @Override
            public void onResponse(Call<List<Paziente>> call, Response<List<Paziente>> response) {
                progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    List<Paziente> lista = response.body();
                    if (lista.isEmpty()) {
                        textNoPazienti.setVisibility(View.VISIBLE);
                        recyclerView.setVisibility(View.GONE);
                    } else {
                        adapter.setPazienti(lista);
                        recyclerView.setVisibility(View.VISIBLE);
                    }
                } else {
                    Toast.makeText(getContext(), "Errore caricamento pazienti", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<Paziente>> call, Throwable t) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(getContext(), "Errore di rete", Toast.LENGTH_SHORT).show();
            }
        });
    }
}