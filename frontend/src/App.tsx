import { Link, NavLink, Outlet, Route, Routes, useNavigate } from 'react-router-dom'
import { useAuth } from './auth/AuthContext'
import BirdCatalogPage from './pages/BirdCatalogPage'
import BirdRarityPage from './pages/BirdRarityPage'
import CompetitionDetailsPage from './pages/CompetitionDetailsPage'
import CompetitionsPage from './pages/CompetitionsPage'
import CreateCompetitionPage from './pages/CreateCompetitionPage'
import CreateTeamPage from './pages/CreateTeamPage'
import EditCompetitionPage from './pages/EditCompetitionPage'
import HomePage from './pages/HomePage'
import LoginPage from './pages/LoginPage'
import NotFoundPage from './pages/NotFoundPage'
import ParticipantPage from './pages/ParticipantPage'
import RegisterPage from './pages/RegisterPage'
import RulesPage from './pages/RulesPage'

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
        <div className="site-header__brand">
          <Link className="brand" to="/">
            VDU
          </Link>
          <span className="site-header__title">Великий день України</span>
        </div>
        <nav className="site-navigation" aria-label="Основна навігація">
          <NavLink
            to="/competitions"
            className={({ isActive }) =>
              isActive ? 'site-navigation__link site-navigation__link--active' : 'site-navigation__link'
            }
          >
            Змагання
          </NavLink>
          <NavLink
            to="/rules"
            className={({ isActive }) =>
              isActive ? 'site-navigation__link site-navigation__link--active' : 'site-navigation__link'
            }
          >
            Правила
          </NavLink>
          {currentUser?.role === 'ADMIN' && (
            <NavLink
              to="/admin/birds"
              className={({ isActive }) =>
                isActive ? 'site-navigation__link site-navigation__link--active' : 'site-navigation__link'
              }
            >
              Каталог птахів
            </NavLink>
          )}
        </nav>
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
        <Route path="rules" element={<RulesPage />} />
        <Route path="admin/birds" element={<BirdCatalogPage />} />
        <Route path="admin/birds/:birdId/rarity" element={<BirdRarityPage />} />
        <Route path="competitions" element={<CompetitionsPage />} />
        <Route path="competitions/new" element={<CreateCompetitionPage />} />
        <Route path="competitions/:id/teams/new" element={<CreateTeamPage />} />
        <Route path="competitions/:id/edit" element={<EditCompetitionPage />} />
        <Route path="competitions/:id" element={<CompetitionDetailsPage />} />
      </Route>
      <Route path="join/:token" element={<ParticipantPage />} />
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  )
}