package com.example.miomed.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.miomed.Model.Referto;
import com.example.miomed.R;
import java.util.List;

public class RefertiAdapter extends RecyclerView.Adapter<RefertiAdapter.RefertoViewHolder> {

    private List<Referto> listaReferti;
    private final OnDownloadClickListener listener;

    public interface OnDownloadClickListener {
        void onDownloadClick(Referto referto);
    }

    public RefertiAdapter(List<Referto> lista, OnDownloadClickListener listener) {
        this.listaReferti = lista;
        this.listener = listener;
    }

    public void setReferti(List<Referto> nuovaLista) {
        this.listaReferti = nuovaLista;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RefertoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_file_dottore, parent, false);
        return new RefertoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RefertoViewHolder holder, int position) {
        Referto referto = listaReferti.get(position);

        holder.textFileName.setText(referto.getNomeFile());

        holder.btnDownload.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDownloadClick(referto);
            }
        });
    }

    @Override
    public int getItemCount() {
        return listaReferti != null ? listaReferti.size() : 0;
    }

    static class RefertoViewHolder extends RecyclerView.ViewHolder {

        TextView textFileName;
        ImageButton btnDownload;

        public RefertoViewHolder(@NonNull View itemView) {
            super(itemView);
            textFileName = itemView.findViewById(R.id.fileNameText);
            btnDownload = itemView.findViewById(R.id.btnDownloadFile);
        }
    }
}