import { useEffect, useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { ApiError, ApiNetworkError } from '../api/apiError'
import { getCompetitions, type Competition } from '../api/competitionsApi'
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
    return 'У вас немає доступу до списку змагань.'
  }
  return 'Не вдалося завантажити змагання. Спробуйте ще раз.'
}

export default function CompetitionsPage() {
  const { currentUser } = useAuth()
  const location = useLocation()
  const [competitions, setCompetitions] = useState<Competition[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<unknown>(null)
  const [reloadKey, setReloadKey] = useState(0)
  const creationNotice =
    typeof location.state === 'object' && location.state !== null
      ? (location.state as { createdCompetitionId?: number; createdCompetitionName?: string })
      : null

  useEffect(() => {
    let active = true
    setLoading(true)
    setError(null)

    getCompetitions()
      .then((result) => {
        if (active) setCompetitions(result)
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
  }, [reloadKey])

  return (
    <section className="competitions-page" aria-labelledby="competitions-title">
      <p className="welcome__eyebrow">Змагання</p>
      <h1 className="competitions-page__title" id="competitions-title">
        Пташині змагання України
      </h1>
      <p className="competitions-page__intro">
        Переглядайте змагання та відкривайте їхні деталі.
      </p>

      {currentUser?.role === 'ADMIN' && (
        <Link className="primary-link competitions-create-link" to="/competitions/new">
          Створити змагання
        </Link>
      )}

      {creationNotice?.createdCompetitionId !== undefined &&
        typeof creationNotice.createdCompetitionName === 'string' && (
          <p className="success-message" role="status">
            Змагання «{creationNotice.createdCompetitionName}» успішно створено.{' '}
            <Link to={`/competitions/${creationNotice.createdCompetitionId}`}>Переглянути</Link>
          </p>
        )}

      {loading && (
        <p className="page-message" role="status">
          Завантажуємо змагання…
        </p>
      )}

      {!loading && error !== null && (
        <div className="page-message page-message--error" role="alert">
          <p>{getLoadErrorMessage(error)}</p>
          <button className="text-button" type="button" onClick={() => setReloadKey((key) => key + 1)}>
            Спробувати ще раз
          </button>
        </div>
      )}

      {!loading && error === null && competitions.length === 0 && (
        <p className="page-message">Наразі змагань немає. Завітайте пізніше.</p>
      )}

      {!loading && error === null && competitions.length > 0 && (
        <ul className="competition-list">
          {competitions.map((competition) => {
            const timing = getCompetitionTiming(competition)
            return (
              <li className="competition-card" key={competition.id}>
                <Link
                  className="competition-card__link"
                  to={`/competitions/${competition.id}`}
                  aria-label={`Переглянути змагання «${competition.name}»`}
                >
                  <div className="competition-card__heading">
                    <h2>{competition.name}</h2>
                    <span className={`status-badge status-badge--${timing}`}>
                      {getCompetitionTimingLabel(timing)}
                    </span>
                  </div>
                  <p className="competition-card__dates">
                    {formatCompetitionDate(competition.startDate)} —{' '}
                    {formatCompetitionDate(competition.endDate)}
                  </p>
                  <p className="competition-card__publication-status">
                    {competition.status === 'PUBLISHED' ? 'Опубліковане' : 'Чернетка'}
                  </p>
                </Link>
              </li>
            )
          })}
        </ul>
      )}
    </section>
  )
}
