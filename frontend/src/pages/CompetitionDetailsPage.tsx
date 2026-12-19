import { useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { ApiError, ApiNetworkError } from '../api/apiError'
import { getCompetition, updateCompetition, type Competition } from '../api/competitionsApi'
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

function getPublishErrorMessage(error: unknown): string {
  if (error instanceof ApiNetworkError) {
    return 'Не вдалося зв’язатися із сервером. Перевірте підключення та спробуйте ще раз.'
  }
  if (error instanceof ApiError && error.status === 401) {
    return 'Сеанс завершився. Увійдіть знову та повторіть спробу.'
  }
  if (error instanceof ApiError && error.status === 403) {
    return 'Опублікувати змагання може лише адміністратор.'
  }
  if (error instanceof ApiError && error.status === 404) {
    return 'Змагання не знайдено. Оновіть список змагань.'
  }
  if (error instanceof ApiError && error.status === 409) {
    return 'Змагання вже опубліковане або його статус змінився. Оновіть сторінку.'
  }
  if (error instanceof ApiError && error.status === 400) {
    return error.message.startsWith('Request failed')
      ? 'Не вдалося опублікувати змагання через помилку в даних.'
      : `Не вдалося опублікувати змагання: ${error.message}`
  }
  return 'Не вдалося опублікувати змагання. Спробуйте ще раз.'
}

export default function CompetitionDetailsPage() {
  const { currentUser } = useAuth()
  const { id } = useParams()
  const location = useLocation()
  const [competition, setCompetition] = useState<Competition | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<unknown>(null)
  const [reloadKey, setReloadKey] = useState(0)
  const [isPublishing, setIsPublishing] = useState(false)
  const [publishError, setPublishError] = useState('')
  const [publishSucceeded, setPublishSucceeded] = useState(false)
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
      ? (location.state as { updatedCompetitionName?: string; createdTeamName?: string })
      : null

  async function handlePublish() {
    if (competition === null || competition.status !== 'DRAFT' || isPublishing) return

    setPublishError('')
    setIsPublishing(true)
    try {
      await updateCompetition(competition.id, {
        name: competition.name,
        startDate: competition.startDate,
        endDate: competition.endDate,
        status: 'PUBLISHED',
      })
      setPublishSucceeded(true)
      setReloadKey((key) => key + 1)
    } catch (requestError) {
      setPublishError(getPublishErrorMessage(requestError))
    } finally {
      setIsPublishing(false)
    }
  }

  return (
    <section className="competition-details" aria-label="Деталі змагання">
      <Link className="back-link" to="/competitions">
        ← До списку змагань
      </Link>

      {publishSucceeded && (
        <p className="success-message" role="status">
          Змагання успішно опубліковане.
        </p>
      )}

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
          {typeof navigationNotice?.createdTeamName === 'string' && (
            <p className="success-message" role="status">
              Команду «{navigationNotice.createdTeamName}» успішно створено.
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
          {currentUser?.role === 'ADMIN' && competition.status === 'DRAFT' && (
            <div className="competition-publish">
              {publishError && <p className="auth-form__error" role="alert">{publishError}</p>}
              <button
                className="primary-link competition-publish__button"
                disabled={isPublishing}
                onClick={handlePublish}
                type="button"
              >
                {isPublishing ? 'Публікуємо…' : 'Опублікувати'}
              </button>
            </div>
          )}
          {currentUser && competition.status === 'PUBLISHED' && (
            <Link
              className="primary-link competition-team-link"
              to={`/competitions/${competition.id}/teams/new`}
            >
              Створити команду
            </Link>
          )}
        </article>
      )}
    </section>
  )
}
