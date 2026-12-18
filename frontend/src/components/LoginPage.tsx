import React, { useState } from 'react';
import { CalendarCheck, ClipboardList, GraduationCap, Layers, ShieldCheck } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

const DEMO_ACCOUNTS = [
  { label: 'Admin', email: 'admin@edumanage.com', pass: 'Admin@123' },
  { label: 'Trainer', email: 'trainer1@edumanage.com', pass: 'Trainer@123' },
  { label: 'Student', email: 'student1@edumanage.com', pass: 'Student@123' },
];

export function LoginPage() {
  const { login } = useAuth();
  const [email, setEmail] = useState('admin@edumanage.com');
  const [password, setPassword] = useState('Admin@123');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await login(email, password);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Login failed');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="login-shell">
      <section className="login-hero">
        <div>
          <div style={{ display: 'inline-flex', alignItems: 'center', gap: '0.65rem' }}>
            <div className="brand-mark">
              <GraduationCap size={20} />
            </div>
            <span style={{ fontWeight: 700, fontSize: '1.1rem' }}>EduManage</span>
          </div>
          <h1>Unified Institute Operations, Built for Clarity.</h1>
          <p>
            Manage trainers, students, course batches, real-time attendance reporting, and task
            assignments &amp; grading from one role-based workspace.
          </p>

          <div className="hero-features">
            <div className="hero-feature">
              <ShieldCheck size={18} />
              <span>Role-based JWT security for Admin, Trainer &amp; Student portals</span>
            </div>
            <div className="hero-feature">
              <Layers size={18} />
              <span>Course &amp; batch allocation with live capacity tracking</span>
            </div>
            <div className="hero-feature">
              <CalendarCheck size={18} />
              <span>Weekly, monthly &amp; session-level attendance analytics</span>
            </div>
            <div className="hero-feature">
              <ClipboardList size={18} />
              <span>Assignments, projects &amp; exams with submission grading</span>
            </div>
          </div>
        </div>
        <div style={{ fontSize: '0.82rem', color: '#94a3b8' }}>
          Spring Boot 3.5 • Hibernate ORM 6 • React + TypeScript
        </div>
      </section>

      <section className="login-panel">
        <div className="login-card">
          <h2 style={{ margin: '0 0 0.35rem', fontSize: '1.45rem' }}>Sign in to EduManage</h2>
          <p className="muted" style={{ margin: '0 0 1.4rem' }}>
            Enter your institute credentials or pick a seeded demo role below.
          </p>

          {error && (
            <div className="alert alert-error" style={{ marginBottom: '1rem' }}>
              <span>{error}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} style={{ display: 'grid', gap: '1rem' }}>
            <div className="field">
              <label htmlFor="email">Email Address</label>
              <input
                id="email"
                className="input"
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
              />
            </div>
            <div className="field">
              <label htmlFor="password">Password</label>
              <input
                id="password"
                className="input"
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
              />
            </div>
            <button type="submit" className="btn btn-primary" disabled={submitting}>
              {submitting ? 'Signing in...' : 'Sign In'}
            </button>
          </form>

          <div style={{ marginTop: '1.4rem', paddingTop: '1.15rem', borderTop: '1px solid var(--border)' }}>
            <div className="muted" style={{ fontSize: '0.78rem', fontWeight: 600 }}>
              QUICK-FILL DEMO CREDENTIALS
            </div>
            <div className="demo-grid">
              {DEMO_ACCOUNTS.map((acc) => (
                <button
                  key={acc.label}
                  type="button"
                  className="demo-btn"
                  onClick={() => {
                    setEmail(acc.email);
                    setPassword(acc.pass);
                    setError(null);
                  }}
                >
                  {acc.label}
                </button>
              ))}
            </div>
          </div>
        </div>
      </section>
    </div>
  );
}
