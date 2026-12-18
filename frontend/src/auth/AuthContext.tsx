import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react'
import { ApiError } from '../api/apiError'
import {
  getCurrentUser,
  login as loginRequest,
  register as registerRequest,
  type AuthCredentials,
  type CurrentUser,
} from '../api/authApi'
import { getToken, removeToken, saveToken } from '../api/tokenStorage'

interface AuthContextValue {
  currentUser: CurrentUser | null
  isLoading: boolean
  isAuthenticated: boolean
  register: (credentials: AuthCredentials) => Promise<void>
  login: (credentials: AuthCredentials) => Promise<void>
  logout: () => void
}

const AuthContext = createContext<AuthContextValue | null>(null)

interface AuthProviderProps {
  children: ReactNode
}

export function AuthProvider({ children }: AuthProviderProps) {
  const [currentUser, setCurrentUser] = useState<CurrentUser | null>(null)
  const [isLoading, setIsLoading] = useState(true)

  useEffect(() => {
    let active = true

    async function initializeSession() {
      const token = getToken()
      if (!token) {
        setIsLoading(false)
        return
      }

      try {
        const user = await getCurrentUser()
        if (active) {
          setCurrentUser(user)
        }
      } catch (error) {
        if (active) {
          if (error instanceof ApiError && error.status === 401) {
            removeToken()
          }
          setCurrentUser(null)
        }
      } finally {
        if (active) {
          setIsLoading(false)
        }
      }
    }

    void initializeSession()
    return () => {
      active = false
    }
  }, [])

  const authenticate = useCallback(async (credentials: AuthCredentials, isRegister: boolean) => {
    const response = isRegister
      ? await registerRequest(credentials)
      : await loginRequest(credentials)

    saveToken(response.accessToken)
    try {
      const user = await getCurrentUser()
      setCurrentUser(user)
    } catch (error) {
      removeToken()
      setCurrentUser(null)
      throw error
    }
  }, [])

  const register = useCallback(
    (credentials: AuthCredentials) => authenticate(credentials, true),
    [authenticate],
  )

  const login = useCallback(
    (credentials: AuthCredentials) => authenticate(credentials, false),
    [authenticate],
  )

  const logout = useCallback(() => {
    removeToken()
    setCurrentUser(null)
  }, [])

  return (
    <AuthContext.Provider
      value={{ currentUser, isLoading, isAuthenticated: currentUser !== null, register, login, logout }}
    >
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider')
  }
  return context
}
