package com.telemedicina.MioMed.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_log")
@Getter
@Setter
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String userEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ActionType actionType;

    private String tableName;

    private Long recordId;

    @Column(columnDefinition = "LONGTEXT")
    private String description;

    private String ipAddress;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public enum ActionType {
        LOGIN,
        LOGOUT,
        UPLOAD,
        DOWNLOAD,
        CREAZIONE_RECORD,
        MODIFICA_RECORD,
        RICHIESTA,
        CANCELLAZIONE,
        ERROR,
        REGISTER,
        RATE_LIMIT_EXCEEDED
    }
}