import { Shield, Building2, Users, User } from 'lucide-react'
import type { Portal } from '@/types'

type PortalIcon = typeof Shield

export interface PortalConfig {
  id: Portal
  path: string
  label: string
  title: string
  subtitle: string
  description: string
  icon: PortalIcon
  accent: string
  iconBg: string
  badge: string
}

export const portals: PortalConfig[] = [
  {
    id: 'PLATFORM',
    path: '/platform/login',
    label: 'Platform',
    title: 'Platform Console',
    subtitle: 'Platform super admin',
    description: 'Oversee every company, create tenants, and manage platform access.',
    icon: Shield,
    accent: 'from-slate-800 to-slate-600',
    iconBg: 'bg-slate-800',
    badge: 'bg-slate-100 text-slate-700 border-slate-200',
  },
  {
    id: 'ADMIN',
    path: '/admin/login',
    label: 'Company Admin',
    title: 'Company Admin',
    subtitle: 'Company administrator',
    description: 'Run your company: employees, departments, leave policy, and approvals.',
    icon: Building2,
    accent: 'from-amber-600 to-orange-500',
    iconBg: 'bg-amber-600',
    badge: 'bg-amber-50 text-amber-700 border-amber-200',
  },
  {
    id: 'MANAGER',
    path: '/manager/login',
    label: 'Manager',
    title: 'Manager Portal',
    subtitle: 'Team manager',
    description: 'Approve team leave, manage direct reports, and monitor team balances.',
    icon: Users,
    accent: 'from-violet-600 to-indigo-500',
    iconBg: 'bg-violet-600',
    badge: 'bg-violet-50 text-violet-700 border-violet-200',
  },
  {
    id: 'EMPLOYEE',
    path: '/employee/login',
    label: 'Employee',
    title: 'Employee Portal',
    subtitle: 'Team member',
    description: 'Request leave, view balances, and track your leave history.',
    icon: User,
    accent: 'from-blue-600 to-cyan-500',
    iconBg: 'bg-blue-600',
    badge: 'bg-blue-50 text-blue-700 border-blue-200',
  },
]

export const portalByRole: Record<string, PortalConfig> = {
  SUPER_ADMIN: portals[0],
  ADMIN: portals[1],
  MANAGER: portals[2],
  EMPLOYEE: portals[3],
}

export const portalById = (id: Portal): PortalConfig =>
  portals.find((portal) => portal.id === id) ?? portals[3]
