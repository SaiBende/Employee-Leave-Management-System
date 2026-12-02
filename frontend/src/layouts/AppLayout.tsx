import { Outlet, Link, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '@/context/AuthContext'
import { useTheme } from '@/context/ThemeContext'
import { cn } from '@/lib/utils'
import { loginPathForRole, roleLabel } from '@/lib/role-home'
import NotificationBell from '@/components/NotificationBell'
import { useNotificationSocket } from '@/hooks/use-notification-socket'
import {
  LayoutDashboard, Users, LogOut, User, FileText, Clock,
  CalendarPlus, CalendarDays, ChevronLeft, Menu, CheckSquare, Building2, Coins, UserPlus,
  Sun, Moon, KeyRound, Shield, ScrollText, ShieldCheck
} from 'lucide-react'
import { useState } from 'react'

const employeeNav = [
  { to: '/employee/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/employee/leaves/apply', label: 'Apply Leave', icon: CalendarPlus },
  { to: '/employee/leaves', label: 'Leave History', icon: Clock },
  { to: '/calendar', label: 'Calendar', icon: CalendarDays },
  { to: '/employee/balances', label: 'Leave Balances', icon: Coins },
  { to: '/employee/profile', label: 'Profile', icon: User },
]

const managerNav = [
  { to: '/manager/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/manager/pending', label: 'Pending Approvals', icon: CheckSquare },
  { to: '/employee/leaves/apply', label: 'Apply Leave', icon: CalendarPlus },
  { to: '/employee/leaves', label: 'My Leaves', icon: Clock },
  { to: '/manager/employees', label: 'My Team', icon: Users },
  { to: '/manager/employees/add', label: 'Add Employee', icon: User },
  { to: '/manager/balances', label: 'Team Leave Balances', icon: Coins },
  { to: '/employee/balances', label: 'My Leave Balances', icon: Coins },
  { to: '/calendar', label: 'Calendar', icon: CalendarDays },
  { to: '/employee/profile', label: 'Profile', icon: Building2 },
]

const adminNav = [
  { to: '/admin/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/admin/pending', label: 'Pending Approvals', icon: CheckSquare },
  { to: '/admin/leaves', label: 'All Leaves', icon: FileText },
  { to: '/admin/employees', label: 'All Employees', icon: Users },
  { to: '/admin/employees/add', label: 'Add Employee', icon: UserPlus },
  { to: '/admin/departments', label: 'Departments', icon: Building2 },
  { to: '/admin/audit-logs', label: 'Audit Log', icon: ScrollText },
  { to: '/calendar', label: 'Calendar', icon: CalendarDays },
  { to: '/employee/profile', label: 'Profile', icon: User },
]

const platformNav = [
  { to: '/platform/dashboard', label: 'Platform Overview', icon: LayoutDashboard },
  { to: '/platform/companies', label: 'Companies', icon: Building2 },
  { to: '/platform/admins', label: 'Platform Admins', icon: ShieldCheck },
  { to: '/platform/audit-logs', label: 'Audit Log', icon: ScrollText },
]

export default function AppLayout() {
  const { user, logout } = useAuth()
  const { theme, toggleTheme } = useTheme()
  const location = useLocation()
  const navigate = useNavigate()
  const [sidebarOpen, setSidebarOpen] = useState(false)
  useNotificationSocket() // connect WebSocket for instant notifications + sound
  const isSuperAdmin = user?.role === 'SUPER_ADMIN'
  const isAdmin = user?.role === 'ADMIN'
  const isManager = user?.role === 'MANAGER'
  const navItems = isSuperAdmin
    ? platformNav
    : isAdmin
      ? adminNav
      : isManager
        ? managerNav
        : employeeNav

  const handleLogout = async () => {
    await logout()
    navigate(loginPathForRole(user?.role))
  }

  return (
    <div className="flex h-screen bg-background">
      {sidebarOpen && (
        <div className="fixed inset-0 z-40 bg-slate-900/40 lg:hidden" onClick={() => setSidebarOpen(false)} />
      )}

      <aside className={cn(
        "fixed inset-y-0 left-0 z-50 w-[260px] bg-card border-r border-border transform transition-transform duration-200 ease-out lg:relative lg:translate-x-0 flex flex-col",
        sidebarOpen ? "translate-x-0 shadow-xl" : "-translate-x-full"
      )}>
        <div className="flex items-center justify-between h-16 px-5 border-b border-border">
          <Link to="/" className="flex items-center gap-2.5">
            <div className="h-8 w-8 rounded-lg bg-primary text-primary-foreground flex items-center justify-center shrink-0">
              <FileText className="h-4 w-4" />
            </div>
            <div className="min-w-0">
              <p className="font-semibold text-foreground leading-tight text-sm tracking-tight">
                {user?.companyName ?? 'LeaveFlow'}
              </p>
              <p className="text-[11px] text-muted-foreground truncate max-w-[150px]">
                {isSuperAdmin ? 'Platform Console' : user?.email}
              </p>
            </div>
          </Link>
          <button onClick={() => setSidebarOpen(false)} className="lg:hidden text-muted-foreground hover:text-foreground p-1.5 rounded-md hover:bg-secondary transition-colors">
            <ChevronLeft className="h-4 w-4" />
          </button>
        </div>

        <div className="px-4 py-4 border-b border-border">
          <div className="flex items-center gap-3">
            <div className="h-9 w-9 rounded-full bg-primary/10 text-primary flex items-center justify-center font-semibold text-sm">
              {user?.name?.charAt(0)?.toUpperCase()}
            </div>
            <div className="min-w-0 flex-1">
              <p className="text-sm font-medium text-foreground truncate">{user?.name}</p>
              <span className={cn(
                "inline-flex items-center gap-1 px-2 py-0.5 rounded-md text-[10px] font-semibold uppercase tracking-wider",
                isSuperAdmin
                  ? "bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-200"
                  : isAdmin
                    ? "bg-amber-50 text-amber-700 dark:bg-amber-950/40 dark:text-amber-300"
                    : isManager
                      ? "bg-violet-50 text-violet-700 dark:bg-violet-950/40 dark:text-violet-300"
                      : "bg-sky-50 text-sky-700 dark:bg-sky-950/40 dark:text-sky-300"
              )}>
                {isSuperAdmin && <Shield className="h-2.5 w-2.5" />}
                {roleLabel(user?.role)}
              </span>
            </div>
          </div>
        </div>

        <nav className="flex-1 p-3 space-y-0.5 overflow-y-auto">
          <p className="px-3 text-[11px] font-semibold text-muted-foreground uppercase tracking-wider pb-2 pt-1">
            {isSuperAdmin ? 'Platform' : isAdmin ? 'Administration' : isManager ? 'Manager' : 'Workspace'}
          </p>
          {navItems.map((item) => {
            const Icon = item.icon
            const active = location.pathname === item.to ||
              (item.to === '/employee/leaves' && location.pathname.startsWith('/employee/leaves/'))
            return (
              <Link
                key={item.to}
                to={item.to}
                onClick={() => setSidebarOpen(false)}
                className={cn(
                  "flex items-center gap-3 px-3 py-2 rounded-md text-[13px] font-medium transition-colors",
                  active
                    ? "bg-primary/10 text-primary"
                    : "text-muted-foreground hover:bg-secondary hover:text-foreground"
                )}
              >
                <Icon className={cn("h-4 w-4", active ? "text-primary" : "")} />
                {item.label}
              </Link>
            )
          })}

          <div className="pt-3 mt-3 border-t border-border">
            <Link
              to="/change-password"
              onClick={() => setSidebarOpen(false)}
              className="flex items-center gap-3 px-3 py-2 rounded-md text-[13px] font-medium text-muted-foreground hover:bg-secondary hover:text-foreground transition-colors"
            >
              <KeyRound className="h-4 w-4" />
              Change Password
            </Link>
          </div>
        </nav>
      </aside>

      <div className="flex-1 flex flex-col min-w-0">
        <header className="hidden lg:flex lg:items-center lg:justify-between lg:gap-4 h-16 px-6 border-b border-border bg-background/95 backdrop-blur supports-[backdrop-filter]:bg-background/80 sticky top-0 z-30">
          <div className="min-w-0">
            <h1 className="text-sm font-semibold text-foreground truncate">
              {isSuperAdmin ? 'Platform Console' : user?.companyName ?? 'LeaveFlow'}
            </h1>
            <p className="text-xs text-muted-foreground truncate">{user?.email}</p>
          </div>
          <div className="flex items-center gap-2">
            <NotificationBell />
            <button
              onClick={toggleTheme}
              className="inline-flex items-center gap-2 h-9 px-3 rounded-md text-sm font-medium text-muted-foreground hover:bg-secondary hover:text-foreground transition-colors"
              title={theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}
            >
              {theme === 'dark' ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
              <span className="hidden sm:inline">{theme === 'dark' ? 'Light' : 'Dark'}</span>
            </button>
            <button
              onClick={handleLogout}
              className="inline-flex items-center gap-2 h-9 px-3 rounded-md text-sm font-medium text-muted-foreground hover:bg-destructive/10 hover:text-destructive transition-colors"
            >
              <LogOut className="h-4 w-4" />
              <span className="hidden sm:inline">Logout</span>
            </button>
          </div>
        </header>

        <header className="flex items-center gap-3 h-14 px-4 border-b border-border bg-background/95 backdrop-blur lg:hidden sticky top-0 z-30">
          <button onClick={() => setSidebarOpen(true)} className="p-2 -ml-1 rounded-md text-muted-foreground hover:bg-secondary hover:text-foreground transition-colors">
            <Menu className="h-5 w-5" />
          </button>
          <div className="flex items-center gap-2 min-w-0 flex-1">
            <div className="h-7 w-7 rounded-md bg-primary flex items-center justify-center shrink-0">
              <FileText className="h-3.5 w-3.5 text-primary-foreground" />
            </div>
            <h1 className="font-semibold text-foreground text-sm truncate">{user?.companyName ?? 'LeaveFlow'}</h1>
          </div>
          <NotificationBell />
        </header>

        <main className="flex-1 overflow-auto p-4 md:p-6 lg:p-8 bg-muted/20">
          <div className="max-w-7xl mx-auto">
            <Outlet />
          </div>
        </main>
      </div>
    </div>
  )
}
