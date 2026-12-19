import { Link, Navigate, useNavigate } from 'react-router-dom'
import { createCompetition } from '../api/competitionsApi'
import { useAuth } from '../auth/AuthContext'
import CompetitionForm from '../competitions/CompetitionForm'

export default function CreateCompetitionPage() {
  const { currentUser, isLoading } = useAuth()
  const navigate = useNavigate()

  if (isLoading) {
    return <p role="status">Перевіряємо сесію…</p>
  }

  if (!currentUser) {
    return <Navigate to="/login" replace />
  }

  if (currentUser.role !== 'ADMIN') {
    return <Navigate to="/competitions" replace />
  }

  async function handleSubmit(values: { name: string; startDate: string; endDate: string }) {
    const competition = await createCompetition(values)
    navigate('/competitions', {
      state: {
        createdCompetitionId: competition.id,
        createdCompetitionName: competition.name,
      },
    })
  }

  return (
    <section className="auth-page" aria-labelledby="create-competition-title">
      <Link className="back-link" to="/competitions">
        ← До списку змагань
      </Link>
      <h1 id="create-competition-title">Створити змагання</h1>
      <p className="auth-page__description">Заповніть основні дані нового змагання.</p>
      <CompetitionForm
        initialValues={{ name: '', startDate: '', endDate: '' }}
        onSubmit={handleSubmit}
        submitLabel="Створити змагання"
        submittingLabel="Створюємо…"
      />
    </section>
  )
}
