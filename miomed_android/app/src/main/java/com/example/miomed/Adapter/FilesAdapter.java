package com.example.miomed.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.miomed.R;
import com.example.miomed.Model.UploadedFile;
import java.util.List;

public class FilesAdapter extends RecyclerView.Adapter<FilesAdapter.FileViewHolder> {

    private final List<UploadedFile> filesList;
    private final OnFileActionListener listener;

    public interface OnFileActionListener {
        void onDownloadClick(UploadedFile file);
        void onDeleteClick(UploadedFile file);
    }

    public FilesAdapter(List<UploadedFile> filesList, OnFileActionListener listener) {
        this.filesList = filesList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public FileViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_file_paziente, parent, false);
        return new FileViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FileViewHolder holder, int position) {
        UploadedFile file = filesList.get(position);
        holder.fileNameText.setText(file.getFilename());

        holder.btnDownloadFile.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDownloadClick(file);
            }
        });

        holder.btnDeleteFile.setOnClickListener(v -> {
            int currentPosition = holder.getAdapterPosition();
            if (currentPosition != RecyclerView.NO_POSITION) {
                listener.onDeleteClick(file);
            }
        });
    }

    @Override
    public int getItemCount() {
        return filesList.size();
    }

    public static class FileViewHolder extends RecyclerView.ViewHolder {
        TextView fileNameText;
        ImageButton btnDownloadFile;
        ImageButton btnDeleteFile;

        public FileViewHolder(@NonNull View itemView) {
            super(itemView);
            fileNameText = itemView.findViewById(R.id.fileNameText);
            btnDownloadFile = itemView.findViewById(R.id.btnDownloadFile);
            btnDeleteFile = itemView.findViewById(R.id.btnDeleteFile);
        }
    }
}