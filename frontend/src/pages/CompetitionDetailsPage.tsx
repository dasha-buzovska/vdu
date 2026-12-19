import { useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { ApiError, ApiNetworkError } from '../api/apiError'
import { getCompetition, type Competition } from '../api/competitionsApi'
import { useAuth } from '../auth/AuthContext'
import {
  formatCompetitionDate,
  getCompetitionTiming,
  getCompetitionTimingLabel,
} from '../competitions/competitionPresentation'

function getLoadErrorMessage(error: unknown): string {
  if (error instanceof ApiNetworkError) {
    return 'Не вдалося зв’язатися із сервером. Перевірте підключення та спробуйте ще раз.'
  }
  if (error instanceof ApiError && error.status === 401) {
    return 'Щоб переглянути змагання, увійдіть у свій обліковий запис.'
  }
  if (error instanceof ApiError && error.status === 403) {
    return 'У вас немає доступу до цього змагання.'
  }
  return 'Не вдалося завантажити змагання. Спробуйте ще раз.'
}

export default function CompetitionDetailsPage() {
  const { currentUser } = useAuth()
  const { id } = useParams()
  const location = useLocation()
  const [competition, setCompetition] = useState<Competition | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<unknown>(null)
  const [reloadKey, setReloadKey] = useState(0)
  const competitionId = id && /^[1-9]\d*$/.test(id) ? Number(id) : null
  const validCompetitionId =
    competitionId !== null && Number.isSafeInteger(competitionId) ? competitionId : null

  useEffect(() => {
    if (validCompetitionId === null) {
      setLoading(false)
      return
    }

    let active = true
    setLoading(true)
    setCompetition(null)
    setError(null)

    getCompetition(validCompetitionId)
      .then((result) => {
        if (active) setCompetition(result)
      })
      .catch((requestError: unknown) => {
        if (active) setError(requestError)
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [validCompetitionId, reloadKey])

  const notFound = validCompetitionId === null || (error instanceof ApiError && error.status === 404)
  const timing = competition === null ? null : getCompetitionTiming(competition)
  const navigationNotice =
    typeof location.state === 'object' && location.state !== null
      ? (location.state as { updatedCompetitionName?: string })
      : null

  return (
    <section className="competition-details" aria-label="Деталі змагання">
      <Link className="back-link" to="/competitions">
        ← До списку змагань
      </Link>

      {loading && (
        <p className="page-message" role="status">
          Завантажуємо змагання…
        </p>
      )}

      {!loading && notFound && (
        <div className="page-message">
          <p className="welcome__eyebrow">404</p>
          <h1 className="competitions-page__title" id="competition-details-title">
            Змагання не знайдено
          </h1>
          <p>Перевірте адресу або поверніться до списку змагань.</p>
        </div>
      )}

      {!loading && !notFound && error !== null && (
        <div className="page-message page-message--error" role="alert">
          <p>{getLoadErrorMessage(error)}</p>
          <button className="text-button" type="button" onClick={() => setReloadKey((key) => key + 1)}>
            Спробувати ще раз
          </button>
        </div>
      )}

      {!loading && !notFound && error === null && competition !== null && timing !== null && (
        <article className="competition-detail-card">
          {typeof navigationNotice?.updatedCompetitionName === 'string' && (
            <p className="success-message" role="status">
              Зміни змагання «{navigationNotice.updatedCompetitionName}» збережено.
            </p>
          )}
          <p className="welcome__eyebrow">Деталі змагання</p>
          <div className="competition-card__heading">
            <h1 className="competition-detail-card__title" id="competition-details-title">
              {competition.name}
            </h1>
            <span className={`status-badge status-badge--${timing}`}>
              {getCompetitionTimingLabel(timing)}
            </span>
          </div>
          <dl className="competition-info">
            <div>
              <dt>Початок</dt>
              <dd>{formatCompetitionDate(competition.startDate)}</dd>
            </div>
            <div>
              <dt>Завершення</dt>
              <dd>{formatCompetitionDate(competition.endDate)}</dd>
            </div>
            <div>
              <dt>Стан публікації</dt>
              <dd>{competition.status === 'PUBLISHED' ? 'Опубліковане' : 'Чернетка'}</dd>
            </div>
          </dl>
          {currentUser?.role === 'ADMIN' && (
            <Link
              className="primary-link competition-edit-link"
              to={`/competitions/${competition.id}/edit`}
            >
              Редагувати
            </Link>
          )}
        </article>
      )}
    </section>
  )
}
