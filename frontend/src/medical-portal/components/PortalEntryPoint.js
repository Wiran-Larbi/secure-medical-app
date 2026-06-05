import React from 'react';
import { Navigate } from 'react-router-dom';
import { useMyContext } from '../../store/ContextApi';

/**
 * PortalEntryPoint
 * 
 * Smart redirect that reads the authenticated user's roles from context
 * and navigates them to the correct portal view:
 *   - ROLE_ADMIN     → /admin/users  (existing admin panel)
 *   - ROLE_CLINICIAN → /clinician/patients
 *   - ROLE_USER      → /patient/dashboard (default patient portal)
 * 
 * This is a pure extension — no existing component is modified.
 */
const PortalEntryPoint = () => {
    const { currentUser, isAdmin, isAuthenticated } = useMyContext();

    if (!isAuthenticated) {
        return <Navigate to="/login" replace />;
    }

    const roles = currentUser?.roles || [];

    if (isAdmin || roles.includes('ROLE_ADMIN')) {
        return <Navigate to="/admin/users" replace />;
    }

    if (roles.includes('ROLE_CLINICIAN')) {
        return <Navigate to="/clinician/patients" replace />;
    }

    // Default: ROLE_USER → patient portal
    return <Navigate to="/patient/dashboard" replace />;
};

export default PortalEntryPoint;
