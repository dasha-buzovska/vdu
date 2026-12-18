import { Link, Outlet, Route, Routes, useNavigate } from 'react-router-dom'
import { useAuth } from './auth/AuthContext'
import HomePage from './pages/HomePage'
import LoginPage from './pages/LoginPage'
import NotFoundPage from './pages/NotFoundPage'
import RegisterPage from './pages/RegisterPage'

function AppLayout() {
  const { currentUser, isAuthenticated, isLoading, logout } = useAuth()
  const navigate = useNavigate()

  function handleLogout() {
    logout()
    navigate('/', { replace: true })
  }

  return (
    <div className="app-shell">
      <header className="site-header">
        <Link className="brand" to="/">
          VDU
        </Link>
        <span className="site-header__title">Великий день України</span>
        <nav className="site-nav" aria-label="Основна навігація">
          {isLoading ? (
            <span role="status">Перевіряємо сесію…</span>
          ) : isAuthenticated && currentUser ? (
            <>
              <span className="site-nav__email">{currentUser.email}</span>
              <button className="site-nav__button" onClick={handleLogout} type="button">
                Вийти
              </button>
            </>
          ) : (
            <>
              <Link to="/login">Увійти</Link>
              <Link to="/register">Реєстрація</Link>
            </>
          )}
        </nav>
      </header>
      <main className="page-content">
        <Outlet />
      </main>
      <footer className="site-footer">Спостерігай. Відкривай. Змагайся.</footer>
    </div>
  )
}

export default function App() {
  return (
    <Routes>
      <Route element={<AppLayout />}>
        <Route index element={<HomePage />} />
        <Route path="login" element={<LoginPage />} />
        <Route path="register" element={<RegisterPage />} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  )
}