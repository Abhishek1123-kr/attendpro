package com.attendpro.service;

import com.attendpro.entity.AuditLog;
import com.attendpro.entity.Institution;
import com.attendpro.entity.User;
import com.attendpro.repository.AttendanceRepositories.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void record(
        Institution institution,
        User actor,
        String actorRole,
        String actionType,
        String entityType,
        Long entityId,
        String reason,
        String previousState,
        String newState,
        String ipAddress
    ) {
        AuditLog log = new AuditLog();
        log.setInstitution(institution);
        log.setActorUser(actor);
        log.setActorRole(actorRole);
        log.setActionType(actionType);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setReason(reason);
        log.setPreviousState(previousState);
        log.setNewState(newState);
        log.setIpAddress(ipAddress);
        auditLogRepository.save(log);
    }
}
