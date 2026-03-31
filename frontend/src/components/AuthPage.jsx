import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import axios from 'axios';
import '../styles/AuthPage.css';

const API_BASE_URL = 'http://localhost:8081/api';

export function AuthPage() {
  const navigate = useNavigate();
  const [isSignup, setIsSignup] = useState(false);
  const [role, setRole] = useState('RIDER');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  
  const [formData, setFormData] = useState({
    name: '',
    email: '',
    password: '',
    phone: '',
    licenseNumber: ''
  });

  const handleInputChange = (e) => {
    const { name, value } = e.target;
    setFormData(prev => ({
      ...prev,
      [name]: value
    }));
  };

  const handleRoleToggle = (newRole) => {
    setRole(newRole);
    setError(null);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError(null);

    try {
      if (isSignup) {
        // Signup
        const signupData = {
          name: formData.name,
          email: formData.email,
          password: formData.password,
          phone: formData.phone,
          role: role
        };

        if (role === 'DRIVER') {
          signupData.licenseNumber = formData.licenseNumber;
        }

        const response = await axios.post(`${API_BASE_URL}/auth/signup`, signupData);
        const { token, userId, role: userRole, email } = response.data;

        // Save to localStorage
        localStorage.setItem('token', token);
        localStorage.setItem('userId', userId);
        localStorage.setItem('role', userRole);
        localStorage.setItem('email', email);

        // Redirect based on role
        navigate(userRole === 'DRIVER' ? '/driver' : '/rider');
      } else {
        // Login
        const loginData = {
          email: formData.email,
          password: formData.password,
          role: role
        };

        const response = await axios.post(`${API_BASE_URL}/auth/login`, loginData);
        const { token, userId, role: userRole, email } = response.data;

        // Save to localStorage
        localStorage.setItem('token', token);
        localStorage.setItem('userId', userId);
        localStorage.setItem('role', userRole);
        localStorage.setItem('email', email);

        // Redirect based on role
        navigate(userRole === 'DRIVER' ? '/driver' : '/rider');
      }
    } catch (err) {
      const errorMsg = err.response?.data?.message || err.response?.data || err.message || 'Authentication failed';
      setError(typeof errorMsg === 'string' ? errorMsg : JSON.stringify(errorMsg));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-container">
        <h1 className="auth-title">RideFlow</h1>

        {/* Role Selector */}
        <div className="role-selector">
          <button
            className={`role-btn ${role === 'RIDER' ? 'active' : ''}`}
            onClick={() => handleRoleToggle('RIDER')}
            disabled={loading}
          >
            🚗 Rider
          </button>
          <button
            className={`role-btn ${role === 'DRIVER' ? 'active' : ''}`}
            onClick={() => handleRoleToggle('DRIVER')}
            disabled={loading}
          >
            🚕 Driver
          </button>
        </div>

        {/* Toggle Form */}
        <div className="form-toggle">
          <button
            className={`toggle-btn ${!isSignup ? 'active' : ''}`}
            onClick={() => {
              setIsSignup(false);
              setFormData({ name: '', email: '', password: '', phone: '', licenseNumber: '' });
              setError(null);
            }}
            disabled={loading}
          >
            Login
          </button>
          <button
            className={`toggle-btn ${isSignup ? 'active' : ''}`}
            onClick={() => {
              setIsSignup(true);
              setFormData({ name: '', email: '', password: '', phone: '', licenseNumber: '' });
              setError(null);
            }}
            disabled={loading}
          >
            Signup
          </button>
        </div>

        {/* Form */}
        <form onSubmit={handleSubmit} className="auth-form">
          {isSignup && (
            <div className="form-group">
              <label>Name</label>
              <input
                type="text"
                name="name"
                value={formData.name}
                onChange={handleInputChange}
                placeholder="Full name"
                required
                disabled={loading}
              />
            </div>
          )}

          <div className="form-group">
            <label>Email</label>
            <input
              type="email"
              name="email"
              value={formData.email}
              onChange={handleInputChange}
              placeholder="your@email.com"
              required
              disabled={loading}
            />
          </div>

          <div className="form-group">
            <label>Password</label>
            <input
              type="password"
              name="password"
              value={formData.password}
              onChange={handleInputChange}
              placeholder="••••••••"
              required
              disabled={loading}
            />
          </div>

          {isSignup && (
            <>
              <div className="form-group">
                <label>Phone</label>
                <input
                  type="tel"
                  name="phone"
                  value={formData.phone}
                  onChange={handleInputChange}
                  placeholder="+1 (555) 000-0000"
                  required
                  disabled={loading}
                />
              </div>

              {role === 'DRIVER' && (
                <div className="form-group">
                  <label>License Number</label>
                  <input
                    type="text"
                    name="licenseNumber"
                    value={formData.licenseNumber}
                    onChange={handleInputChange}
                    placeholder="DL123456"
                    required
                    disabled={loading}
                  />
                </div>
              )}
            </>
          )}

          {error && <div className="error-message">{error}</div>}

          <button
            type="submit"
            className="btn btn-primary btn-large"
            disabled={loading}
          >
            {loading ? 'Please wait...' : (isSignup ? 'Create Account' : 'Login')}
          </button>
        </form>

        <p className="auth-footer">
          {isSignup ? 'Already have an account? ' : "Don't have an account? "}
          <button
            className="link-btn"
            onClick={() => {
              setIsSignup(!isSignup);
              setFormData({ name: '', email: '', password: '', phone: '', licenseNumber: '' });
              setError(null);
            }}
            disabled={loading}
          >
            {isSignup ? 'Login' : 'Signup'}
          </button>
        </p>
      </div>
    </div>
  );
}
