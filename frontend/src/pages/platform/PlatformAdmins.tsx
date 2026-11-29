import { useEffect, useState } from 'react'
import { AlertCircle, Eye, EyeOff, Lock, Mail, Plus, Shield, ShieldCheck, User, X } from 'lucide-react'
import { api } from '@/api/client'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { toast } from 'sonner'
import type { ApiResponse, SuperAdmin } from '@/types'

const emptyForm = { name: '', email: '', password: '' }

export default function PlatformAdmins() {
  const [admins, setAdmins] = useState<SuperAdmin[]>([])
  const [loading, setLoading] = useState(true)
  const [showCreate, setShowCreate] = useState(false)
  const [showPassword, setShowPassword] = useState(false)
  const [form, setForm] = useState(emptyForm)
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const loadAdmins = () => {
    setLoading(true)
    api
      .get<ApiResponse<SuperAdmin[]>>('/platform/admins')
      .then((res) => setAdmins(res.data))
      .catch((err) => {
        toast.error(err instanceof Error ? err.message : 'Could not load super admins')
      })
      .finally(() => setLoading(false))
  }

  useEffect(() => {
    loadAdmins()
  }, [])

  const handleCreate = async (event: React.FormEvent) => {
    event.preventDefault()
    setError('')

    if (form.password.length < 8) {
      setError('Password must be at least 8 characters')
      return
    }

    setSaving(true)
    try {
      const res = await api.post<ApiResponse<SuperAdmin>>('/platform/admins', form)
      setAdmins((current) => [...current, res.data].sort((a, b) => a.name.localeCompare(b.name)))
      setForm(emptyForm)
      setShowCreate(false)
      setShowPassword(false)
      toast.success('Super admin created. They must change the password on first sign-in.')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not create super admin')
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-foreground tracking-tight">Platform Admins</h1>
          <p className="text-sm text-muted-foreground mt-1">
            Maintain a second super admin so the platform can always be recovered
          </p>
        </div>
        <Button onClick={() => { setShowCreate((value) => !value); setError('') }}>
          {showCreate ? <X className="h-4 w-4 mr-1" /> : <Plus className="h-4 w-4 mr-1" />}
          {showCreate ? 'Close form' : 'Add super admin'}
        </Button>
      </div>

      <Card className="border border-amber-200 bg-amber-50/60 shadow-sm">
        <CardContent className="p-4 flex items-start gap-3">
          <Shield className="h-4 w-4 text-amber-700 mt-0.5 shrink-0" />
          <p className="text-xs text-amber-800 leading-relaxed">
            Super admins can manage every company. Create at least two accounts and store the
            credentials separately. A platform admin can reset a company admin password, and a
            company admin can reset employee passwords.
          </p>
        </CardContent>
      </Card>

      {showCreate && (
        <Card className="border-0 shadow-md overflow-hidden">
          <div className="h-1 w-full bg-gradient-to-r from-slate-900 via-slate-700 to-slate-500" />
          <CardHeader>
            <CardTitle>Create a super admin</CardTitle>
            <p className="text-sm text-muted-foreground">
              The new account receives a temporary password and must change it on first sign-in.
            </p>
          </CardHeader>
          <CardContent>
            <form onSubmit={handleCreate} className="space-y-5">
              {error && (
                <div className="flex items-start gap-3 p-4 text-sm text-destructive bg-destructive/5 rounded-xl border border-destructive/20">
                  <AlertCircle className="h-4 w-4 shrink-0 mt-0.5" />
                  <span>{error}</span>
                </div>
              )}

              <div className="grid sm:grid-cols-2 gap-4">
                <div className="space-y-2">
                  <label className="text-sm font-medium text-foreground">Name</label>
                  <div className="relative">
                    <User className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
                    <Input
                      className="pl-10"
                      value={form.name}
                      onChange={(e) => setForm({ ...form, name: e.target.value })}
                      placeholder="Backup platform owner"
                      required
                    />
                  </div>
                </div>
                <div className="space-y-2">
                  <label className="text-sm font-medium text-foreground">Email</label>
                  <div className="relative">
                    <Mail className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
                    <Input
                      type="email"
                      className="pl-10"
                      value={form.email}
                      onChange={(e) => setForm({ ...form, email: e.target.value })}
                      placeholder="backup@yourplatform.com"
                      required
                    />
                  </div>
                </div>
              </div>

              <div className="space-y-2 sm:max-w-md">
                <label className="text-sm font-medium text-foreground">Temporary Password</label>
                <div className="relative">
                  <Lock className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
                  <Input
                    type={showPassword ? 'text' : 'password'}
                    className="pl-10 pr-10"
                    value={form.password}
                    onChange={(e) => setForm({ ...form, password: e.target.value })}
                    placeholder="At least 8 characters"
                    minLength={8}
                    required
                  />
                  <button
                    type="button"
                    onClick={() => setShowPassword((value) => !value)}
                    className="absolute right-3 top-1/2 -translate-y-1/2 text-muted-foreground hover:text-foreground"
                    aria-label={showPassword ? 'Hide password' : 'Show password'}
                  >
                    {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                  </button>
                </div>
              </div>

              <div className="flex gap-3">
                <Button type="submit" disabled={saving}>
                  {saving ? (
                    <span className="flex items-center gap-2">
                      <span className="h-4 w-4 border-2 border-primary-foreground/30 border-t-primary-foreground rounded-full animate-spin" />
                      Creating...
                    </span>
                  ) : (
                    <><Plus className="h-4 w-4 mr-1" /> Create super admin</>
                  )}
                </Button>
                <Button type="button" variant="outline" onClick={() => setShowCreate(false)}>
                  Cancel
                </Button>
              </div>
            </form>
          </CardContent>
        </Card>
      )}

      <Card className="border-0 shadow-md overflow-hidden">
        <div className="h-1 w-full bg-gradient-to-r from-slate-900 via-slate-700 to-slate-500" />
        <CardHeader>
          <div className="flex items-center justify-between">
            <CardTitle>Platform super admins</CardTitle>
            <span className="text-xs text-muted-foreground bg-secondary px-3 py-1 rounded-full">
              {admins.length} accounts
            </span>
          </div>
        </CardHeader>
        <CardContent>
          {loading ? (
            <div className="flex justify-center py-12">
              <div className="h-8 w-8 border-4 border-primary/30 border-t-primary rounded-full animate-spin" />
            </div>
          ) : admins.length === 0 ? (
            <p className="text-center text-sm text-muted-foreground py-12">
              No super admin accounts found
            </p>
          ) : (
            <div className="space-y-3">
              {admins.map((admin) => (
                <div
                  key={admin.id}
                  className="flex items-center justify-between gap-4 p-4 rounded-xl bg-secondary/30 border border-border/50"
                >
                  <div className="flex items-center gap-4 min-w-0">
                    <div className="h-10 w-10 rounded-full bg-slate-900 text-white flex items-center justify-center font-semibold shrink-0">
                      {admin.name.charAt(0).toUpperCase()}
                    </div>
                    <div className="min-w-0">
                      <p className="text-sm font-semibold text-foreground flex items-center gap-2">
                        {admin.name}
                        <Badge className="bg-slate-900 text-white hover:bg-slate-900">
                          <ShieldCheck className="h-3 w-3 mr-1" /> Super Admin
                        </Badge>
                      </p>
                      <p className="text-xs text-muted-foreground mt-0.5 break-all">
                        {admin.email}
                      </p>
                    </div>
                  </div>
                  <span className="hidden sm:block text-xs text-muted-foreground shrink-0">
                    Added {new Date(admin.createdAt).toLocaleDateString()}
                  </span>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  )
}
