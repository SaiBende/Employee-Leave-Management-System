import { createContext, useContext, useState, useEffect, type ReactNode } from 'react'
import type { ApiResponse, User, LoginRequest } from '@/types'
import { api, resetCsrfToken } from '@/api/client'

interface AuthContextType {
  user: User | null
  login: (data: LoginRequest) => Promise<User>
  establishSession: (user: User) => void
  changePassword: (currentPassword: string, newPassword: string) => Promise<void>
  logout: () => Promise<void>
  isLoading: boolean
}

const AuthContext = createContext<AuthContextType | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [isLoading, setIsLoading] = useState(true)

  useEffect(() => {
    // Remove credentials stored by older releases. The session now lives in
    // an httpOnly cookie and cannot be read by JavaScript.
    localStorage.removeItem('token')
    localStorage.removeItem('user')

    let cancelled = false
    const handleExpired = () => setUser(null)

    api
      .get<ApiResponse<User>>('/auth/me')
      .then((res) => {
        if (!cancelled) setUser(res.data)
      })
      .catch(() => {
        if (!cancelled) setUser(null)
      })
      .finally(() => {
        if (!cancelled) setIsLoading(false)
      })

    window.addEventListener('auth:expired', handleExpired)
    return () => {
      cancelled = true
      window.removeEventListener('auth:expired', handleExpired)
    }
  }, [])

  const establishSession = (userData: User) => {
    setUser(userData)
  }

  const login = async (data: LoginRequest) => {
    const res = await api.post<ApiResponse<User>>('/auth/login', data)
    establishSession(res.data)
    return res.data
  }

  const changePassword = async (currentPassword: string, newPassword: string) => {
    const res = await api.post<ApiResponse<User>>('/auth/change-password', {
      currentPassword,
      newPassword,
    })
    establishSession(res.data)
  }

  const logout = async () => {
    try {
      await api.post('/auth/logout')
    } catch {
      // The cookie may already be invalid; clearing local state is enough.
    } finally {
      resetCsrfToken()
      setUser(null)
    }
  }

  return (
    <AuthContext.Provider value={{ user, login, establishSession, changePassword, logout, isLoading }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth must be used within AuthProvider')
  return context
}
