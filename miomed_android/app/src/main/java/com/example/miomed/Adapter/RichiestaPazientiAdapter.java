package com.example.miomed.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.miomed.R;
import com.example.miomed.Listener.RichiestaActionListener;
import com.example.miomed.Model.RichiestaVisitaPaziente;

import java.util.List;

public class RichiestaPazientiAdapter extends RecyclerView.Adapter<RichiestaPazientiAdapter.RichiestaViewHolder> {

    private List<RichiestaVisitaPaziente> richiesteList;
    private final RichiestaActionListener listener;

    public RichiestaPazientiAdapter(List<RichiestaVisitaPaziente> richiesteList, RichiestaActionListener listener) {
        this.richiesteList = richiesteList;
        this.listener = listener;
    }

    public void setRichieste(List<RichiestaVisitaPaziente> newRichiesteList) {
        this.richiesteList = newRichiesteList;
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return richiesteList.size();
    }

    @NonNull
    @Override
    public RichiestaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_richiesta, parent, false);
        return new RichiestaViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RichiestaViewHolder holder, int position) {
        RichiestaVisitaPaziente richiesta = richiesteList.get(position);

        String nomeCompleto = String.format("%s %s (%s)",
                richiesta.getPazienteNome(),
                richiesta.getPazienteCognome(),
                richiesta.getCodiceFiscale());

        holder.textPazienteName.setText(nomeCompleto);
        holder.textDataRichiesta.setText("Data richiesta: " + richiesta.getDataRichiesta());

        String stato = richiesta.getStato();

        if ("IN_ATTESA".equalsIgnoreCase(stato)) {
            holder.btnAccetta.setVisibility(View.VISIBLE);
            holder.btnRifiuta.setVisibility(View.VISIBLE);
        } else {
            holder.btnAccetta.setVisibility(View.GONE);
            holder.btnRifiuta.setVisibility(View.GONE);
        }

        holder.btnAccetta.setOnClickListener(v -> {
            if (listener != null && richiesta.getId() != null) {
                listener.onAcceptClicked(richiesta.getId());
            }
        });

        holder.btnRifiuta.setOnClickListener(v -> {
            if (listener != null && richiesta.getId() != null) {
                listener.onRejectClicked(richiesta.getId());
            }
        });
    }

    static class RichiestaViewHolder extends RecyclerView.ViewHolder {
        final TextView textPazienteName;
        final TextView textDataRichiesta;
        final Button btnAccetta;
        final Button btnRifiuta;

        public RichiestaViewHolder(View itemView) {
            super(itemView);
            textPazienteName = itemView.findViewById(R.id.textPazienteName);
            textDataRichiesta = itemView.findViewById(R.id.textDataRichiesta);
            btnAccetta = itemView.findViewById(R.id.btnAccetta);
            btnRifiuta = itemView.findViewById(R.id.btnRifiuta);
        }
    }
}