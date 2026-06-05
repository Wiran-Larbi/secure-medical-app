import React, { useState, useEffect } from 'react';
import { Box, Typography, Grid, Paper, Button, List, ListItem, ListItemText,
    Divider, Avatar, CircularProgress, Alert } from '@mui/material';
import { Event, LocalPharmacy, Science, MedicalServices, Assignment } from '@mui/icons-material';
import { useNavigate } from 'react-router-dom';
import { useMyContext } from '../../../store/ContextApi';
import { medicalApiService, getCurrentUser } from '../../services/medicalApiService';

const PatientDashboard = () => {
    const navigate = useNavigate();
    const { currentUser } = useMyContext();

    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);
    const [patient, setPatient] = useState(null);
    const [record, setRecord] = useState(null);
    const [prescriptions, setPrescriptions] = useState([]);
    const [notes, setNotes] = useState([]);
    const [diagnoses, setDiagnoses] = useState([]);
    const [mrn, setMrn] = useState(null);

    useEffect(() => {
        const loadDashboard = async () => {
            setLoading(true);
            setError(null);
            try {
                // Step 1: Get full user info from auth endpoint
                const userInfo = await getCurrentUser();
                const resolvedMrn = userInfo.mrn;
                setMrn(resolvedMrn);

                // Step 2: Fetch all dashboard data in parallel
                const [patientData, recordData, prescData, notesData, diagData] = await Promise.allSettled([
                    medicalApiService.getPatientProfile(resolvedMrn),
                    medicalApiService.getMedicalRecord(resolvedMrn),
                    medicalApiService.listPrescriptions(resolvedMrn, 'ACTIVE'),
                    medicalApiService.listNotes(resolvedMrn),
                    medicalApiService.listDiagnoses(resolvedMrn, true),
                ]);

                if (patientData.status === 'fulfilled') setPatient(patientData.value);
                if (recordData.status === 'fulfilled') setRecord(recordData.value);
                if (prescData.status === 'fulfilled') setPrescriptions(prescData.value);
                if (notesData.status === 'fulfilled') setNotes(notesData.value);
                if (diagData.status === 'fulfilled') setDiagnoses(diagData.value);

            } catch (err) {
                console.error('Failed to load patient dashboard:', err);
                setError('Could not load your medical data. Please try again.');
            } finally {
                setLoading(false);
            }
        };

        loadDashboard();
    }, []);

    const getInitials = () => {
        if (patient && (patient.firstName || patient.lastName)) {
            return `${patient.firstName?.[0] || ''}${patient.lastName?.[0] || ''}`.toUpperCase();
        }
        return currentUser?.username?.[0]?.toUpperCase() || 'P';
    };

    const getFullName = () => {
        if (patient && (patient.firstName || patient.lastName)) {
            return `${patient.firstName || ''} ${patient.lastName || ''}`.trim();
        }
        return currentUser?.username || 'Patient';
    };

    if (loading) {
        return (
            <Box sx={{ display: 'flex', justifyContent: 'center', alignItems: 'center', minHeight: 300 }}>
                <CircularProgress />
            </Box>
        );
    }

    return (
        <Box sx={{ width: '100%' }}>
            {error && <Alert severity="warning" sx={{ mb: 2 }}>{error}</Alert>}

            {/* Header Card */}
            <Paper elevation={0} sx={{ p: 2.5, mb: 3, borderRadius: 2, display: 'flex', alignItems: 'center', gap: 2.5, border: '1px solid #e0e0e0' }}>
                <Avatar sx={{ width: 60, height: 60, bgcolor: '#1B2A4A', fontSize: '1.5rem' }}>{getInitials()}</Avatar>
                <Box>
                    <Typography variant="h5" sx={{ fontWeight: 600 }}>Welcome, {getFullName()}</Typography>
                    <Typography variant="body2" color="text.secondary">MRN: {mrn || '—'}</Typography>
                    {patient?.dateOfBirth && (
                        <Typography variant="body2" color="text.secondary">
                            DOB: {patient.dateOfBirth} | {patient.gender || '—'} | {patient.bloodType || '—'}
                        </Typography>
                    )}
                    {record && (
                        <Typography variant="caption" color={record.archived ? 'error' : 'success.main'} sx={{ fontWeight: 500 }}>
                            Record Status: {record.status} {record.archived ? '(Archived)' : ''}
                        </Typography>
                    )}
                </Box>
            </Paper>

            {/* Summary Cards */}
            <Grid container spacing={3} sx={{ mb: 3 }}>
                <Grid item xs={12} md={4}>
                    <Paper elevation={0} sx={{ p: 2.5, borderRadius: 2, border: '1px solid #e0e0e0', height: '100%', display: 'flex', flexDirection: 'column' }}>
                        <Box sx={{ display: 'flex', alignItems: 'center', mb: 1.5 }}>
                            <LocalPharmacy sx={{ color: '#1B2A4A', mr: 1 }} />
                            <Typography variant="body1" fontWeight={600}>Active Prescriptions</Typography>
                        </Box>
                        <Typography variant="h4" sx={{ mb: 1.5 }}>{prescriptions.length}</Typography>
                        <Box sx={{ mt: 'auto' }}>
                            <Button variant="text" color="primary" onClick={() => navigate('/patient/prescriptions')}>View All →</Button>
                        </Box>
                    </Paper>
                </Grid>
                <Grid item xs={12} md={4}>
                    <Paper elevation={0} sx={{ p: 2.5, borderRadius: 2, border: '1px solid #e0e0e0', height: '100%', display: 'flex', flexDirection: 'column' }}>
                        <Box sx={{ display: 'flex', alignItems: 'center', mb: 1.5 }}>
                            <MedicalServices sx={{ color: '#1B2A4A', mr: 1 }} />
                            <Typography variant="body1" fontWeight={600}>Active Diagnoses</Typography>
                        </Box>
                        <Typography variant="h4" sx={{ mb: 1.5 }}>{diagnoses.length}</Typography>
                        <Box sx={{ mt: 'auto' }}>
                            <Button variant="text" color="primary">View All →</Button>
                        </Box>
                    </Paper>
                </Grid>
                <Grid item xs={12} md={4}>
                    <Paper elevation={0} sx={{ p: 2.5, borderRadius: 2, border: '1px solid #e0e0e0', height: '100%', display: 'flex', flexDirection: 'column' }}>
                        <Box sx={{ display: 'flex', alignItems: 'center', mb: 1.5 }}>
                            <Assignment sx={{ color: '#1B2A4A', mr: 1 }} />
                            <Typography variant="body1" fontWeight={600}>Clinical Notes</Typography>
                        </Box>
                        <Typography variant="h4" sx={{ mb: 1.5 }}>{notes.length}</Typography>
                        <Box sx={{ mt: 'auto' }}>
                            <Button variant="text" color="primary">View All →</Button>
                        </Box>
                    </Paper>
                </Grid>
            </Grid>

            <Grid container spacing={3}>
                {/* Recent Prescriptions */}
                <Grid item xs={12} md={7}>
                    <Paper elevation={0} sx={{ p: 2.5, borderRadius: 2, border: '1px solid #e0e0e0' }}>
                        <Typography variant="body1" fontWeight={600} sx={{ mb: 1.5 }}>Active Prescriptions</Typography>
                        <Divider sx={{ mb: 2 }} />
                        {prescriptions.length === 0 ? (
                            <Typography variant="body2" color="text.secondary">No active prescriptions found.</Typography>
                        ) : (
                            <List dense>
                                {prescriptions.slice(0, 5).map((p) => (
                                    <ListItem key={p.id} disableGutters>
                                        <ListItemIcon sx={{ minWidth: 36 }}><LocalPharmacy color="success" fontSize="small" /></ListItemIcon>
                                        <ListItemText
                                            primary={`${p.medicationName} — ${p.dosage}`}
                                            secondary={`${p.frequency} | Until: ${p.endDate || 'Ongoing'}`}
                                        />
                                    </ListItem>
                                ))}
                            </List>
                        )}
                    </Paper>
                </Grid>

                {/* Quick Actions */}
                <Grid item xs={12} md={5}>
                    <Paper elevation={0} sx={{ p: 2.5, borderRadius: 2, border: '1px solid #e0e0e0' }}>
                        <Typography variant="body1" fontWeight={600} sx={{ mb: 1.5 }}>Quick Actions</Typography>
                        <Divider sx={{ mb: 2 }} />
                        <Box sx={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
                            <Button variant="outlined" startIcon={<Event />} fullWidth sx={{ justifyContent: 'flex-start' }} onClick={() => navigate('/patient/appointments/new')}>
                                Schedule Appointment
                            </Button>
                            <Button variant="outlined" startIcon={<LocalPharmacy />} fullWidth sx={{ justifyContent: 'flex-start' }} onClick={() => navigate('/patient/prescriptions')}>
                                View Prescriptions
                            </Button>
                            <Button variant="outlined" startIcon={<MedicalServices />} fullWidth sx={{ justifyContent: 'flex-start' }}>
                                View Medical Records
                            </Button>
                        </Box>

                        {/* Active Diagnoses summary */}
                        {diagnoses.length > 0 && (
                            <>
                                <Divider sx={{ my: 2 }} />
                                <Typography variant="subtitle2" sx={{ mb: 1, color: 'text.secondary' }}>Active Diagnoses</Typography>
                                {diagnoses.slice(0, 3).map(d => (
                                    <Typography key={d.id} variant="body2">• {d.description} ({d.icdCode})</Typography>
                                ))}
                            </>
                        )}
                    </Paper>
                </Grid>
            </Grid>
        </Box>
    );
};

// Needed for MUI List icon placement
const ListItemIcon = ({ children, sx }) => (
    <Box component="span" sx={{ display: 'inline-flex', mr: 1, ...sx }}>{children}</Box>
);

export default PatientDashboard;
