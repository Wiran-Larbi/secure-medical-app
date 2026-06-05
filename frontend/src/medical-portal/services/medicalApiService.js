import api from '../../services/api';

const PATIENTS_URL = '/patients';
const CLINICIANS_URL = '/clinicians';

// Get the authenticated user's full details (includes userId)
export const getCurrentUser = async () => {
    const response = await api.get('/auth/user');
    return response.data;
};

// Derive MRN from userId using the same formula as the backend
export const deriveMrn = (userId) => {
    const year = new Date().getFullYear();
    return `MRN-${year}-${String(userId).padStart(8, '0')}`;
};

export const medicalApiService = {
    // Patient Registration & Demographics
    registerPatient: async (patientData) => {
        const response = await api.post(PATIENTS_URL, patientData);
        return response.data;
    },
    getPatientProfile: async (mrn) => {
        const response = await api.get(`${PATIENTS_URL}/${mrn}`);
        return response.data;
    },
    updatePatientProfile: async (mrn, data) => {
        const response = await api.put(`${PATIENTS_URL}/${mrn}`, data);
        return response.data;
    },
    
    // Emergency Contacts
    getEmergencyContacts: async (mrn) => {
        const response = await api.get(`${PATIENTS_URL}/${mrn}/emergency-contacts`);
        return response.data;
    },
    addEmergencyContact: async (mrn, contactData) => {
        const response = await api.post(`${PATIENTS_URL}/${mrn}/emergency-contacts`, contactData);
        return response.data;
    },

    // Clinical Notes
    listNotes: async (mrn, type, status) => {
        const params = new URLSearchParams();
        if (type) params.append('type', type);
        if (status) params.append('status', status);
        const response = await api.get(`${PATIENTS_URL}/${mrn}/notes`, { params });
        return response.data;
    },
    getNote: async (mrn, id) => {
        const response = await api.get(`${PATIENTS_URL}/${mrn}/notes/${id}`);
        return response.data;
    },
    createDraftNote: async (mrn, noteData) => {
        const response = await api.post(`${PATIENTS_URL}/${mrn}/notes`, noteData);
        return response.data;
    },
    updateDraftNote: async (mrn, id, noteData) => {
        const response = await api.put(`${PATIENTS_URL}/${mrn}/notes/${id}`, noteData);
        return response.data;
    },
    signNote: async (mrn, id, clinicianData) => {
        const response = await api.post(`${PATIENTS_URL}/${mrn}/notes/${id}/sign`, clinicianData);
        return response.data;
    },
    amendNote: async (mrn, id, amendmentData) => {
        const response = await api.post(`${PATIENTS_URL}/${mrn}/notes/${id}/amend`, amendmentData);
        return response.data;
    },

    // Medical Record
    getMedicalRecord: async (mrn) => {
        const response = await api.get(`${PATIENTS_URL}/${mrn}/record`);
        return response.data;
    },
    updateRecordStatus: async (mrn, statusData) => {
        const response = await api.patch(`${PATIENTS_URL}/${mrn}/record/status`, statusData);
        return response.data;
    },
    archiveRecord: async (mrn, reasonData) => {
        const response = await api.patch(`${PATIENTS_URL}/${mrn}/record/archive`, reasonData);
        return response.data;
    },
    recordEmergencyAccess: async (mrn, reasonData) => {
        const response = await api.post(`${PATIENTS_URL}/${mrn}/record/emergency-access`, reasonData);
        return response.data;
    },

    // Prescriptions
    listPrescriptions: async (mrn, status) => {
        const params = status ? { status } : {};
        const response = await api.get(`${PATIENTS_URL}/${mrn}/prescriptions`, { params });
        return response.data;
    },

    // Diagnoses
    listDiagnoses: async (mrn, active) => {
        const params = active !== undefined ? { active } : {};
        const response = await api.get(`${PATIENTS_URL}/${mrn}/diagnoses`, { params });
        return response.data;
    },
    addDiagnosis: async (mrn, diagnosisData) => {
        const response = await api.post(`${PATIENTS_URL}/${mrn}/diagnoses`, diagnosisData);
        return response.data;
    },

    // Consents
    listConsents: async (mrn, active, type) => {
        const params = {};
        if (active !== undefined) params.active = active;
        if (type) params.type = type;
        const response = await api.get(`${PATIENTS_URL}/${mrn}/consents`, { params });
        return response.data;
    },
    recordConsent: async (mrn, consentData) => {
        const response = await api.post(`${PATIENTS_URL}/${mrn}/consents`, consentData);
        return response.data;
    },
    revokeConsent: async (mrn, id, reasonData) => {
        const response = await api.put(`${PATIENTS_URL}/${mrn}/consents/${id}/revoke`, reasonData);
        return response.data;
    },

    // Clinicians
    searchClinicians: async (specialty, department, type) => {
        const params = {};
        if (specialty) params.specialty = specialty;
        if (department) params.department = department;
        if (type) params.type = type;
        const response = await api.get(CLINICIANS_URL, { params });
        return response.data;
    },

    // Insurance
    getInsurancePolicies: async (mrn) => {
        const response = await api.get(`${PATIENTS_URL}/${mrn}/insurance`);
        return response.data;
    },
    addInsurancePolicy: async (mrn, data) => {
        const response = await api.post(`${PATIENTS_URL}/${mrn}/insurance`, data);
        return response.data;
    },
    updateInsurancePolicy: async (mrn, id, data) => {
        const response = await api.put(`${PATIENTS_URL}/${mrn}/insurance/${id}`, data);
        return response.data;
    },

    // Care Team
    assignCareTeamMember: async (mrn, data) => {
        const response = await api.post(`${PATIENTS_URL}/${mrn}/care-team`, data);
        return response.data;
    },
    listCareTeam: async (mrn) => {
        const response = await api.get(`${PATIENTS_URL}/${mrn}/care-team`);
        return response.data;
    },
    deactivateCareTeamMember: async (mrn, id, data) => {
        const response = await api.patch(`${PATIENTS_URL}/${mrn}/care-team/${id}/deactivate`, data);
        return response.data;
    },

    // Clinical Notes Amendments
    listNoteAmendments: async (mrn, id) => {
        const response = await api.get(`${PATIENTS_URL}/${mrn}/notes/${id}/amendments`);
        return response.data;
    },

    // Prescriptions Extended
    issuePrescription: async (mrn, data) => {
        const response = await api.post(`${PATIENTS_URL}/${mrn}/prescriptions`, data);
        return response.data;
    },
    getPrescription: async (mrn, id) => {
        const response = await api.get(`${PATIENTS_URL}/${mrn}/prescriptions/${id}`);
        return response.data;
    },
    updatePrescriptionStatus: async (mrn, id, data) => {
        const response = await api.put(`${PATIENTS_URL}/${mrn}/prescriptions/${id}/status`, data);
        return response.data;
    },
    renewPrescription: async (mrn, id, data) => {
        const response = await api.post(`${PATIENTS_URL}/${mrn}/prescriptions/${id}/renew`, data);
        return response.data;
    },

    // Lab Orders and Results
    placeLabOrder: async (mrn, data) => {
        const response = await api.post(`${PATIENTS_URL}/${mrn}/lab-orders`, data);
        return response.data;
    },
    listLabOrders: async (mrn, priority, status) => {
        const params = {};
        if (priority) params.priority = priority;
        if (status) params.status = status;
        const response = await api.get(`${PATIENTS_URL}/${mrn}/lab-orders`, { params });
        return response.data;
    },
    getLabOrder: async (mrn, id) => {
        const response = await api.get(`${PATIENTS_URL}/${mrn}/lab-orders/${id}`);
        return response.data;
    },
    recordLabResult: async (mrn, id, data) => {
        const response = await api.post(`${PATIENTS_URL}/${mrn}/lab-orders/${id}/result`, data);
        return response.data;
    },
    correctLabResult: async (mrn, id, data) => {
        const response = await api.post(`${PATIENTS_URL}/${mrn}/lab-orders/${id}/result/correct`, data);
        return response.data;
    },

    // Appointments
    scheduleAppointment: async (data) => {
        const response = await api.post(`/appointments`, data);
        return response.data;
    },
    searchAppointments: async (date, status, clinicianId, mrn) => {
        const params = {};
        if (date) params.date = date;
        if (status) params.status = status;
        if (clinicianId) params.clinicianId = clinicianId;
        if (mrn) params.mrn = mrn;
        const response = await api.get(`/appointments`, { params });
        return response.data;
    },
    getAppointment: async (id) => {
        const response = await api.get(`/appointments/${id}`);
        return response.data;
    },
    updateAppointment: async (id, data) => {
        const response = await api.put(`/appointments/${id}`, data);
        return response.data;
    },
    cancelAppointment: async (id, data) => {
        const response = await api.post(`/appointments/${id}/cancel`, data);
        return response.data;
    },
    completeAppointment: async (id, data) => {
        const response = await api.post(`/appointments/${id}/complete`, data);
        return response.data;
    },
    getPatientAppointments: async (mrn) => {
        const response = await api.get(`${PATIENTS_URL}/${mrn}/appointments`);
        return response.data;
    },
    getClinicianAppointments: async (id) => {
        const response = await api.get(`${CLINICIANS_URL}/${id}/appointments`);
        return response.data;
    }
};
