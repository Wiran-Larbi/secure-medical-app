import React, { useState } from 'react';
import { Box, Typography, Paper, TextField, Button, Grid, MenuItem, Switch, FormControlLabel } from '@mui/material';
import { useParams, useNavigate } from 'react-router-dom';
import { medicalApiService } from '../../services/medicalApiService';
import toast from 'react-hot-toast';
import { motion } from 'framer-motion';

const diagnosisTypes = ['PRIMARY', 'SECONDARY', 'CHRONIC', 'DIFFERENTIAL'];

// Some common ICD-10 codes for the demo
const commonIcdCodes = [
    { code: 'E11.9', desc: 'Type 2 diabetes mellitus without complications' },
    { code: 'I10', desc: 'Essential (primary) hypertension' },
    { code: 'J45.909', desc: 'Unspecified asthma, uncomplicated' },
    { code: 'E78.5', desc: 'Hyperlipidemia, unspecified' },
];

const AddDiagnosisForm = () => {
    const { mrn } = useParams();
    const navigate = useNavigate();
    
    const [formData, setFormData] = useState({
        icdCode: '',
        description: '',
        type: 'PRIMARY',
        diagnosedOn: new Date().toISOString().split('T')[0],
        active: true
    });
    const [loading, setLoading] = useState(false);

    const handleChange = (e) => {
        const { name, value, checked, type } = e.target;
        
        if (name === 'icdCode') {
            // Auto-fill description if matched
            const matched = commonIcdCodes.find(c => c.code === value);
            setFormData(prev => ({
                ...prev,
                icdCode: value,
                description: matched ? matched.desc : prev.description
            }));
        } else {
            setFormData(prev => ({
                ...prev,
                [name]: type === 'checkbox' ? checked : value
            }));
        }
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        setLoading(true);
        try {
            await medicalApiService.addDiagnosis(mrn, formData);
            toast.success('Diagnosis added successfully');
            navigate(`/clinician/patients/${mrn}`);
        } catch (error) {
            console.error(error);
            toast.error('Failed to add diagnosis. Please try again.');
        } finally {
            setLoading(false);
        }
    };

    return (
        <motion.div initial={{ opacity: 0, y: 10 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.3 }}>
            <Box sx={{ width: '100%', maxWidth: 700, margin: '0 auto', py: 4 }}>
                <Button variant="text" onClick={() => navigate(`/clinician/patients/${mrn}`)} sx={{ mb: 2 }}>
                    &larr; Back to Patient Profile
                </Button>
                
                <Paper elevation={3} sx={{ p: { xs: 3, md: 5 }, borderRadius: 3, border: '1px solid #e0e0e0', boxShadow: '0 10px 40px rgba(0,0,0,0.05)' }}>
                    <Typography variant="h4" sx={{ mb: 1, fontWeight: 700, color: '#1a1a1a' }}>Add Diagnosis</Typography>
                    <Typography variant="subtitle1" color="text.secondary" sx={{ mb: 4 }}>
                        Record a new diagnosis for MRN: {mrn}
                    </Typography>
                    
                    <form onSubmit={handleSubmit}>
                        <Grid container spacing={3}>
                            <Grid item xs={12} sm={4}>
                                <TextField 
                                    required 
                                    fullWidth 
                                    label="ICD-10 Code" 
                                    name="icdCode" 
                                    value={formData.icdCode} 
                                    onChange={handleChange}
                                    helperText="e.g. E11.9, I10"
                                />
                            </Grid>
                            <Grid item xs={12} sm={8}>
                                <TextField 
                                    required 
                                    fullWidth 
                                    label="Description" 
                                    name="description" 
                                    value={formData.description} 
                                    onChange={handleChange} 
                                />
                            </Grid>
                            
                            <Grid item xs={12} sm={6}>
                                <TextField 
                                    required 
                                    fullWidth 
                                    select 
                                    label="Diagnosis Type" 
                                    name="type" 
                                    value={formData.type} 
                                    onChange={handleChange}
                                >
                                    {diagnosisTypes.map(t => (
                                        <MenuItem key={t} value={t}>{t}</MenuItem>
                                    ))}
                                </TextField>
                            </Grid>
                            
                            <Grid item xs={12} sm={6}>
                                <TextField 
                                    required 
                                    fullWidth 
                                    type="date" 
                                    label="Diagnosed On" 
                                    name="diagnosedOn" 
                                    InputLabelProps={{ shrink: true }} 
                                    value={formData.diagnosedOn} 
                                    onChange={handleChange} 
                                />
                            </Grid>
                            
                            <Grid item xs={12}>
                                <FormControlLabel
                                    control={<Switch checked={formData.active} onChange={handleChange} name="active" color="primary" />}
                                    label={formData.active ? "Active Diagnosis" : "Inactive Diagnosis"}
                                />
                            </Grid>
                        </Grid>

                        <Box sx={{ mt: 5, display: 'flex', justifyContent: 'flex-end', gap: 2 }}>
                            <Button 
                                variant="outlined" 
                                size="large"
                                onClick={() => navigate(`/clinician/patients/${mrn}`)}
                                sx={{ borderRadius: 2 }}
                            >
                                Cancel
                            </Button>
                            <Button 
                                type="submit" 
                                variant="contained" 
                                size="large"
                                disabled={loading}
                                sx={{ 
                                    borderRadius: 2, 
                                    px: 4, 
                                    background: 'linear-gradient(45deg, #2196F3 30%, #21CBF3 90%)',
                                    boxShadow: '0 3px 5px 2px rgba(33, 203, 243, .3)'
                                }}
                            >
                                {loading ? 'Saving...' : 'Add Diagnosis'}
                            </Button>
                        </Box>
                    </form>
                </Paper>
            </Box>
        </motion.div>
    );
};

export default AddDiagnosisForm;
