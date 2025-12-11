package com.telemedicina.MioMed.dto;

public class UploadedFile {
    public final String id;
    public final String fileName;
    public final String uploadDate;

    public UploadedFile(String id, String fileName, String uploadDate) {
        this.id = id;
        this.fileName = fileName;
        this.uploadDate = uploadDate;
    }

    public String getId() {
        return id;
    }

    public String getFileName() {
        return fileName;
    }

    public String getUploadDate() {
        return uploadDate;
    }
}