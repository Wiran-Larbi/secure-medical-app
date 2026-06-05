import { Navigate } from "react-router-dom";
import { useMyContext } from "../store/ContextApi";

const ProtectedRoute = ({ children, adminPage }) => {
  // Access isAuthenticated, isAdmin, and isLoading from context
  const { isAuthenticated, isAdmin, isLoading } = useMyContext();

  // Don't redirect while silent refresh is still running
  if (isLoading) {
    return null; // or return <Spinner /> if you have one
  }

  // Navigate to login page for unauthenticated users
  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  // Navigate to access-denied page if a user tries to access the admin page
  if (adminPage && !isAdmin) {
    return <Navigate to="/access-denied" replace />;
  }

  return children;
};

export default ProtectedRoute;
