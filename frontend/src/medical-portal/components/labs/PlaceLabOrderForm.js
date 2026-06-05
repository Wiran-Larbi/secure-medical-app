import React, { useState } from 'react';
import { Box, Typography, Paper, TextField, Button, Grid, MenuItem } from '@mui/material';
import { useNavigate, useParams } from 'react-router-dom';
import { medicalApiService } from '../../services/medicalApiService';
import { useMyContext } from '../../../store/ContextApi';
import toast from 'react-hot-toast';

const PlaceLabOrderForm = () => {
    const navigate = useNavigate();
    const { mrn } = useParams();
    const { currentUser } = useMyContext();
    const [formData, setFormData] = useState({
        testName: '',
        clinicalReason: '',
        priority: 'ROUTINE'
    });
    const [loading, setLoading] = useState(false);

    const handleChange = (e) => {
        setFormData({ ...formData, [e.target.name]: e.target.value });
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        setLoading(true);
        try {
            await medicalApiService.placeLabOrder(mrn, {
                ...formData,
                clinicianId: currentUser?.id
            });
            toast.success("Lab order placed successfully");
            navigate(-1);
        } catch (error) {
            console.error(error);
            toast.error("Failed to place lab order");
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
                <Typography variant="h5" sx={{ mb: 3, fontWeight: 600 }}>Place Lab Order</Typography>
                <Typography variant="subtitle2" sx={{ mb: 3, color: 'text.secondary' }}>Patient MRN: {mrn}</Typography>
                
                <form onSubmit={handleSubmit}>
                    <Grid container spacing={2}>
                        <Grid item xs={12}>
                            <TextField required fullWidth label="Test Name" name="testName" value={formData.testName} onChange={handleChange} />
                        </Grid>
                        <Grid item xs={12}>
                            <TextField required fullWidth select label="Priority" name="priority" value={formData.priority} onChange={handleChange}>
                                <MenuItem value="ROUTINE">Routine</MenuItem>
                                <MenuItem value="URGENT">Urgent</MenuItem>
                                <MenuItem value="STAT">STAT</MenuItem>
                            </TextField>
                        </Grid>
                        <Grid item xs={12}>
                            <TextField required fullWidth label="Clinical Reason" name="clinicalReason" value={formData.clinicalReason} onChange={handleChange} multiline rows={3} />
                        </Grid>
                    </Grid>

                    <Box sx={{ mt: 4, display: 'flex', justifyContent: 'flex-end', gap: 2 }}>
                        <Button variant="outlined" onClick={() => navigate(-1)} disabled={loading}>Cancel</Button>
                        <Button type="submit" variant="contained" color="primary" disabled={loading}>
                            {loading ? 'Placing Order...' : 'Place Lab Order'}
                        </Button>
                    </Box>
                </form>
            </Paper>
        </Box>
    );
};

export default PlaceLabOrderForm;
