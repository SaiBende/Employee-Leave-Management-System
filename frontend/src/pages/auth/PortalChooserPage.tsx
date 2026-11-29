import { Link } from 'react-router-dom'
import { ArrowRight, Building2, Shield, Sparkles } from 'lucide-react'
import { portals } from '@/lib/portals'
import { useSetupStatus } from '@/hooks/use-setup-status'
import { Card, CardContent } from '@/components/ui/card'
import { cn } from '@/lib/utils'

export default function PortalChooserPage() {
  const { data, isLoading } = useSetupStatus()
  const needsSetup = data?.needsSetup === true

  return (
    <div className="max-w-4xl mx-auto">
      <div className="text-center mb-10">
        <div className="inline-flex items-center gap-2 px-3 py-1.5 rounded-full bg-primary/10 border border-primary/15 text-xs font-medium text-primary mb-4">
          <Sparkles className="h-3.5 w-3.5" />
          Secure workspace access
        </div>
        <h1 className="text-3xl sm:text-4xl font-semibold text-foreground tracking-tight">Sign in to your portal</h1>
        <p className="text-sm sm:text-base text-muted-foreground mt-3 max-w-2xl mx-auto">
          Choose the portal that matches your role. Each company workspace is isolated, with dedicated access for platform administration.
        </p>
      </div>

      {!isLoading && needsSetup && (
        <Link
          to="/setup"
          className="mb-5 flex items-center gap-3 p-4 rounded-xl border border-amber-200 bg-amber-50 text-amber-900 hover:bg-amber-100/70 transition-colors"
        >
          <div className="h-10 w-10 rounded-lg bg-amber-500 text-white flex items-center justify-center shrink-0">
            <Shield className="h-5 w-5" />
          </div>
          <div className="min-w-0">
            <p className="text-sm font-semibold">Finish platform setup</p>
            <p className="text-xs text-amber-700">Create the platform super admin before companies can sign up.</p>
          </div>
          <ArrowRight className="h-4 w-4 ml-auto shrink-0" />
        </Link>
      )}

      <div className="grid sm:grid-cols-2 gap-4">
        {portals.map((portal) => {
          const Icon = portal.icon
          return (
            <Link key={portal.id} to={portal.path} className="group">
              <Card className="h-full hover-lift hover:border-primary/30 transition-all">
                <CardContent className="p-6">
                  <div className="flex items-start gap-4">
                    <div className={cn('h-11 w-11 rounded-lg flex items-center justify-center shrink-0 text-white', portal.iconBg)}>
                      <Icon className="h-5 w-5" />
                    </div>
                    <div className="flex-1 min-w-0">
                      <div className="flex items-center justify-between gap-2">
                        <p className="font-semibold text-foreground">{portal.title}</p>
                        <ArrowRight className="h-4 w-4 text-muted-foreground group-hover:text-primary group-hover:translate-x-0.5 transition-all" />
                      </div>
                      <p className={cn('inline-flex mt-1.5 text-[11px] font-medium px-2 py-0.5 rounded-md border', portal.badge)}>
                        {portal.subtitle}
                      </p>
                      <p className="text-sm text-muted-foreground mt-3 leading-relaxed">
                        {portal.description}
                      </p>
                    </div>
                  </div>
                </CardContent>
              </Card>
            </Link>
          )
        })}
      </div>

      <div className="mt-8 p-5 rounded-xl border border-border bg-card flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div className="flex items-start gap-3">
          <div className="h-10 w-10 rounded-lg bg-primary/10 flex items-center justify-center shrink-0">
            {needsSetup ? <Shield className="h-5 w-5 text-primary" /> : <Building2 className="h-5 w-5 text-primary" />}
          </div>
          <div>
            <p className="text-sm font-semibold text-foreground">{needsSetup ? 'Platform setup required' : 'New to LeaveFlow?'}</p>
            <p className="text-sm text-muted-foreground mt-0.5">
              {isLoading
                ? 'Checking platform setup status...'
                : needsSetup
                  ? 'Initialize the platform before companies can sign up.'
                  : 'Create your company workspace and first admin account.'}
            </p>
          </div>
        </div>
        {!isLoading && (
          <Link to={needsSetup ? '/setup' : '/signup'} className="inline-flex items-center gap-1.5 text-sm font-medium text-primary hover:text-primary/80">
            {needsSetup ? 'Initialize platform' : 'Create company'} <ArrowRight className="h-4 w-4" />
          </Link>
        )}
      </div>
    </div>
  )
}
