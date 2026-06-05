import React, { useState } from 'react';
import { Box, Typography, Paper, TextField, Button, Grid, MenuItem, Divider } from '@mui/material';
import { useNavigate } from 'react-router-dom';
import { medicalApiService } from '../../services/medicalApiService';

const PatientRegistrationForm = () => {
    const navigate = useNavigate();
    const [formData, setFormData] = useState({
        firstName: '', lastName: '', dateOfBirth: '', gender: '', 
        bloodType: '', phone: '', address: ''
    });
    const [emergencyContact, setEmergencyContact] = useState({
        name: '', relationship: '', phone: ''
    });
    const [loading, setLoading] = useState(false);

    const handleChange = (e) => {
        setFormData({ ...formData, [e.target.name]: e.target.value });
    };

    const handleEmergencyChange = (e) => {
        setEmergencyContact({ ...emergencyContact, [e.target.name]: e.target.value });
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        setLoading(true);
        try {
            const payload = {
                mrn: `MRN-${new Date().getFullYear()}-${Math.floor(Math.random() * 10000).toString().padStart(4, '0')}`,
                ...formData,
                emergencyContacts: [emergencyContact]
            };
            // await medicalApiService.registerPatient(payload);
            
            // Mock success
            setTimeout(() => {
                setLoading(false);
                navigate('/clinician/patients');
            }, 1000);
        } catch (error) {
            console.error("Registration failed", error);
            setLoading(false);
        }
    };

    return (
        <Box sx={{ width: '100%', maxWidth: 800, margin: '0 auto' }}>
            <Button variant="text" onClick={() => navigate('/clinician/patients')} sx={{ mb: 2 }}>
                &larr; Back to Patients
            </Button>
            
            <Paper elevation={0} sx={{ p: 4, borderRadius: 2, border: '1px solid #e0e0e0' }}>
                <Typography variant="h5" sx={{ mb: 3, fontWeight: 600 }}>Register New Patient</Typography>
                
                <form onSubmit={handleSubmit}>
                    <Typography variant="h6" sx={{ mb: 2, color: 'primary.main' }}>Demographics</Typography>
                    <Grid container spacing={2}>
                        <Grid item xs={12} sm={6}>
                            <TextField required fullWidth label="First Name" name="firstName" value={formData.firstName} onChange={handleChange} />
                        </Grid>
                        <Grid item xs={12} sm={6}>
                            <TextField required fullWidth label="Last Name" name="lastName" value={formData.lastName} onChange={handleChange} />
                        </Grid>
                        <Grid item xs={12} sm={6}>
                            <TextField required fullWidth type="date" label="Date of Birth" name="dateOfBirth" InputLabelProps={{ shrink: true }} value={formData.dateOfBirth} onChange={handleChange} />
                        </Grid>
                        <Grid item xs={12} sm={6}>
                            <TextField required fullWidth select label="Gender" name="gender" value={formData.gender} onChange={handleChange}>
                                <MenuItem value="M">Male</MenuItem>
                                <MenuItem value="F">Female</MenuItem>
                                <MenuItem value="O">Other</MenuItem>
                            </TextField>
                        </Grid>
                        <Grid item xs={12} sm={6}>
                            <TextField required fullWidth select label="Blood Type" name="bloodType" value={formData.bloodType} onChange={handleChange}>
                                <MenuItem value="A+">A+</MenuItem>
                                <MenuItem value="A-">A-</MenuItem>
                                <MenuItem value="B+">B+</MenuItem>
                                <MenuItem value="B-">B-</MenuItem>
                                <MenuItem value="O+">O+</MenuItem>
                                <MenuItem value="O-">O-</MenuItem>
                                <MenuItem value="AB+">AB+</MenuItem>
                                <MenuItem value="AB-">AB-</MenuItem>
                            </TextField>
                        </Grid>
                        <Grid item xs={12} sm={6}>
                            <TextField required fullWidth label="Phone" name="phone" value={formData.phone} onChange={handleChange} />
                        </Grid>
                        <Grid item xs={12}>
                            <TextField required fullWidth label="Address" name="address" multiline rows={2} value={formData.address} onChange={handleChange} />
                        </Grid>
                    </Grid>

                    <Divider sx={{ my: 4 }} />
                    <Typography variant="h6" sx={{ mb: 2, color: 'error.main' }}>Emergency Contact (Required)</Typography>
                    <Grid container spacing={2}>
                        <Grid item xs={12} sm={4}>
                            <TextField required fullWidth label="Contact Name" name="name" value={emergencyContact.name} onChange={handleEmergencyChange} />
                        </Grid>
                        <Grid item xs={12} sm={4}>
                            <TextField required fullWidth label="Relationship" name="relationship" value={emergencyContact.relationship} onChange={handleEmergencyChange} />
                        </Grid>
                        <Grid item xs={12} sm={4}>
                            <TextField required fullWidth label="Phone" name="phone" value={emergencyContact.phone} onChange={handleEmergencyChange} />
                        </Grid>
                    </Grid>

                    <Box sx={{ mt: 4, display: 'flex', justifyContent: 'flex-end', gap: 2 }}>
                        <Button variant="outlined" onClick={() => navigate('/clinician/patients')}>Cancel</Button>
                        <Button type="submit" variant="contained" color="primary" disabled={loading}>
                            {loading ? 'Registering...' : 'Register Patient'}
                        </Button>
                    </Box>
                </form>
            </Paper>
        </Box>
    );
};

export default PatientRegistrationForm;
