import React, { useState, useEffect } from 'react';
import { Box, Typography, Paper, Grid, Avatar, Button, Divider, LinearProgress, List, ListItem, ListItemAvatar, ListItemText, Chip } from '@mui/material';
import { useNavigate } from 'react-router-dom';
import { useMyContext } from '../../../store/ContextApi';
import { medicalApiService } from '../../services/medicalApiService';
import { motion } from 'framer-motion';
import { 
    CalendarMonth, 
    Science, 
    Article, 
    ArrowForwardIos,
    WarningAmber,
    CheckCircleOutline,
    Schedule
} from '@mui/icons-material';

const ClinicianDashboard = () => {
    const { currentUser } = useMyContext();
    const navigate = useNavigate();
    const [stats, setStats] = useState({ appointments: 8, drafts: 3, labs: 5 });
    
    const [appointments] = useState([
        { id: 1, time: '09:00 AM', patient: 'Amina El Mansouri', mrn: 'MRN-2024-001', type: 'Diabetes Management', status: 'CONFIRMED' },
        { id: 2, time: '10:00 AM', patient: 'Hassan Alaoui', mrn: 'MRN-2024-002', type: 'Annual Physical', status: 'SCHEDULED' },
        { id: 3, time: '11:00 AM', patient: 'Fatima Zahra', mrn: 'MRN-2024-003', type: 'Hypertension Consult', status: 'CONFIRMED' },
    ]);

    const [recentPatients] = useState([
        { name: 'Amina El Mansouri', mrn: 'MRN-2024-001', lastVisit: '2 days ago' },
        { name: 'Youssef Bennis', mrn: 'MRN-2024-004', lastVisit: '5 days ago' },
        { name: 'Hassan Alaoui', mrn: 'MRN-2024-002', lastVisit: '1 week ago' },
    ]);

    // Animations
    const containerVariants = {
        hidden: { opacity: 0 },
        show: { opacity: 1, transition: { staggerChildren: 0.1 } }
    };
    const itemVariants = {
        hidden: { opacity: 0, y: 20 },
        show: { opacity: 1, y: 0 }
    };

    return (
        <Box sx={{ width: '100%' }}>
            <motion.div variants={containerVariants} initial="hidden" animate="show">
                {/* Header Section */}
                <motion.div variants={itemVariants}>
                    <Box sx={{ display: 'flex', alignItems: 'center', mb: 4, gap: 3 }}>
                        <Avatar sx={{ width: 60, height: 60, bgcolor: '#1B2A4A', fontSize: '1.5rem', boxShadow: '0 6px 12px rgba(27,42,74,0.3)' }}>
                            {currentUser?.username?.[0]?.toUpperCase()}
                        </Avatar>
                        <Box>
                            <Typography variant="h5" sx={{ fontWeight: 800, background: 'linear-gradient(45deg, #1B2A4A, #2C4270)', WebkitBackgroundClip: 'text', WebkitTextFillColor: 'transparent' }}>
                                Welcome, Dr. {currentUser?.username}
                            </Typography>
                            <Typography variant="body2" color="text.secondary">
                                Cardiology Department
                            </Typography>
                        </Box>
                    </Box>
                </motion.div>

                {/* Stat Cards */}
                <Grid container spacing={3} sx={{ mb: 4 }}>
                    <Grid item xs={12} md={4}>
                        <motion.div variants={itemVariants} whileHover={{ scale: 1.02 }}>
                            <Paper elevation={0} sx={{ p: 2.5, borderRadius: 3, background: 'linear-gradient(135deg, #E8EDF4 0%, #D6DEE9 100%)', border: '1px solid #B8C5D6', position: 'relative', overflow: 'hidden' }}>
                                <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 1.5 }}>
                                    <Typography variant="body1" sx={{ color: '#1B2A4A', fontWeight: 600 }}>Today's Appts</Typography>
                                    <CalendarMonth sx={{ color: '#1B2A4A', fontSize: 32, opacity: 0.7 }} />
                                </Box>
                                <Typography variant="h4" sx={{ fontWeight: 800, color: '#1B2A4A' }}>{stats.appointments}</Typography>
                                <Typography variant="caption" sx={{ color: '#2C4270', mb: 1.5, display: 'block' }}>2 completed • 6 remaining</Typography>
                                <Button variant="text" size="small" sx={{ color: '#1B2A4A', p: 0, fontSize: '0.75rem' }}>View Schedule <ArrowForwardIos sx={{ fontSize: 10, ml: 0.5 }} /></Button>
                            </Paper>
                        </motion.div>
                    </Grid>
                    
                    <Grid item xs={12} md={4}>
                        <motion.div variants={itemVariants} whileHover={{ scale: 1.02 }}>
                            <Paper elevation={0} sx={{ p: 2.5, borderRadius: 3, background: 'linear-gradient(135deg, #EDE8F4 0%, #DDD4EB 100%)', border: '1px solid #C4B5D8' }}>
                                <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 1.5 }}>
                                    <Typography variant="body1" sx={{ color: '#1B2A4A', fontWeight: 600 }}>Pending Notes</Typography>
                                    <Article sx={{ color: '#1B2A4A', fontSize: 32, opacity: 0.7 }} />
                                </Box>
                                <Typography variant="h4" sx={{ fontWeight: 800, color: '#1B2A4A' }}>{stats.drafts}</Typography>
                                <Typography variant="caption" sx={{ color: '#2C4270', mb: 1.5, display: 'block' }}>3 drafts • 1 requires signature</Typography>
                                <Button variant="text" size="small" sx={{ color: '#1B2A4A', p: 0, fontSize: '0.75rem' }}>Review Notes <ArrowForwardIos sx={{ fontSize: 10, ml: 0.5 }} /></Button>
                            </Paper>
                        </motion.div>
                    </Grid>

                    <Grid item xs={12} md={4}>
                        <motion.div variants={itemVariants} whileHover={{ scale: 1.02 }}>
                            <Paper elevation={0} sx={{ p: 2.5, borderRadius: 3, background: 'linear-gradient(135deg, #E3ECF0 0%, #CFDBDF 100%)', border: '1px solid #B0C4CE' }}>
                                <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 1.5 }}>
                                    <Typography variant="body1" sx={{ color: '#1B2A4A', fontWeight: 600 }}>Lab Results</Typography>
                                    <Science sx={{ color: '#1B2A4A', fontSize: 32, opacity: 0.7 }} />
                                </Box>
                                <Typography variant="h4" sx={{ fontWeight: 800, color: '#1B2A4A' }}>{stats.labs}</Typography>
                                <Typography variant="caption" sx={{ color: '#2C4270', mb: 1.5, display: 'block' }}>5 new • <strong style={{color: '#d32f2f'}}>2 critical</strong></Typography>
                                <Button variant="text" size="small" sx={{ color: '#1B2A4A', p: 0, fontSize: '0.75rem' }}>Review Results <ArrowForwardIos sx={{ fontSize: 10, ml: 0.5 }} /></Button>
                            </Paper>
                        </motion.div>
                    </Grid>
                </Grid>

                <Grid container spacing={4}>
                    {/* Today's Schedule */}
                    <Grid item xs={12} lg={8}>
                        <motion.div variants={itemVariants}>
                            <Paper elevation={3} sx={{ p: 0, borderRadius: 3, overflow: 'hidden' }}>
                                <Box sx={{ p: 2.5, borderBottom: '1px solid #eee', bgcolor: '#fafafa' }}>
                                    <Typography variant="subtitle1" sx={{ fontWeight: 700 }}>Today's Schedule</Typography>
                                </Box>
                                <List disablePadding>
                                    {appointments.map((appt, i) => (
                                        <React.Fragment key={appt.id}>
                                            <ListItem sx={{ py: 3, px: 3, transition: '0.2s', '&:hover': { bgcolor: '#f5f5f5' } }}>
                                                <Box sx={{ width: 100, flexShrink: 0, borderRight: '2px solid #eee', mr: 3, pr: 2 }}>
                                                    <Typography variant="subtitle2" sx={{ fontWeight: 700 }}>{appt.time.split(' ')[0]}</Typography>
                                                    <Typography variant="caption" color="text.secondary">{appt.time.split(' ')[1]}</Typography>
                                                </Box>
                                                <ListItemText 
                                                    primary={<Typography variant="body1" fontWeight={600}>{appt.patient}</Typography>}
                                                    secondary={
                                                        <Box sx={{ mt: 0.5 }}>
                                                            <Typography variant="caption" component="span" sx={{ mr: 2 }}>{appt.mrn}</Typography>
                                                            <Typography variant="caption" component="span" color="text.secondary">{appt.type}</Typography>
                                                        </Box>
                                                    }
                                                />
                                                <Box sx={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-end', gap: 1 }}>
                                                    <Chip 
                                                        label={appt.status} 
                                                        size="small" 
                                                        color={appt.status === 'CONFIRMED' ? 'success' : 'warning'} 
                                                    />
                                                    <Button size="small" variant="outlined" onClick={() => navigate(`/clinician/patients/${appt.mrn}`)}>
                                                        View Chart
                                                    </Button>
                                                </Box>
                                            </ListItem>
                                            {i < appointments.length - 1 && <Divider component="li" />}
                                        </React.Fragment>
                                    ))}
                                </List>
                            </Paper>
                        </motion.div>
                    </Grid>

                    {/* Sidebar: Alerts & Recent */}
                    <Grid item xs={12} lg={4}>
                        <Box sx={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
                            {/* Alerts */}
                            <motion.div variants={itemVariants}>
                                <Paper elevation={3} sx={{ borderRadius: 3, overflow: 'hidden' }}>
                                    <Box sx={{ p: 2, bgcolor: '#E8EDF4', borderBottom: '1px solid #D6DEE9' }}>
                                        <Typography variant="subtitle1" sx={{ fontWeight: 700, display: 'flex', alignItems: 'center', gap: 1 }}>
                                            <WarningAmber sx={{ color: '#1B2A4A' }} /> Tasks & Alerts
                                        </Typography>
                                    </Box>
                                    <List disablePadding>
                                        <ListItem sx={{ py: 2 }}>
                                            <ListItemAvatar><Avatar sx={{ bgcolor: '#ffebee' }}><WarningAmber color="error" fontSize="small" /></Avatar></ListItemAvatar>
                                            <ListItemText primary="2 prescriptions expiring this week" />
                                        </ListItem>
                                        <Divider component="li" />
                                        <ListItem sx={{ py: 2 }}>
                                            <ListItemAvatar><Avatar sx={{ bgcolor: '#e3f2fd' }}><Article color="primary" fontSize="small" /></Avatar></ListItemAvatar>
                                            <ListItemText primary="3 draft notes need signing" />
                                        </ListItem>
                                        <Divider component="li" />
                                        <ListItem sx={{ py: 2 }}>
                                            <ListItemAvatar><Avatar sx={{ bgcolor: '#e8f5e9' }}><Science color="success" fontSize="small" /></Avatar></ListItemAvatar>
                                            <ListItemText primary="5 lab results require review" />
                                        </ListItem>
                                    </List>
                                </Paper>
                            </motion.div>

                            {/* Recent Patients */}
                            <motion.div variants={itemVariants}>
                                <Paper elevation={3} sx={{ borderRadius: 3, overflow: 'hidden' }}>
                                    <Box sx={{ p: 2, borderBottom: '1px solid #eee' }}>
                                        <Typography variant="subtitle1" sx={{ fontWeight: 700, display: 'flex', alignItems: 'center', gap: 1 }}>
                                            <Schedule color="action" /> Recent Patients
                                        </Typography>
                                    </Box>
                                    <List disablePadding>
                                        {recentPatients.map((rp, i) => (
                                            <React.Fragment key={rp.mrn}>
                                                <ListItem button onClick={() => navigate(`/clinician/patients/${rp.mrn}`)} sx={{ py: 2 }}>
                                                    <ListItemAvatar>
                                                        <Avatar>{rp.name[0]}</Avatar>
                                                    </ListItemAvatar>
                                                    <ListItemText 
                                                        primary={<Typography variant="subtitle2" fontWeight="600">{rp.name}</Typography>}
                                                        secondary={`${rp.mrn} • ${rp.lastVisit}`}
                                                    />
                                                </ListItem>
                                                {i < recentPatients.length - 1 && <Divider component="li" variant="inset" />}
                                            </React.Fragment>
                                        ))}
                                    </List>
                                </Paper>
                            </motion.div>
                        </Box>
                    </Grid>
                </Grid>
            </motion.div>
        </Box>
    );
};

export default ClinicianDashboard;
