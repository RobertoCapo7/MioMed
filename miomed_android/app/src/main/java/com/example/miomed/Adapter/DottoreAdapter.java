package com.example.miomed.Adapter;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.miomed.Model.Dottore;
import com.example.miomed.Listener.OnDottoreClickListener;
import com.example.miomed.R;
import java.util.List;

public class DottoreAdapter extends RecyclerView.Adapter<DottoreAdapter.DottoreViewHolder> {

    private List<Dottore> dottoriList;
    private final OnDottoreClickListener listener;

    public DottoreAdapter(List<Dottore> dottoriList, OnDottoreClickListener listener) {
        this.dottoriList = dottoriList;
        this.listener = listener;
    }

    public void setDottori(List<Dottore> newDottoriList) {
        this.dottoriList = newDottoriList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DottoreViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_dottore, parent, false);

        DottoreViewHolder holder = new DottoreViewHolder(view);

        holder.itemView.setOnClickListener(v -> {
            int position = holder.getAdapterPosition();
            if (position != RecyclerView.NO_POSITION) {
                listener.onDottoreClicked(dottoriList.get(position));
            }
        });

        return holder;
    }

    @Override
    public void onBindViewHolder(@NonNull DottoreViewHolder holder, int position) {
        Dottore dottore = dottoriList.get(position);

        holder.textNome.setText(dottore.getNomeCompleto());
        holder.textSpecializzazione.setText(dottore.getSpecializzazione());
        holder.textProvincia.setText(dottore.getProvincia());

        String photoBase64 = dottore.getPhotoData();

        if (photoBase64 != null && !photoBase64.isEmpty()) {
            try {
                byte[] photoData = Base64.decode(photoBase64, Base64.DEFAULT);
                Bitmap bitmap = BitmapFactory.decodeByteArray(photoData, 0, photoData.length);

                if (bitmap != null) {
                    holder.imageAvatar.setImageBitmap(bitmap);
                } else {
                    Log.w("DottoreAdapter", "Decodifica Bitmap fallita per: " + dottore.getNomeCompleto());
                }

            } catch (IllegalArgumentException e) {
                Log.e("DottoreAdapter", "Errore decodifica Base64 per: " + dottore.getNomeCompleto(), e);
            }
        }
    }

    @Override
    public int getItemCount() {
        return dottoriList.size();
    }

    static class DottoreViewHolder extends RecyclerView.ViewHolder {
        TextView textNome;
        TextView textSpecializzazione;
        TextView textProvincia;
        ImageView imageAvatar;

        DottoreViewHolder(View itemView) {
            super(itemView);
            textNome = itemView.findViewById(R.id.textDottoreNome);
            textSpecializzazione = itemView.findViewById(R.id.textDottoreSpecializzazione);
            textProvincia = itemView.findViewById(R.id.textDottoreProvincia);
            imageAvatar = itemView.findViewById(R.id.imageAvatar);
        }
    }
}