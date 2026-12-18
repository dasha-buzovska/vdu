const TOKEN_STORAGE_KEY = 'vdu_access_token'

export function saveToken(token: string): void {
  localStorage.setItem(TOKEN_STORAGE_KEY, token)
}

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_STORAGE_KEY)
}

export function removeToken(): void {
  localStorage.removeItem(TOKEN_STORAGE_KEY)
}
