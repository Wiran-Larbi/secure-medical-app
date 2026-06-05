import React, { useState, useEffect } from 'react';
import { Box, Typography, Paper, Tabs, Tab, Grid, Avatar, Button,
    Divider, Chip, CircularProgress, Alert, List, ListItem, ListItemText } from '@mui/material';
import { useParams, useNavigate } from 'react-router-dom';
import { medicalApiService } from '../../services/medicalApiService';
import moment from 'moment';

const TabPanel = ({ children, value, index }) => (
    <div role="tabpanel" hidden={value !== index}>
        {value === index && <Box sx={{ p: 3 }}>{children}</Box>}
    </div>
);

const PatientProfile = () => {
    const { mrn } = useParams();
    const navigate = useNavigate();
    const [tabValue, setTabValue] = useState(0);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);

    const [patient, setPatient] = useState(null);
    const [record, setRecord] = useState(null);
    const [prescriptions, setPrescriptions] = useState([]);
    const [diagnoses, setDiagnoses] = useState([]);
    const [notes, setNotes] = useState([]);
    const [contacts, setContacts] = useState([]);
    const [insurance, setInsurance] = useState([]);
    const [careTeam, setCareTeam] = useState([]);
    const [labOrders, setLabOrders] = useState([]);

    useEffect(() => {
        const load = async () => {
            setLoading(true);
            setError(null);
            try {
                const [pat, rec, presc, diag, notesList, ctacts, ins, ct, labs] = await Promise.allSettled([
                    medicalApiService.getPatientProfile(mrn),
                    medicalApiService.getMedicalRecord(mrn),
                    medicalApiService.listPrescriptions(mrn),
                    medicalApiService.listDiagnoses(mrn),
                    medicalApiService.listNotes(mrn),
                    medicalApiService.getEmergencyContacts(mrn),
                    medicalApiService.getInsurancePolicies(mrn),
                    medicalApiService.listCareTeam(mrn),
                    medicalApiService.listLabOrders(mrn),
                ]);

                if (pat.status === 'fulfilled') setPatient(pat.value);
                else setError('Patient not found for MRN: ' + mrn);
                if (rec.status === 'fulfilled') setRecord(rec.value);
                if (presc.status === 'fulfilled') setPrescriptions(presc.value);
                if (diag.status === 'fulfilled') setDiagnoses(diag.value);
                if (notesList.status === 'fulfilled') setNotes(notesList.value);
                if (ctacts.status === 'fulfilled') setContacts(ctacts.value);
                if (ins.status === 'fulfilled') setInsurance(ins.value);
                if (ct.status === 'fulfilled') setCareTeam(ct.value);
                if (labs.status === 'fulfilled') setLabOrders(labs.value);
            } catch (err) {
                setError('Failed to load patient data.');
            } finally {
                setLoading(false);
            }
        };
        load();
    }, [mrn]);

    if (loading) return (
        <Box sx={{ display: 'flex', justifyContent: 'center', mt: 6 }}><CircularProgress /></Box>
    );

    if (error) return (
        <Box>
            <Button variant="text" onClick={() => navigate('/clinician/patients')} sx={{ mb: 2 }}>&larr; Back</Button>
            <Alert severity="error">{error}</Alert>
        </Box>
    );

    const activeDiagnoses = diagnoses.filter(d => d.active);
    const activePrescriptions = prescriptions.filter(p => p.status === 'ACTIVE');

    return (
        <Box sx={{ width: '100%' }}>
            <Button variant="text" onClick={() => navigate('/clinician/patients')} sx={{ mb: 2 }}>
                &larr; Back to Patients
            </Button>

            {/* Header */}
            <Paper elevation={0} sx={{ p: 3, mb: 3, borderRadius: 2, border: '1px solid #e0e0e0', display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
                <Box sx={{ display: 'flex', gap: 3 }}>
                    <Avatar sx={{ width: 100, height: 100, bgcolor: '#4CAF50', fontSize: '2.5rem' }}>
                        {patient?.firstName?.[0]}{patient?.lastName?.[0]}
                    </Avatar>
                    <Box>
                        <Typography variant="h4" sx={{ fontWeight: 600 }}>{patient?.firstName} {patient?.lastName}</Typography>
                        <Typography variant="subtitle1" color="text.secondary" sx={{ mb: 1 }}>MRN: {mrn}</Typography>
                        <Typography variant="body1">
                            DOB: {patient?.dateOfBirth ? moment(patient.dateOfBirth).format('MMMM D, YYYY') : '—'} |{' '}
                            {patient?.gender || '—'} | {patient?.bloodType || '—'}
                        </Typography>
                        <Typography variant="body1">
                            📞 {patient?.phone || '—'} | 📍 {patient?.address || '—'}
                        </Typography>
                        {record && (
                            <Chip
                                label={`Record: ${record.status}${record.archived ? ' (Archived)' : ''}`}
                                size="small"
                                color={record.archived ? 'error' : 'success'}
                                sx={{ mt: 1 }}
                            />
                        )}
                    </Box>
                </Box>
                <Button variant="outlined">Edit Profile</Button>
            </Paper>

            {/* Tabs */}
            <Paper elevation={0} sx={{ borderRadius: 2, border: '1px solid #e0e0e0' }}>
                <Box sx={{ borderBottom: 1, borderColor: 'divider' }}>
                    <Tabs value={tabValue} onChange={(e, v) => setTabValue(v)} variant="scrollable" scrollButtons="auto">
                        <Tab label="Overview" />
                        <Tab label={`Diagnoses (${diagnoses.length})`} />
                        <Tab label={`Prescriptions (${prescriptions.length})`} />
                        <Tab label={`Notes (${notes.length})`} />
                        <Tab label="Consents" />
                        <Tab label={`Insurance (${insurance.length})`} />
                        <Tab label={`Care Team (${careTeam.length})`} />
                        <Tab label={`Labs (${labOrders.length})`} />
                    </Tabs>
                </Box>

                {/* Overview Tab */}
                <TabPanel value={tabValue} index={0}>
                    <Grid container spacing={3}>
                        <Grid item xs={12} md={6}>
                            <Paper elevation={0} sx={{ p: 2, border: '1px solid #e0e0e0', borderRadius: 2 }}>
                                <Typography variant="h6" sx={{ mb: 2 }}>Medical Record</Typography>
                                <Typography>Status: <Chip label={record?.status || '—'} size="small" color={record?.archived ? 'error' : 'success'} /></Typography>
                                <Typography>Opened: {record?.openedAt ? moment(record.openedAt).format('MMM D, YYYY') : '—'}</Typography>
                                <Typography>Last Updated: {record?.lastUpdatedAt ? moment(record.lastUpdatedAt).fromNow() : '—'}</Typography>
                            </Paper>
                        </Grid>
                        <Grid item xs={12} md={6}>
                            <Paper elevation={0} sx={{ p: 2, border: '1px solid #e0e0e0', borderRadius: 2 }}>
                                <Typography variant="h6" sx={{ mb: 2 }}>Emergency Contacts ({contacts.length})</Typography>
                                {contacts.length === 0 ? (
                                    <Typography variant="body2" color="text.secondary">No emergency contacts on file.</Typography>
                                ) : contacts.map(c => (
                                    <Box key={c.contactId}>
                                        <Typography variant="body1"><strong>{c.name}</strong></Typography>
                                        <Typography variant="body2" color="text.secondary">{c.relationship} | {c.phone}</Typography>
                                    </Box>
                                ))}
                            </Paper>
                        </Grid>
                        <Grid item xs={12} md={6}>
                            <Paper elevation={0} sx={{ p: 2, border: '1px solid #e0e0e0', borderRadius: 2 }}>
                                <Box sx={{ display: 'flex', justifyContent: 'space-between', mb: 1 }}>
                                    <Typography variant="h6">Active Diagnoses ({activeDiagnoses.length})</Typography>
                                    <Button size="small" onClick={() => setTabValue(1)}>View All</Button>
                                </Box>
                                {activeDiagnoses.length === 0 ? (
                                    <Typography variant="body2" color="text.secondary">No active diagnoses.</Typography>
                                ) : activeDiagnoses.slice(0, 3).map(d => (
                                    <Typography key={d.id} variant="body2">• {d.description} ({d.icdCode})</Typography>
                                ))}
                            </Paper>
                        </Grid>
                        <Grid item xs={12} md={6}>
                            <Paper elevation={0} sx={{ p: 2, border: '1px solid #e0e0e0', borderRadius: 2 }}>
                                <Box sx={{ display: 'flex', justifyContent: 'space-between', mb: 1 }}>
                                    <Typography variant="h6">Active Prescriptions ({activePrescriptions.length})</Typography>
                                    <Button size="small" onClick={() => setTabValue(2)}>View All</Button>
                                </Box>
                                {activePrescriptions.length === 0 ? (
                                    <Typography variant="body2" color="text.secondary">No active prescriptions.</Typography>
                                ) : activePrescriptions.slice(0, 3).map(p => (
                                    <Typography key={p.id} variant="body2">• {p.medicationName} — {p.dosage}</Typography>
                                ))}
                            </Paper>
                        </Grid>
                    </Grid>
                </TabPanel>

                {/* Diagnoses Tab */}
                <TabPanel value={tabValue} index={1}>
                    <Box sx={{ display: 'flex', justifyContent: 'flex-end', mb: 2 }}>
                        <Button variant="contained" size="small" onClick={() => navigate(`/clinician/patients/${mrn}/diagnoses/new`)}>
                            + Add Diagnosis
                        </Button>
                    </Box>
                    <List>
                        {diagnoses.length === 0 ? (
                            <Typography color="text.secondary">No diagnoses recorded.</Typography>
                        ) : diagnoses.map(d => (
                            <React.Fragment key={d.id}>
                                <ListItem alignItems="flex-start" disableGutters>
                                    <ListItemText
                                        primary={<Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                                            <Typography fontWeight="600">{d.description}</Typography>
                                            <Chip label={d.active ? 'Active' : 'Resolved'} size="small" color={d.active ? 'success' : 'default'} />
                                        </Box>}
                                        secondary={`ICD: ${d.icdCode} | Type: ${d.type || '—'} | Since: ${d.diagnosedOn || '—'}`}
                                    />
                                </ListItem>
                                <Divider component="li" />
                            </React.Fragment>
                        ))}
                    </List>
                </TabPanel>

                {/* Prescriptions Tab */}
                <TabPanel value={tabValue} index={2}>
                    <Box sx={{ display: 'flex', justifyContent: 'flex-end', mb: 2 }}>
                        <Button variant="contained" size="small" onClick={() => navigate(`/clinician/patients/${mrn}/prescriptions/new`)}>
                            + Issue Prescription
                        </Button>
                    </Box>
                    <List>
                        {prescriptions.length === 0 ? (
                            <Typography color="text.secondary">No prescriptions recorded.</Typography>
                        ) : prescriptions.map(p => (
                            <React.Fragment key={p.id}>
                                <ListItem alignItems="flex-start" disableGutters>
                                    <ListItemText
                                        primary={<Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                                            <Typography fontWeight="600">{p.medicationName} — {p.dosage}</Typography>
                                            <Chip label={p.status} size="small" color={p.status === 'ACTIVE' ? 'success' : 'default'} />
                                        </Box>}
                                        secondary={`${p.frequency} | Start: ${p.startDate || '—'} → End: ${p.endDate || 'Ongoing'}`}
                                    />
                                </ListItem>
                                <Divider component="li" />
                            </React.Fragment>
                        ))}
                    </List>
                </TabPanel>

                {/* Notes Tab */}
                <TabPanel value={tabValue} index={3}>
                    <Box sx={{ display: 'flex', justifyContent: 'flex-end', mb: 2 }}>
                        <Button variant="contained" size="small" onClick={() => navigate(`/clinician/patients/${mrn}/notes/new`)}>
                            + Create Note
                        </Button>
                    </Box>
                    <List>
                        {notes.length === 0 ? (
                            <Typography color="text.secondary">No clinical notes recorded.</Typography>
                        ) : notes.map(n => (
                            <React.Fragment key={n.id}>
                                <ListItem alignItems="flex-start" disableGutters>
                                    <ListItemText
                                        primary={<Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                                            <Typography fontWeight="600">{n.type?.replace('_', ' ')}</Typography>
                                            <Chip label={n.status} size="small" color={n.status === 'SIGNED' ? 'primary' : 'default'} />
                                        </Box>}
                                        secondary={`Created: ${n.createdAt ? moment(n.createdAt).fromNow() : '—'} | Clinician: ${n.clinicianId || '—'}`}
                                    />
                                    <Button size="small" onClick={() => navigate(`/clinician/patients/${mrn}/notes/${n.id}/edit`)}>
                                        Open
                                    </Button>
                                </ListItem>
                                <Divider component="li" />
                            </React.Fragment>
                        ))}
                    </List>
                </TabPanel>

                {/* Consents Tab */}
                <TabPanel value={tabValue} index={4}>
                    <Box sx={{ p: 4, textAlign: 'center', borderRadius: 2, border: '1px dashed #ccc', bgcolor: '#fafafa' }}>
                        <Typography variant="h6" sx={{ mb: 1 }}>Patient Consents</Typography>
                        <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>
                            View, record, and manage HIPAA-compliant consent records for this patient.
                        </Typography>
                        <Button variant="contained" onClick={() => navigate(`/clinician/patients/${mrn}/consents`)}>
                            Open Consent Management
                        </Button>
                    </Box>
                </TabPanel>

                {/* Insurance Tab */}
                <TabPanel value={tabValue} index={5}>
                    <Box sx={{ display: 'flex', justifyContent: 'flex-end', mb: 2 }}>
                        <Button variant="contained" size="small" onClick={() => navigate(`/clinician/patients/${mrn}/insurance/new`)}>
                            + Add Insurance
                        </Button>
                    </Box>
                    <List>
                        {insurance.length === 0 ? (
                            <Typography color="text.secondary">No insurance policies recorded.</Typography>
                        ) : insurance.map(ins => (
                            <React.Fragment key={ins.id}>
                                <ListItem alignItems="flex-start" disableGutters>
                                    <ListItemText
                                        primary={<Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                                            <Typography fontWeight="600">{ins.providerName} - {ins.policyNumber}</Typography>
                                            {ins.primary && <Chip label="Primary" size="small" color="primary" />}
                                        </Box>}
                                        secondary={`Group: ${ins.groupNumber || '—'} | Valid Until: ${ins.validUntil || '—'}`}
                                    />
                                </ListItem>
                                <Divider component="li" />
                            </React.Fragment>
                        ))}
                    </List>
                </TabPanel>

                {/* Care Team Tab */}
                <TabPanel value={tabValue} index={6}>
                    <Box sx={{ display: 'flex', justifyContent: 'flex-end', mb: 2 }}>
                        <Button variant="contained" size="small" onClick={() => navigate(`/clinician/patients/${mrn}/care-team/new`)}>
                            + Assign Clinician
                        </Button>
                    </Box>
                    <List>
                        {careTeam.length === 0 ? (
                            <Typography color="text.secondary">No care team members assigned.</Typography>
                        ) : careTeam.map(ct => (
                            <React.Fragment key={ct.id}>
                                <ListItem alignItems="flex-start" disableGutters>
                                    <ListItemText
                                        primary={<Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                                            <Typography fontWeight="600">{ct.clinicianName || 'Clinician ' + ct.clinicianId}</Typography>
                                            <Chip label={ct.role} size="small" color="secondary" />
                                            <Chip label={ct.status} size="small" color={ct.status === 'ACTIVE' ? 'success' : 'default'} />
                                        </Box>}
                                        secondary={`Assigned: ${ct.assignedAt ? moment(ct.assignedAt).format('MMM D, YYYY') : '—'}`}
                                    />
                                </ListItem>
                                <Divider component="li" />
                            </React.Fragment>
                        ))}
                    </List>
                </TabPanel>

                {/* Labs Tab */}
                <TabPanel value={tabValue} index={7}>
                    <Box sx={{ display: 'flex', justifyContent: 'flex-end', mb: 2 }}>
                        <Button variant="contained" size="small" onClick={() => navigate(`/clinician/patients/${mrn}/labs/new`)}>
                            + Place Lab Order
                        </Button>
                    </Box>
                    <List>
                        {labOrders.length === 0 ? (
                            <Typography color="text.secondary">No lab orders recorded.</Typography>
                        ) : labOrders.map(lab => (
                            <React.Fragment key={lab.id}>
                                <ListItem alignItems="flex-start" disableGutters>
                                    <ListItemText
                                        primary={<Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                                            <Typography fontWeight="600">{lab.testName}</Typography>
                                            <Chip label={lab.priority} size="small" color={lab.priority === 'STAT' ? 'error' : (lab.priority === 'URGENT' ? 'warning' : 'default')} />
                                        </Box>}
                                        secondary={`Ordered: ${lab.orderedAt ? moment(lab.orderedAt).format('MMM D, YYYY') : '—'} | Status: ${lab.result?.status || 'PENDING'}`}
                                    />
                                </ListItem>
                                <Divider component="li" />
                            </React.Fragment>
                        ))}
                    </List>
                </TabPanel>
            </Paper>
        </Box>
    );
};

export default PatientProfile;
