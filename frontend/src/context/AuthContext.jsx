import { createContext, useContext, useState, useEffect, useCallback } from 'react';
import API from '../api/axiosConfig';

const AuthContext = createContext(null);

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used within AuthProvider');
  return context;
}

const getRoleString = (role) => {
  if (!role) return '';
  if (typeof role === 'string') return role;
  if (typeof role === 'object' && role.name) return role.name;
  return String(role);
};

const normalizeUserData = (data) => {
  if (!data) return null;
  const roleStr = getRoleString(data.role);
  return { ...data, role: roleStr };
};

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [token, setToken] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    try {
      const savedToken = localStorage.getItem('token');
      const savedUser = localStorage.getItem('user');
      if (savedToken && savedUser) {
        const parsedUser = JSON.parse(savedUser);
        const normalized = normalizeUserData(parsedUser);

        const parts = savedToken.split('.');
        if (parts.length === 3) {
          const payload = JSON.parse(atob(parts[1]));
          const expiry = payload.exp * 1000;
          if (Date.now() < expiry) {
            setToken(savedToken);
            setUser(normalized);
            const timeout = setTimeout(() => {
              localStorage.removeItem('token');
              localStorage.removeItem('user');
              setToken(null);
              setUser(null);
            }, expiry - Date.now());
            setLoading(false);
            return () => clearTimeout(timeout);
          }
        }
        localStorage.removeItem('token');
        localStorage.removeItem('user');
      }
    } catch (e) {
      console.error('Auth init error:', e);
      localStorage.removeItem('token');
      localStorage.removeItem('user');
    }
    setLoading(false);
  }, []);

  const login = async (email, password) => {
    const response = await API.post('/auth/login', { email, password });
    const data = response.data.data;
    const normalized = normalizeUserData(data);
    localStorage.setItem('token', normalized.token);
    localStorage.setItem('user', JSON.stringify(normalized));
    setToken(normalized.token);
    setUser(normalized);
    return normalized;
  };

  const sendOtp = async (email) => {
    const response = await API.post('/auth/send-otp', { email });
    return response.data;
  };

  const register = async (fullName, email, password, phone, otp) => {
    const response = await API.post('/auth/register', { fullName, email, password, phone, otp });
    const data = response.data.data;
    const normalized = normalizeUserData(data);
    localStorage.setItem('token', normalized.token);
    localStorage.setItem('user', JSON.stringify(normalized));
    setToken(normalized.token);
    setUser(normalized);
    return normalized;
  };

  const logout = useCallback(() => {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    setToken(null);
    setUser(null);
  }, []);

  const userRoleStr = getRoleString(user?.role);
  const userRole = userRoleStr ? userRoleStr.replace(/^ROLE_/, '') : '';

  const value = {
    user,
    token,
    loading,
    login,
    register,
    sendOtp,
    logout,
    isAuthenticated: !!token,
    isStudent: userRole === 'STUDENT',
    isCollegeAdmin: userRole === 'COLLEGE_ADMIN',
    isAdmin: userRole === 'ADMIN' || userRole === 'SUPER_ADMIN' || userRole === 'COLLEGE_ADMIN',
    isSuperAdmin: userRole === 'SUPER_ADMIN',
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
