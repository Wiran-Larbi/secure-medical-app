import React from 'react';
import { Box, Typography, Button, Paper, Chip } from '@mui/material';
import { DataGrid } from '@mui/x-data-grid';
import { Add } from '@mui/icons-material';

const LabOrdersList = ({ mrn }) => {
    const columns = [
        { field: 'testName', headerName: 'Test Name', width: 250 },
        { field: 'orderedBy', headerName: 'Ordered By', width: 200 },
        { field: 'orderDate', headerName: 'Order Date', width: 150 },
        { 
            field: 'status', 
            headerName: 'Status', 
            width: 150,
            renderCell: (params) => {
                const colors = {
                    'PENDING': 'warning',
                    'COMPLETED': 'success',
                    'CANCELLED': 'error'
                };
                return <Chip label={params.value} size="small" color={colors[params.value] || 'default'} />;
            }
        },
        { 
            field: 'action', 
            headerName: 'Action', 
            width: 150,
            renderCell: (params) => (
                <Button size="small" disabled={params.row.status !== 'COMPLETED'}>
                    View Results
                </Button>
            )
        }
    ];

    const rows = [
        { id: 1, testName: 'Complete Blood Count (CBC)', orderedBy: 'Dr. Nadia Bennani', orderDate: '2026-06-01', status: 'COMPLETED' },
        { id: 2, testName: 'Hemoglobin A1c (HbA1c)', orderedBy: 'Dr. Ahmed Hassan', orderDate: '2026-06-02', status: 'PENDING' },
    ];

    return (
        <Box sx={{ width: '100%' }}>
            <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 2 }}>
                <Typography variant="h6">Lab Orders</Typography>
                <Button variant="outlined" startIcon={<Add />} size="small">
                    New Order
                </Button>
            </Box>

            <Paper elevation={0} sx={{ height: 300, width: '100%', border: '1px solid #e0e0e0' }}>
                <DataGrid
                    rows={rows}
                    columns={columns}
                    pageSize={5}
                    rowsPerPageOptions={[5]}
                    disableSelectionOnClick
                />
            </Paper>
        </Box>
    );
};

export default LabOrdersList;
