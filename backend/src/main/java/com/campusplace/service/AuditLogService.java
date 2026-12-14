package com.campusplace.service;

import com.campusplace.domain.entity.AuditLog;
import com.campusplace.domain.entity.User;
import com.campusplace.repository.AuditLogRepository;
import com.campusplace.repository.UserRepository;
import com.campusplace.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    @Transactional
    public void log(String action, String entityType, String entityId, String beforeSummary, String afterSummary) {
        User actor = null;
        String actorEmail = "SYSTEM";
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) {
            actor = userRepository.findById(principal.getId()).orElse(null);
            actorEmail = principal.getEmail();
        }

        String ip = null;
        String uri = null;
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest req = attrs.getRequest();
            ip = req.getRemoteAddr();
            uri = req.getRequestURI();
        }

        auditLogRepository.save(AuditLog.builder()
                .actor(actor)
                .actorEmail(actorEmail)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .beforeSummary(beforeSummary)
                .afterSummary(afterSummary)
                .ipAddress(ip)
                .requestUri(uri)
                .build());
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> findAll(Pageable pageable) {
        return auditLogRepository.findAllByOrderByCreatedAtDesc(pageable);
    }
}
