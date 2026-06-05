import React from 'react';
import { Box, Typography, Button, Paper, List, ListItem, ListItemText, Divider } from '@mui/material';
import { Add, Event } from '@mui/icons-material';
import { useNavigate } from 'react-router-dom';

const AppointmentCalendar = ({ role = 'clinician' }) => {
    const navigate = useNavigate();

    const appointments = [
        { id: 1, patient: 'Amina El Mansouri', date: '2026-06-15', time: '09:00 AM', type: 'Follow-up' },
        { id: 2, patient: 'Hassan Alaoui', date: '2026-06-15', time: '10:30 AM', type: 'Consultation' },
        { id: 3, patient: 'Youssef Bennis', date: '2026-06-16', time: '14:00 PM', type: 'Routine Checkup' },
    ];

    return (
        <Box sx={{ width: '100%', maxWidth: 1000, margin: '0 auto' }}>
            <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 3 }}>
                <Typography variant="h4" sx={{ fontWeight: 600 }}>Appointments</Typography>
                <Button 
                    variant="contained" 
                    startIcon={<Add />}
                    onClick={() => navigate(`/${role}/appointments/new`)}
                >
                    Schedule Appointment
                </Button>
            </Box>

            <Paper elevation={0} sx={{ p: 3, borderRadius: 2, border: '1px solid #e0e0e0' }}>
                <Typography variant="h6" sx={{ mb: 2 }}>Upcoming</Typography>
                <List>
                    {appointments.map((app, index) => (
                        <React.Fragment key={app.id}>
                            <ListItem alignItems="flex-start" sx={{ py: 2 }}>
                                <Box sx={{ mr: 2, display: 'flex', flexDirection: 'column', alignItems: 'center', bgcolor: '#f0f7ff', p: 1, borderRadius: 1, minWidth: 80 }}>
                                    <Event color="primary" />
                                    <Typography variant="caption" sx={{ fontWeight: 'bold' }}>{app.date.substring(5)}</Typography>
                                    <Typography variant="caption">{app.time}</Typography>
                                </Box>
                                <ListItemText
                                    primary={<Typography variant="subtitle1" fontWeight="600">{app.patient}</Typography>}
                                    secondary={app.type}
                                />
                                <Button variant="outlined" size="small">Reschedule</Button>
                            </ListItem>
                            {index < appointments.length - 1 && <Divider component="li" />}
                        </React.Fragment>
                    ))}
                </List>
            </Paper>
        </Box>
    );
};

export default AppointmentCalendar;
