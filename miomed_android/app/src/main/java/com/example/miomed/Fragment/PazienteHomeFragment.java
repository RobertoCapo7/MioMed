package com.example.miomed.Fragment;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.constraintlayout.widget.Group;
import android.view.View.OnFocusChangeListener;
import android.content.Context;
import android.view.inputmethod.InputMethodManager;
import androidx.fragment.app.FragmentTransaction;
import com.example.miomed.Api.BackendApiService;
import com.example.miomed.Api.BackendClient;
import com.example.miomed.Model.Dottore;
import com.example.miomed.Adapter.DottoreAdapter;
import com.example.miomed.Listener.OnDottoreClickListener;
import com.example.miomed.R;
import java.util.Collections;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PazienteHomeFragment extends Fragment implements OnDottoreClickListener {

    private String userName;
    private boolean isSearchModeActive = false;
    private static final String KEY_SEARCH_MODE = "SEARCH_MODE_ACTIVE";

    private SearchView searchViewDottori;
    private RecyclerView recyclerViewRisultati;
    private DottoreAdapter dottoreAdapter;
    private Group groupStaticContent;
    private boolean isRestoringState = false;
    private BackendApiService apiService;

    public static PazienteHomeFragment newInstance(String userName, boolean activateSearchMode) {
        PazienteHomeFragment fragment = new PazienteHomeFragment();
        Bundle args = new Bundle();
        args.putString("USER_NAME", userName);
        args.putBoolean(KEY_SEARCH_MODE, activateSearchMode);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            userName = getArguments().getString("USER_NAME", "Paziente");
            isSearchModeActive = getArguments().getBoolean(KEY_SEARCH_MODE, false);
        }

        try {
            apiService = BackendClient.getApiService(requireContext());
        } catch (Exception e) {
            Log.e("PazienteHome", "Errore durante l'inizializzazione di ApiService", e);
        }
    }

    /**
     * Ripristina la Home allo stato iniziale (prima della ricerca).
     * Implementato con un flag di sicurezza contro la ricorsione.
     */
    private void ripristinaStatoHome() {
        Log.d("PazienteHome", "Avvio ripristino stato Home.");
        isRestoringState = true;

        if (searchViewDottori != null) {
            searchViewDottori.setQuery("", false);
            searchViewDottori.setIconified(true);
            searchViewDottori.clearFocus();
        } else {
            Log.e("PazienteHome", "ERRORE: Tentativo di ripristino con searchViewDottori NULL.");
            isRestoringState = false;
            return;
        }

        if (groupStaticContent != null && recyclerViewRisultati != null) {
            groupStaticContent.setVisibility(View.VISIBLE);
            recyclerViewRisultati.setVisibility(View.GONE);
        }

        if (dottoreAdapter != null) {
            dottoreAdapter.setDottori(Collections.emptyList());
        }

        isSearchModeActive = false;

        if (getActivity() != null && getContext() != null) {
            InputMethodManager imm = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            View view = getView();
            if (imm != null && view != null) {
                imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
            }
        }

        isRestoringState = false;
        Log.d("PazienteHome", "Ripristino stato Home completato.");
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_homepaziente, container, false);

        TextView textName = view.findViewById(R.id.textUserName);
        textName.setText("Ciao " + userName);

        searchViewDottori = view.findViewById(R.id.searchViewDottori);
        recyclerViewRisultati = view.findViewById(R.id.recyclerViewRisultati);
        groupStaticContent = view.findViewById(R.id.groupStaticContent);
        dottoreAdapter = new DottoreAdapter(Collections.emptyList(), this);
        recyclerViewRisultati.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerViewRisultati.setAdapter(dottoreAdapter);
        searchViewDottori.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                eseguiRicerca(query);
                searchViewDottori.clearFocus();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                if (isRestoringState) {
                    return true;
                }

                eseguiRicerca(newText);

                if (newText.isEmpty()) {
                    if (groupStaticContent != null && recyclerViewRisultati != null) {
                        groupStaticContent.setVisibility(View.VISIBLE);
                        recyclerViewRisultati.setVisibility(View.GONE);
                    }

                } else {
                    groupStaticContent.setVisibility(View.GONE);
                    recyclerViewRisultati.setVisibility(View.VISIBLE);
                }
                return true;
            }
        });

        searchViewDottori.setOnCloseListener(new SearchView.OnCloseListener() {
            @Override
            public boolean onClose() {
                ripristinaStatoHome();
                return false;
            }
        });

        searchViewDottori.setOnQueryTextFocusChangeListener(new OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (!hasFocus) {
                    if (searchViewDottori.getQuery().length() == 0) {
                        ripristinaStatoHome();
                    } else {
                        searchViewDottori.clearFocus();
                    }
                } else {
                    if (groupStaticContent != null && recyclerViewRisultati != null) {
                        groupStaticContent.setVisibility(View.GONE);
                        recyclerViewRisultati.setVisibility(View.VISIBLE);
                    }
                }
            }
        });

        if (isSearchModeActive) {
            groupStaticContent.setVisibility(View.GONE);
            recyclerViewRisultati.setVisibility(View.VISIBLE);
            searchViewDottori.setIconified(false);
            searchViewDottori.requestFocus();

            if (searchViewDottori.getQuery().length() == 0) {
                eseguiRicerca("");
            }
        } else {
            groupStaticContent.setVisibility(View.VISIBLE);
            recyclerViewRisultati.setVisibility(View.GONE);
            searchViewDottori.setIconified(true);
        }

        setupSpecialistCards(view);

        return view;
    }

    private void setupSpecialistCards(View view) {
        int[] specialistCardIds = new int[]{
                R.id.btnDermatologo, R.id.btnDietista, R.id.btnUrologo,
                R.id.btnOculista, R.id.btnGinecologo, R.id.btnDentista,
                R.id.btnPsicologo, R.id.btnPsichiatra, R.id.btnPediatra,
                R.id.btnCardiologo
        };

        for (int id : specialistCardIds) {
            View card = view.findViewById(id);
            if (card != null) {
                card.setOnClickListener(v -> handleSpecialistCardClick((ViewGroup) v));
            }
        }
    }

    private void handleSpecialistCardClick(ViewGroup cardLayout) {
        if (cardLayout.getChildCount() > 1 && cardLayout.getChildAt(1) instanceof TextView) {
            TextView specialistTextView = (TextView) cardLayout.getChildAt(1);
            String specialistName = specialistTextView.getText().toString();

            if (searchViewDottori != null && !specialistName.isEmpty()) {
                Log.d("PazienteHome", "Card click: Inizio ricerca per " + specialistName);

                searchViewDottori.setIconified(false);
                searchViewDottori.requestFocus();
                searchViewDottori.setQuery(specialistName, false);

                if (groupStaticContent != null && recyclerViewRisultati != null) {
                    groupStaticContent.setVisibility(View.GONE);
                    recyclerViewRisultati.setVisibility(View.VISIBLE);
                }
            }
        }
    }

    private void eseguiRicerca(String query) {
        String normalizedQuery = query.trim();

        if (apiService == null) {
            Log.e("PazienteHome", "Servizio API non disponibile.");
            if (getContext() != null) {
                Toast.makeText(getContext(), "Errore: Servizio di ricerca non disponibile.", Toast.LENGTH_SHORT).show();
            }
            if (dottoreAdapter != null) dottoreAdapter.setDottori(Collections.emptyList());
            return;
        }

        if (normalizedQuery.isEmpty()) {
            if (dottoreAdapter != null) dottoreAdapter.setDottori(Collections.emptyList());
            return;
        }

        Log.d("PazienteHome", "Avvio chiamata API per la ricerca: " + normalizedQuery);

        Call<List<Dottore>> call = apiService.searchDoctors(normalizedQuery);

        call.enqueue(new Callback<List<Dottore>>() {
            @Override
            public void onResponse(Call<List<Dottore>> call, Response<List<Dottore>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Dottore> risultati = response.body();
                    if (dottoreAdapter != null) dottoreAdapter.setDottori(risultati);
                    Log.i("PazienteHome", "Ricerca completata. Trovati " + risultati.size() + " dottori.");

                } else {
                    Log.e("PazienteHome", "Errore HTTP nella ricerca: " + response.code());
                    if (getContext() != null) {
                        Toast.makeText(getContext(), "Errore durante la ricerca. Riprova. Codice: " + response.code(), Toast.LENGTH_SHORT).show();
                    }
                    if (dottoreAdapter != null) dottoreAdapter.setDottori(Collections.emptyList());
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Dottore>> call, @NonNull Throwable t) {
                Log.e("PazienteHome", "Errore di connessione durante la ricerca", t);
                if (getContext() != null) {
                    Toast.makeText(getContext(), "Errore di rete: " + t.getMessage(), Toast.LENGTH_LONG).show();
                }
                if (dottoreAdapter != null) dottoreAdapter.setDottori(Collections.emptyList());
            }
        });
    }

    @Override
    public void onDottoreClicked(Dottore dottore) {
        Fragment profileFragment = DottoreInfoFragment.newInstance(dottore);

        if (getFragmentManager() != null) {
            getFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, profileFragment)
                    .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                    .addToBackStack(null)
                    .commit();
        }
    }
}