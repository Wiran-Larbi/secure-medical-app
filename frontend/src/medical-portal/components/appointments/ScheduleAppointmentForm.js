import React, { useState } from 'react';
import { Box, Typography, Paper, TextField, Button, Grid, MenuItem } from '@mui/material';
import { useNavigate } from 'react-router-dom';
import { medicalApiService } from '../../services/medicalApiService';
import { useMyContext } from '../../../store/ContextApi';
import toast from 'react-hot-toast';
const ScheduleAppointmentForm = () => {
    const navigate = useNavigate();
    const [formData, setFormData] = useState({
        patient: '', date: '', time: '', type: '', notes: ''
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
            // Assume 30 min default duration
            await medicalApiService.scheduleAppointment({
                mrn: formData.patient,
                clinicianId: currentUser?.id,
                scheduledAt: `${formData.date}T${formData.time}:00Z`,
                durationMinutes: 30,
                type: formData.type.toUpperCase().replace(' ', '_'),
                chiefComplaint: formData.notes
            });
            toast.success("Appointment scheduled successfully");
            navigate(-1);
        } catch (error) {
            console.error(error);
            toast.error("Failed to schedule appointment");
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
                <Typography variant="h5" sx={{ mb: 3, fontWeight: 600 }}>Schedule Appointment</Typography>
                
                <form onSubmit={handleSubmit}>
                    <Grid container spacing={2}>
                        <Grid item xs={12}>
                            <TextField required fullWidth label="Patient MRN or Name" name="patient" value={formData.patient} onChange={handleChange} />
                        </Grid>
                        <Grid item xs={12} sm={6}>
                            <TextField required fullWidth type="date" label="Date" name="date" InputLabelProps={{ shrink: true }} value={formData.date} onChange={handleChange} />
                        </Grid>
                        <Grid item xs={12} sm={6}>
                            <TextField required fullWidth type="time" label="Time" name="time" InputLabelProps={{ shrink: true }} value={formData.time} onChange={handleChange} />
                        </Grid>
                        <Grid item xs={12}>
                            <TextField required fullWidth select label="Appointment Type" name="type" value={formData.type} onChange={handleChange}>
                                <MenuItem value="Consultation">Consultation</MenuItem>
                                <MenuItem value="Follow-up">Follow-up</MenuItem>
                                <MenuItem value="Routine Checkup">Routine Checkup</MenuItem>
                                <MenuItem value="Emergency">Emergency</MenuItem>
                            </TextField>
                        </Grid>
                        <Grid item xs={12}>
                            <TextField fullWidth label="Notes for Clinician" name="notes" multiline rows={3} value={formData.notes} onChange={handleChange} />
                        </Grid>
                    </Grid>

                    <Box sx={{ mt: 4, display: 'flex', justifyContent: 'flex-end', gap: 2 }}>
                        <Button variant="outlined" onClick={() => navigate(-1)}>Cancel</Button>
                        <Button type="submit" variant="contained" color="primary" disabled={loading}>
                            {loading ? 'Scheduling...' : 'Schedule'}
                        </Button>
                    </Box>
                </form>
            </Paper>
        </Box>
    );
};

export default ScheduleAppointmentForm;
