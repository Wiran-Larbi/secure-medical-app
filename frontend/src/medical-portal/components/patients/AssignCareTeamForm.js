import React, { useState, useEffect } from 'react';
import { Box, Typography, Paper, TextField, Button, Grid, MenuItem, CircularProgress } from '@mui/material';
import { useNavigate, useParams } from 'react-router-dom';
import { medicalApiService } from '../../services/medicalApiService';
import toast from 'react-hot-toast';

const AssignCareTeamForm = () => {
    const navigate = useNavigate();
    const { mrn } = useParams();
    const [formData, setFormData] = useState({
        clinicianId: '',
        role: 'PRIMARY_PHYSICIAN',
        reason: ''
    });
    const [clinicians, setClinicians] = useState([]);
    const [loadingClinicians, setLoadingClinicians] = useState(true);
    const [loading, setLoading] = useState(false);

    useEffect(() => {
        const fetchClinicians = async () => {
            try {
                // Fetch all clinicians
                const data = await medicalApiService.searchClinicians();
                setClinicians(data);
            } catch (err) {
                console.error("Failed to fetch clinicians", err);
                toast.error("Could not load clinicians");
            } finally {
                setLoadingClinicians(false);
            }
        };
        fetchClinicians();
    }, []);

    const handleChange = (e) => {
        setFormData({ ...formData, [e.target.name]: e.target.value });
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        setLoading(true);
        try {
            await medicalApiService.assignCareTeamMember(mrn, formData);
            toast.success("Care team member assigned successfully");
            navigate(-1);
        } catch (error) {
            console.error(error);
            toast.error("Failed to assign care team member");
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
                <Typography variant="h5" sx={{ mb: 3, fontWeight: 600 }}>Assign Care Team Member</Typography>
                <Typography variant="subtitle2" sx={{ mb: 3, color: 'text.secondary' }}>Patient MRN: {mrn}</Typography>
                
                <form onSubmit={handleSubmit}>
                    <Grid container spacing={2}>
                        <Grid item xs={12}>
                            <TextField 
                                required 
                                fullWidth 
                                select 
                                label="Select Clinician" 
                                name="clinicianId" 
                                value={formData.clinicianId} 
                                onChange={handleChange}
                                disabled={loadingClinicians}
                            >
                                {loadingClinicians ? (
                                    <MenuItem disabled><CircularProgress size={20} /> Loading...</MenuItem>
                                ) : clinicians.length === 0 ? (
                                    <MenuItem disabled>No clinicians found</MenuItem>
                                ) : (
                                    clinicians.map(c => (
                                        <MenuItem key={c.id} value={c.id}>
                                            {c.firstName} {c.lastName} ({c.specialty})
                                        </MenuItem>
                                    ))
                                )}
                            </TextField>
                        </Grid>
                        <Grid item xs={12}>
                            <TextField required fullWidth select label="Role" name="role" value={formData.role} onChange={handleChange}>
                                <MenuItem value="PRIMARY_PHYSICIAN">Primary Physician</MenuItem>
                                <MenuItem value="SPECIALIST">Specialist</MenuItem>
                                <MenuItem value="NURSE">Nurse</MenuItem>
                                <MenuItem value="CONSULTANT">Consultant</MenuItem>
                            </TextField>
                        </Grid>
                        <Grid item xs={12}>
                            <TextField required fullWidth label="Reason for Assignment" name="reason" value={formData.reason} onChange={handleChange} multiline rows={3} />
                        </Grid>
                    </Grid>

                    <Box sx={{ mt: 4, display: 'flex', justifyContent: 'flex-end', gap: 2 }}>
                        <Button variant="outlined" onClick={() => navigate(-1)} disabled={loading}>Cancel</Button>
                        <Button type="submit" variant="contained" color="primary" disabled={loading || !formData.clinicianId}>
                            {loading ? 'Assigning...' : 'Assign to Care Team'}
                        </Button>
                    </Box>
                </form>
            </Paper>
        </Box>
    );
};

export default AssignCareTeamForm;
