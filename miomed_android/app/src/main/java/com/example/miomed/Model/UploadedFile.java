package com.example.miomed.Model;

public class UploadedFile {
    private String id;
    private String fileName;
    private String uploadDate;

    public UploadedFile(String id, String filename, String uploadDate) {
        this.id = id;
        this.fileName = filename;
        this.uploadDate = uploadDate;
    }

    public String getId() {
        return id;
    }

    public String getFilename() {
        return fileName;
    }

    public String getUploadDate() {
        return uploadDate;
    }
}