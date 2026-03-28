import { useState } from 'react';
import { RiderView } from './components/RiderView';
import { DriverView } from './components/DriverView';
import './App.css';

const FEATURES = [
  'Real-time driver location tracking (Redis)',
  'Geohash-based nearest driver matching',
  'Haversine distance calculation',
  'Trip lifecycle state machine',
  'Fare calculation engine',
  'Live map with Leaflet.js',
  'Polling-based location updates',
];

const STACK = [
  { label: 'Backend',  value: 'Spring Boot 3.2, JPA, Redis' },
  { label: 'Database', value: 'PostgreSQL + Redis' },
  { label: 'Frontend', value: 'React 18, Vite, Leaflet.js' },
  { label: 'Infra',    value: 'Docker Compose' },
];

function App() {
  const [currentView, setCurrentView] = useState('home');

  return (
    <div className="app">
      {currentView === 'home' && (
        <div className="home-screen">
          {/* Hero */}
          <div className="hero">
            <div className="hero-logo">
              <span className="hero-icon">🚗</span>
            </div>
            <h1>RideFlow</h1>
            <p className="hero-tagline">Simplified Uber-like Ride Hailing</p>
            <p className="hero-meta">Spring Boot · React · Leaflet.js · Redis</p>
          </div>

          {/* CTA */}
          <div className="button-group">
            <button
              className="btn btn-large btn-rider"
              onClick={() => setCurrentView('rider')}
            >
              🧍 I&apos;m a Rider
            </button>
            <button
              className="btn btn-large btn-driver-cta"
              onClick={() => setCurrentView('driver')}
            >
              🚗 I&apos;m a Driver
            </button>
          </div>

          {/* Features */}
          <div className="features">
            <h3>Features</h3>
            <ul>
              {FEATURES.map((f, i) => (
                <li key={f} style={{ '--i': i }}>
                  <span className="feature-check">✦</span>
                  {f}
                </li>
              ))}
            </ul>
          </div>

          {/* Tech Stack */}
          <div className="tech-stack">
            <h3>Tech Stack</h3>
            <div className="stack-row">
              {STACK.map(({ label, value }) => (
                <div className="stack-item" key={label}>
                  <strong>{label}</strong>
                  <p>{value}</p>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {currentView === 'rider' && (
        <>
          <button
            className="btn back-btn"
            onClick={() => setCurrentView('home')}
          >
            ← Home
          </button>
          <div className="view-enter">
            <RiderView />
          </div>
        </>
      )}

      {currentView === 'driver' && (
        <>
          <button
            className="btn back-btn"
            onClick={() => setCurrentView('home')}
          >
            ← Home
          </button>
          <div className="view-enter">
            <DriverView />
          </div>
        </>
      )}
    </div>
  );
}

export default App;
