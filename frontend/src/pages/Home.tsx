import { Link } from 'react-router-dom'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import {
  ArrowRight, BarChart3, Building2, CalendarDays, CheckCircle2,
  Clock3, FileText, Lock, Shield, ShieldCheck, Users,
} from 'lucide-react'

const features = [
  { icon: Shield, title: 'Role-based portals', description: 'Dedicated experiences for platform owners, company admins, managers, and employees.' },
  { icon: CheckCircle2, title: 'Approval workflows', description: 'Review, approve, and reject requests with comments and clear status visibility.' },
  { icon: BarChart3, title: 'Operational visibility', description: 'Track balances, team availability, and leave activity from real-time dashboards.' },
  { icon: Building2, title: 'Multi-company ready', description: 'Keep every company isolated with tenant-aware access and company-scoped data.' },
  { icon: CalendarDays, title: 'Shared team calendar', description: 'Understand who is away and plan coverage with a centralized leave calendar.' },
  { icon: Lock, title: 'Secure by design', description: 'Cookie-based sessions, CSRF protection, audit logs, and account recovery controls.' },
]

const steps = [
  { title: 'Set up your company', description: 'Create your company workspace and admin account in minutes.' },
  { title: 'Add your team', description: 'Invite employees, assign managers, and organize departments.' },
  { title: 'Manage leave confidently', description: 'Handle requests, balances, and approvals from one polished workspace.' },
]

const roles = [
  { icon: Building2, title: 'Admins', description: 'Manage employees, departments, approvals, and company-wide visibility.' },
  { icon: Users, title: 'Managers', description: 'Approve team requests, monitor balances, and keep schedules on track.' },
  { icon: FileText, title: 'Employees', description: 'Request time off, track balances, and follow request status with clarity.' },
]

export default function Home() {
  return (
    <div className="min-h-screen bg-background text-foreground">
      <nav className="sticky top-0 z-50 border-b border-border/60 bg-background/90 backdrop-blur supports-[backdrop-filter]:bg-background/75">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-4">
          <Link to="/" className="flex items-center gap-2.5">
            <div className="h-9 w-9 rounded-lg bg-primary text-primary-foreground shadow-sm flex items-center justify-center">
              <CalendarDays className="h-4.5 w-4.5" />
            </div>
            <div className="leading-tight">
              <span className="block text-[15px] font-semibold tracking-tight">LeaveFlow</span>
              <span className="hidden sm:block text-[11px] text-muted-foreground">Employee leave management</span>
            </div>
          </Link>
          <div className="hidden md:flex items-center gap-6 text-sm text-muted-foreground">
            <a href="#features" className="hover:text-foreground transition-colors">Features</a>
            <a href="#how-it-works" className="hover:text-foreground transition-colors">How it works</a>
            <a href="#security" className="hover:text-foreground transition-colors">Security</a>
          </div>
          <div className="flex items-center gap-2">
            <Link to="/login"><Button variant="ghost" size="sm">Sign in</Button></Link>
            <Link to="/signup"><Button size="sm">Create company <ArrowRight className="h-4 w-4" /></Button></Link>
          </div>
        </div>
      </nav>

      <section className="relative overflow-hidden border-b border-border/60">
        <div className="absolute inset-0 bg-[radial-gradient(ellipse_at_top,oklch(0.52_0.16_255.5/0.12),transparent_50%)]" />
        <div className="absolute inset-0 bg-grid-pattern opacity-40" />
        <div className="relative max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 pt-16 pb-16 lg:pt-24 lg:pb-24">
          <div className="grid lg:grid-cols-2 gap-12 lg:gap-10 items-center">
            <div className="max-w-2xl">
              <div className="inline-flex items-center gap-2 px-3 py-1.5 rounded-full bg-primary/10 border border-primary/15 text-xs font-medium text-primary mb-6">
                <ShieldCheck className="h-3.5 w-3.5" />
                Secure, multi-company leave management
              </div>
              <h1 className="text-4xl sm:text-5xl lg:text-6xl font-semibold tracking-tight leading-[1.08] text-balance">
                Leave management that feels <span className="text-primary">clear, calm, and in control</span>.
              </h1>
              <p className="mt-6 text-base sm:text-lg text-muted-foreground leading-relaxed max-w-xl">
                LeaveFlow helps companies manage time off with structured approvals, real-time balances,
                role-based portals, and audit-ready security — without the spreadsheet chaos.
              </p>
              <div className="mt-8 flex flex-col sm:flex-row gap-3">
                <Link to="/signup">
                  <Button size="lg" className="w-full sm:w-auto px-6">
                    Create your company <ArrowRight className="h-4 w-4" />
                  </Button>
                </Link>
                <Link to="/login">
                  <Button size="lg" variant="outline" className="w-full sm:w-auto px-6">
                    Sign in to your portal
                  </Button>
                </Link>
              </div>
              <div className="mt-8 flex flex-wrap items-center gap-x-5 gap-y-3 text-sm text-muted-foreground">
                <div className="flex items-center gap-2"><CheckCircle2 className="h-4 w-4 text-primary" /> Multi-tenant isolation</div>
                <div className="flex items-center gap-2"><CheckCircle2 className="h-4 w-4 text-primary" /> Audit logs</div>
                <div className="flex items-center gap-2"><CheckCircle2 className="h-4 w-4 text-primary" /> Cookie + CSRF auth</div>
              </div>
            </div>

            <div className="relative">
              <div className="absolute -inset-4 bg-primary/5 rounded-3xl blur-2xl" />
              <div className="relative rounded-2xl border border-border/70 bg-card shadow-[0_20px_60px_-24px_rgba(16,24,40,0.22)] overflow-hidden">
                <div className="h-11 border-b border-border/70 bg-muted/30 px-4 flex items-center gap-2">
                  <div className="flex gap-1.5">
                    <span className="h-2.5 w-2.5 rounded-full bg-red-300" />
                    <span className="h-2.5 w-2.5 rounded-full bg-amber-300" />
                    <span className="h-2.5 w-2.5 rounded-full bg-emerald-300" />
                  </div>
                  <div className="ml-3 h-6 w-52 rounded-md bg-background border border-border/60" />
                </div>
                <div className="p-5 sm:p-6 bg-gradient-to-b from-card to-muted/10">
                  <div className="grid grid-cols-2 gap-3 mb-4">
                    {[
                      { label: 'Pending approvals', value: '8', icon: Clock3 },
                      { label: 'On leave today', value: '12', icon: CalendarDays },
                      { label: 'Active employees', value: '248', icon: Users },
                      { label: 'Approval rate', value: '94%', icon: BarChart3 },
                    ].map((s) => (
                      <div key={s.label} className="rounded-xl border border-border/70 bg-background p-4">
                        <div className="flex items-center justify-between mb-3">
                          <span className="text-xs text-muted-foreground">{s.label}</span>
                          <s.icon className="h-4 w-4 text-primary" />
                        </div>
                        <p className="text-2xl font-semibold tracking-tight">{s.value}</p>
                      </div>
                    ))}
                  </div>
                  <div className="rounded-xl border border-border/70 bg-background overflow-hidden">
                    <div className="px-4 py-3 border-b border-border/60 flex items-center justify-between">
                      <p className="text-sm font-medium">Recent requests</p>
                      <span className="text-xs text-primary">View all</span>
                    </div>
                    <div className="divide-y divide-border/60">
                      {[
                        { name: 'Alex Johnson', detail: 'Annual leave · 3 days', status: 'Approved', cls: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
                        { name: 'Maria Garcia', detail: 'Sick leave · 1 day', status: 'Pending', cls: 'bg-amber-50 text-amber-700 border-amber-200' },
                        { name: 'James Wilson', detail: 'Personal · 2 days', status: 'In review', cls: 'bg-sky-50 text-sky-700 border-sky-200' },
                      ].map((r) => (
                        <div key={r.name} className="px-4 py-3 flex items-center justify-between gap-3">
                          <div className="flex items-center gap-3 min-w-0">
                            <div className="h-8 w-8 rounded-full bg-primary/10 text-primary text-xs font-semibold flex items-center justify-center shrink-0">
                              {r.name.split(' ').map(n => n[0]).join('')}
                            </div>
                            <div className="min-w-0">
                              <p className="text-sm font-medium truncate">{r.name}</p>
                              <p className="text-xs text-muted-foreground truncate">{r.detail}</p>
                            </div>
                          </div>
                          <span className={`text-[11px] font-medium px-2 py-0.5 rounded-md border ${r.cls}`}>{r.status}</span>
                        </div>
                      ))}
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      <section className="py-10 border-b border-border/60 bg-muted/20">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="grid grid-cols-2 md:grid-cols-4 gap-6">
            {[
              { value: '4', label: 'Role-based portals' },
              { value: '100%', label: 'Tenant-isolated data' },
              { value: '24h', label: 'Secure session lifecycle' },
              { value: 'Audit', label: 'Traceable key actions' },
            ].map((s) => (
              <div key={s.label} className="text-center md:text-left">
                <p className="text-2xl font-semibold tracking-tight">{s.value}</p>
                <p className="text-sm text-muted-foreground mt-1">{s.label}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section id="features" className="py-20 lg:py-24">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="max-w-2xl mb-12">
            <p className="text-sm font-semibold text-primary mb-2">Platform capabilities</p>
            <h2 className="text-3xl sm:text-4xl font-semibold tracking-tight">Built for modern HR operations</h2>
            <p className="mt-4 text-muted-foreground text-lg">Everything teams need to request, review, and manage leave with confidence.</p>
          </div>
          <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-5">
            {features.map((f) => (
              <Card key={f.title} className="hover-lift">
                <CardContent className="p-6">
                  <div className="h-10 w-10 rounded-lg bg-primary/10 text-primary flex items-center justify-center mb-4">
                    <f.icon className="h-5 w-5" />
                  </div>
                  <h3 className="text-base font-semibold mb-2">{f.title}</h3>
                  <p className="text-sm text-muted-foreground leading-relaxed">{f.description}</p>
                </CardContent>
              </Card>
            ))}
          </div>
        </div>
      </section>

      <section id="how-it-works" className="py-20 lg:py-24 bg-muted/20 border-y border-border/60">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="grid lg:grid-cols-2 gap-12 items-start">
            <div>
              <p className="text-sm font-semibold text-primary mb-2">How it works</p>
              <h2 className="text-3xl sm:text-4xl font-semibold tracking-tight">A simple flow for every team</h2>
              <p className="mt-4 text-muted-foreground text-lg max-w-xl">From company setup to daily approvals, LeaveFlow keeps the process structured and easy to follow.</p>
              <div className="mt-8 space-y-5">
                {steps.map((step, i) => (
                  <div key={step.title} className="flex gap-4">
                    <div className="h-8 w-8 rounded-full bg-primary text-primary-foreground text-sm font-semibold flex items-center justify-center shrink-0">{i + 1}</div>
                    <div>
                      <h3 className="font-semibold">{step.title}</h3>
                      <p className="text-sm text-muted-foreground mt-1">{step.description}</p>
                    </div>
                  </div>
                ))}
              </div>
            </div>
            <div className="grid gap-4">
              {roles.map((r) => (
                <Card key={r.title}>
                  <CardContent className="p-5 flex items-start gap-4">
                    <div className="h-10 w-10 rounded-lg bg-secondary text-foreground flex items-center justify-center shrink-0">
                      <r.icon className="h-5 w-5" />
                    </div>
                    <div>
                      <h3 className="font-semibold">{r.title}</h3>
                      <p className="text-sm text-muted-foreground mt-1">{r.description}</p>
                    </div>
                  </CardContent>
                </Card>
              ))}
            </div>
          </div>
        </div>
      </section>

      <section id="security" className="py-20 lg:py-24">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="rounded-2xl border border-border/70 bg-card p-8 lg:p-10 grid lg:grid-cols-[1fr_auto] gap-8 items-center">
            <div>
              <div className="inline-flex items-center gap-2 text-sm font-medium text-primary mb-3">
                <ShieldCheck className="h-4 w-4" /> Enterprise-minded security
              </div>
              <h2 className="text-2xl sm:text-3xl font-semibold tracking-tight">Security controls built into the workflow</h2>
              <p className="mt-3 text-muted-foreground max-w-2xl">Session cookies, CSRF protection, role-based access, rate limiting, and audit logging help protect sensitive leave operations.</p>
              <div className="mt-5 flex flex-wrap gap-2">
                {['httpOnly sessions', 'CSRF protection', 'Rate limiting', 'Audit trail', 'Tenant isolation'].map((t) => (
                  <span key={t} className="inline-flex items-center rounded-md border border-border bg-muted/30 px-2.5 py-1 text-xs font-medium text-muted-foreground">{t}</span>
                ))}
              </div>
            </div>
            <div className="flex flex-col sm:flex-row lg:flex-col gap-3">
              <Link to="/signup"><Button size="lg">Get started <ArrowRight className="h-4 w-4" /></Button></Link>
              <Link to="/login"><Button size="lg" variant="outline">Sign in</Button></Link>
            </div>
          </div>
        </div>
      </section>

      <footer className="border-t border-border/60 py-10">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 flex flex-col md:flex-row items-center justify-between gap-4">
          <div className="flex items-center gap-2.5">
            <div className="h-8 w-8 rounded-lg bg-primary text-primary-foreground flex items-center justify-center">
              <CalendarDays className="h-4 w-4" />
            </div>
            <span className="font-semibold tracking-tight">LeaveFlow</span>
          </div>
          <p className="text-sm text-muted-foreground">&copy; 2026 LeaveFlow. All rights reserved.</p>
          <div className="flex items-center gap-4 text-sm text-muted-foreground">
            <Link to="/login" className="hover:text-foreground transition-colors">Sign in</Link>
            <Link to="/signup" className="hover:text-foreground transition-colors">Create company</Link>
          </div>
        </div>
      </footer>
    </div>
  )
}
