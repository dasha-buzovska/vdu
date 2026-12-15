import { Link, Outlet, Route, Routes } from 'react-router-dom'
import HomePage from './pages/HomePage'
import NotFoundPage from './pages/NotFoundPage'

function AppLayout() {
  return (
    <div className="app-shell">
      <header className="site-header">
        <Link className="brand" to="/">
          VDU
        </Link>
        <span className="site-header__title">Великий день України</span>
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
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  )
}