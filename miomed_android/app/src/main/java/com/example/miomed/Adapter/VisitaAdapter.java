package com.example.miomed.Adapter;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.miomed.Model.Visita;
import com.example.miomed.R;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class VisitaAdapter extends RecyclerView.Adapter<VisitaAdapter.VisitaViewHolder> {

    private List<Visita> visiteList;
    private final Context context;

    public VisitaAdapter(Context context, List<Visita> visiteList) {
        this.context = context;
        this.visiteList = visiteList;
    }

    public void setVisite(List<Visita> newVisiteList) {
        this.visiteList = newVisiteList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VisitaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_visita, parent, false);
        return new VisitaViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VisitaViewHolder holder, int position) {
        Visita visita = visiteList.get(position);

        String nomeCompleto = "Dott. " + visita.getNome() + " " + visita.getCognome();
        holder.textDoctorName.setText(nomeCompleto);

        try {

            DateTimeFormatter inputFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
            LocalDateTime dateTime = LocalDateTime.parse(visita.getData(), inputFormatter);
            DateTimeFormatter outputFormatter = DateTimeFormatter.ofPattern("dd MMMM yyyy 'alle' HH:mm", Locale.ITALIAN);
            holder.textAppointmentDate.setText(dateTime.format(outputFormatter));
        } catch (Exception e) {
            holder.textAppointmentDate.setText(visita.getData());
            e.printStackTrace();
        }

        String stato = visita.getStatoApprovazione().toUpperCase();
        holder.textApprovalStatus.setText(stato);
        updateStatusStyle(holder.textApprovalStatus, stato);
    }

    @Override
    public int getItemCount() {
        return visiteList.size();
    }

    private void updateStatusStyle(TextView textView, String status) {
        int colorResId;

        switch (status) {
            case "ACCETTATA":
                colorResId = R.color.status_accepted;
                break;
            case "RIFIUTATA":
                colorResId = R.color.status_rejected;
                break;
            case "PENDING":
            default:
                colorResId = R.color.status_pending;
                break;
        }

        int color = ContextCompat.getColor(context, colorResId);

        if (textView.getBackground() instanceof GradientDrawable) {
            ((GradientDrawable) textView.getBackground().mutate()).setColor(color);
        }
    }

    static class VisitaViewHolder extends RecyclerView.ViewHolder {
        final TextView textDoctorName;
        final TextView textAppointmentDate;
        final TextView textApprovalStatus;

        public VisitaViewHolder(View itemView) {
            super(itemView);
            textDoctorName = itemView.findViewById(R.id.textDoctorName);
            textAppointmentDate = itemView.findViewById(R.id.textAppointmentDate);
            textApprovalStatus = itemView.findViewById(R.id.textApprovalStatus);
        }
    }
}