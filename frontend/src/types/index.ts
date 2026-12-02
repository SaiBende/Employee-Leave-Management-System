export type Role = 'SUPER_ADMIN' | 'ADMIN' | 'MANAGER' | 'EMPLOYEE'
export type Portal = 'PLATFORM' | 'ADMIN' | 'MANAGER' | 'EMPLOYEE'

export interface User {
  id: number
  name: string
  email: string
  role: Role
  department?: string | null
  companyId?: number | null
  companyName?: string | null
  companySlug?: string | null
  mustChangePassword?: boolean
}

export interface LoginRequest {
  email: string
  password: string
  portal: Portal
}

export interface RegisterRequest {
  name: string
  email: string
  password: string
  departmentId: number
  role: string
  managerId?: number
}

export interface LeaveRequest {
  leaveType: string
  startDate: string
  endDate: string
  reason: string
}

export interface LeaveComment {
  id: number
  leaveId: number
  authorId: number
  authorName: string
  authorRole: 'ADMIN' | 'MANAGER' | 'EMPLOYEE'
  comment: string
  createdAt: string
}

export interface LeaveResponse {
  id: number
  employeeId: number
  employeeName: string
  employeeRole?: string
  leaveType: string
  startDate: string
  endDate: string
  reason: string
  status: 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED'
  managerComments: string | null
  decidedById?: number | null
  decidedByName?: string | null
  decidedAt?: string | null
  cancelledById?: number | null
  cancelledByName?: string | null
  cancelledAt?: string | null
  createdAt: string
  updatedAt: string
  comments?: LeaveComment[]
}

export interface EmployeeResponse {
  id: number
  name: string
  email: string
  department: string | null
  role: string
  companyId?: number | null
  companyName?: string | null
  companySlug?: string | null
  managerId: number | null
  managerName: string | null
  mustChangePassword?: boolean
  active: boolean
  deletedAt?: string | null
  createdAt: string
}

export interface Company {
  id: number
  name: string
  slug: string
  active: boolean
  adminName: string | null
  adminEmail: string | null
  employeeCount: number
  departmentCount: number
  createdAt: string
}

export interface PlatformDashboard {
  totalCompanies: number
  activeCompanies: number
  totalEmployees: number
  totalLeaves: number
}

export interface CompanySignupResult {
  companyId: number
  companyName: string
  adminEmail: string
}

export interface DashboardData {
  totalLeaves: number
  approvedLeaves: number
  pendingLeaves: number
  rejectedLeaves: number
  totalEmployees?: number
  pendingApprovals?: number
  recentActivities: LeaveResponse[]
}

export interface LeaveBalance {
  id: number
  employeeId: number
  employeeName: string
  leaveType: string
  totalDays: number
  usedDays: number
  remainingDays: number
  year: number
}

export interface Dept {
  id: number
  name: string
}

export interface ApiResponse<T = unknown> {
  success: boolean
  message: string
  data: T
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface AuditLog {
  id: number
  companyId: number | null
  actorId: number | null
  actorName: string | null
  actorEmail: string | null
  action: string
  targetType: string | null
  targetId: string | null
  details: string | null
  ipAddress: string | null
  userAgent: string | null
  createdAt: string
}

export interface ResetPasswordResult {
  userId: number
  name: string
  email: string
  temporaryPassword: string
  mustChangePassword: boolean
}

export interface SuperAdmin {
  id: number
  name: string
  email: string
  createdAt: string
}

export interface Notification {
  id: number
  type: string
  title: string
  message: string | null
  targetType: string | null
  targetId: string | null
  actionUrl: string | null
  actorId: number | null
  actorName: string | null
  read: boolean
  readAt: string | null
  createdAt: string
}
