import { useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { Card, CardHeader, CardTitle, CardContent } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import {
  Users, Mail, Building2, Shield, Trash2, UserCog, KeyRound, Copy, X, CheckCircle2,
} from 'lucide-react'
import { useAdminEmployees, queryKeys } from '@/hooks/use-leaves'
import { api } from '@/api/client'
import { toast } from 'sonner'
import type { ApiResponse, EmployeeResponse, ResetPasswordResult } from '@/types'

export default function AdminEmployees() {
  const { data: res, isLoading } = useAdminEmployees()
  const employees = res?.data ?? []
  const queryClient = useQueryClient()
  const [resetResult, setResetResult] = useState<ResetPasswordResult | null>(null)
  const [resettingId, setResettingId] = useState<number | null>(null)

  const handleDelete = async (id: number) => {
    if (!confirm('Are you sure you want to delete this employee?')) return
    try {
      await api.delete(`/employees/${id}`)
      queryClient.invalidateQueries({ queryKey: queryKeys.adminEmployees })
      toast.success('Employee deleted successfully')
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Failed to delete')
    }
  }

  const handleResetPassword = async (emp: EmployeeResponse) => {
    if (!confirm(
      `Issue a temporary password for ${emp.name}? Their current sessions will be signed out.`,
    )) return

    setResettingId(emp.id)
    try {
      const res = await api.post<ApiResponse<ResetPasswordResult>>(
        `/employees/${emp.id}/reset-password`,
      )
      setResetResult(res.data)
      toast.success('Temporary password generated')
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Failed to reset password')
    } finally {
      setResettingId(null)
    }
  }

  const copyTemporaryPassword = async () => {
    if (!resetResult) return
    try {
      await navigator.clipboard.writeText(
        `Email: ${resetResult.email}\nTemporary password: ${resetResult.temporaryPassword}`,
      )
      toast.success('Credentials copied')
    } catch {
      toast.error('Could not copy credentials')
    }
  }

  const admins = employees.filter((e) => e.role === 'ADMIN')
  const managers = employees.filter((e) => e.role === 'MANAGER')
  const getReport = (managerId: number) => employees.filter((e) => e.managerId === managerId)
  const unassigned = employees.filter((e) => e.role === 'EMPLOYEE' && !e.managerId)

  if (isLoading) {
    return (
      <div className="flex items-center justify-center h-64">
        <div className="flex flex-col items-center gap-3">
          <div className="h-8 w-8 border-4 border-primary/30 border-t-primary rounded-full animate-spin" />
          <p className="text-sm text-muted-foreground">Loading employees...</p>
        </div>
      </div>
    )
  }

  const EmployeeRow = ({ emp, isManager }: { emp: typeof employees[0]; isManager?: boolean }) => (
    <div className="flex items-center justify-between p-4 rounded-xl bg-secondary/30 border border-border/50 hover:bg-secondary/50 transition-all">
      <div className="flex items-center gap-4">
        <div className={isManager ? "h-10 w-10 rounded-full bg-purple-500/20 border border-purple-300 flex items-center justify-center text-purple-700 font-semibold shadow-sm" : "h-10 w-10 rounded-full bg-primary text-primary-foreground flex items-center justify-center text-primary-foreground font-semibold shadow-md"}>
          {emp.name?.charAt(0)?.toUpperCase()}
        </div>
        <div>
          <p className="text-sm font-semibold text-foreground flex items-center gap-2">
            {emp.name}
            {isManager && <span className="inline-flex items-center px-2 py-0.5 rounded-full text-[10px] font-semibold uppercase tracking-wider bg-purple-100 text-purple-700"><UserCog className="h-3 w-3" /> Manager</span>}
          </p>
          <div className="flex items-center gap-3 mt-0.5 text-xs text-muted-foreground flex-wrap">
            <span className="flex items-center gap-1"><Mail className="h-3 w-3" /> {emp.email}</span>
            <span className="flex items-center gap-1"><Building2 className="h-3 w-3" /> {emp.department}</span>
            {emp.managerName && <span className="flex items-center gap-1"><UserCog className="h-3 w-3" /> Reports to: {emp.managerName}</span>}
            <span className="flex items-center gap-1"><Shield className="h-3 w-3" /> {emp.role}</span>
          </div>
        </div>
      </div>
      <div className="flex items-center gap-2 shrink-0">
        {emp.role !== 'ADMIN' && (
          <>
            <Button
              variant="outline"
              size="sm"
              className="text-amber-700 border-amber-300 hover:bg-amber-50"
              onClick={() => handleResetPassword(emp)}
              disabled={resettingId === emp.id}
              title={`Reset password for ${emp.name}`}
            >
              <KeyRound className="h-3.5 w-3.5" />
              <span className="hidden sm:inline ml-1">
                {resettingId === emp.id ? 'Resetting...' : 'Reset'}
              </span>
            </Button>
            <Button
              variant="outline"
              size="sm"
              className="text-destructive border-destructive/30 hover:text-destructive hover:bg-destructive/10 shrink-0"
              onClick={() => handleDelete(emp.id)}
              title={`Delete ${emp.name}`}
            >
              <Trash2 className="h-3.5 w-3.5" /> Delete
            </Button>
          </>
        )}
      </div>
    </div>
  )

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-foreground tracking-tight">Manage Employees</h1>
        <p className="text-sm text-muted-foreground mt-1">View all administrators, managers, employees, and reporting lines</p>
      </div>

      {resetResult && (
        <Card className="border border-emerald-200 bg-emerald-50/70 shadow-sm overflow-hidden">
          <CardContent className="p-5">
            <div className="flex items-start justify-between gap-4">
              <div className="flex items-start gap-3 min-w-0">
                <div className="h-10 w-10 rounded-xl bg-emerald-500 text-white flex items-center justify-center shrink-0">
                  <CheckCircle2 className="h-5 w-5" />
                </div>
                <div className="min-w-0">
                  <p className="text-sm font-semibold text-emerald-900">
                    Temporary password for {resetResult.name}
                  </p>
                  <p className="text-xs text-emerald-700 mt-0.5">
                    Share it securely. The employee must change it after signing in, and their
                    previous sessions have been signed out.
                  </p>
                  <div className="mt-3 grid sm:grid-cols-2 gap-2 text-xs">
                    <div className="rounded-lg bg-white/70 border border-emerald-200 px-3 py-2">
                      <span className="text-emerald-700 font-medium">Email</span>
                      <p className="font-semibold text-emerald-950 break-all">{resetResult.email}</p>
                    </div>
                    <div className="rounded-lg bg-white/70 border border-emerald-200 px-3 py-2">
                      <span className="text-emerald-700 font-medium">Temporary password</span>
                      <p className="font-semibold text-emerald-950 break-all">
                        {resetResult.temporaryPassword}
                      </p>
                    </div>
                  </div>
                </div>
              </div>
              <div className="flex flex-col gap-2 shrink-0">
                <Button size="sm" variant="outline" onClick={copyTemporaryPassword}>
                  <Copy className="h-3.5 w-3.5 mr-1" /> Copy
                </Button>
                <Button size="sm" variant="ghost" onClick={() => setResetResult(null)}>
                  <X className="h-3.5 w-3.5" />
                </Button>
              </div>
            </div>
          </CardContent>
        </Card>
      )}

      <Card className="overflow-hidden">
        <div className="h-1 w-full bg-gradient-to-r from-amber-400/40 via-orange-500/40 to-red-500/40" />
        <CardHeader>
          <div className="flex items-center justify-between">
            <CardTitle>Company directory</CardTitle>
            <span className="text-xs text-muted-foreground bg-secondary px-3 py-1 rounded-full">
              {employees.length} total &middot; {managers.length} managers &middot; {admins.length} admins
            </span>
          </div>
        </CardHeader>
        <CardContent>
          {employees.length === 0 ? (
            <div className="text-center py-12">
              <Users className="h-12 w-12 text-muted-foreground/30 mx-auto mb-3" />
              <p className="text-sm text-muted-foreground">No employees found</p>
            </div>
          ) : (
            <div className="space-y-5">
              {admins.length > 0 && (
                <div className="space-y-2">
                  <p className="text-[10px] font-semibold text-muted-foreground uppercase tracking-widest">
                    Company admins ({admins.length})
                  </p>
                  <div className="space-y-2">
                    {admins.map((admin) => <EmployeeRow key={admin.id} emp={admin} />)}
                  </div>
                </div>
              )}

              {managers.map((mgr) => {
                const reports = getReport(mgr.id)
                return (
                  <div key={mgr.id} className="space-y-2">
                    <EmployeeRow emp={mgr} isManager />
                    {reports.length > 0 && (
                      <div className="ml-8 space-y-2 border-l-2 border-border/60 pl-4">
                        <p className="text-[10px] font-semibold text-muted-foreground uppercase tracking-widest">
                          Team ({reports.length})
                        </p>
                        {reports.map((r) => <EmployeeRow key={r.id} emp={r} />)}
                      </div>
                    )}
                  </div>
                )
              })}

              {unassigned.length > 0 && (
                <div className="space-y-2 pt-2 border-t border-border/50">
                  <p className="text-[10px] font-semibold text-muted-foreground uppercase tracking-widest">
                    Employees without manager ({unassigned.length})
                  </p>
                  <div className="space-y-2">
                    {unassigned.map((e) => <EmployeeRow key={e.id} emp={e} />)}
                  </div>
                </div>
              )}
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  )
}
