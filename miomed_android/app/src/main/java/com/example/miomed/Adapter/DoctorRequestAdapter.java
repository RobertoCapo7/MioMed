package com.example.miomed.Adapter;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.miomed.RequestResponse.DoctorRequest;
import com.example.miomed.R;
import com.google.android.material.button.MaterialButton;
import java.util.List;

public class DoctorRequestAdapter extends RecyclerView.Adapter<DoctorRequestAdapter.ViewHolder> {

    private List<DoctorRequest> requests;
    private final OnRequestActionListener listener;

    public interface OnRequestActionListener {
        void onApprove(Long id);
        void onReject(Long id);
        void onViewDocument(String email);
        void onViewCurriculum(String email);
        void onViewPhoto(String photoData);
    }

    public DoctorRequestAdapter(List<DoctorRequest> requests, OnRequestActionListener listener) {
        this.requests = requests;
        this.listener = listener;
    }

    public void updateList(List<DoctorRequest> newRequests) {
        this.requests = newRequests;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_doctor_request, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DoctorRequest req = requests.get(position);

        holder.textEmail.setText(req.getEmail());
        holder.textOrderId.setText("#" + req.getNumeroOrdine());
        String fullname = req.getNome() + " " + req.getCognome();
        holder.textFullName.setText(fullname);
        holder.textSpecialization.setText(req.getSpecializzazione());
        holder.textAddress.setText(req.getIndirizzo());

        String base64Photo = req.getPhotoData();

        if (base64Photo != null && !base64Photo.isEmpty()) {
            try {
                String cleanBase64 = base64Photo;
                if (cleanBase64.contains(",")) {
                    cleanBase64 = cleanBase64.split(",")[1];
                }

                byte[] decodedString = Base64.decode(cleanBase64, Base64.DEFAULT);
                Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);

                holder.imgDoctorPhoto.setImageBitmap(decodedByte);
            } catch (Exception e) {
                e.printStackTrace();

            }
        }

        holder.imgDoctorPhoto.setOnClickListener(v -> {
            if (listener != null) {
                listener.onViewPhoto(req.getPhotoData());
            }
        });

        holder.btnApprove.setOnClickListener(v -> listener.onApprove(req.getId()));
        holder.btnReject.setOnClickListener(v -> listener.onReject(req.getId()));

        holder.btnViewDoc.setOnClickListener(v -> {
            if (listener != null) listener.onViewDocument(req.getEmail());
        });

        holder.btnViewCv.setOnClickListener(v -> {
            if (listener != null) listener.onViewCurriculum(req.getEmail());
        });
    }

    @Override
    public int getItemCount() {
        return requests != null ? requests.size() : 0;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        TextView textEmail, textOrderId, textFullName, textSpecialization, textAddress;
        MaterialButton btnApprove, btnReject, btnViewDoc, btnViewCv;
        ImageView imgDoctorPhoto;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            textEmail = itemView.findViewById(R.id.textEmail);
            textOrderId = itemView.findViewById(R.id.textOrderId);
            textFullName = itemView.findViewById(R.id.textFullName);
            textSpecialization = itemView.findViewById(R.id.textSpecialization);
            textAddress = itemView.findViewById(R.id.textAddress);

            imgDoctorPhoto = itemView.findViewById(R.id.imgDoctorPhoto);

            btnApprove = itemView.findViewById(R.id.btnApprove);
            btnReject = itemView.findViewById(R.id.btnReject);
            btnViewDoc = itemView.findViewById(R.id.btnViewDoc);
            btnViewCv = itemView.findViewById(R.id.btnViewCv);
        }
    }
}