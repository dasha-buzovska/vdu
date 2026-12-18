import { useState, type FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { ApiError, ApiNetworkError } from '../api/apiError'
import { useAuth } from '../auth/AuthContext'

function getErrorMessage(error: unknown): string {
  if (error instanceof ApiError || error instanceof ApiNetworkError) {
    return error.message
  }
  return 'Не вдалося зареєструватися. Спробуйте ще раз.'
}

export default function RegisterPage() {
  const { isAuthenticated, isLoading, register } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')

  if (isLoading) {
    return <p role="status">Перевіряємо сесію…</p>
  }

  if (isAuthenticated) {
    return <Navigate to="/" replace />
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setErrorMessage('')

    if (password !== confirmPassword) {
      setErrorMessage('Паролі не збігаються.')
      return
    }

    setIsSubmitting(true)
    try {
      await register({ email, password })
      navigate('/', { replace: true })
    } catch (error) {
      setErrorMessage(getErrorMessage(error))
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <section className="auth-page" aria-labelledby="register-title">
      <h1 id="register-title">Реєстрація</h1>
      <p className="auth-page__description">Створіть обліковий запис, щоб долучитися.</p>
      <form className="auth-form" onSubmit={handleSubmit}>
        <label htmlFor="register-email">Електронна пошта</label>
        <input
          autoComplete="email"
          id="register-email"
          name="email"
          onChange={(event) => setEmail(event.target.value)}
          required
          type="email"
          value={email}
        />

        <label htmlFor="register-password">Пароль</label>
        <input
          autoComplete="new-password"
          id="register-password"
          minLength={8}
          name="password"
          onChange={(event) => setPassword(event.target.value)}
          required
          type="password"
          value={password}
        />

        <label htmlFor="register-confirm-password">Підтвердіть пароль</label>
        <input
          autoComplete="new-password"
          id="register-confirm-password"
          name="confirmPassword"
          onChange={(event) => setConfirmPassword(event.target.value)}
          required
          type="password"
          value={confirmPassword}
        />

        {errorMessage && (
          <p className="auth-form__error" role="alert">
            {errorMessage}
          </p>
        )}

        <button disabled={isSubmitting} type="submit">
          {isSubmitting ? 'Реєструємо…' : 'Зареєструватися'}
        </button>
      </form>
      <p className="auth-page__switch">
        Уже маєте обліковий запис? <Link to="/login">Увійти</Link>
      </p>
    </section>
  )
}
