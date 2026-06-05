import React, { useState } from 'react';
import { Box, Typography, Paper, TextField, Button, Grid, FormControlLabel, Switch } from '@mui/material';
import { useNavigate, useParams } from 'react-router-dom';
import { medicalApiService } from '../../services/medicalApiService';
import toast from 'react-hot-toast';

const AddInsuranceForm = () => {
    const navigate = useNavigate();
    const { mrn } = useParams();
    const [formData, setFormData] = useState({
        providerName: '',
        policyNumber: '',
        groupNumber: '',
        validUntil: '',
        primary: false
    });
    const [loading, setLoading] = useState(false);

    const handleChange = (e) => {
        const { name, value, type, checked } = e.target;
        setFormData({ 
            ...formData, 
            [name]: type === 'checkbox' ? checked : value 
        });
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        setLoading(true);
        try {
            await medicalApiService.addInsurancePolicy(mrn, formData);
            toast.success("Insurance policy added successfully");
            navigate(-1);
        } catch (error) {
            console.error(error);
            toast.error("Failed to add insurance policy");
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
                <Typography variant="h5" sx={{ mb: 3, fontWeight: 600 }}>Add Insurance Policy</Typography>
                <Typography variant="subtitle2" sx={{ mb: 3, color: 'text.secondary' }}>Patient MRN: {mrn}</Typography>
                
                <form onSubmit={handleSubmit}>
                    <Grid container spacing={2}>
                        <Grid item xs={12}>
                            <TextField required fullWidth label="Provider Name" name="providerName" value={formData.providerName} onChange={handleChange} />
                        </Grid>
                        <Grid item xs={12} sm={6}>
                            <TextField required fullWidth label="Policy Number" name="policyNumber" value={formData.policyNumber} onChange={handleChange} />
                        </Grid>
                        <Grid item xs={12} sm={6}>
                            <TextField fullWidth label="Group Number" name="groupNumber" value={formData.groupNumber} onChange={handleChange} />
                        </Grid>
                        <Grid item xs={12}>
                            <TextField required fullWidth type="date" label="Valid Until" name="validUntil" InputLabelProps={{ shrink: true }} value={formData.validUntil} onChange={handleChange} />
                        </Grid>
                        <Grid item xs={12}>
                            <FormControlLabel
                                control={<Switch checked={formData.primary} onChange={handleChange} name="primary" color="primary" />}
                                label="Primary Insurance"
                            />
                        </Grid>
                    </Grid>

                    <Box sx={{ mt: 4, display: 'flex', justifyContent: 'flex-end', gap: 2 }}>
                        <Button variant="outlined" onClick={() => navigate(-1)} disabled={loading}>Cancel</Button>
                        <Button type="submit" variant="contained" color="primary" disabled={loading}>
                            {loading ? 'Adding...' : 'Add Insurance'}
                        </Button>
                    </Box>
                </form>
            </Paper>
        </Box>
    );
};

export default AddInsuranceForm;
