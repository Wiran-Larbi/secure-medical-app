import React, { useState, useEffect } from 'react';
import { Box, Typography, Paper, Grid, Avatar, Button, Divider, CircularProgress, Alert, TextField } from '@mui/material';
import { Edit, Save, Cancel } from '@mui/icons-material';
import { medicalApiService, getCurrentUser } from '../../services/medicalApiService';
import moment from 'moment';

const PatientAccount = () => {
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);
    const [success, setSuccess] = useState(null);
    
    const [mrn, setMrn] = useState(null);
    const [patient, setPatient] = useState(null);
    const [contacts, setContacts] = useState([]);
    
    const [isEditing, setIsEditing] = useState(false);
    const [editForm, setEditForm] = useState({ phone: '', address: '' });

    useEffect(() => {
        const load = async () => {
            setLoading(true);
            try {
                const userInfo = await getCurrentUser();
                const resolvedMrn = userInfo.mrn;
                setMrn(resolvedMrn);
                
                const [pat, ctacts] = await Promise.all([
                    medicalApiService.getPatientProfile(resolvedMrn),
                    medicalApiService.getEmergencyContacts(resolvedMrn).catch(() => [])
                ]);
                
                setPatient(pat);
                setContacts(ctacts);
                setEditForm({
                    phone: pat.phone || '',
                    address: pat.address || ''
                });
            } catch (err) {
                setError('Failed to load account details.');
            } finally {
                setLoading(false);
            }
        };
        load();
    }, []);

    const handleSave = async () => {
        setLoading(true);
        setError(null);
        setSuccess(null);
        try {
            const updated = await medicalApiService.updatePatientProfile(mrn, editForm);
            setPatient(updated);
            setIsEditing(false);
            setSuccess('Profile updated successfully.');
        } catch (err) {
            setError('Failed to update profile.');
        } finally {
            setLoading(false);
        }
    };

    if (loading && !patient) return <Box sx={{ display: 'flex', justifyContent: 'center', mt: 6 }}><CircularProgress /></Box>;
    if (error && !patient) return <Alert severity="error">{error}</Alert>;

    return (
        <Box sx={{ width: '100%', maxWidth: 900, mx: 'auto' }}>
            <Typography variant="h5" sx={{ fontWeight: 600, mb: 3 }}>My Account</Typography>
            
            {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
            {success && <Alert severity="success" sx={{ mb: 2 }}>{success}</Alert>}

            {/* Profile Overview Card */}
            <Paper elevation={0} sx={{ p: 4, mb: 3, borderRadius: 2, border: '1px solid #e0e0e0' }}>
                <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', mb: 3 }}>
                    <Box sx={{ display: 'flex', gap: 3 }}>
                        <Avatar sx={{ width: 100, height: 100, bgcolor: '#2E7D32', fontSize: '2.5rem' }}>
                            {patient?.firstName?.[0]}{patient?.lastName?.[0]}
                        </Avatar>
                        <Box>
                            <Typography variant="h4" sx={{ fontWeight: 600 }}>{patient?.firstName} {patient?.lastName}</Typography>
                            <Typography variant="subtitle1" color="text.secondary">MRN: {mrn}</Typography>
                            <Typography variant="body1" sx={{ mt: 1 }}>
                                DOB: {patient?.dateOfBirth ? moment(patient.dateOfBirth).format('MMMM D, YYYY') : '—'} |{' '}
                                {patient?.gender || '—'} | Blood Type: {patient?.bloodType || '—'}
                            </Typography>
                        </Box>
                    </Box>
                    {!isEditing && (
                        <Button variant="outlined" startIcon={<Edit />} onClick={() => setIsEditing(true)}>
                            Edit Details
                        </Button>
                    )}
                </Box>
                
                <Divider sx={{ my: 3 }} />
                
                <Typography variant="h6" sx={{ mb: 2 }}>Contact Information</Typography>
                
                <Grid container spacing={3}>
                    <Grid item xs={12} sm={6}>
                        {isEditing ? (
                            <TextField 
                                fullWidth 
                                label="Phone Number" 
                                value={editForm.phone} 
                                onChange={e => setEditForm({ ...editForm, phone: e.target.value })}
                            />
                        ) : (
                            <Box>
                                <Typography variant="caption" color="text.secondary">Phone Number</Typography>
                                <Typography variant="body1">{patient?.phone || 'Not provided'}</Typography>
                            </Box>
                        )}
                    </Grid>
                    <Grid item xs={12} sm={6}>
                        {isEditing ? (
                            <TextField 
                                fullWidth 
                                label="Address" 
                                value={editForm.address} 
                                onChange={e => setEditForm({ ...editForm, address: e.target.value })}
                            />
                        ) : (
                            <Box>
                                <Typography variant="caption" color="text.secondary">Address</Typography>
                                <Typography variant="body1">{patient?.address || 'Not provided'}</Typography>
                            </Box>
                        )}
                    </Grid>
                </Grid>

                {isEditing && (
                    <Box sx={{ mt: 3, display: 'flex', gap: 2 }}>
                        <Button variant="contained" startIcon={<Save />} onClick={handleSave} disabled={loading}>
                            Save Changes
                        </Button>
                        <Button variant="outlined" color="inherit" startIcon={<Cancel />} onClick={() => {
                            setIsEditing(false);
                            setEditForm({ phone: patient.phone || '', address: patient.address || '' });
                            setError(null);
                        }}>
                            Cancel
                        </Button>
                    </Box>
                )}
            </Paper>

            {/* Emergency Contacts Card */}
            <Paper elevation={0} sx={{ p: 4, borderRadius: 2, border: '1px solid #e0e0e0' }}>
                <Typography variant="h6" sx={{ mb: 2 }}>Emergency Contacts</Typography>
                {contacts.length === 0 ? (
                    <Typography variant="body2" color="text.secondary">No emergency contacts on file.</Typography>
                ) : (
                    <Grid container spacing={2}>
                        {contacts.map(c => (
                            <Grid item xs={12} md={6} key={c.contactId}>
                                <Paper elevation={0} sx={{ p: 2, bgcolor: '#fafafa', border: '1px solid #eeeeee', borderRadius: 2 }}>
                                    <Typography variant="subtitle1" fontWeight="600">{c.name}</Typography>
                                    <Typography variant="body2" color="text.secondary">Relationship: {c.relationship}</Typography>
                                    <Typography variant="body2" color="text.secondary">Phone: {c.phone}</Typography>
                                </Paper>
                            </Grid>
                        ))}
                    </Grid>
                )}
            </Paper>
        </Box>
    );
};

export default PatientAccount;
