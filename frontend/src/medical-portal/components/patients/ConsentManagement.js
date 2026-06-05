import React, { useState, useEffect } from 'react';
import { Box, Typography, Paper, Button, Chip, Dialog, DialogTitle, DialogContent, DialogActions, TextField, MenuItem, Grid, Divider, CircularProgress } from '@mui/material';
import { useParams, useNavigate } from 'react-router-dom';
import { medicalApiService } from '../../services/medicalApiService';
import toast from 'react-hot-toast';
import moment from 'moment';
import { motion } from 'framer-motion';
import { Security, Gavel, AssignmentTurnedIn, EditOff, CheckCircle } from '@mui/icons-material';

const consentTypes = ['TREATMENT', 'DATA_SHARING', 'RESEARCH', 'MARKETING'];

const ConsentManagement = () => {
    const { mrn } = useParams();
    const navigate = useNavigate();
    const [consents, setConsents] = useState([]);
    const [loading, setLoading] = useState(true);
    const [openDialog, setOpenDialog] = useState(false);
    
    const [formData, setFormData] = useState({
        type: 'TREATMENT',
        granted: true,
        witness: ''
    });

    const loadConsents = async () => {
        try {
            setLoading(true);
            const data = await medicalApiService.listConsents(mrn);
            setConsents(data);
        } catch (error) {
            console.error("Failed to load consents", error);
            toast.error("Could not load consents");
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        loadConsents();
    }, [mrn]);

    const handleRecordSubmit = async () => {
        try {
            await medicalApiService.recordConsent(mrn, formData);
            toast.success("Consent recorded successfully");
            setOpenDialog(false);
            setFormData({ type: 'TREATMENT', granted: true, witness: '' });
            loadConsents();
        } catch (error) {
            console.error(error);
            toast.error("Failed to record consent");
        }
    };

    const handleRevoke = async (id) => {
        const reason = window.prompt("Reason for revocation?");
        if (reason) {
            try {
                await medicalApiService.revokeConsent(mrn, id, { revocationReason: reason });
                toast.success("Consent revoked");
                loadConsents();
            } catch (error) {
                console.error(error);
                toast.error("Failed to revoke consent");
            }
        }
    };

    const activeConsents = consents.filter(c => !c.revokedAt);
    const revokedConsents = consents.filter(c => c.revokedAt);

    const getIconForType = (type) => {
        switch (type) {
            case 'TREATMENT': return <AssignmentTurnedIn color="primary" />;
            case 'DATA_SHARING': return <Security color="secondary" />;
            case 'RESEARCH': return <CheckCircle color="success" />;
            case 'MARKETING': return <Gavel color="warning" />;
            default: return <AssignmentTurnedIn />;
        }
    };

    return (
        <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} transition={{ duration: 0.5 }}>
            <Box sx={{ width: '100%', maxWidth: 900, margin: '0 auto', py: 4 }}>
                <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
                    <Button variant="text" onClick={() => navigate(`/clinician/patients/${mrn}`)}>
                        &larr; Back to Patient Profile
                    </Button>
                    <Button 
                        variant="contained" 
                        color="primary"
                        onClick={() => setOpenDialog(true)}
                        sx={{ borderRadius: 2, px: 3, py: 1, boxShadow: 3 }}
                    >
                        + Record Consent
                    </Button>
                </Box>

                <Paper elevation={0} sx={{ p: 4, borderRadius: 4, border: '1px solid #eee', background: 'linear-gradient(145deg, #ffffff, #f9f9f9)' }}>
                    <Typography variant="h4" sx={{ mb: 1, fontWeight: 800 }}>Consent Management</Typography>
                    <Typography variant="subtitle1" color="text.secondary" sx={{ mb: 4 }}>
                        HIPAA-compliant append-only consent records for MRN: {mrn}
                    </Typography>

                    {loading ? (
                        <Box sx={{ display: 'flex', justifyContent: 'center', p: 5 }}>
                            <CircularProgress />
                        </Box>
                    ) : (
                        <Grid container spacing={4}>
                            <Grid item xs={12}>
                                <Typography variant="h6" sx={{ mb: 2, fontWeight: 700, color: '#2e7d32' }}>
                                    Active Consents ({activeConsents.length})
                                </Typography>
                                {activeConsents.length === 0 && <Typography color="text.secondary">No active consents found.</Typography>}
                                <Grid container spacing={2}>
                                    {activeConsents.map(consent => (
                                        <Grid item xs={12} sm={6} key={consent.consentId}>
                                            <Paper elevation={2} sx={{ p: 3, borderRadius: 3, transition: '0.3s', '&:hover': { transform: 'translateY(-3px)', boxShadow: 4 } }}>
                                                <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', mb: 2 }}>
                                                    <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                                                        {getIconForType(consent.type)}
                                                        <Typography variant="h6" sx={{ fontWeight: 600 }}>
                                                            {consent.type}
                                                        </Typography>
                                                    </Box>
                                                    <Chip label={consent.granted ? "GRANTED" : "DECLINED"} color={consent.granted ? "success" : "error"} size="small" />
                                                </Box>
                                                <Typography variant="body2" sx={{ mb: 1 }}>
                                                    <strong>Recorded on:</strong> {moment(consent.grantedAt).format('MMM D, YYYY h:mm A')}
                                                </Typography>
                                                <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
                                                    <strong>Witness:</strong> {consent.witness || 'N/A'}
                                                </Typography>
                                                <Button size="small" variant="outlined" color="error" fullWidth onClick={() => handleRevoke(consent.consentId)}>
                                                    Revoke Consent
                                                </Button>
                                            </Paper>
                                        </Grid>
                                    ))}
                                </Grid>
                            </Grid>

                            <Grid item xs={12}>
                                <Divider sx={{ my: 2 }} />
                                <Typography variant="h6" sx={{ mb: 2, fontWeight: 700, color: '#d32f2f', mt: 3 }}>
                                    Revoked Consents ({revokedConsents.length})
                                </Typography>
                                {revokedConsents.length === 0 && <Typography color="text.secondary">No revoked consents found.</Typography>}
                                <ListRevoked consents={revokedConsents} getIconForType={getIconForType} />
                            </Grid>
                        </Grid>
                    )}
                </Paper>
            </Box>

            {/* Record Consent Dialog */}
            <Dialog open={openDialog} onClose={() => setOpenDialog(false)} maxWidth="sm" fullWidth PaperProps={{ sx: { borderRadius: 3 } }}>
                <DialogTitle sx={{ fontWeight: 700 }}>Record Patient Consent</DialogTitle>
                <DialogContent dividers>
                    <Box sx={{ display: 'flex', flexDirection: 'column', gap: 3, mt: 1 }}>
                        <TextField
                            select
                            fullWidth
                            label="Consent Type"
                            value={formData.type}
                            onChange={(e) => setFormData({ ...formData, type: e.target.value })}
                        >
                            {consentTypes.map(type => (
                                <MenuItem key={type} value={type}>{type}</MenuItem>
                            ))}
                        </TextField>

                        <TextField
                            select
                            fullWidth
                            label="Decision"
                            value={formData.granted ? 'GRANTED' : 'DECLINED'}
                            onChange={(e) => setFormData({ ...formData, granted: e.target.value === 'GRANTED' })}
                        >
                            <MenuItem value="GRANTED">Patient Grants Consent</MenuItem>
                            <MenuItem value="DECLINED">Patient Declines Consent</MenuItem>
                        </TextField>

                        <TextField
                            fullWidth
                            label="Witness Name (Optional)"
                            value={formData.witness}
                            onChange={(e) => setFormData({ ...formData, witness: e.target.value })}
                            placeholder="e.g. Dr. John Doe or Nurse Salma"
                        />

                        <Box sx={{ p: 2, bgcolor: '#fff3cd', borderRadius: 2, color: '#856404' }}>
                            <Typography variant="body2" sx={{ fontWeight: 600, display: 'flex', alignItems: 'center', gap: 1 }}>
                                <EditOff fontSize="small" /> Append-Only Record
                            </Typography>
                            <Typography variant="caption">
                                For HIPAA compliance, once recorded, this consent cannot be deleted, only revoked later.
                            </Typography>
                        </Box>
                    </Box>
                </DialogContent>
                <DialogActions sx={{ p: 3 }}>
                    <Button onClick={() => setOpenDialog(false)} color="inherit">Cancel</Button>
                    <Button onClick={handleRecordSubmit} variant="contained" color="primary" sx={{ px: 4, borderRadius: 2 }}>
                        Record
                    </Button>
                </DialogActions>
            </Dialog>
        </motion.div>
    );
};

const ListRevoked = ({ consents, getIconForType }) => (
    <Grid container spacing={2}>
        {consents.map(consent => (
            <Grid item xs={12} sm={6} key={consent.consentId}>
                <Paper elevation={0} sx={{ p: 2, borderRadius: 3, border: '1px solid #ffcdd2', bgcolor: '#fffafa', opacity: 0.8 }}>
                    <Box sx={{ display: 'flex', justifyContent: 'space-between', mb: 1 }}>
                        <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, filter: 'grayscale(1)' }}>
                            {getIconForType(consent.type)}
                            <Typography variant="subtitle1" sx={{ fontWeight: 600 }}>{consent.type}</Typography>
                        </Box>
                        <Chip label="REVOKED" size="small" sx={{ bgcolor: '#ffebee', color: '#c62828' }} />
                    </Box>
                    <Typography variant="caption" display="block">
                        <strong>Originally Granted:</strong> {moment(consent.grantedAt).format('MMM D, YYYY')}
                    </Typography>
                    <Typography variant="caption" display="block" color="error">
                        <strong>Revoked On:</strong> {moment(consent.revokedAt).format('MMM D, YYYY h:mm A')}
                    </Typography>
                </Paper>
            </Grid>
        ))}
    </Grid>
);

export default ConsentManagement;
