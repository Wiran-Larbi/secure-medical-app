import React from 'react';
import { Outlet } from 'react-router-dom';
import Navbar from './Navbar';
import Footer from './Footer/Footer';

/**
 * LegacyLayout
 * 
 * Wraps the original app's pages (Landing, Notes, Auth, Admin, etc.)
 * with the existing Navbar and Footer.
 * 
 * Portal routes (/clinician/*, /patient/*) are intentionally excluded 
 * from this layout — they use their own PortalLayout instead.
 */
const LegacyLayout = () => {
    return (
        <>
            <Navbar />
            <Outlet />
            <Footer />
        </>
    );
};

export default LegacyLayout;
