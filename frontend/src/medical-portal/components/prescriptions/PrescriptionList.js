import React, { useState, useEffect } from 'react';
import { Box, Typography, Button, Paper, Chip, CircularProgress, Alert } from '@mui/material';
import { DataGrid } from '@mui/x-data-grid';
import { Add } from '@mui/icons-material';
import { useNavigate, useParams } from 'react-router-dom';
import { medicalApiService, getCurrentUser } from '../../services/medicalApiService';

const PrescriptionList = ({ isPatientView = false }) => {
    const navigate = useNavigate();
    const { mrn: paramMrn } = useParams();
    const [mrn, setMrn] = useState(paramMrn || null);
    const [rows, setRows] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);

    useEffect(() => {
        const load = async () => {
            setLoading(true);
            setError(null);
            try {
                let resolvedMrn = paramMrn;
                // Patient view: get MRN from their own profile
                if (isPatientView && !paramMrn) {
                    const userInfo = await getCurrentUser();
                    resolvedMrn = userInfo.mrn;
                    setMrn(resolvedMrn);
                }
                const data = await medicalApiService.listPrescriptions(resolvedMrn);
                setRows(data.map(p => ({
                    id: p.id,
                    medication: p.medicationName,
                    dosage: p.dosage,
                    frequency: p.frequency,
                    startDate: p.startDate || '—',
                    endDate: p.endDate || 'Ongoing',
                    status: p.status,
                })));
            } catch (err) {
                setError('Could not load prescriptions.');
            } finally {
                setLoading(false);
            }
        };
        load();
    }, [paramMrn, isPatientView]);

    const columns = [
        { field: 'medication', headerName: 'Medication', width: 200 },
        { field: 'dosage', headerName: 'Dosage', width: 130 },
        { field: 'frequency', headerName: 'Frequency', width: 160 },
        { field: 'startDate', headerName: 'Start', width: 130 },
        { field: 'endDate', headerName: 'End / Duration', width: 140 },
        {
            field: 'status', headerName: 'Status', width: 130,
            renderCell: (params) => (
                <Chip label={params.value} size="small" color={params.value === 'ACTIVE' ? 'success' : 'default'} />
            )
        }
    ];

    return (
        <Box sx={{ width: '100%' }}>
            {!isPatientView && (
                <Button variant="text" onClick={() => navigate(`/clinician/patients/${paramMrn}`)} sx={{ mb: 2 }}>
                    &larr; Back to Profile
                </Button>
            )}

            <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
                <Typography variant="h5" sx={{ fontWeight: 600 }}>Prescriptions</Typography>
                {!isPatientView && (
                    <Button variant="contained" startIcon={<Add />} onClick={() => navigate(`/clinician/patients/${paramMrn}/prescriptions/new`)}>
                        Issue Prescription
                    </Button>
                )}
            </Box>

            {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

            <Paper elevation={0} sx={{ height: 420, width: '100%', border: '1px solid #e0e0e0' }}>
                <DataGrid
                    rows={rows}
                    columns={columns}
                    pageSize={10}
                    rowsPerPageOptions={[10]}
                    disableSelectionOnClick
                    loading={loading}
                />
            </Paper>
        </Box>
    );
};

export default PrescriptionList;
