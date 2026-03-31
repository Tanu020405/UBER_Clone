import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { AuthPage } from './components/AuthPage';
import { ProtectedRoute } from './components/ProtectedRoute';
import { RiderView } from './components/RiderView';
import { DriverView } from './components/DriverView';
import './App.css';

function App() {
  return (
    <Router>
      <Routes>
        {/* Auth Routes */}
        <Route path="/auth" element={<AuthPage />} />

        {/* Protected Routes */}
        <Route
          path="/rider"
          element={
            <ProtectedRoute>
              <RiderView />
            </ProtectedRoute>
          }
        />
        <Route
          path="/driver"
          element={
            <ProtectedRoute>
              <DriverView />
            </ProtectedRoute>
          }
        />

        {/* Redirect root to auth */}
        <Route path="/" element={<Navigate to="/auth" replace />} />
        
        {/* Fallback for undefined routes */}
        <Route path="*" element={<Navigate to="/auth" replace />} />
      </Routes>
    </Router>
  );
}

export default App;
