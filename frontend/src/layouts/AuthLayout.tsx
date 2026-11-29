import { Outlet, Link } from 'react-router-dom'
import { CalendarDays, ShieldCheck } from 'lucide-react'

export default function AuthLayout() {
  return (
    <div className="min-h-screen flex flex-col bg-background relative overflow-hidden">
      <div className="absolute inset-0 bg-[radial-gradient(ellipse_at_top,oklch(0.52_0.16_255.5/0.10),transparent_55%)]" />
      <div className="absolute inset-0 bg-grid-pattern opacity-40" />

      <header className="relative z-10 border-b border-border/60 bg-background/80 backdrop-blur-sm">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 h-16 flex items-center justify-between">
          <Link to="/" className="inline-flex items-center gap-2.5">
            <div className="h-9 w-9 rounded-lg bg-primary text-primary-foreground shadow-sm flex items-center justify-center">
              <CalendarDays className="h-4.5 w-4.5" />
            </div>
            <div className="leading-tight">
              <span className="block text-[15px] font-semibold tracking-tight text-foreground">LeaveFlow</span>
              <span className="block text-[11px] text-muted-foreground">Leave management platform</span>
            </div>
          </Link>
          <div className="hidden sm:flex items-center gap-2 text-xs text-muted-foreground">
            <ShieldCheck className="h-3.5 w-3.5 text-primary" />
            Secure cookie sessions &amp; CSRF protection
          </div>
        </div>
      </header>

      <div className="flex-1 flex items-center justify-center relative z-10 px-4 py-10 sm:py-14">
        <div className="w-full">
          <Outlet />
        </div>
      </div>

      <footer className="relative z-10 border-t border-border/60 bg-background/80">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 h-14 flex items-center justify-between text-xs text-muted-foreground">
          <p>&copy; 2026 LeaveFlow. All rights reserved.</p>
          <div className="hidden sm:flex items-center gap-4">
            <Link to="/login" className="hover:text-foreground transition-colors">Sign in</Link>
            <Link to="/signup" className="hover:text-foreground transition-colors">Create company</Link>
          </div>
        </div>
      </footer>
    </div>
  )
}
