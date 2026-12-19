import { useEffect, useState } from 'react'
import { Link, Navigate, useNavigate, useParams } from 'react-router-dom'
import { ApiError, ApiNetworkError } from '../api/apiError'
import {
  getCompetition,
  updateCompetition,
  type Competition,
} from '../api/competitionsApi'
import CompetitionForm from '../competitions/CompetitionForm'
import { useAuth } from '../auth/AuthContext'

function getLoadErrorMessage(error: unknown): string {
  if (error instanceof ApiNetworkError) {
    return 'Не вдалося зв’язатися із сервером. Перевірте підключення та спробуйте ще раз.'
  }
  if (error instanceof ApiError && error.status === 404) {
    return 'Змагання не знайдено.'
  }
  if (error instanceof ApiError && error.status === 401) {
    return 'Сеанс завершився. Увійдіть знову та повторіть спробу.'
  }
  if (error instanceof ApiError && error.status === 403) {
    return 'Редагувати змагання може лише адміністратор.'
  }
  return 'Не вдалося завантажити змагання. Спробуйте ще раз.'
}

export default function EditCompetitionPage() {
  const { currentUser, isLoading: isAuthLoading } = useAuth()
  const { id } = useParams()
  const navigate = useNavigate()
  const competitionId = id && /^[1-9]\d*$/.test(id) ? Number(id) : null
  const validCompetitionId =
    competitionId !== null && Number.isSafeInteger(competitionId) ? competitionId : null
  const [competition, setCompetition] = useState<Competition | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<unknown>(null)

  useEffect(() => {
    if (isAuthLoading || currentUser?.role !== 'ADMIN' || validCompetitionId === null) {
      setIsLoading(false)
      return
    }

    let active = true
    setIsLoading(true)
    setError(null)
    setCompetition(null)

    getCompetition(validCompetitionId)
      .then((result) => {
        if (active) setCompetition(result)
      })
      .catch((requestError: unknown) => {
        if (active) setError(requestError)
      })
      .finally(() => {
        if (active) setIsLoading(false)
      })

    return () => {
      active = false
    }
  }, [currentUser?.role, isAuthLoading, validCompetitionId])

  if (isAuthLoading || isLoading) {
    return <p role="status">Завантажуємо змагання…</p>
  }

  if (!currentUser) {
    return <Navigate to="/login" replace />
  }

  if (currentUser.role !== 'ADMIN') {
    return <Navigate to={validCompetitionId ? `/competitions/${validCompetitionId}` : '/competitions'} replace />
  }

  if (validCompetitionId === null || (error instanceof ApiError && error.status === 404)) {
    return (
      <section className="competition-details">
        <Link className="back-link" to="/competitions">
          ← До списку змагань
        </Link>
        <div className="page-message">
          <h1 className="competitions-page__title">Змагання не знайдено</h1>
          <p>Перевірте адресу або поверніться до списку змагань.</p>
        </div>
      </section>
    )
  }

  if (error !== null) {
    return (
      <section className="competition-details">
        <Link className="back-link" to={`/competitions/${validCompetitionId}`}>
          ← До змагання
        </Link>
        <p className="page-message page-message--error" role="alert">
          {getLoadErrorMessage(error)}
        </p>
      </section>
    )
  }

  if (competition === null) {
    return null
  }

  const competitionToEdit = competition

  async function handleSubmit(values: { name: string; startDate: string; endDate: string }) {
    const updatedCompetition = await updateCompetition(competitionToEdit.id, {
      ...values,
      status: competitionToEdit.status,
    })
    navigate(`/competitions/${updatedCompetition.id}`, {
      state: { updatedCompetitionName: updatedCompetition.name },
    })
  }

  return (
    <section className="auth-page" aria-labelledby="edit-competition-title">
      <Link className="back-link" to={`/competitions/${competitionToEdit.id}`}>
        ← До змагання
      </Link>
      <h1 id="edit-competition-title">Редагувати змагання</h1>
      <p className="auth-page__description">Змініть назву або дати змагання.</p>
      <CompetitionForm
        initialValues={{
          name: competitionToEdit.name,
          startDate: competitionToEdit.startDate,
          endDate: competitionToEdit.endDate,
        }}
        onSubmit={handleSubmit}
        submitLabel="Зберегти зміни"
        submittingLabel="Зберігаємо…"
      />
    </section>
  )
}
