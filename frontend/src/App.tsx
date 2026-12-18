import { AdminPortal } from './components/AdminPortal';
import { LoginPage } from './components/LoginPage';
import { StudentPortal } from './components/StudentPortal';
import { TrainerPortal } from './components/TrainerPortal';
import { useAuth } from './context/AuthContext';

export function App() {
  const { user, loading } = useAuth();

  if (loading) {
    return (
      <div style={{ minHeight: '100vh', display: 'grid', placeItems: 'center', color: '#64748b' }}>
        Loading EduManage...
      </div>
    );
  }

  if (!user) {
    return <LoginPage />;
  }

  if (user.role === 'ADMIN') return <AdminPortal />;
  if (user.role === 'TRAINER') return <TrainerPortal />;
  return <StudentPortal />;
}

export default App;
