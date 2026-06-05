import { useEffect } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { jwtDecode } from 'jwt-decode';
import { useMyContext } from "../../store/ContextApi";
import { setAccessToken } from "../../services/api";
import api from "../../services/api";
import toast from "react-hot-toast";

const OAuth2RedirectHandler = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const { setCurrentUser, setIsAdmin } = useMyContext();

  useEffect(() => {
    const handleOAuthRedirect = async () => {
      const params = new URLSearchParams(location.search);
      const token = params.get('token');
      console.log("OAuth2RedirectHandler: Token received:", !!token);

      if (!token) {
        console.log("No token in URL, redirecting to login");
        navigate('/login', { replace: true });
        return;
      }

      try {
        // 1. Decode and validate the token
        const decodedToken = jwtDecode(token);
        console.log("Token decoded successfully for user:", decodedToken.sub);

        // 2. Store access token in memory
        setAccessToken(token);
        console.log("✅ Access token stored in memory");

        // 3. Call backend to establish session and get refresh token cookie
        // The backend should set the refresh token cookie when this endpoint is called
        // with a valid OAuth access token
        try {
          const { data } = await api.get("/auth/user");
          console.log("User session established:", data.username);
          
          // 4. Update context with user data from backend
          setCurrentUser(data);
          setIsAdmin(data.roles?.includes('ROLE_ADMIN') || false);
          
          toast.success(`Welcome back, ${data.username}!`);
          
          // 5. Navigate to notes page
          setTimeout(() => {
            navigate('/notes', { replace: true });
          }, 100);
          
        } catch (apiError) {
          console.error('Failed to establish session:', apiError);
          
          // Fallback: use decoded token data if backend call fails
          // This means refresh token might not be set, but at least user can access the app
          const user = {
            username: decodedToken.sub,
            roles: decodedToken.roles ? decodedToken.roles.split(',') : [],
          };
          
          console.warn("Using token data without backend session - refresh token may not be available");
          setCurrentUser(user);
          setIsAdmin(user.roles.includes('ROLE_ADMIN'));
          
          toast.success(`Welcome, ${user.username}!`);
          navigate('/notes', { replace: true });
        }
        
      } catch (error) {
        console.error('OAuth redirect handling failed:', error);
        toast.error('Authentication failed. Please try again.');
        
        // Clear any partial state
        setAccessToken(null);
        setCurrentUser(null);
        setIsAdmin(false);
        
        navigate('/login', { replace: true });
      }
    };

    handleOAuthRedirect();
  }, [location, navigate, setCurrentUser, setIsAdmin]);

  return (
    <div className="min-h-screen flex items-center justify-center">
      <div className="text-center">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-gray-900 mx-auto mb-4"></div>
        <p className="text-gray-600">Completing authentication...</p>
      </div>
    </div>
  );
};

export default OAuth2RedirectHandler;
