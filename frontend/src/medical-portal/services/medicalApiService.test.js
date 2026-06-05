import api from '../../services/api';
import { getCurrentUser, deriveMrn, medicalApiService } from './medicalApiService';

jest.mock('../../services/api', () => ({
    __esModule: true,
    default: {
        get: jest.fn(),
        post: jest.fn(),
        put: jest.fn(),
        patch: jest.fn(),
        delete: jest.fn(),
    }
}));

describe('medicalApiService', () => {
    beforeEach(() => {
        jest.clearAllMocks();
    });

    // ─── getCurrentUser ────────────────────────────────────────────────
    describe('getCurrentUser', () => {
        it('calls api.get with /auth/user and returns response.data', async () => {
            const userData = { id: 1, name: 'Dr. Smith', role: 'clinician' };
            api.get.mockResolvedValue({ data: userData });

            const result = await getCurrentUser();

            expect(api.get).toHaveBeenCalledTimes(1);
            expect(api.get).toHaveBeenCalledWith('/auth/user');
            expect(result).toEqual(userData);
        });

        it('propagates errors from api.get', async () => {
            const error = new Error('Unauthorized');
            api.get.mockRejectedValue(error);

            await expect(getCurrentUser()).rejects.toThrow('Unauthorized');
        });
    });

    // ─── deriveMrn ─────────────────────────────────────────────────────
    describe('deriveMrn', () => {
        it('produces correct MRN format for userId=42', () => {
            const year = new Date().getFullYear();
            const result = deriveMrn(42);
            expect(result).toBe(`MRN-${year}-00000042`);
        });

        it('produces correct MRN format for userId=1', () => {
            const year = new Date().getFullYear();
            expect(deriveMrn(1)).toBe(`MRN-${year}-00000001`);
        });

        it('pads userId to 8 digits', () => {
            const year = new Date().getFullYear();
            expect(deriveMrn(123)).toBe(`MRN-${year}-00000123`);
        });

        it('handles userId that is already 8 digits', () => {
            const year = new Date().getFullYear();
            expect(deriveMrn(12345678)).toBe(`MRN-${year}-12345678`);
        });

        it('handles userId longer than 8 digits without truncation', () => {
            const year = new Date().getFullYear();
            expect(deriveMrn(123456789)).toBe(`MRN-${year}-123456789`);
        });

        it('handles string userId', () => {
            const year = new Date().getFullYear();
            expect(deriveMrn('42')).toBe(`MRN-${year}-00000042`);
        });
    });

    // ─── Patient Registration & Demographics ───────────────────────────
    describe('Patient Registration & Demographics', () => {
        describe('registerPatient', () => {
            it('calls api.post with /patients and patient data, returns response.data', async () => {
                const patientData = { firstName: 'John', lastName: 'Doe', dob: '1990-01-01' };
                const responseData = { mrn: 'MRN-2026-00000001', ...patientData };
                api.post.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.registerPatient(patientData);

                expect(api.post).toHaveBeenCalledTimes(1);
                expect(api.post).toHaveBeenCalledWith('/patients', patientData);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.post.mockRejectedValue(new Error('Validation error'));
                await expect(medicalApiService.registerPatient({})).rejects.toThrow('Validation error');
            });
        });

        describe('getPatientProfile', () => {
            it('calls api.get with /patients/:mrn and returns response.data', async () => {
                const mrn = 'MRN-2026-00000001';
                const profileData = { mrn, firstName: 'John', lastName: 'Doe' };
                api.get.mockResolvedValue({ data: profileData });

                const result = await medicalApiService.getPatientProfile(mrn);

                expect(api.get).toHaveBeenCalledTimes(1);
                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}`);
                expect(result).toEqual(profileData);
            });

            it('propagates errors', async () => {
                api.get.mockRejectedValue(new Error('Not found'));
                await expect(medicalApiService.getPatientProfile('MRN-INVALID')).rejects.toThrow('Not found');
            });
        });

        describe('updatePatientProfile', () => {
            it('calls api.put with /patients/:mrn and update data, returns response.data', async () => {
                const mrn = 'MRN-2026-00000001';
                const updateData = { phone: '555-1234' };
                const responseData = { mrn, phone: '555-1234' };
                api.put.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.updatePatientProfile(mrn, updateData);

                expect(api.put).toHaveBeenCalledTimes(1);
                expect(api.put).toHaveBeenCalledWith(`/patients/${mrn}`, updateData);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.put.mockRejectedValue(new Error('Update failed'));
                await expect(medicalApiService.updatePatientProfile('MRN-1', {})).rejects.toThrow('Update failed');
            });
        });
    });

    // ─── Emergency Contacts ────────────────────────────────────────────
    describe('Emergency Contacts', () => {
        const mrn = 'MRN-2026-00000010';

        describe('getEmergencyContacts', () => {
            it('calls api.get with /patients/:mrn/emergency-contacts and returns response.data', async () => {
                const contacts = [{ name: 'Jane Doe', phone: '555-0000' }];
                api.get.mockResolvedValue({ data: contacts });

                const result = await medicalApiService.getEmergencyContacts(mrn);

                expect(api.get).toHaveBeenCalledTimes(1);
                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/emergency-contacts`);
                expect(result).toEqual(contacts);
            });

            it('propagates errors', async () => {
                api.get.mockRejectedValue(new Error('Server error'));
                await expect(medicalApiService.getEmergencyContacts(mrn)).rejects.toThrow('Server error');
            });
        });

        describe('addEmergencyContact', () => {
            it('calls api.post with /patients/:mrn/emergency-contacts and contact data, returns response.data', async () => {
                const contactData = { name: 'Jane Doe', phone: '555-0000', relationship: 'Spouse' };
                const responseData = { id: 1, ...contactData };
                api.post.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.addEmergencyContact(mrn, contactData);

                expect(api.post).toHaveBeenCalledTimes(1);
                expect(api.post).toHaveBeenCalledWith(`/patients/${mrn}/emergency-contacts`, contactData);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.post.mockRejectedValue(new Error('Bad request'));
                await expect(medicalApiService.addEmergencyContact(mrn, {})).rejects.toThrow('Bad request');
            });
        });
    });

    // ─── Clinical Notes ────────────────────────────────────────────────
    describe('Clinical Notes', () => {
        const mrn = 'MRN-2026-00000020';

        describe('listNotes', () => {
            it('calls api.get with /patients/:mrn/notes and no params when type and status are falsy', async () => {
                const notes = [{ id: 1, content: 'Note 1' }];
                api.get.mockResolvedValue({ data: notes });

                const result = await medicalApiService.listNotes(mrn, null, null);

                expect(api.get).toHaveBeenCalledTimes(1);
                const [url, config] = api.get.mock.calls[0];
                expect(url).toBe(`/patients/${mrn}/notes`);
                expect(config.params).toBeInstanceOf(URLSearchParams);
                expect(config.params.toString()).toBe('');
                expect(result).toEqual(notes);
            });

            it('appends type param when type is provided', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.listNotes(mrn, 'progress', null);

                const [url, config] = api.get.mock.calls[0];
                expect(url).toBe(`/patients/${mrn}/notes`);
                expect(config.params.get('type')).toBe('progress');
                expect(config.params.has('status')).toBe(false);
            });

            it('appends status param when status is provided', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.listNotes(mrn, null, 'signed');

                const [, config] = api.get.mock.calls[0];
                expect(config.params.get('status')).toBe('signed');
                expect(config.params.has('type')).toBe(false);
            });

            it('appends both type and status params when both provided', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.listNotes(mrn, 'progress', 'draft');

                const [url, config] = api.get.mock.calls[0];
                expect(url).toBe(`/patients/${mrn}/notes`);
                expect(config.params.get('type')).toBe('progress');
                expect(config.params.get('status')).toBe('draft');
            });

            it('uses URLSearchParams for the params object', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.listNotes(mrn, 'discharge', 'final');

                const [, config] = api.get.mock.calls[0];
                expect(config.params).toBeInstanceOf(URLSearchParams);
            });

            it('propagates errors', async () => {
                api.get.mockRejectedValue(new Error('Fetch failed'));
                await expect(medicalApiService.listNotes(mrn)).rejects.toThrow('Fetch failed');
            });
        });

        describe('getNote', () => {
            it('calls api.get with /patients/:mrn/notes/:id and returns response.data', async () => {
                const noteData = { id: 5, content: 'Clinical note' };
                api.get.mockResolvedValue({ data: noteData });

                const result = await medicalApiService.getNote(mrn, 5);

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/notes/5`);
                expect(result).toEqual(noteData);
            });

            it('propagates errors', async () => {
                api.get.mockRejectedValue(new Error('Not found'));
                await expect(medicalApiService.getNote(mrn, 999)).rejects.toThrow('Not found');
            });
        });

        describe('createDraftNote', () => {
            it('calls api.post with /patients/:mrn/notes and note data, returns response.data', async () => {
                const noteData = { type: 'progress', content: 'Patient is improving' };
                const responseData = { id: 10, ...noteData, status: 'draft' };
                api.post.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.createDraftNote(mrn, noteData);

                expect(api.post).toHaveBeenCalledWith(`/patients/${mrn}/notes`, noteData);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.post.mockRejectedValue(new Error('Create failed'));
                await expect(medicalApiService.createDraftNote(mrn, {})).rejects.toThrow('Create failed');
            });
        });

        describe('updateDraftNote', () => {
            it('calls api.put with /patients/:mrn/notes/:id and note data, returns response.data', async () => {
                const noteData = { content: 'Updated content' };
                const responseData = { id: 10, ...noteData };
                api.put.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.updateDraftNote(mrn, 10, noteData);

                expect(api.put).toHaveBeenCalledWith(`/patients/${mrn}/notes/10`, noteData);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.put.mockRejectedValue(new Error('Update failed'));
                await expect(medicalApiService.updateDraftNote(mrn, 10, {})).rejects.toThrow('Update failed');
            });
        });

        describe('signNote', () => {
            it('calls api.post with /patients/:mrn/notes/:id/sign and clinician data, returns response.data', async () => {
                const clinicianData = { clinicianId: 'C-100', signature: 'Dr. Smith' };
                const responseData = { id: 10, status: 'signed' };
                api.post.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.signNote(mrn, 10, clinicianData);

                expect(api.post).toHaveBeenCalledWith(`/patients/${mrn}/notes/10/sign`, clinicianData);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.post.mockRejectedValue(new Error('Sign failed'));
                await expect(medicalApiService.signNote(mrn, 10, {})).rejects.toThrow('Sign failed');
            });
        });

        describe('amendNote', () => {
            it('calls api.post with /patients/:mrn/notes/:id/amend and amendment data, returns response.data', async () => {
                const amendmentData = { reason: 'Correction', content: 'Amended content' };
                const responseData = { id: 10, amended: true };
                api.post.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.amendNote(mrn, 10, amendmentData);

                expect(api.post).toHaveBeenCalledWith(`/patients/${mrn}/notes/10/amend`, amendmentData);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.post.mockRejectedValue(new Error('Amend failed'));
                await expect(medicalApiService.amendNote(mrn, 10, {})).rejects.toThrow('Amend failed');
            });
        });

        describe('listNoteAmendments', () => {
            it('calls api.get with /patients/:mrn/notes/:id/amendments and returns response.data', async () => {
                const amendments = [{ id: 1, content: 'Amendment 1' }];
                api.get.mockResolvedValue({ data: amendments });

                const result = await medicalApiService.listNoteAmendments(mrn, 10);

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/notes/10/amendments`);
                expect(result).toEqual(amendments);
            });

            it('propagates errors', async () => {
                api.get.mockRejectedValue(new Error('Fetch amendments failed'));
                await expect(medicalApiService.listNoteAmendments(mrn, 10)).rejects.toThrow('Fetch amendments failed');
            });
        });
    });

    // ─── Medical Record ────────────────────────────────────────────────
    describe('Medical Record', () => {
        const mrn = 'MRN-2026-00000030';

        describe('getMedicalRecord', () => {
            it('calls api.get with /patients/:mrn/record and returns response.data', async () => {
                const record = { mrn, diagnoses: [], prescriptions: [] };
                api.get.mockResolvedValue({ data: record });

                const result = await medicalApiService.getMedicalRecord(mrn);

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/record`);
                expect(result).toEqual(record);
            });

            it('propagates errors', async () => {
                api.get.mockRejectedValue(new Error('Record not found'));
                await expect(medicalApiService.getMedicalRecord(mrn)).rejects.toThrow('Record not found');
            });
        });

        describe('updateRecordStatus', () => {
            it('calls api.patch with /patients/:mrn/record/status and status data, returns response.data', async () => {
                const statusData = { status: 'active' };
                const responseData = { mrn, status: 'active' };
                api.patch.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.updateRecordStatus(mrn, statusData);

                expect(api.patch).toHaveBeenCalledWith(`/patients/${mrn}/record/status`, statusData);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.patch.mockRejectedValue(new Error('Status update failed'));
                await expect(medicalApiService.updateRecordStatus(mrn, {})).rejects.toThrow('Status update failed');
            });
        });

        describe('archiveRecord', () => {
            it('calls api.patch with /patients/:mrn/record/archive and reason data, returns response.data', async () => {
                const reasonData = { reason: 'Patient deceased' };
                const responseData = { mrn, archived: true };
                api.patch.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.archiveRecord(mrn, reasonData);

                expect(api.patch).toHaveBeenCalledWith(`/patients/${mrn}/record/archive`, reasonData);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.patch.mockRejectedValue(new Error('Archive failed'));
                await expect(medicalApiService.archiveRecord(mrn, {})).rejects.toThrow('Archive failed');
            });
        });

        describe('recordEmergencyAccess', () => {
            it('calls api.post with /patients/:mrn/record/emergency-access and reason data, returns response.data', async () => {
                const reasonData = { reason: 'Life-threatening situation', clinicianId: 'C-50' };
                const responseData = { id: 1, accessGranted: true };
                api.post.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.recordEmergencyAccess(mrn, reasonData);

                expect(api.post).toHaveBeenCalledWith(`/patients/${mrn}/record/emergency-access`, reasonData);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.post.mockRejectedValue(new Error('Access denied'));
                await expect(medicalApiService.recordEmergencyAccess(mrn, {})).rejects.toThrow('Access denied');
            });
        });
    });

    // ─── Prescriptions ─────────────────────────────────────────────────
    describe('Prescriptions', () => {
        const mrn = 'MRN-2026-00000040';

        describe('listPrescriptions', () => {
            it('calls api.get with /patients/:mrn/prescriptions and empty params when no status', async () => {
                const prescriptions = [{ id: 1, drug: 'Aspirin' }];
                api.get.mockResolvedValue({ data: prescriptions });

                const result = await medicalApiService.listPrescriptions(mrn);

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/prescriptions`, { params: {} });
                expect(result).toEqual(prescriptions);
            });

            it('passes status param when status is provided', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.listPrescriptions(mrn, 'active');

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/prescriptions`, { params: { status: 'active' } });
            });

            it('passes empty params when status is undefined', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.listPrescriptions(mrn, undefined);

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/prescriptions`, { params: {} });
            });

            it('passes empty params when status is null (falsy)', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.listPrescriptions(mrn, null);

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/prescriptions`, { params: {} });
            });

            it('propagates errors', async () => {
                api.get.mockRejectedValue(new Error('List failed'));
                await expect(medicalApiService.listPrescriptions(mrn)).rejects.toThrow('List failed');
            });
        });

        describe('issuePrescription', () => {
            it('calls api.post with /patients/:mrn/prescriptions and data, returns response.data', async () => {
                const data = { drug: 'Ibuprofen', dosage: '200mg' };
                const responseData = { id: 5, ...data };
                api.post.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.issuePrescription(mrn, data);

                expect(api.post).toHaveBeenCalledWith(`/patients/${mrn}/prescriptions`, data);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.post.mockRejectedValue(new Error('Issue failed'));
                await expect(medicalApiService.issuePrescription(mrn, {})).rejects.toThrow('Issue failed');
            });
        });

        describe('getPrescription', () => {
            it('calls api.get with /patients/:mrn/prescriptions/:id and returns response.data', async () => {
                const prescriptionData = { id: 5, drug: 'Aspirin' };
                api.get.mockResolvedValue({ data: prescriptionData });

                const result = await medicalApiService.getPrescription(mrn, 5);

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/prescriptions/5`);
                expect(result).toEqual(prescriptionData);
            });

            it('propagates errors', async () => {
                api.get.mockRejectedValue(new Error('Not found'));
                await expect(medicalApiService.getPrescription(mrn, 999)).rejects.toThrow('Not found');
            });
        });

        describe('updatePrescriptionStatus', () => {
            it('calls api.put with /patients/:mrn/prescriptions/:id/status and data, returns response.data', async () => {
                const data = { status: 'discontinued' };
                const responseData = { id: 5, status: 'discontinued' };
                api.put.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.updatePrescriptionStatus(mrn, 5, data);

                expect(api.put).toHaveBeenCalledWith(`/patients/${mrn}/prescriptions/5/status`, data);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.put.mockRejectedValue(new Error('Update status failed'));
                await expect(medicalApiService.updatePrescriptionStatus(mrn, 5, {})).rejects.toThrow('Update status failed');
            });
        });

        describe('renewPrescription', () => {
            it('calls api.post with /patients/:mrn/prescriptions/:id/renew and data, returns response.data', async () => {
                const data = { duration: '30 days' };
                const responseData = { id: 5, renewed: true };
                api.post.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.renewPrescription(mrn, 5, data);

                expect(api.post).toHaveBeenCalledWith(`/patients/${mrn}/prescriptions/5/renew`, data);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.post.mockRejectedValue(new Error('Renew failed'));
                await expect(medicalApiService.renewPrescription(mrn, 5, {})).rejects.toThrow('Renew failed');
            });
        });
    });

    // ─── Diagnoses ─────────────────────────────────────────────────────
    describe('Diagnoses', () => {
        const mrn = 'MRN-2026-00000050';

        describe('listDiagnoses', () => {
            it('calls api.get with empty params when active is undefined', async () => {
                const diagnoses = [{ id: 1, code: 'J06.9' }];
                api.get.mockResolvedValue({ data: diagnoses });

                const result = await medicalApiService.listDiagnoses(mrn, undefined);

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/diagnoses`, { params: {} });
                expect(result).toEqual(diagnoses);
            });

            it('passes active=true param when active is true', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.listDiagnoses(mrn, true);

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/diagnoses`, { params: { active: true } });
            });

            it('passes active=false param when active is false', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.listDiagnoses(mrn, false);

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/diagnoses`, { params: { active: false } });
            });

            it('passes empty params when active is not provided at all', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.listDiagnoses(mrn);

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/diagnoses`, { params: {} });
            });

            it('propagates errors', async () => {
                api.get.mockRejectedValue(new Error('Diagnoses error'));
                await expect(medicalApiService.listDiagnoses(mrn)).rejects.toThrow('Diagnoses error');
            });
        });

        describe('addDiagnosis', () => {
            it('calls api.post with /patients/:mrn/diagnoses and data, returns response.data', async () => {
                const data = { code: 'E11.9', description: 'Type 2 diabetes' };
                const responseData = { id: 3, ...data };
                api.post.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.addDiagnosis(mrn, data);

                expect(api.post).toHaveBeenCalledWith(`/patients/${mrn}/diagnoses`, data);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.post.mockRejectedValue(new Error('Add diagnosis failed'));
                await expect(medicalApiService.addDiagnosis(mrn, {})).rejects.toThrow('Add diagnosis failed');
            });
        });
    });

    // ─── Consents ──────────────────────────────────────────────────────
    describe('Consents', () => {
        const mrn = 'MRN-2026-00000060';

        describe('listConsents', () => {
            it('calls api.get with empty params when neither active nor type is provided', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.listConsents(mrn);

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/consents`, { params: {} });
            });

            it('passes active param when active is true', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.listConsents(mrn, true);

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/consents`, { params: { active: true } });
            });

            it('passes active param when active is false', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.listConsents(mrn, false);

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/consents`, { params: { active: false } });
            });

            it('passes type param when type is provided', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.listConsents(mrn, undefined, 'treatment');

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/consents`, { params: { type: 'treatment' } });
            });

            it('passes both active and type params when both are provided', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.listConsents(mrn, true, 'research');

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/consents`, { params: { active: true, type: 'research' } });
            });

            it('does not include active in params when active is undefined', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.listConsents(mrn, undefined, 'surgery');

                const [, config] = api.get.mock.calls[0];
                expect(config.params).not.toHaveProperty('active');
                expect(config.params.type).toBe('surgery');
            });

            it('propagates errors', async () => {
                api.get.mockRejectedValue(new Error('Consent error'));
                await expect(medicalApiService.listConsents(mrn)).rejects.toThrow('Consent error');
            });
        });

        describe('recordConsent', () => {
            it('calls api.post with /patients/:mrn/consents and consent data, returns response.data', async () => {
                const consentData = { type: 'treatment', granted: true };
                const responseData = { id: 1, ...consentData };
                api.post.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.recordConsent(mrn, consentData);

                expect(api.post).toHaveBeenCalledWith(`/patients/${mrn}/consents`, consentData);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.post.mockRejectedValue(new Error('Record consent failed'));
                await expect(medicalApiService.recordConsent(mrn, {})).rejects.toThrow('Record consent failed');
            });
        });

        describe('revokeConsent', () => {
            it('calls api.put with /patients/:mrn/consents/:id/revoke and reason data, returns response.data', async () => {
                const reasonData = { reason: 'Patient request' };
                const responseData = { id: 1, revoked: true };
                api.put.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.revokeConsent(mrn, 1, reasonData);

                expect(api.put).toHaveBeenCalledWith(`/patients/${mrn}/consents/1/revoke`, reasonData);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.put.mockRejectedValue(new Error('Revoke failed'));
                await expect(medicalApiService.revokeConsent(mrn, 1, {})).rejects.toThrow('Revoke failed');
            });
        });
    });

    // ─── Clinicians ────────────────────────────────────────────────────
    describe('Clinicians', () => {
        describe('searchClinicians', () => {
            it('calls api.get with /clinicians and empty params when no filters provided', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.searchClinicians();

                expect(api.get).toHaveBeenCalledWith('/clinicians', { params: {} });
            });

            it('passes specialty param only', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.searchClinicians('cardiology');

                expect(api.get).toHaveBeenCalledWith('/clinicians', { params: { specialty: 'cardiology' } });
            });

            it('passes department param only', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.searchClinicians(null, 'emergency');

                expect(api.get).toHaveBeenCalledWith('/clinicians', { params: { department: 'emergency' } });
            });

            it('passes type param only', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.searchClinicians(null, null, 'physician');

                expect(api.get).toHaveBeenCalledWith('/clinicians', { params: { type: 'physician' } });
            });

            it('passes all three params when all provided', async () => {
                const clinicians = [{ id: 'C-1', name: 'Dr. Adams' }];
                api.get.mockResolvedValue({ data: clinicians });

                const result = await medicalApiService.searchClinicians('neurology', 'inpatient', 'surgeon');

                expect(api.get).toHaveBeenCalledWith('/clinicians', {
                    params: { specialty: 'neurology', department: 'inpatient', type: 'surgeon' }
                });
                expect(result).toEqual(clinicians);
            });

            it('passes specialty and department but not type when type is falsy', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.searchClinicians('oncology', 'outpatient', '');

                expect(api.get).toHaveBeenCalledWith('/clinicians', {
                    params: { specialty: 'oncology', department: 'outpatient' }
                });
            });

            it('propagates errors', async () => {
                api.get.mockRejectedValue(new Error('Search failed'));
                await expect(medicalApiService.searchClinicians()).rejects.toThrow('Search failed');
            });
        });
    });

    // ─── Insurance ─────────────────────────────────────────────────────
    describe('Insurance', () => {
        const mrn = 'MRN-2026-00000070';

        describe('getInsurancePolicies', () => {
            it('calls api.get with /patients/:mrn/insurance and returns response.data', async () => {
                const policies = [{ id: 1, provider: 'BlueCross' }];
                api.get.mockResolvedValue({ data: policies });

                const result = await medicalApiService.getInsurancePolicies(mrn);

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/insurance`);
                expect(result).toEqual(policies);
            });

            it('propagates errors', async () => {
                api.get.mockRejectedValue(new Error('Insurance error'));
                await expect(medicalApiService.getInsurancePolicies(mrn)).rejects.toThrow('Insurance error');
            });
        });

        describe('addInsurancePolicy', () => {
            it('calls api.post with /patients/:mrn/insurance and data, returns response.data', async () => {
                const data = { provider: 'Aetna', policyNumber: 'P-123' };
                const responseData = { id: 2, ...data };
                api.post.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.addInsurancePolicy(mrn, data);

                expect(api.post).toHaveBeenCalledWith(`/patients/${mrn}/insurance`, data);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.post.mockRejectedValue(new Error('Add insurance failed'));
                await expect(medicalApiService.addInsurancePolicy(mrn, {})).rejects.toThrow('Add insurance failed');
            });
        });

        describe('updateInsurancePolicy', () => {
            it('calls api.put with /patients/:mrn/insurance/:id and data, returns response.data', async () => {
                const data = { policyNumber: 'P-456' };
                const responseData = { id: 2, policyNumber: 'P-456' };
                api.put.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.updateInsurancePolicy(mrn, 2, data);

                expect(api.put).toHaveBeenCalledWith(`/patients/${mrn}/insurance/2`, data);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.put.mockRejectedValue(new Error('Update insurance failed'));
                await expect(medicalApiService.updateInsurancePolicy(mrn, 2, {})).rejects.toThrow('Update insurance failed');
            });
        });
    });

    // ─── Care Team ─────────────────────────────────────────────────────
    describe('Care Team', () => {
        const mrn = 'MRN-2026-00000080';

        describe('assignCareTeamMember', () => {
            it('calls api.post with /patients/:mrn/care-team and data, returns response.data', async () => {
                const data = { clinicianId: 'C-10', role: 'primary' };
                const responseData = { id: 1, ...data };
                api.post.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.assignCareTeamMember(mrn, data);

                expect(api.post).toHaveBeenCalledWith(`/patients/${mrn}/care-team`, data);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.post.mockRejectedValue(new Error('Assign failed'));
                await expect(medicalApiService.assignCareTeamMember(mrn, {})).rejects.toThrow('Assign failed');
            });
        });

        describe('listCareTeam', () => {
            it('calls api.get with /patients/:mrn/care-team and returns response.data', async () => {
                const team = [{ id: 1, clinicianId: 'C-10', role: 'primary' }];
                api.get.mockResolvedValue({ data: team });

                const result = await medicalApiService.listCareTeam(mrn);

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/care-team`);
                expect(result).toEqual(team);
            });

            it('propagates errors', async () => {
                api.get.mockRejectedValue(new Error('List team failed'));
                await expect(medicalApiService.listCareTeam(mrn)).rejects.toThrow('List team failed');
            });
        });

        describe('deactivateCareTeamMember', () => {
            it('calls api.patch with /patients/:mrn/care-team/:id/deactivate and data, returns response.data', async () => {
                const data = { reason: 'Transferred' };
                const responseData = { id: 1, active: false };
                api.patch.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.deactivateCareTeamMember(mrn, 1, data);

                expect(api.patch).toHaveBeenCalledWith(`/patients/${mrn}/care-team/1/deactivate`, data);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.patch.mockRejectedValue(new Error('Deactivate failed'));
                await expect(medicalApiService.deactivateCareTeamMember(mrn, 1, {})).rejects.toThrow('Deactivate failed');
            });
        });
    });

    // ─── Lab Orders and Results ────────────────────────────────────────
    describe('Lab Orders and Results', () => {
        const mrn = 'MRN-2026-00000090';

        describe('placeLabOrder', () => {
            it('calls api.post with /patients/:mrn/lab-orders and data, returns response.data', async () => {
                const data = { testType: 'CBC', priority: 'stat' };
                const responseData = { id: 1, ...data, status: 'pending' };
                api.post.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.placeLabOrder(mrn, data);

                expect(api.post).toHaveBeenCalledWith(`/patients/${mrn}/lab-orders`, data);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.post.mockRejectedValue(new Error('Lab order failed'));
                await expect(medicalApiService.placeLabOrder(mrn, {})).rejects.toThrow('Lab order failed');
            });
        });

        describe('listLabOrders', () => {
            it('calls api.get with empty params when no priority or status', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.listLabOrders(mrn);

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/lab-orders`, { params: {} });
            });

            it('passes priority param when only priority is provided', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.listLabOrders(mrn, 'stat');

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/lab-orders`, { params: { priority: 'stat' } });
            });

            it('passes status param when only status is provided', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.listLabOrders(mrn, null, 'completed');

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/lab-orders`, { params: { status: 'completed' } });
            });

            it('passes both priority and status params when both are provided', async () => {
                const orders = [{ id: 1, testType: 'CBC' }];
                api.get.mockResolvedValue({ data: orders });

                const result = await medicalApiService.listLabOrders(mrn, 'routine', 'pending');

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/lab-orders`, {
                    params: { priority: 'routine', status: 'pending' }
                });
                expect(result).toEqual(orders);
            });

            it('propagates errors', async () => {
                api.get.mockRejectedValue(new Error('List lab orders failed'));
                await expect(medicalApiService.listLabOrders(mrn)).rejects.toThrow('List lab orders failed');
            });
        });

        describe('getLabOrder', () => {
            it('calls api.get with /patients/:mrn/lab-orders/:id and returns response.data', async () => {
                const order = { id: 3, testType: 'BMP' };
                api.get.mockResolvedValue({ data: order });

                const result = await medicalApiService.getLabOrder(mrn, 3);

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/lab-orders/3`);
                expect(result).toEqual(order);
            });

            it('propagates errors', async () => {
                api.get.mockRejectedValue(new Error('Lab order not found'));
                await expect(medicalApiService.getLabOrder(mrn, 999)).rejects.toThrow('Lab order not found');
            });
        });

        describe('recordLabResult', () => {
            it('calls api.post with /patients/:mrn/lab-orders/:id/result and data, returns response.data', async () => {
                const data = { values: { wbc: 7.5, rbc: 4.8 } };
                const responseData = { id: 3, resultRecorded: true };
                api.post.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.recordLabResult(mrn, 3, data);

                expect(api.post).toHaveBeenCalledWith(`/patients/${mrn}/lab-orders/3/result`, data);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.post.mockRejectedValue(new Error('Record result failed'));
                await expect(medicalApiService.recordLabResult(mrn, 3, {})).rejects.toThrow('Record result failed');
            });
        });

        describe('correctLabResult', () => {
            it('calls api.post with /patients/:mrn/lab-orders/:id/result/correct and data, returns response.data', async () => {
                const data = { reason: 'Calibration error', correctedValues: { wbc: 7.2 } };
                const responseData = { id: 3, corrected: true };
                api.post.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.correctLabResult(mrn, 3, data);

                expect(api.post).toHaveBeenCalledWith(`/patients/${mrn}/lab-orders/3/result/correct`, data);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.post.mockRejectedValue(new Error('Correct result failed'));
                await expect(medicalApiService.correctLabResult(mrn, 3, {})).rejects.toThrow('Correct result failed');
            });
        });
    });

    // ─── Appointments ──────────────────────────────────────────────────
    describe('Appointments', () => {
        describe('scheduleAppointment', () => {
            it('calls api.post with /appointments and data, returns response.data', async () => {
                const data = { mrn: 'MRN-2026-00000001', clinicianId: 'C-1', date: '2026-07-01' };
                const responseData = { id: 100, ...data };
                api.post.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.scheduleAppointment(data);

                expect(api.post).toHaveBeenCalledWith('/appointments', data);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.post.mockRejectedValue(new Error('Schedule failed'));
                await expect(medicalApiService.scheduleAppointment({})).rejects.toThrow('Schedule failed');
            });
        });

        describe('searchAppointments', () => {
            it('calls api.get with /appointments and empty params when no filters', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.searchAppointments();

                expect(api.get).toHaveBeenCalledWith('/appointments', { params: {} });
            });

            it('passes date param only', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.searchAppointments('2026-07-01');

                expect(api.get).toHaveBeenCalledWith('/appointments', { params: { date: '2026-07-01' } });
            });

            it('passes status param only', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.searchAppointments(null, 'scheduled');

                expect(api.get).toHaveBeenCalledWith('/appointments', { params: { status: 'scheduled' } });
            });

            it('passes clinicianId param only', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.searchAppointments(null, null, 'C-5');

                expect(api.get).toHaveBeenCalledWith('/appointments', { params: { clinicianId: 'C-5' } });
            });

            it('passes mrn param only', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.searchAppointments(null, null, null, 'MRN-2026-00000001');

                expect(api.get).toHaveBeenCalledWith('/appointments', { params: { mrn: 'MRN-2026-00000001' } });
            });

            it('passes all four params when all provided', async () => {
                const appointments = [{ id: 100 }];
                api.get.mockResolvedValue({ data: appointments });

                const result = await medicalApiService.searchAppointments('2026-07-01', 'scheduled', 'C-5', 'MRN-2026-00000001');

                expect(api.get).toHaveBeenCalledWith('/appointments', {
                    params: { date: '2026-07-01', status: 'scheduled', clinicianId: 'C-5', mrn: 'MRN-2026-00000001' }
                });
                expect(result).toEqual(appointments);
            });

            it('passes date and status but omits falsy clinicianId and mrn', async () => {
                api.get.mockResolvedValue({ data: [] });

                await medicalApiService.searchAppointments('2026-07-01', 'completed', '', null);

                expect(api.get).toHaveBeenCalledWith('/appointments', {
                    params: { date: '2026-07-01', status: 'completed' }
                });
            });

            it('propagates errors', async () => {
                api.get.mockRejectedValue(new Error('Search appointments failed'));
                await expect(medicalApiService.searchAppointments()).rejects.toThrow('Search appointments failed');
            });
        });

        describe('getAppointment', () => {
            it('calls api.get with /appointments/:id and returns response.data', async () => {
                const appointment = { id: 100, status: 'scheduled' };
                api.get.mockResolvedValue({ data: appointment });

                const result = await medicalApiService.getAppointment(100);

                expect(api.get).toHaveBeenCalledWith('/appointments/100');
                expect(result).toEqual(appointment);
            });

            it('propagates errors', async () => {
                api.get.mockRejectedValue(new Error('Not found'));
                await expect(medicalApiService.getAppointment(999)).rejects.toThrow('Not found');
            });
        });

        describe('updateAppointment', () => {
            it('calls api.put with /appointments/:id and data, returns response.data', async () => {
                const data = { date: '2026-07-15' };
                const responseData = { id: 100, date: '2026-07-15' };
                api.put.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.updateAppointment(100, data);

                expect(api.put).toHaveBeenCalledWith('/appointments/100', data);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.put.mockRejectedValue(new Error('Update failed'));
                await expect(medicalApiService.updateAppointment(100, {})).rejects.toThrow('Update failed');
            });
        });

        describe('cancelAppointment', () => {
            it('calls api.post with /appointments/:id/cancel and data, returns response.data', async () => {
                const data = { reason: 'Patient request' };
                const responseData = { id: 100, status: 'cancelled' };
                api.post.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.cancelAppointment(100, data);

                expect(api.post).toHaveBeenCalledWith('/appointments/100/cancel', data);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.post.mockRejectedValue(new Error('Cancel failed'));
                await expect(medicalApiService.cancelAppointment(100, {})).rejects.toThrow('Cancel failed');
            });
        });

        describe('completeAppointment', () => {
            it('calls api.post with /appointments/:id/complete and data, returns response.data', async () => {
                const data = { notes: 'Follow-up in 2 weeks' };
                const responseData = { id: 100, status: 'completed' };
                api.post.mockResolvedValue({ data: responseData });

                const result = await medicalApiService.completeAppointment(100, data);

                expect(api.post).toHaveBeenCalledWith('/appointments/100/complete', data);
                expect(result).toEqual(responseData);
            });

            it('propagates errors', async () => {
                api.post.mockRejectedValue(new Error('Complete failed'));
                await expect(medicalApiService.completeAppointment(100, {})).rejects.toThrow('Complete failed');
            });
        });

        describe('getPatientAppointments', () => {
            it('calls api.get with /patients/:mrn/appointments and returns response.data', async () => {
                const mrn = 'MRN-2026-00000001';
                const appointments = [{ id: 100 }, { id: 101 }];
                api.get.mockResolvedValue({ data: appointments });

                const result = await medicalApiService.getPatientAppointments(mrn);

                expect(api.get).toHaveBeenCalledWith(`/patients/${mrn}/appointments`);
                expect(result).toEqual(appointments);
            });

            it('propagates errors', async () => {
                api.get.mockRejectedValue(new Error('Patient appointments failed'));
                await expect(medicalApiService.getPatientAppointments('MRN-X')).rejects.toThrow('Patient appointments failed');
            });
        });

        describe('getClinicianAppointments', () => {
            it('calls api.get with /clinicians/:id/appointments and returns response.data', async () => {
                const appointments = [{ id: 200 }];
                api.get.mockResolvedValue({ data: appointments });

                const result = await medicalApiService.getClinicianAppointments('C-5');

                expect(api.get).toHaveBeenCalledWith('/clinicians/C-5/appointments');
                expect(result).toEqual(appointments);
            });

            it('propagates errors', async () => {
                api.get.mockRejectedValue(new Error('Clinician appointments failed'));
                await expect(medicalApiService.getClinicianAppointments('C-999')).rejects.toThrow('Clinician appointments failed');
            });
        });
    });
});
