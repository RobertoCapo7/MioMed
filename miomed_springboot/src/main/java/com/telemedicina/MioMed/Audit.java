package com.telemedicina.MioMed;

import com.telemedicina.MioMed.dto.RegisterRequest;
import com.telemedicina.MioMed.model.*;
import com.telemedicina.MioMed.service.AuditService;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;

@Aspect
@Component
public class Audit {

    private final AuditService auditService;

    private Audit(AuditService auditService) {
        this.auditService = auditService;
    }

    @EventListener
    private void onAuthenticationSuccess(AuthenticationSuccessEvent event) {
        Authentication authentication = event.getAuthentication();
        String ip = "unknown";
        if (authentication.getDetails() instanceof WebAuthenticationDetails) {
            ip = ((WebAuthenticationDetails) authentication.getDetails()).getRemoteAddress();
        }
        String email = extractEmailFromAuth(authentication);
        auditService.logEvent(email, AuditLog.ActionType.LOGIN, "SECURITY", null, "Login effettuato con successo", ip);
    }


    @AfterReturning("execution(* com.telemedicina.MioMed.service.RegistrationService.registraPaziente(..)) && args(request)")
    private void afterRegistration(JoinPoint joinPoint, RegisterRequest request) {
        String email = request.getEmail();
        String descrizione = String.format("Nuova registrazione: %s %s (CF: %s)",
                request.getFirstName(), request.getLastName(), request.getFiscalCode());
        logSimple(email, AuditLog.ActionType.REGISTER, descrizione);
    }

    @AfterReturning("execution(* org.springframework.data.repository.CrudRepository.save(..))")
    private void afterSaveOrUpdate(JoinPoint joinPoint) {
        Object entity = joinPoint.getArgs()[0];
        if (entity instanceof AuditLog) return;

        AuditLog.ActionType actionType = isNewEntity(entity) ? AuditLog.ActionType.CREAZIONE_RECORD : AuditLog.ActionType.MODIFICA_RECORD;
        logAudit(entity, actionType);
    }

    @AfterReturning("execution(* org.springframework.data.repository.CrudRepository.delete(..))")
    private void afterDelete(JoinPoint joinPoint) {
        Object entity = joinPoint.getArgs()[0];
        if (entity instanceof AuditLog) return;

        logAudit(entity, AuditLog.ActionType.CANCELLAZIONE);
    }

    @AfterReturning("execution(* com.telemedicina.MioMed..*Controller.logout(..))")
    private void afterLogout(JoinPoint joinPoint) {
        String email = getCurrentUserEmail(null);
        logSimple(email, AuditLog.ActionType.LOGOUT, "Utente disconnesso via Endpoint");
    }

    @AfterThrowing(pointcut = "execution(* com.telemedicina.MioMed..*(..))", throwing = "ex")
    private void logRateLimitException(JoinPoint joinPoint, Exception ex) {
        if (ex.getClass().getSimpleName().equals("RateLimitExceededException")
                || ex.getMessage().contains("Too many requests")) {

            try {
                String userEmail = getCurrentUserEmail(null);
                String method = joinPoint.getSignature().toShortString();
                String ip = getIpAddress();

                String description = String.format("Rate Limit superato sul metodo: %s. IP: %s", method, ip);

                auditService.logEvent(
                        userEmail,
                        AuditLog.ActionType.RATE_LIMIT_EXCEEDED,
                        "SECURITY",
                        null,
                        safeSubstring(description, 5000),
                        ip
                );

            } catch (Exception e) {
                System.err.println("Errore durante il log del rate limit: " + e.getMessage());
            }
        }
    }

    @AfterThrowing(pointcut = "execution(* com.telemedicina.MioMed.service..*(..))", throwing = "ex")
    private void logServiceException(JoinPoint joinPoint, Throwable ex) {
        if (joinPoint.getTarget() instanceof AuditService) return;

        try {
            String userEmail = getCurrentUserEmail(null);
            String method = joinPoint.getSignature().toShortString();
            String fullDescription = "Errore in " + method + ": " + ex.getMessage();

            auditService.logEvent(
                    userEmail,
                    AuditLog.ActionType.ERROR,
                    "ERROR",
                    null,
                    safeSubstring(fullDescription, 5000),
                    getIpAddress()
            );
        } catch (Exception e) {
            System.err.println("Errore audit exception: " + e.getMessage());
        }
    }


    private String formatEntityDescription(Object entity) {
        if (entity == null) return "Oggetto nullo";

        try {
            if (entity instanceof Paziente) {
                Paziente p = (Paziente) entity;
                return String.format("Paziente: %s %s - CF: %s - Email: %s",
                        p.getNome(), p.getCognome(), p.getCodiceFiscale(), p.getEmail());
            }

            if (entity instanceof Dottore) {
                Dottore d = (Dottore) entity;
                return String.format("Dottore: %s %s - Spec: %s - Email: %s",
                        d.getNome(), d.getCognome(), d.getSpecializzazione(), d.getEmail());
            }

            if (entity instanceof RichiestaDottore) {
                RichiestaDottore r = (RichiestaDottore) entity;
                return String.format("Richiesta Dottore: %s %s - Status: %s - Email: %s",
                        r.getNome(), r.getCognome(), r.getStatus(), r.getEmail());
            }

            if (entity instanceof DatiClinici) {
                DatiClinici dc = (DatiClinici) entity;
                return String.format("Dati Clinici - CF Paziente: %s - Gruppo: %s",
                        dc.getCodiceFiscale(), dc.getGruppoSanguigno());
            }

            if (entity instanceof Referto) {
                Referto f = (Referto) entity;
                return String.format("Referto: %s (Tipo: %s) - CF Paziente: %s",
                        f.getFileName(), f.getContentType(), f.getCodiceFiscale());
            }

            if (entity instanceof Visita) {
                Visita v = (Visita) entity;
                return String.format("Visita richiesta il %s - Dottore: %s - CF: %s - Stato: %s",
                        v.getDataRichiesta(), v.getDottoreEmail(), v.getCodiceFiscale(), v.getStato());
            }

            Long id = getEntityId(entity);
            return "Entità: " + entity.getClass().getSimpleName() + " (ID: " + (id != null ? id : "Nuovo") + ")";

        } catch (Exception e) {
            return "Errore formattazione entità: " + entity.getClass().getSimpleName();
        }
    }

    private void logAudit(Object entity, AuditLog.ActionType actionType) {
        try {
            String userEmail = getCurrentUserEmail(entity);
            String ip = getIpAddress();

            String cleanDescription = formatEntityDescription(entity);

            auditService.logEvent(
                    userEmail,
                    actionType,
                    entity.getClass().getSimpleName(),
                    getEntityId(entity),
                    safeSubstring(cleanDescription, 5000),
                    ip
            );
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void logSimple(String userEmail, AuditLog.ActionType actionType, String description) {
        try {
            auditService.logEvent(userEmail, actionType, "SYSTEM", null, safeSubstring(description, 5000), getIpAddress());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String getIpAddress() {
        try {
            ServletRequestAttributes attr = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attr != null && attr.getRequest() != null) return attr.getRequest().getRemoteAddr();
        } catch (Exception e) { /* ignore */ }
        return "localhost";
    }

    private String getCurrentUserEmail(Object entity) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String username = "SYSTEM";
            if (auth != null && auth.isAuthenticated()) {
                username = extractEmailFromAuth(auth);
            }
            if (("anonymousUser".equals(username) || "SYSTEM".equals(username)) && entity != null) {
                String entityEmail = extractEmailFromEntity(entity);
                if (entityEmail != null && !entityEmail.isEmpty()) return entityEmail;
            }
            return username;
        } catch (Exception e) {
            return "unknown";
        }
    }

    private String extractEmailFromEntity(Object entity) {
        try {
            Method method = entity.getClass().getMethod("getEmail");
            Object result = method.invoke(entity);
            return result != null ? result.toString() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private String extractEmailFromAuth(Authentication auth) {
        if (auth.getPrincipal() instanceof OidcUser) {
            OidcUser user = (OidcUser) auth.getPrincipal();
            return user.getEmail() != null ? user.getEmail() : user.getPreferredUsername();
        } else if (auth.getPrincipal() instanceof Jwt) {
            Jwt jwt = (Jwt) auth.getPrincipal();
            String email = jwt.getClaimAsString("email");
            return email != null ? email : jwt.getClaimAsString("preferred_username");
        }
        return auth.getName();
    }

    private Long getEntityId(Object entity) {
        try {
            return (Long) entity.getClass().getMethod("getId").invoke(entity);
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isNewEntity(Object entity) {
        Long id = getEntityId(entity);
        return id == null || id == 0;
    }

    private String safeSubstring(String text, int maxLength) {
        if (text == null) return null;
        if (text.length() <= maxLength) return text;
        return text.substring(0, maxLength) + "...";
    }
}