import React, { useState } from 'react';
import { Box, Typography, Paper, TextField, Button, Grid } from '@mui/material';
import { useNavigate, useParams } from 'react-router-dom';
import { medicalApiService } from '../../services/medicalApiService';
import { useMyContext } from '../../../store/ContextApi';
import toast from 'react-hot-toast';
const IssuePrescriptionForm = () => {
    const navigate = useNavigate();
    const { mrn } = useParams();
    const [formData, setFormData] = useState({
        medication: '', dosage: '', frequency: '', duration: '', instructions: ''
    });

    const { currentUser } = useMyContext();
    const [loading, setLoading] = useState(false);

    const handleChange = (e) => {
        setFormData({ ...formData, [e.target.name]: e.target.value });
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        setLoading(true);
        try {
            await medicalApiService.issuePrescription(mrn, {
                clinicianId: currentUser?.id,
                medicationName: formData.medication,
                dosage: formData.dosage,
                frequency: formData.frequency,
                instructions: formData.instructions,
                startDate: new Date().toISOString().split('T')[0],
                endDate: null // Could parse duration if needed
            });
            toast.success("Prescription issued successfully");
            navigate(-1);
        } catch (error) {
            console.error(error);
            toast.error("Failed to issue prescription");
        } finally {
            setLoading(false);
        }
    };

    return (
        <Box sx={{ width: '100%', maxWidth: 600, margin: '0 auto' }}>
            <Button variant="text" onClick={() => navigate(-1)} sx={{ mb: 2 }}>
                &larr; Back
            </Button>
            
            <Paper elevation={0} sx={{ p: 4, borderRadius: 2, border: '1px solid #e0e0e0' }}>
                <Typography variant="h5" sx={{ mb: 3, fontWeight: 600 }}>Issue Prescription</Typography>
                <Typography variant="subtitle2" sx={{ mb: 3, color: 'text.secondary' }}>Patient MRN: {mrn}</Typography>
                
                <form onSubmit={handleSubmit}>
                    <Grid container spacing={2}>
                        <Grid item xs={12}>
                            <TextField required fullWidth label="Medication Name" name="medication" value={formData.medication} onChange={handleChange} />
                        </Grid>
                        <Grid item xs={6}>
                            <TextField required fullWidth label="Dosage (e.g., 500mg)" name="dosage" value={formData.dosage} onChange={handleChange} />
                        </Grid>
                        <Grid item xs={6}>
                            <TextField required fullWidth label="Frequency (e.g., Twice daily)" name="frequency" value={formData.frequency} onChange={handleChange} />
                        </Grid>
                        <Grid item xs={12}>
                            <TextField required fullWidth label="Duration (e.g., 7 days, 1 month)" name="duration" value={formData.duration} onChange={handleChange} />
                        </Grid>
                        <Grid item xs={12}>
                            <TextField fullWidth label="Special Instructions" name="instructions" multiline rows={3} value={formData.instructions} onChange={handleChange} />
                        </Grid>
                    </Grid>

                    <Box sx={{ mt: 4, display: 'flex', justifyContent: 'flex-end', gap: 2 }}>
                        <Button variant="outlined" onClick={() => navigate(-1)}>Cancel</Button>
                        <Button type="submit" variant="contained" color="primary" disabled={loading}>
                            {loading ? 'Issuing...' : 'Issue Prescription'}
                        </Button>
                    </Box>
                </form>
            </Paper>
        </Box>
    );
};

export default IssuePrescriptionForm;
