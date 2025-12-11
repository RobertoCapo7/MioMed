package com.example.miomed.Adapter;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.miomed.R;
import com.example.miomed.Listener.RichiestaActionListener;
import com.example.miomed.Model.RichiestaVisitaDottore;
import java.util.List;

public class RichiestaDottoriAdapter extends RecyclerView.Adapter<RichiestaDottoriAdapter.RichiestaViewHolder> {

    private List<RichiestaVisitaDottore> richiesteList;
    private final RichiestaActionListener listener;

    public RichiestaDottoriAdapter(List<RichiestaVisitaDottore> richiesteList, RichiestaActionListener listener) {
        this.richiesteList = richiesteList;
        this.listener = listener;
    }

    public void setRichieste(List<RichiestaVisitaDottore> newRichiesteList) {
        this.richiesteList = newRichiesteList;
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        Log.d("DEBUG_ADAPTER", "getItemCount dice che ci sono: " + richiesteList.size() + " elementi.");
        return richiesteList.size();
    }

    @NonNull
    @Override
    public RichiestaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_richiesta, parent, false);

        return new RichiestaViewHolder(view, listener);
    }

    @Override
    public void onBindViewHolder(@NonNull RichiestaViewHolder holder, int position) {
        RichiestaVisitaDottore richiesta = richiesteList.get(position);

        holder.textPazienteName.setText(richiesta.getPazientName() + " " + richiesta.getPazientSurname());
        holder.textDataRichiesta.setText("Data: " + richiesta.getAppointmentDate());
        holder.btnAccetta.setOnClickListener(v -> {
            int posReale = holder.getBindingAdapterPosition();

            if (posReale != RecyclerView.NO_POSITION && posReale < richiesteList.size()) {
                Long idRichiesta = richiesteList.get(posReale).getId();

                if (holder.clickListener != null && idRichiesta != null) {
                    holder.clickListener.onAcceptClicked(idRichiesta);
                }
            }
        });

        holder.btnRifiuta.setOnClickListener(v -> {
            int posReale = holder.getBindingAdapterPosition();

            if (posReale != RecyclerView.NO_POSITION && posReale < richiesteList.size()) {
                Long idRichiesta = richiesteList.get(posReale).getId();

                if (holder.clickListener != null && idRichiesta != null) {
                    holder.clickListener.onRejectClicked(idRichiesta);
                }
            }
        });
    }

    public void removeRichiestaById(Long richiestaId) {
        int position = -1;
        for (int i = 0; i < richiesteList.size(); i++) {
            if (richiesteList.get(i).getId().equals(richiestaId)) {
                position = i;
                break;
            }
        }

        if (position != -1) {
            richiesteList.remove(position);
            notifyItemRemoved(position);
        }
    }

    static class RichiestaViewHolder extends RecyclerView.ViewHolder {
        final TextView textPazienteName;
        final TextView textDataRichiesta;
        final Button btnAccetta;
        final Button btnRifiuta;
        private final RichiestaActionListener clickListener;

        private Long richiestaId;

        public RichiestaViewHolder(View itemView, RichiestaActionListener listener) {
            super(itemView);
            textPazienteName = itemView.findViewById(R.id.textPazienteName);
            textDataRichiesta = itemView.findViewById(R.id.textDataRichiesta);
            btnAccetta = itemView.findViewById(R.id.btnAccetta);
            btnRifiuta = itemView.findViewById(R.id.btnRifiuta);
            this.clickListener = listener;
        }
    }
}