package com.example.miomed.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.miomed.Model.Paziente;
import com.example.miomed.R;

import java.util.List;

public class PazientiAdapter extends RecyclerView.Adapter<PazientiAdapter.PazienteViewHolder> {

    private List<Paziente> pazientiList;
    private final OnPazienteClickListener listener;

    public interface OnPazienteClickListener {
        void onPazienteClick(Paziente paziente);
    }

    public PazientiAdapter(List<Paziente> list, OnPazienteClickListener listener) {
        this.pazientiList = list;
        this.listener = listener;
    }

    public void setPazienti(List<Paziente> newList) {
        this.pazientiList = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PazienteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_paziente, parent, false);
        return new PazienteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PazienteViewHolder holder, int position) {
        Paziente p = pazientiList.get(position);

        holder.textNome.setText(p.getNome() + " " + p.getCognome());
        holder.textCF.setText("CF: " + p.getCodiceFiscale());
        holder.textEmail.setText(p.getEmail());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onPazienteClick(p);
            }
        });
    }

    @Override
    public int getItemCount() {
        return pazientiList != null ? pazientiList.size() : 0;
    }

    static class PazienteViewHolder extends RecyclerView.ViewHolder {
        TextView textNome, textCF, textEmail;

        public PazienteViewHolder(@NonNull View itemView) {
            super(itemView);
            textNome = itemView.findViewById(R.id.textPazienteNome);
            textCF = itemView.findViewById(R.id.textPazienteCF);
            textEmail = itemView.findViewById(R.id.textPazienteEmail);
        }
    }
}