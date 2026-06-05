import React from "react";
import { BrowserRouter as Router, Route, Routes } from "react-router-dom";
import Login from "./components/Auth/Login";
import Signup from "./components/Auth/Signup";
import AllNotes from "./components/Notes/AllNotes";
import NoteDetails from "./components/Notes/NoteDetails";
import CreateNote from "./components/Notes/CreateNote";
import ProtectedRoute from "./components/ProtectedRoute";
import LandingPage from "./components/LandingPage";
import AccessDenied from "./components/Auth/AccessDenied";
import Admin from "./components/AuditLogs/Admin";
import UserProfile from "./components/Auth/UserProfile";
import ForgotPassword from "./components/Auth/ForgotPassword";
import OAuth2RedirectHandler from "./components/Auth/OAuth2RedirectHandler";
import { Toaster } from "react-hot-toast";
import NotFound from "./components/NotFound";
import ContactPage from "./components/contactPage/ContactPage";
import AboutPage from "./components/aboutPage/AboutPage";
import ResetPassword from "./components/Auth/ResetPassword";
import LegacyLayout from "./components/LegacyLayout";

// Medical Portal
import PortalLayout from "./medical-portal/layouts/PortalLayout";
import PortalEntryPoint from "./medical-portal/components/PortalEntryPoint";
import PatientList from "./medical-portal/components/patients/PatientList";
import PatientDashboard from "./medical-portal/components/dashboard/PatientDashboard";
import PatientProfile from "./medical-portal/components/patients/PatientProfile";
import PatientAccount from "./medical-portal/components/patients/PatientAccount";
import PatientRegistrationForm from "./medical-portal/components/patients/PatientRegistrationForm";
import ClinicalNoteEditor from "./medical-portal/components/notes/ClinicalNoteEditor";
import PrescriptionList from "./medical-portal/components/prescriptions/PrescriptionList";
import IssuePrescriptionForm from "./medical-portal/components/prescriptions/IssuePrescriptionForm";
import AppointmentCalendar from "./medical-portal/components/appointments/AppointmentCalendar";
import ScheduleAppointmentForm from "./medical-portal/components/appointments/ScheduleAppointmentForm";
import ClinicianDashboard from "./medical-portal/components/dashboard/ClinicianDashboard";
import AddDiagnosisForm from "./medical-portal/components/patients/AddDiagnosisForm";
import ConsentManagement from "./medical-portal/components/patients/ConsentManagement";
import AddInsuranceForm from "./medical-portal/components/patients/AddInsuranceForm";
import AssignCareTeamForm from "./medical-portal/components/patients/AssignCareTeamForm";
import PlaceLabOrderForm from "./medical-portal/components/labs/PlaceLabOrderForm";
const App = () => {
  return (
    <Router>
      <Toaster position="bottom-center" reverseOrder={false} />
      <Routes>

        {/* ── Legacy App (with old Navbar + Footer) ─────────────────────── */}
        <Route element={<LegacyLayout />}>
          <Route path="/" element={<LandingPage />} />
          <Route path="/login" element={<Login />} />
          <Route path="/signup" element={<Signup />} />
          <Route path="/forgot-password" element={<ForgotPassword />} />
          <Route path="/reset-password" element={<ResetPassword />} />
          <Route path="/contact" element={<ContactPage />} />
          <Route path="/about" element={<AboutPage />} />
          <Route path="/access-denied" element={<AccessDenied />} />
          <Route path="/oauth2/redirect" element={<OAuth2RedirectHandler />} />
          <Route path="*" element={<NotFound />} />

          <Route
            path="/notes/:id"
            element={<ProtectedRoute><NoteDetails /></ProtectedRoute>}
          />
          <Route
            path="/notes"
            element={<ProtectedRoute><AllNotes /></ProtectedRoute>}
          />
          <Route
            path="/create-note"
            element={<ProtectedRoute><CreateNote /></ProtectedRoute>}
          />
          <Route
            path="/admin/*"
            element={<ProtectedRoute adminPage={true}><Admin /></ProtectedRoute>}
          />
          <Route
            path="/profile"
            element={<ProtectedRoute><UserProfile /></ProtectedRoute>}
          />
        </Route>

        {/* ── Portal Entry Point (no Navbar/Footer) ─────────────────────── */}
        <Route
          path="/portal"
          element={<ProtectedRoute><PortalEntryPoint /></ProtectedRoute>}
        />

        {/* ── Clinician Portal (own layout, no old Navbar/Footer) ────────── */}
        <Route path="/clinician" element={<PortalLayout role="clinician" />}>
          <Route path="dashboard" element={<ClinicianDashboard />} />
          <Route path="patients" element={<PatientList />} />
          <Route path="patients/new" element={<PatientRegistrationForm />} />
          <Route path="patients/:mrn" element={<PatientProfile />} />
          <Route path="patients/:mrn/diagnoses/new" element={<AddDiagnosisForm />} />
          <Route path="patients/:mrn/consents" element={<ConsentManagement />} />
          <Route path="patients/:mrn/notes/new" element={<ClinicalNoteEditor />} />
          <Route path="patients/:mrn/notes/:id/edit" element={<ClinicalNoteEditor />} />
          <Route path="patients/:mrn/prescriptions" element={<PrescriptionList isPatientView={false} />} />
          <Route path="patients/:mrn/prescriptions/new" element={<IssuePrescriptionForm />} />
          <Route path="patients/:mrn/insurance/new" element={<AddInsuranceForm />} />
          <Route path="patients/:mrn/care-team/new" element={<AssignCareTeamForm />} />
          <Route path="patients/:mrn/labs/new" element={<PlaceLabOrderForm />} />
          <Route path="appointments" element={<AppointmentCalendar role="clinician" />} />
          <Route path="appointments/new" element={<ScheduleAppointmentForm />} />
        </Route>

        {/* ── Patient Portal (own layout, no old Navbar/Footer) ─────────── */}
        <Route path="/patient" element={<PortalLayout role="patient" />}>
          <Route path="dashboard" element={<PatientDashboard />} />
          <Route path="appointments" element={<AppointmentCalendar role="patient" />} />
          <Route path="appointments/new" element={<ScheduleAppointmentForm />} />
          <Route path="prescriptions" element={<PrescriptionList isPatientView={true} />} />
          <Route path="account" element={<PatientAccount />} />
        </Route>

      </Routes>
    </Router>
  );
};

export default App;
