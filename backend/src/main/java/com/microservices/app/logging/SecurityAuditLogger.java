package com.microservices.app.logging;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class SecurityAuditLogger {

    private static final Logger auditLog = LoggerFactory.getLogger("SECURITY_AUDIT");

    public void logLoginSuccess(String username, String ip) {
        auditLog.info("LOGIN_SUCCESS username={} ip={}", username, ip);
    }

    public void logLoginFailure(String username, String ip, String reason) {
        auditLog.warn("LOGIN_FAILURE username={} ip={} reason={}", username, ip, reason);
    }

    public void logLogout(String username, String ip) {
        auditLog.info("LOGOUT username={} ip={}", username, ip);
    }

    public void logAccessDenied(String username, String path, String ip) {
        auditLog.warn("ACCESS_DENIED username={} path={} ip={}", username, path, ip);
    }

    public void logOAuth2Login(String username, String provider, String ip) {
        auditLog.info("OAUTH2_LOGIN username={} provider={} ip={}", username, provider, ip);
    }

    public void logPasswordResetRequest(String email, String ip) {
        auditLog.info("PASSWORD_RESET_REQUEST email={} ip={}", email, ip);
    }

    public void logSuspiciousActivity(String detail, String ip) {
        auditLog.warn("SUSPICIOUS_ACTIVITY detail={} ip={}", detail, ip);
    }

    /**
     * Log rate limit exceeded event
     */
    public void logRateLimitExceeded(String identifier, String endpoint, String ip) {
        auditLog.warn("RATE_LIMIT_EXCEEDED identifier={} endpoint={} ip={}", 
                     identifier, endpoint, ip);
    }

    /**
     * Log rate limit threshold warning
     */
    public void logRateLimitThreshold(String identifier, long remainingTokens, String endpoint) {
        auditLog.info("RATE_LIMIT_THRESHOLD identifier={} remaining={} endpoint={}", 
                     identifier, remainingTokens, endpoint);
    }

    /**
     * Log distributed attack pattern
     */
    public void logDistributedAttack(String pattern, int ipCount, String endpoints) {
        auditLog.warn("DISTRIBUTED_ATTACK_DETECTED pattern={} ipCount={} endpoints={}", 
                     pattern, ipCount, endpoints);
    }

    // Medical Record Audit Methods
    
    public void logMedicalRecordStatusChange(String mrn, String newStatus, String reason) {
        auditLog.info("MEDICAL_RECORD_STATUS_CHANGE mrn={} newStatus={} reason={}", mrn, newStatus, reason);
    }

    public void logMedicalRecordArchived(String mrn, String reason) {
        auditLog.info("MEDICAL_RECORD_ARCHIVED mrn={} reason={}", mrn, reason);
    }

    public void logEmergencyAccess(String mrn, String reason, String accessedBy) {
        auditLog.warn("EMERGENCY_ACCESS mrn={} reason={} accessedBy={}", mrn, reason, accessedBy);
    }

    // Patient Audit Methods
    
    public void logPatientRegistered(String mrn) {
        auditLog.info("PATIENT_REGISTERED mrn={}", mrn);
    }

    public void logPatientDemographicsUpdated(String mrn) {
        auditLog.info("PATIENT_DEMOGRAPHICS_UPDATED mrn={}", mrn);
    }

    public void logPatientProfileViewed(String mrn) {
        auditLog.info("PATIENT_PROFILE_VIEWED mrn={}", mrn);
    }

    public void logEmergencyContactsViewed(String mrn) {
        auditLog.info("EMERGENCY_CONTACTS_VIEWED mrn={}", mrn);
    }

    public void logEmergencyContactAdded(String mrn, Long contactId) {
        auditLog.info("EMERGENCY_CONTACT_ADDED mrn={} contactId={}", mrn, contactId);
    }

    public void logInsurancePoliciesViewed(String mrn) {
        auditLog.info("INSURANCE_POLICIES_VIEWED mrn={}", mrn);
    }

    public void logInsurancePolicyAdded(String mrn, Long policyId) {
        auditLog.info("INSURANCE_POLICY_ADDED mrn={} policyId={}", mrn, policyId);
    }

    public void logInsurancePolicyUpdated(String mrn, Long policyId) {
        auditLog.info("INSURANCE_POLICY_UPDATED mrn={} policyId={}", mrn, policyId);
    }

    // Clinician Audit Methods
    
    public void logClinicianRegistered(Long clinicianId, String licenseNumber) {
        auditLog.info("CLINICIAN_REGISTERED clinicianId={} licenseNumber={}", clinicianId, licenseNumber);
    }

    public void logClinicianUpdated(Long clinicianId, String licenseNumber) {
        auditLog.info("CLINICIAN_UPDATED clinicianId={} licenseNumber={}", clinicianId, licenseNumber);
    }

    // Consent Audit Methods
    
    public void logConsentRecorded(String mrn, String consentType, boolean granted) {
        auditLog.info("CONSENT_RECORDED mrn={} type={} granted={}", mrn, consentType, granted);
    }

    public void logConsentRevoked(String mrn, String consentType, String reason) {
        auditLog.info("CONSENT_REVOKED mrn={} type={} reason={}", mrn, consentType, reason);
    }

    // Care Team Audit Methods
    
    public void logCareTeamAssignment(String mrn, Long clinicianId, String role) {
        auditLog.info("CARE_TEAM_ASSIGNMENT mrn={} clinicianId={} role={}", mrn, clinicianId, role);
    }

    public void logCareTeamDeactivation(String mrn, Long clinicianId, String reason) {
        auditLog.info("CARE_TEAM_DEACTIVATION mrn={} clinicianId={} reason={}", mrn, clinicianId, reason);
    }

    // Diagnosis Audit Methods
    
    public void logDiagnosisAdded(String mrn, Long diagnosisId, Long clinicianId) {
        auditLog.info("DIAGNOSIS_ADDED mrn={} diagnosisId={} clinicianId={}", mrn, diagnosisId, clinicianId);
    }

    public void logDiagnosisUpdated(String mrn, Long diagnosisId) {
        auditLog.info("DIAGNOSIS_UPDATED mrn={} diagnosisId={}", mrn, diagnosisId);
    }

    public void logDiagnosisInactivated(String mrn, Long diagnosisId, String reason) {
        auditLog.info("DIAGNOSIS_INACTIVATED mrn={} diagnosisId={} reason={}", mrn, diagnosisId, reason);
    }

    // Clinical Note Audit Methods
    
    public void logNoteCreated(String mrn, Long noteId, Long clinicianId) {
        auditLog.info("NOTE_CREATED mrn={} noteId={} clinicianId={}", mrn, noteId, clinicianId);
    }

    public void logNoteUpdated(String mrn, Long noteId) {
        auditLog.info("NOTE_UPDATED mrn={} noteId={}", mrn, noteId);
    }

    public void logNoteSigned(String mrn, Long noteId, Long clinicianId) {
        auditLog.info("NOTE_SIGNED mrn={} noteId={} clinicianId={}", mrn, noteId, clinicianId);
    }

    public void logNoteAmended(String mrn, Long originalNoteId, Long amendmentNoteId, Long clinicianId) {
        auditLog.info("NOTE_AMENDED mrn={} originalNoteId={} amendmentNoteId={} clinicianId={}", 
                     mrn, originalNoteId, amendmentNoteId, clinicianId);
    }

    public void logNoteDeleted(String mrn, Long noteId) {
        auditLog.info("NOTE_DELETED mrn={} noteId={}", mrn, noteId);
    }

    // Prescription Audit Methods
    
    public void logPrescriptionIssued(String mrn, Long prescriptionId, Long clinicianId, String medicationName) {
        auditLog.info("PRESCRIPTION_ISSUED mrn={} prescriptionId={} clinicianId={} medication={}", 
                     mrn, prescriptionId, clinicianId, medicationName);
    }

    public void logPrescriptionStatusUpdated(String mrn, Long prescriptionId, String newStatus, String reason) {
        auditLog.info("PRESCRIPTION_STATUS_UPDATED mrn={} prescriptionId={} newStatus={} reason={}", 
                     mrn, prescriptionId, newStatus, reason);
    }

    public void logPrescriptionRenewed(String mrn, Long originalPrescriptionId, Long newPrescriptionId, Long clinicianId) {
        auditLog.info("PRESCRIPTION_RENEWED mrn={} originalId={} newId={} clinicianId={}", 
                     mrn, originalPrescriptionId, newPrescriptionId, clinicianId);
    }

    // Lab Order Audit Methods
    
    public void logLabOrderPlaced(String mrn, Long labOrderId, Long clinicianId, String testName) {
        auditLog.info("LAB_ORDER_PLACED mrn={} labOrderId={} clinicianId={} testName={}", 
                     mrn, labOrderId, clinicianId, testName);
    }

    public void logLabResultRecorded(String mrn, Long labOrderId, Long labResultId) {
        auditLog.info("LAB_RESULT_RECORDED mrn={} labOrderId={} labResultId={}", mrn, labOrderId, labResultId);
    }

    public void logLabResultCorrected(String mrn, Long labOrderId, Long labResultId, String reason) {
        auditLog.info("LAB_RESULT_CORRECTED mrn={} labOrderId={} labResultId={} reason={}", 
                     mrn, labOrderId, labResultId, reason);
    }

    // Appointment Audit Methods
    
    public void logAppointmentScheduled(String mrn, Long appointmentId, Long clinicianId, java.time.Instant scheduledAt) {
        auditLog.info("APPOINTMENT_SCHEDULED mrn={} appointmentId={} clinicianId={} scheduledAt={}", 
                     mrn, appointmentId, clinicianId, scheduledAt);
    }

    public void logAppointmentUpdated(String mrn, Long appointmentId) {
        auditLog.info("APPOINTMENT_UPDATED mrn={} appointmentId={}", mrn, appointmentId);
    }

    public void logAppointmentCancelled(String mrn, Long appointmentId, String reason) {
        auditLog.info("APPOINTMENT_CANCELLED mrn={} appointmentId={} reason={}", mrn, appointmentId, reason);
    }

    public void logAppointmentCompleted(String mrn, Long appointmentId) {
        auditLog.info("APPOINTMENT_COMPLETED mrn={} appointmentId={}", mrn, appointmentId);
    }
}
