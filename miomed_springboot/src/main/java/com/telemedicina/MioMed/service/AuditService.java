package com.telemedicina.MioMed.service;

import com.telemedicina.MioMed.model.AuditLog;
import com.telemedicina.MioMed.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void logEvent(String userEmail,
                         AuditLog.ActionType actionType,
                         String tableName,
                         Long recordId,
                         String description,
                         String ipAddress) {
        AuditLog log = new AuditLog();
        log.setUserEmail(userEmail);
        log.setActionType(actionType);
        log.setTableName(tableName);
        log.setRecordId(recordId);
        log.setDescription(description);
        log.setIpAddress(ipAddress);
        auditLogRepository.save(log);
    }
}