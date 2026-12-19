import { useState, type FormEvent } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { ApiError, ApiNetworkError } from '../api/apiError'
import { useAuth } from '../auth/AuthContext'

function getErrorMessage(error: unknown): string {
  if (error instanceof ApiError || error instanceof ApiNetworkError) {
    return error.message
  }
  return 'Не вдалося увійти. Спробуйте ще раз.'
}

function getReturnTo(state: unknown): string {
  if (typeof state !== 'object' || state === null || !('from' in state)) return '/'
  const from = state.from
  if (typeof from !== 'object' || from === null || !('pathname' in from)) return '/'
  const { pathname, search, hash } = from as { pathname?: unknown; search?: unknown; hash?: unknown }
  if (typeof pathname !== 'string' || !pathname.startsWith('/') || pathname.startsWith('//')) return '/'
  return `${pathname}${typeof search === 'string' ? search : ''}${typeof hash === 'string' ? hash : ''}`
}

export default function LoginPage() {
  const { isAuthenticated, isLoading, login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const returnTo = getReturnTo(location.state)
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')

  if (isLoading) {
    return <p role="status">Перевіряємо сесію…</p>
  }

  if (isAuthenticated) {
    return <Navigate to={returnTo} replace />
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setErrorMessage('')
    setIsSubmitting(true)

    try {
      await login({ email, password })
      navigate(returnTo, { replace: true })
    } catch (error) {
      setErrorMessage(getErrorMessage(error))
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <section className="auth-page" aria-labelledby="login-title">
      <h1 id="login-title">Вхід</h1>
      <p className="auth-page__description">Увійдіть, щоб продовжити.</p>
      <form className="auth-form" onSubmit={handleSubmit}>
        <label htmlFor="login-email">Електронна пошта</label>
        <input
          autoComplete="email"
          id="login-email"
          name="email"
          onChange={(event) => setEmail(event.target.value)}
          required
          type="email"
          value={email}
        />

        <label htmlFor="login-password">Пароль</label>
        <input
          autoComplete="current-password"
          id="login-password"
          name="password"
          onChange={(event) => setPassword(event.target.value)}
          required
          type="password"
          value={password}
        />

        {errorMessage && (
          <p className="auth-form__error" role="alert">
            {errorMessage}
          </p>
        )}

        <button disabled={isSubmitting} type="submit">
          {isSubmitting ? 'Входимо…' : 'Увійти'}
        </button>
      </form>
      <p className="auth-page__switch">
        Ще не маєте облікового запису? <Link to="/register">Зареєструватися</Link>
      </p>
    </section>
  )
}
