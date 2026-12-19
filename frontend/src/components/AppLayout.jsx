import { NavLink, Outlet } from 'react-router-dom'
import {
  Building2,
  ChevronDown,
  Files,
  FilePlus2,
  FileText,
  LayoutDashboard,
  Settings,
} from 'lucide-react'

const links = [
  { to: '/', label: 'Dashboard', icon: LayoutDashboard, end: true },
  { to: '/companies', label: 'Companies', icon: Building2 },
  { to: '/templates', label: 'Templates', icon: FileText },
  { to: '/generate', label: 'Generate offer letter', icon: FilePlus2 },
  { to: '/documents', label: 'Generated documents', icon: Files },
]

export default function AppLayout() {
  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand-lockup">
          <div className="brand-mark">F</div>
          <div><div className="brand-name">FRANK</div><div className="brand-caption">HOLDINGS</div></div>
        </div>
        <div className="workspace-label">WORKSPACE</div>
        <button className="company-switcher" type="button" aria-label="Current company">
          <span className="company-avatar">FH</span>
          <span className="company-switcher-copy"><strong>Frank Holdings</strong><small>HR workspace</small></span>
          <ChevronDown size={16} />
        </button>
        <nav className="primary-nav" aria-label="Main navigation">
          <div className="nav-section-label">WORKSPACE</div>
          {links.map(({ to, label, icon: Icon, end }) => (
            <NavLink key={to} to={to} end={end} className={({ isActive }) => `nav-link${isActive ? ' active' : ''}`}>
              <Icon size={18} strokeWidth={1.8} /><span>{label}</span>
            </NavLink>
          ))}
          <div className="nav-section-label settings-label">PREFERENCES</div>
          <NavLink to="/settings" className={({ isActive }) => `nav-link${isActive ? ' active' : ''}`}>
            <Settings size={18} strokeWidth={1.8} /><span>Settings</span>
          </NavLink>
        </nav>
        <div className="sidebar-footer"><span className="avatar">HR</span><span><strong>HR Team</strong><small>Frank Holdings</small></span><ChevronDown size={15} /></div>
      </aside>
      <main className="main-area"><header className="topbar"><span>Frank Holdings <span className="crumb-divider">/</span> <b>Document Builder</b></span><span className="topbar-status"><i /> Development workspace</span></header><div className="page-content"><Outlet /></div></main>
    </div>
  )
}
