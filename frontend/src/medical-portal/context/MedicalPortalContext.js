import React, { createContext, useContext, useState, useCallback } from 'react';

const MedicalPortalContext = createContext(null);

export const MedicalPortalProvider = ({ children }) => {
    const [currentPatient, setCurrentPatient] = useState(null);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState(null);

    const clearError = useCallback(() => setError(null), []);

    return (
        <MedicalPortalContext.Provider value={{
            currentPatient,
            setCurrentPatient,
            loading,
            setLoading,
            error,
            setError,
            clearError
        }}>
            {children}
        </MedicalPortalContext.Provider>
    );
};

export const useMedicalPortal = () => {
    const context = useContext(MedicalPortalContext);
    if (!context) {
        throw new Error('useMedicalPortal must be used within a MedicalPortalProvider');
    }
    return context;
};
