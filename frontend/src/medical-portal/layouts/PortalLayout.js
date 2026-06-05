import React from 'react';
import {
    Box, AppBar, Toolbar, Typography, Drawer, List, ListItemButton,
    ListItemIcon, ListItemText, Divider, CssBaseline, Avatar, Tooltip, IconButton
} from '@mui/material';
import {
    Dashboard, People, LocalHospital, CalendarMonth,
    ExitToApp, MedicalServices, Science, ArrowBack, Person
} from '@mui/icons-material';
import { Outlet, useNavigate, useLocation } from 'react-router-dom';
import { useMyContext } from '../../store/ContextApi';

const drawerWidth = 250;

const PortalLayout = ({ role = 'clinician' }) => {
    const navigate = useNavigate();
    const location = useLocation();
    const { currentUser, logout } = useMyContext();

    const clinicianMenuItems = [
        { text: 'Patients', icon: <People />, path: '/clinician/patients' },
        { text: 'Appointments', icon: <CalendarMonth />, path: '/clinician/appointments' },
    ];

    const patientMenuItems = [
        { text: 'Dashboard', icon: <Dashboard />, path: '/patient/dashboard' },
        { text: 'Appointments', icon: <CalendarMonth />, path: '/patient/appointments' },
        { text: 'Prescriptions', icon: <LocalHospital />, path: '/patient/prescriptions' },
        { text: 'Account', icon: <Person />, path: '/patient/account' },
    ];

    const menuItems = role === 'clinician' ? clinicianMenuItems : patientMenuItems;

    const portalTitle = role === 'clinician' ? 'Clinician Portal' : 'Patient Portal';
    const portalColor = '#1B2A4A';

    const handleLogout = async () => {
        await logout();
        navigate('/login');
    };

    return (
        <Box sx={{ display: 'flex', minHeight: '100vh' }}>
            <CssBaseline />

            {/* Top AppBar */}
            <AppBar
                position="fixed"
                elevation={1}
                sx={{
                    zIndex: (theme) => theme.zIndex.drawer + 1,
                    backgroundColor: portalColor,
                }}
            >
                <Toolbar sx={{ justifyContent: 'space-between' }}>
                    <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5 }}>
                        <MedicalServices sx={{ fontSize: 22 }} />
                        <Box>
                            <Typography variant="subtitle1" fontWeight="700" lineHeight={1.2}>
                                Secure Medical Records
                            </Typography>
                            <Typography variant="caption" sx={{ opacity: 0.8, fontSize: '0.65rem' }}>
                                {portalTitle}
                            </Typography>
                        </Box>
                    </Box>
                    <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                        <Tooltip title="Back to main site">
                            <IconButton color="inherit" onClick={() => navigate('/')}>
                                <ArrowBack />
                            </IconButton>
                        </Tooltip>
                        <Avatar sx={{ width: 30, height: 30, bgcolor: 'rgba(255,255,255,0.25)', fontSize: '0.75rem' }}>
                            {currentUser?.username?.[0]?.toUpperCase() || 'U'}
                        </Avatar>
                        <Typography variant="caption" sx={{ mr: 1 }}>
                            {currentUser?.username || ''}
                        </Typography>
                        <Tooltip title="Logout">
                            <IconButton color="inherit" onClick={handleLogout}>
                                <ExitToApp />
                            </IconButton>
                        </Tooltip>
                    </Box>
                </Toolbar>
            </AppBar>

            {/* Sidebar Drawer */}
            <Drawer
                variant="permanent"
                sx={{
                    width: drawerWidth,
                    flexShrink: 0,
                    [`& .MuiDrawer-paper`]: {
                        width: drawerWidth,
                        boxSizing: 'border-box',
                        borderRight: '1px solid #e0e0e0',
                        backgroundColor: '#fafafa',
                    },
                }}
            >
                <Toolbar /> {/* Push content below AppBar */}
                <Box sx={{ overflow: 'auto', py: 2 }}>
                    <Typography
                        variant="overline"
                        sx={{ px: 2, color: 'text.secondary', fontWeight: 600, fontSize: '0.65rem' }}
                    >
                        Navigation
                    </Typography>
                    <List sx={{ mt: 0.5 }}>
                        {menuItems.map((item) => {
                            const isActive = location.pathname.startsWith(item.path);
                            return (
                                <ListItemButton
                                    key={item.text}
                                    onClick={() => navigate(item.path)}
                                    selected={isActive}
                                    sx={{
                                        mx: 1,
                                        borderRadius: 2,
                                        mb: 0.5,
                                        '&.Mui-selected': {
                                            backgroundColor: '#E8EDF4',
                                            '&:hover': {
                                                backgroundColor: '#D6DEE9',
                                            },
                                        },
                                    }}
                                >
                                    <ListItemIcon
                                        sx={{
                                            color: isActive ? portalColor : 'text.secondary',
                                            minWidth: 40,
                                        }}
                                    >
                                        {item.icon}
                                    </ListItemIcon>
                                    <ListItemText
                                        primary={item.text}
                                        primaryTypographyProps={{
                                            fontWeight: isActive ? 600 : 400,
                                            color: isActive ? portalColor : 'text.primary',
                                            fontSize: '0.82rem',
                                        }}
                                    />
                                </ListItemButton>
                            );
                        })}
                    </List>

                    <Divider sx={{ my: 2, mx: 2 }} />

                    <List>
                        <ListItemButton
                            onClick={handleLogout}
                            sx={{ mx: 1, borderRadius: 2, color: 'error.main' }}
                        >
                            <ListItemIcon sx={{ color: 'error.main', minWidth: 40 }}>
                                <ExitToApp />
                            </ListItemIcon>
                            <ListItemText
                                primary="Logout"
                                primaryTypographyProps={{ color: 'error.main', fontSize: '0.82rem' }}
                            />
                        </ListItemButton>
                    </List>
                </Box>
            </Drawer>

            {/* Main Content Area */}
            <Box
                component="main"
                sx={{
                    flexGrow: 1,
                    p: 3,
                    backgroundColor: '#f5f7fa',
                    minHeight: '100vh',
                }}
            >
                <Toolbar /> {/* Push content below AppBar */}
                <Outlet />
            </Box>
        </Box>
    );
};

export default PortalLayout;
