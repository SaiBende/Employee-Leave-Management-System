import { useEffect, useState } from 'react'
import { ChevronLeft, ChevronRight, RefreshCw, ScrollText, ShieldAlert } from 'lucide-react'
import { api } from '@/api/client'
import { useAuth } from '@/context/AuthContext'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import type { ApiResponse, AuditLog, PageResponse } from '@/types'

const PAGE_SIZE = 25

const dangerActions = new Set([
  'LOGIN_FAILED',
  'LOGIN_BLOCKED',
  'LOGIN_PORTAL_MISMATCH',
  'PASSWORD_CHANGE_FAILED',
  'COMPANY_SUSPENDED',
  'EMPLOYEE_DELETED',
  'DEPARTMENT_DELETED',
])

const warnActions = new Set([
  'PASSWORD_RESET',
  'PASSWORD_CHANGED',
  'COMPANY_SIGNUP',
  'COMPANY_CREATED',
  'SUPER_ADMIN_CREATED',
])

function actionLabel(action: string) {
  return action
    .toLowerCase()
    .split('_')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ')
}

function actionVariant(action: string): 'success' | 'destructive' | 'warning' | 'secondary' {
  if (dangerActions.has(action)) return 'destructive'
  if (action === 'LOGIN_SUCCESS') return 'success'
  if (warnActions.has(action)) return 'warning'
  return 'secondary'
}

export default function AuditLogs() {
  const { user } = useAuth()
  const isPlatform = user?.role === 'SUPER_ADMIN'
  const endpoint = isPlatform ? '/platform/audit-logs' : '/admin/audit-logs'

  const [page, setPage] = useState(0)
  const [data, setData] = useState<PageResponse<AuditLog> | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    setError('')

    api
      .get<ApiResponse<PageResponse<AuditLog>>>(
        `${endpoint}?page=${page}&size=${PAGE_SIZE}`,
      )
      .then((res) => {
        if (!cancelled) setData(res.data)
      })
      .catch((err) => {
        if (!cancelled) {
          setError(err instanceof Error ? err.message : 'Could not load audit history')
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [endpoint, page, reloadKey])

  const logs = data?.content ?? []
  const totalPages = data?.totalPages ?? 0

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-foreground tracking-tight">Audit Log</h1>
          <p className="text-sm text-muted-foreground mt-1">
            {isPlatform
              ? 'Security and administration events across every company'
              : 'Security and administration events for your company'}
          </p>
        </div>
        <Button
          variant="outline"
          size="sm"
          onClick={() => setReloadKey((value) => value + 1)}
          disabled={loading}
        >
          <RefreshCw className={`h-3.5 w-3.5 mr-1 ${loading ? 'animate-spin' : ''}`} />
          Refresh
        </Button>
      </div>

      {error && (
        <div className="flex items-start gap-3 p-4 text-sm text-destructive bg-destructive/5 rounded-xl border border-destructive/20">
          <ShieldAlert className="h-4 w-4 shrink-0 mt-0.5" />
          <span>{error}</span>
        </div>
      )}

      <Card className="border-0 shadow-md overflow-hidden">
        <div className="h-1 w-full bg-gradient-to-r from-slate-900 via-slate-700 to-slate-500" />
        <CardHeader>
          <div className="flex items-center justify-between gap-3">
            <CardTitle>Recent activity</CardTitle>
            <span className="text-xs text-muted-foreground bg-secondary px-3 py-1 rounded-full whitespace-nowrap">
              {data?.totalElements ?? 0} events
            </span>
          </div>
        </CardHeader>
        <CardContent>
          {loading ? (
            <div className="flex justify-center py-12">
              <div className="h-8 w-8 border-4 border-primary/30 border-t-primary rounded-full animate-spin" />
            </div>
          ) : logs.length === 0 ? (
            <div className="text-center py-14">
              <ScrollText className="h-12 w-12 text-muted-foreground/30 mx-auto mb-3" />
              <p className="text-sm text-muted-foreground">No audit events recorded yet</p>
            </div>
          ) : (
            <div className="space-y-2">
              {logs.map((log) => (
                <div
                  key={log.id}
                  className="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-3 p-4 rounded-xl bg-secondary/30 border border-border/50"
                >
                  <div className="min-w-0 space-y-1">
                    <div className="flex items-center gap-2 flex-wrap">
                      <Badge variant={actionVariant(log.action)}>{actionLabel(log.action)}</Badge>
                      <span className="text-xs text-muted-foreground">
                        {new Date(log.createdAt).toLocaleString()}
                      </span>
                      {isPlatform && log.companyId && (
                        <span className="text-[10px] font-mono text-muted-foreground bg-background border border-border/60 rounded px-1.5 py-0.5">
                          company #{log.companyId}
                        </span>
                      )}
                    </div>
                    <p className="text-sm text-foreground">
                      {log.details ?? log.action}
                    </p>
                    <p className="text-xs text-muted-foreground break-all">
                      {log.actorName ?? 'Unknown actor'}
                      {log.actorEmail ? ` · ${log.actorEmail}` : ''}
                      {log.ipAddress ? ` · ${log.ipAddress}` : ''}
                      {log.targetType ? ` · ${log.targetType} ${log.targetId ?? ''}` : ''}
                    </p>
                  </div>
                </div>
              ))}
            </div>
          )}

          {totalPages > 1 && (
            <div className="flex items-center justify-between gap-3 pt-5 mt-4 border-t border-border/60">
              <p className="text-xs text-muted-foreground">
                Page {page + 1} of {totalPages}
              </p>
              <div className="flex items-center gap-2">
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => setPage((value) => Math.max(0, value - 1))}
                  disabled={page === 0 || loading}
                >
                  <ChevronLeft className="h-3.5 w-3.5 mr-1" /> Previous
                </Button>
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => setPage((value) => Math.min(totalPages - 1, value + 1))}
                  disabled={page >= totalPages - 1 || loading}
                >
                  Next <ChevronRight className="h-3.5 w-3.5 ml-1" />
                </Button>
              </div>
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  )
}
