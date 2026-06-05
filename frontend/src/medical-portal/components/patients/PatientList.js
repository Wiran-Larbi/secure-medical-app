import React, { useState, useEffect } from 'react';
import { Box, Typography, Button, TextField, FormControl, InputLabel, Select, MenuItem, Paper, Chip } from '@mui/material';
import { DataGrid } from '@mui/x-data-grid';
import { Add, Search } from '@mui/icons-material';
import { useNavigate } from 'react-router-dom';
import { medicalApiService } from '../../services/medicalApiService';
// Using mock data for demo purposes if backend isn't connected yet, but we'll wire it for real data as requested.

const PatientList = () => {
    const navigate = useNavigate();
    const [patients, setPatients] = useState([
        // Mock data to match spec
        { id: 1, mrn: 'MRN-2026-001', name: 'Amina El Mansouri', dob: '1988-04-17', status: 'ACTIVE' },
        { id: 2, mrn: 'MRN-2026-002', name: 'Hassan Alaoui', dob: '1975-11-23', status: 'ACTIVE' },
        { id: 3, mrn: 'MRN-2026-003', name: 'Fatima Zahra', dob: '1992-06-08', status: 'INACTIVE' },
        { id: 4, mrn: 'MRN-2026-004', name: 'Youssef Bennis', dob: '1980-02-14', status: 'ACTIVE' },
    ]);
    const [searchQuery, setSearchQuery] = useState('');
    const [statusFilter, setStatusFilter] = useState('ALL');

    // In a real scenario, we'd fetch this from the backend:
    // useEffect(() => {
    //    // Fetch logic using medicalApiService
    // }, []);

    const columns = [
        { field: 'mrn', headerName: 'MRN', width: 150 },
        { field: 'name', headerName: 'Name', width: 250 },
        { field: 'dob', headerName: 'DOB', width: 150 },
        { 
            field: 'status', 
            headerName: 'Status', 
            width: 150,
            renderCell: (params) => {
                const isActive = params.value === 'ACTIVE';
                return (
                    <Chip 
                        label={params.value} 
                        size="small"
                        sx={{ 
                            bgcolor: isActive ? '#e8f5e9' : '#f5f5f5', 
                            color: isActive ? '#4CAF50' : '#9E9E9E',
                            fontWeight: 'bold'
                        }} 
                    />
                );
            }
        }
    ];

    const filteredPatients = patients.filter(p => {
        const matchesSearch = p.name.toLowerCase().includes(searchQuery.toLowerCase()) || p.mrn.toLowerCase().includes(searchQuery.toLowerCase());
        const matchesStatus = statusFilter === 'ALL' || p.status === statusFilter;
        return matchesSearch && matchesStatus;
    });

    return (
        <Box sx={{ width: '100%' }}>
            <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
                <Typography variant="h5" component="h1" sx={{ fontWeight: 600, color: '#1B2A4A' }}>
                    Patients
                </Typography>
                <Button 
                    variant="contained" 
                    startIcon={<Add />}
                    onClick={() => navigate('/clinician/patients/new')}
                    sx={{ bgcolor: '#1B2A4A', '&:hover': { bgcolor: '#2C4270' } }}
                >
                    New Patient
                </Button>
            </Box>

            <Paper elevation={0} sx={{ p: 3, mb: 3, borderRadius: 2, border: '1px solid #e0e0e0' }}>
                <Box sx={{ display: 'flex', gap: 2, mb: 3 }}>
                    <TextField
                        size="small"
                        placeholder="Search MRN or Name..."
                        value={searchQuery}
                        onChange={(e) => setSearchQuery(e.target.value)}
                        InputProps={{
                            startAdornment: <Search sx={{ color: 'text.secondary', mr: 1 }} />
                        }}
                        sx={{ flexGrow: 1 }}
                    />
                    <FormControl size="small" sx={{ minWidth: 150 }}>
                        <InputLabel>Status</InputLabel>
                        <Select
                            value={statusFilter}
                            label="Status"
                            onChange={(e) => setStatusFilter(e.target.value)}
                        >
                            <MenuItem value="ALL">All Statuses</MenuItem>
                            <MenuItem value="ACTIVE">Active</MenuItem>
                            <MenuItem value="INACTIVE">Inactive</MenuItem>
                        </Select>
                    </FormControl>
                </Box>

                <div style={{ height: 400, width: '100%' }}>
                    <DataGrid
                        rows={filteredPatients}
                        columns={columns}
                        pageSize={10}
                        rowsPerPageOptions={[10, 25, 50]}
                        disableSelectionOnClick
                        onRowClick={(params) => navigate(`/clinician/patients/${params.row.mrn}`)}
                        sx={{
                            border: 'none',
                            '& .MuiDataGrid-cell:hover': {
                                cursor: 'pointer',
                            },
                        }}
                    />
                </div>
            </Paper>
        </Box>
    );
};

export default PatientList;
