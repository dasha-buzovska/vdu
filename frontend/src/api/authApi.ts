import { apiClient } from './apiClient'

export interface AuthCredentials {
  email: string
  password: string
}

export interface AuthTokenResponse {
  accessToken: string
  tokenType: string
  expiresIn: number
}

export interface CurrentUser {
  id: number
  email: string
  role: 'ADMIN' | 'USER'
}

export function register(request: AuthCredentials): Promise<AuthTokenResponse> {
  return apiClient.post<AuthTokenResponse>('/auth/register', request)
}

export function login(request: AuthCredentials): Promise<AuthTokenResponse> {
  return apiClient.post<AuthTokenResponse>('/auth/login', request)
}

export function getCurrentUser(): Promise<CurrentUser> {
  return apiClient.get<CurrentUser>('/auth/me', { authenticated: true })
}
