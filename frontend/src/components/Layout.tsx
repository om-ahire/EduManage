import React from 'react';
import { GraduationCap, LogOut } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export interface NavItem {
  id: string;
  label: string;
  icon: React.ReactNode;
}

interface LayoutProps {
  title: string;
  navItems: NavItem[];
  activeTab: string;
  onTabChange: (id: string) => void;
  children: React.ReactNode;
}

export function Layout({ title, navItems, activeTab, onTabChange, children }: LayoutProps) {
  const { user, logout } = useAuth();

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-mark">
            <GraduationCap size={20} />
          </div>
          <div>
            <div className="brand-title">EduManage</div>
            <div className="brand-sub">Institute Platform</div>
          </div>
        </div>

        <nav className="nav-list">
          {navItems.map((item) => (
            <button
              key={item.id}
              type="button"
              className={`nav-item ${activeTab === item.id ? 'active' : ''}`}
              onClick={() => onTabChange(item.id)}
            >
              {item.icon}
              <span>{item.label}</span>
            </button>
          ))}
        </nav>

        <div className="sidebar-footer">
          {user && (
            <div className="user-chip">
              <div className="user-chip-name">{user.fullName}</div>
              <div className="user-chip-role">
                {user.role} {user.enrollmentNumber ? `• ${user.enrollmentNumber}` : ''}
              </div>
            </div>
          )}
          <button type="button" className="btn btn-secondary" onClick={logout}>
            <LogOut size={16} />
            Sign Out
          </button>
        </div>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <h2>{title}</h2>
          <span className="muted">{user?.email}</span>
        </header>
        <main className="content">{children}</main>
      </div>
    </div>
  );
}
